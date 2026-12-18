package com.getcapacitor.community.marketingcloud

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.salesforce.marketingcloud.MarketingCloudConfig
import com.salesforce.marketingcloud.MarketingCloudSdk
import com.salesforce.marketingcloud.UrlHandler
import com.salesforce.marketingcloud.inappmessaging.models.InAppMessage
import com.salesforce.marketingcloud.inappmessagingfeature.InAppMessageCloseAction
import com.salesforce.marketingcloud.inappmessagingfeature.InAppMessageManager
import com.salesforce.marketingcloud.inappmessagingfeature.config.InAppMessagingFeatureConfig
import com.salesforce.marketingcloud.inboxfeature.InboxFeature
import com.salesforce.marketingcloud.inboxfeature.InboxMessageManager
import com.salesforce.marketingcloud.inboxfeature.config.InboxFeatureConfig
import com.salesforce.marketingcloud.pushfeature.PushFeature
import com.salesforce.marketingcloud.registration.RegistrationManager
import com.salesforce.marketingcloud.pushfeature.config.PushFeatureConfig
import com.salesforce.marketingcloud.pushfeature.notifications.NotificationCustomizationOptions
import com.salesforce.marketingcloud.pushfeature.notifications.NotificationManager
import com.salesforce.marketingcloud.sfmcsdk.SFMCSdk
import com.salesforce.marketingcloud.sfmcsdk.SFMCSdkModuleConfig
import org.json.JSONObject

internal object MarketingCloudSetup {
    const val EXTRA_URL = "com.getcapacitor.community.marketingcloud.URL"
    const val EXTRA_URL_TYPE = "com.getcapacitor.community.marketingcloud.URL_TYPE"

    var configured = false
        private set

    private var accessToken = ""

    /** While true, in-app messages are not shown and emit `inAppMessageBlocked` instead. */
    @Volatile
    var inAppMessagesPaused = false

    private fun describe(message: InAppMessage) =
        MarketingCloudEvents.inAppMessage(message.id, message.title?.text, message.body?.text)

    /** Hides the access token, which the SDK includes in its diagnostic output. */
    fun redact(text: String, secret: String = accessToken): String =
        if (secret.isEmpty()) text else text.replace(secret, "***")

    fun initialize(context: Context) {
        val config = readConfig(context) ?: return
        val appId = config.optString("appId")
        accessToken = config.optString("accessToken")
        val serverUrl = config.optString("serverUrl")
        if (appId.isEmpty() || accessToken.isEmpty() || serverUrl.isEmpty()) {
            Log.w("MarketingCloud", "appId, accessToken and serverUrl are required in capacitor.config")
            return
        }

        val engagement = MarketingCloudConfig.builder()
            .setApplicationId(appId)
            .setAccessToken(accessToken)
            .setMarketingCloudServerUrl(serverUrl)
            .setAnalyticsEnabled(config.optBoolean("analyticsEnabled", true))
            .setPiAnalyticsEnabled(config.optBoolean("piAnalyticsEnabled", false))
            .setDelayRegistrationUntilContactKeyIsSet(
                config.optBoolean("delayRegistrationUntilContactKeyIsSet", false),
            )
        config.optString("mid").takeIf { it.isNotEmpty() }?.let { engagement.setMid(it) }

        val urlHandler = object : UrlHandler {
            override fun handleUrl(context: Context, url: String, urlSource: String): PendingIntent? {
                val intent = launchIntent(context) ?: return null
                intent.putExtra(EXTRA_URL, url).putExtra(EXTRA_URL_TYPE, urlSource)
                return pendingIntent(context, "$urlSource:$url".hashCode(), intent)
            }
        }

        val push = PushFeatureConfig.builder()
            .setUrlHandler(urlHandler)
            .setNotificationCustomizationOptions(
                NotificationCustomizationOptions.create(
                    smallIcon(context, config.optString("androidSmallIcon")),
                    NotificationManager.NotificationLaunchIntentProvider { ctx, message ->
                        val intent = launchIntent(ctx) ?: Intent()
                        NotificationManager.addMessage(intent, message)
                        pendingIntent(ctx, message.id.hashCode(), intent)
                    },
                    NotificationManager.NotificationChannelIdProvider { ctx, _ ->
                        NotificationManager.createDefaultNotificationChannel(ctx)
                    },
                ),
            )
            .build()

        inAppMessagesPaused = config.optBoolean("inAppMessagesPaused", false)
        val inApp = InAppMessagingFeatureConfig.builder()
            .setUrlHandler(urlHandler)
            .setEventListener(
                object : InAppMessageManager.EventListener {
                    override fun shouldShowMessage(message: InAppMessage): Boolean {
                        if (inAppMessagesPaused) MarketingCloudEvents.emit("inAppMessageBlocked", describe(message))
                        return !inAppMessagesPaused
                    }

                    override fun didShowMessage(message: InAppMessage) {
                        MarketingCloudEvents.emit("inAppMessageShown", describe(message))
                    }

                    override fun didCloseMessage(message: InAppMessage, action: InAppMessageCloseAction) {
                        MarketingCloudEvents.emit(
                            "inAppMessageClosed",
                            MarketingCloudEvents.inAppMessageClosed(describe(message), action.actionType.name, action.id),
                        )
                    }
                },
            )
            .build()

        val inbox = InboxFeatureConfig.builder()
            .setInboxEnabled(true)
            .setMarkMessageReadOnInboxNotificationOpen(
                config.optBoolean("markMessageReadOnInboxNotificationOpen", true),
            )
            .build()

        SFMCSdk.configure(
            context,
            SFMCSdkModuleConfig.build {
                engagementModuleConfig = engagement.build(context)
                pushFeatureModuleConfig = push
                inboxFeatureModuleConfig = inbox
                inAppMessagingFeatureModuleConfig = inApp
            },
        ) { status -> Log.i("MarketingCloud", "SDK initialization: $status") }
        configured = true

        PushFeature.requestSdk { feature ->
            feature.getNotificationManager().registerNotificationMessageDisplayedListener(
                NotificationManager.NotificationMessageDisplayedListener { message ->
                    MarketingCloudEvents.emit("notificationReceived", MarketingCloudEvents.payload(message))
                },
            )
        }
        MarketingCloudSdk.requestSdk { sdk ->
            sdk.registrationManager.registerForRegistrationEvents(
                RegistrationManager.RegistrationEventListener { registration ->
                    MarketingCloudEvents.emit(
                        "registrationUpdated",
                        MarketingCloudEvents.registration(
                            registration.deviceId,
                            registration.contactKey,
                            registration.systemToken,
                            registration.pushEnabled,
                            registration.tags,
                            registration.attributes,
                        ),
                    )
                },
            )
        }
        InboxFeature.requestSdk { feature ->
            feature.getInboxMessageManager().registerInboxResponseListener(
                InboxMessageManager.InboxResponseListener { _, _ -> MarketingCloudEvents.emit("inboxUpdated") },
            )
        }
    }

    private fun readConfig(context: Context): JSONObject? {
        return try {
            val json = context.assets.open("capacitor.config.json").bufferedReader().use { it.readText() }
            JSONObject(json).optJSONObject("plugins")?.optJSONObject("MarketingCloud")
        } catch (e: Exception) {
            Log.w("MarketingCloud", "Could not read capacitor.config.json", e)
            null
        }
    }

    private fun launchIntent(context: Context): Intent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            // The launcher intent has ACTION_MAIN and a category that would only
            // bring the task forward without delivering the extras.
            action = null
            removeCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    private fun pendingIntent(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        // MUTABLE follows the official SDK samples: the SDK wraps this intent for analytics.
        val mutability = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or mutability)
    }

    private fun smallIcon(context: Context, name: String): Int {
        if (name.isNotEmpty()) {
            for (type in listOf("drawable", "mipmap")) {
                val id = context.resources.getIdentifier(name, type, context.packageName)
                if (id != 0) return id
            }
        }
        return context.applicationInfo.icon
    }
}
