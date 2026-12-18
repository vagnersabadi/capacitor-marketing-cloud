package com.getcapacitor.community.marketingcloud

import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.salesforce.marketingcloud.pushmodels.NotificationMessage

/** Holds native events until the Capacitor plugin is loaded. */
internal object MarketingCloudEvents {
    private var sink: ((String, JSObject) -> Unit)? = null
    private val pending = mutableListOf<Pair<String, JSObject>>()

    @Synchronized
    fun emit(name: String, data: JSObject = JSObject()) {
        val current = sink
        if (current != null) current(name, data) else pending.add(name to data)
    }

    @Synchronized
    fun attach(newSink: (String, JSObject) -> Unit) {
        sink = newSink
        pending.forEach { newSink(it.first, it.second) }
        pending.clear()
    }

    @Synchronized
    fun detach() {
        sink = null
    }

    /** Only the fields apps need: the registration also carries signed strings and hardware ids. */
    fun registration(
        deviceId: String?,
        contactKey: String?,
        systemToken: String?,
        pushEnabled: Boolean,
        tags: Collection<String>?,
        attributes: Map<String, String>?,
    ): JSObject {
        val attributeObject = JSObject()
        attributes?.forEach { attributeObject.put(it.key, it.value) }
        val result = JSObject()
            .put("pushEnabled", pushEnabled)
            .put("tags", JSArray(tags?.sorted() ?: emptyList<String>()))
            .put("attributes", attributeObject)
        deviceId?.takeIf { it.isNotEmpty() }?.let { result.put("deviceId", it) }
        contactKey?.takeIf { it.isNotEmpty() }?.let { result.put("contactKey", it) }
        systemToken?.takeIf { it.isNotEmpty() }?.let { result.put("systemToken", it) }
        return result
    }

    fun inAppMessage(id: String, title: String?, body: String?): JSObject {
        val result = JSObject().put("id", id)
        title?.takeIf { it.isNotEmpty() }?.let { result.put("title", it) }
        body?.takeIf { it.isNotEmpty() }?.let { result.put("body", it) }
        return result
    }

    fun inAppMessageClosed(message: JSObject, reason: String?, buttonId: String?): JSObject {
        val known = setOf("auto", "button", "closed")
        message.put("reason", reason?.lowercase()?.takeIf { it in known } ?: "unknown")
        buttonId?.takeIf { it.isNotEmpty() }?.let { message.put("buttonId", it) }
        return message
    }

    fun payload(message: NotificationMessage): JSObject {
        val keys = JSObject()
        message.customKeys?.forEach { keys.put(it.key, it.value) }
        return JSObject()
            .put("id", message.id)
            .put("title", message.title)
            .put("body", message.alert)
            .put("url", message.url)
            .put("customKeys", keys)
    }
}
