package com.getcapacitor.community.marketingcloud

import android.Manifest
import android.content.Intent
import android.os.Build
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.PermissionState
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback
import com.salesforce.marketingcloud.MarketingCloudSdk
import com.salesforce.marketingcloud.inappmessagingfeature.InAppMessagingFeature
import com.salesforce.marketingcloud.inboxfeature.InboxFeature
import com.salesforce.marketingcloud.inboxfeature.InboxMessageManager
import com.salesforce.marketingcloud.inboxmodels.InboxMessage
import com.salesforce.marketingcloud.pushfeature.PushFeature
import com.salesforce.marketingcloud.pushfeature.notifications.NotificationManager
import com.salesforce.marketingcloud.sfmcsdk.SFMCSdk
import com.salesforce.marketingcloud.sfmcsdk.SFMCSdkReadyListener
import com.salesforce.marketingcloud.sfmcsdk.components.events.EventManager
import com.salesforce.marketingcloud.sfmcsdk.components.logging.LogLevel
import com.salesforce.marketingcloud.sfmcsdk.components.logging.LogListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@CapacitorPlugin(
    name = "MarketingCloud",
    permissions = [Permission(alias = "notifications", strings = [Manifest.permission.POST_NOTIFICATIONS])],
)
class MarketingCloudPlugin : Plugin() {

    internal companion object {
        // Marks a tap as delivered, without touching extras that belong to other plugins.
        private const val EXTRA_CONSUMED = "com.getcapacitor.community.marketingcloud.CONSUMED"

        fun serialize(message: InboxMessage): JSObject {
            val keys = JSObject()
            message.customKeys?.forEach { keys.put(it.key, it.value) }
            return JSObject()
                .put("id", message.id)
                .put("subject", message.subject?.text)
                .put("subtitle", message.subtitle?.text)
                .put("body", message.inboxMessage?.text)
                .put("url", message.action?.value)
                .put("imageUrl", message.media?.url)
                .put("customKeys", keys)
                .put("sentAt", message.sendDateUtc?.let { iso(it) })
                .put("read", message.read)
                .put("deleted", message.deleted)
        }

        /** Keeps the attribute types the SDK accepts. Returns the first unsupported key, if any. */
        fun eventAttributes(raw: JSObject?): Pair<Map<String, Any>, String?> {
            val result = mutableMapOf<String, Any>()
            raw?.keys()?.forEach { key ->
                when (val value = raw.opt(key)) {
                    is String, is Boolean -> result[key] = value
                    is Number -> result[key] = value
                    else -> return result to key
                }
            }
            return result to null
        }

        fun iso(date: Date): String =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                .apply { timeZone = TimeZone.getTimeZone("UTC") }
                .format(date)
    }

    override fun load() {
        MarketingCloudEvents.attach { name, data -> notifyListeners(name, data, true) }
        activity?.intent?.let { consume(it) }
    }

    override fun handleOnDestroy() {
        MarketingCloudEvents.detach()
    }

    override fun handleOnNewIntent(intent: Intent) {
        super.handleOnNewIntent(intent)
        consume(intent)
    }

    private fun consume(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_CONSUMED, false)) return
        // A task restored from Recents replays the original intent.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        NotificationManager.extractMessage(intent)?.let {
            intent.putExtra(EXTRA_CONSUMED, true)
            MarketingCloudEvents.emit("notificationOpened", MarketingCloudEvents.payload(it))
        }
        intent.getStringExtra(MarketingCloudSetup.EXTRA_URL)?.let { url ->
            intent.putExtra(EXTRA_CONSUMED, true)
            val type = intent.getStringExtra(MarketingCloudSetup.EXTRA_URL_TYPE) ?: "url"
            MarketingCloudEvents.emit("urlAction", JSObject().put("url", url).put("type", type))
        }
    }

    // region Permissions

    @PluginMethod
    override fun checkPermissions(call: PluginCall) {
        if (Build.VERSION.SDK_INT < 33) resolveGranted(call) else super.checkPermissions(call)
    }

    @PluginMethod
    override fun requestPermissions(call: PluginCall) {
        if (Build.VERSION.SDK_INT < 33 || getPermissionState("notifications") == PermissionState.GRANTED) {
            resolveGranted(call)
        } else {
            requestPermissionForAlias("notifications", call, "permissionsCallback")
        }
    }

    @PermissionCallback
    private fun permissionsCallback(call: PluginCall) {
        super.checkPermissions(call)
    }

    private fun resolveGranted(call: PluginCall) {
        call.resolve(JSObject().put("notifications", "granted"))
    }

    // endregion

    // region SDK access

    private fun ready(call: PluginCall): Boolean {
        if (!MarketingCloudSetup.configured) {
            call.reject("Marketing Cloud is not configured. Check plugins.MarketingCloud in capacitor.config.")
        }
        return MarketingCloudSetup.configured
    }

    private fun core(call: PluginCall, block: (SFMCSdk) -> Unit) {
        if (ready(call)) SFMCSdk.requestSdk(SFMCSdkReadyListener { guard(call) { block(it) } })
    }

    private fun engagement(call: PluginCall, block: (MarketingCloudSdk) -> Unit) {
        if (ready(call)) MarketingCloudSdk.requestSdk { sdk -> guard(call) { block(sdk) } }
    }

    private fun push(call: PluginCall, block: (PushFeature) -> Unit) {
        if (ready(call)) PushFeature.requestSdk { feature -> guard(call) { block(feature) } }
    }

    private fun inbox(call: PluginCall, block: (InboxMessageManager) -> Unit) {
        if (ready(call)) {
            InboxFeature.requestSdk { feature -> guard(call) { block(feature.getInboxMessageManager()) } }
        }
    }

    private fun guard(call: PluginCall, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            call.reject(e.message ?: "Marketing Cloud SDK error", e)
        }
    }

    private fun required(call: PluginCall, name: String): String? {
        val value = call.getString(name)
        if (value.isNullOrEmpty()) call.reject("$name is required")
        return value?.takeIf { it.isNotEmpty() }
    }

    private fun tags(call: PluginCall): List<String>? {
        val tags = call.getArray("tags")?.toList<String>()
        if (tags == null) call.reject("tags is required")
        return tags
    }

    // endregion

    // region Push

    @PluginMethod
    fun enablePush(call: PluginCall) = push(call) {
        it.getPushMessageManager().enablePush()
        call.resolve()
    }

    @PluginMethod
    fun disablePush(call: PluginCall) = push(call) {
        it.getPushMessageManager().disablePush()
        call.resolve()
    }

    @PluginMethod
    fun isPushEnabled(call: PluginCall) = push(call) {
        call.resolve(JSObject().put("enabled", it.getPushMessageManager().isPushEnabled()))
    }

    @PluginMethod
    fun getSystemToken(call: PluginCall) = push(call) {
        call.resolve(JSObject().put("token", it.getPushMessageManager().getPushToken() ?: JSObject.NULL))
    }

    // endregion

    // region Contact

    @PluginMethod
    fun setContactKey(call: PluginCall) {
        val key = required(call, "contactKey") ?: return
        core(call) { sdk ->
            sdk.identity.edit { profileId = key }
            call.resolve()
        }
    }

    @PluginMethod
    fun getContactKey(call: PluginCall) = core(call) {
        call.resolve(JSObject().put("contactKey", it.identity.profileId ?: JSObject.NULL))
    }

    @PluginMethod
    fun setAttribute(call: PluginCall) {
        val key = required(call, "key") ?: return
        val value = call.getString("value") ?: return call.reject("value is required")
        core(call) { sdk ->
            sdk.identity.edit { attributes.put(key, value) }
            call.resolve()
        }
    }

    @PluginMethod
    fun clearAttribute(call: PluginCall) {
        val key = required(call, "key") ?: return
        core(call) { sdk ->
            sdk.identity.edit { attributes.clear(key) }
            call.resolve()
        }
    }

    @PluginMethod
    fun getAttributes(call: PluginCall) = core(call) { sdk ->
        val attributes = JSObject()
        sdk.identity.attributes.forEach { attributes.put(it.key, it.value) }
        call.resolve(JSObject().put("attributes", attributes))
    }

    @PluginMethod
    fun addTags(call: PluginCall) {
        val tags = tags(call) ?: return
        engagement(call) {
            it.registrationManager.edit().addTags(tags).commit()
            call.resolve()
        }
    }

    @PluginMethod
    fun removeTags(call: PluginCall) {
        val tags = tags(call) ?: return
        engagement(call) {
            it.registrationManager.edit().removeTags(tags).commit()
            call.resolve()
        }
    }

    @PluginMethod
    fun getTags(call: PluginCall) = engagement(call) {
        call.resolve(JSObject().put("tags", JSArray(it.registrationManager.tags.toList())))
    }

    // endregion

    // region Inbox

    @PluginMethod
    fun refreshInbox(call: PluginCall) = inbox(call) { manager ->
        manager.refreshInbox(
            InboxMessageManager.InboxRefreshListener { successful, _ ->
                call.resolve(JSObject().put("successful", successful))
            },
        )
    }

    @PluginMethod
    fun getMessages(call: PluginCall) = inbox(call) { manager ->
        val messages = when (call.getString("filter", "all")) {
            "unread" -> manager.getUnreadMessages()
            "read" -> manager.getReadMessages()
            "deleted" -> manager.getDeletedMessages()
            else -> manager.getMessages()
        }
        val result = JSArray()
        messages.forEach { result.put(serialize(it)) }
        call.resolve(JSObject().put("messages", result))
    }

    @PluginMethod
    fun getMessageCount(call: PluginCall) = inbox(call) { manager ->
        val count = when (call.getString("filter", "all")) {
            "unread" -> manager.getUnreadMessageCount()
            "read" -> manager.getReadMessageCount()
            "deleted" -> manager.getDeletedMessageCount()
            else -> manager.getMessageCount()
        }
        call.resolve(JSObject().put("count", count))
    }

    @PluginMethod
    fun markRead(call: PluginCall) {
        val id = required(call, "id") ?: return
        inbox(call) {
            it.setMessageRead(id)
            call.resolve()
        }
    }

    @PluginMethod
    fun markDeleted(call: PluginCall) {
        val id = required(call, "id") ?: return
        inbox(call) {
            it.deleteMessage(id)
            call.resolve()
        }
    }

    @PluginMethod
    fun markAllRead(call: PluginCall) = inbox(call) {
        it.markAllMessagesRead()
        call.resolve()
    }

    @PluginMethod
    fun markAllDeleted(call: PluginCall) = inbox(call) {
        it.markAllMessagesDeleted()
        call.resolve()
    }

    @PluginMethod
    fun trackMessageOpened(call: PluginCall) {
        val id = required(call, "id") ?: return
        inbox(call) { manager ->
            val message = manager.getMessages().firstOrNull { it.id == id }
            if (message == null) {
                call.reject("Message not found")
            } else {
                manager.trackMessageOpenEvent(message)
                call.resolve()
            }
        }
    }

    // endregion

    // region In-app messages

    @PluginMethod
    fun setInAppMessagesPaused(call: PluginCall) {
        val paused = call.getBoolean("paused") ?: return call.reject("paused is required")
        if (!ready(call)) return
        MarketingCloudSetup.inAppMessagesPaused = paused
        call.resolve()
    }

    @PluginMethod
    fun showInAppMessage(call: PluginCall) {
        val id = required(call, "id") ?: return
        if (ready(call)) {
            InAppMessagingFeature.requestSdk { feature ->
                guard(call) {
                    feature.getInAppMessageManager().showMessage(id)
                    call.resolve()
                }
            }
        }
    }

    // endregion

    // region Analytics

    private fun enabled(call: PluginCall): Boolean? {
        val value = call.getBoolean("enabled")
        if (value == null) call.reject("enabled is required")
        return value
    }

    @PluginMethod
    fun setAnalyticsEnabled(call: PluginCall) {
        val enabled = enabled(call) ?: return
        engagement(call) {
            if (enabled) it.analyticsManager.enableAnalytics() else it.analyticsManager.disableAnalytics()
            call.resolve()
        }
    }

    @PluginMethod
    fun isAnalyticsEnabled(call: PluginCall) = engagement(call) {
        call.resolve(JSObject().put("enabled", it.analyticsManager.areAnalyticsEnabled()))
    }

    @PluginMethod
    fun setPiAnalyticsEnabled(call: PluginCall) {
        val enabled = enabled(call) ?: return
        engagement(call) {
            if (enabled) it.analyticsManager.enablePiAnalytics() else it.analyticsManager.disablePiAnalytics()
            call.resolve()
        }
    }

    @PluginMethod
    fun isPiAnalyticsEnabled(call: PluginCall) = engagement(call) {
        call.resolve(JSObject().put("enabled", it.analyticsManager.arePiAnalyticsEnabled()))
    }

    @PluginMethod
    fun trackEvent(call: PluginCall) {
        val name = required(call, "name") ?: return
        val (attributes, invalid) = eventAttributes(call.getObject("attributes"))
        if (invalid != null) return call.reject("attribute $invalid must be a string, number or boolean")
        core(call) {
            val event = EventManager.customEvent(name, attributes)
                ?: return@core call.reject("The SDK rejected the event")
            SFMCSdk.track(event)
            call.resolve()
        }
    }

    // endregion

    // region Diagnostics

    @PluginMethod
    fun getDeviceId(call: PluginCall) = engagement(call) {
        call.resolve(JSObject().put("deviceId", it.registrationManager.deviceId))
    }

    @PluginMethod
    fun setLogLevel(call: PluginCall) {
        val level = when (call.getString("level")) {
            "debug" -> LogLevel.DEBUG
            "warn" -> LogLevel.WARN
            "error" -> LogLevel.ERROR
            "none" -> null
            else -> return call.reject("level must be debug, warn, error or none")
        }
        if (level == null) {
            // The SDK has no "none" level: keep errors only and drop the listener output.
            SFMCSdk.setLogging(LogLevel.ERROR, object : LogListener {
                override fun out(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
            })
        } else {
            SFMCSdk.setLogging(level, LogListener.AndroidLogger())
        }
        call.resolve()
    }

    @PluginMethod
    fun getSdkState(call: PluginCall) = core(call) {
        call.resolve(JSObject().put("state", MarketingCloudSetup.redact(it.getSdkState().toString())))
    }

    // endregion
}
