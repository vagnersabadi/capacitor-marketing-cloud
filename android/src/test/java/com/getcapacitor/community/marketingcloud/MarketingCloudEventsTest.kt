package com.getcapacitor.community.marketingcloud

import com.getcapacitor.JSObject
import com.salesforce.marketingcloud.pushmodels.NotificationMessage
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class MarketingCloudEventsTest {
    private val received = mutableListOf<String>()
    private val sink: (String, JSObject) -> Unit = { name, _ -> received.add(name) }

    @After
    fun reset() {
        MarketingCloudEvents.attach { _, _ -> }
        MarketingCloudEvents.detach()
    }

    @Test
    fun deliversEventsEmittedBeforeThePluginLoads() {
        MarketingCloudEvents.emit("first")
        MarketingCloudEvents.emit("second")
        MarketingCloudEvents.attach(sink)
        assertEquals(listOf("first", "second"), received)
    }

    @Test
    fun deliversEachEventOnce() {
        MarketingCloudEvents.emit("before")
        MarketingCloudEvents.attach(sink)
        MarketingCloudEvents.emit("after")
        MarketingCloudEvents.attach(sink)
        assertEquals(listOf("before", "after"), received)
    }

    @Test
    fun keepsEventsWhileThePluginIsDetached() {
        MarketingCloudEvents.attach(sink)
        MarketingCloudEvents.detach()
        MarketingCloudEvents.emit("while detached")
        assertEquals(emptyList<String>(), received)
        MarketingCloudEvents.attach(sink)
        assertEquals(listOf("while detached"), received)
    }

    @Test
    fun mapsANotification() {
        val payload = MarketingCloudEvents.payload(
            NotificationMessage.fromJson(
                JSONObject()
                    .put("id", "m1")
                    .put("title", "Title")
                    .put("alert", "Body")
                    .put("url", "https://example.com")
                    .put("customKeys", JSONObject().put("key", "value")),
            )!!,
        )
        assertEquals("m1", payload.getString("id"))
        assertEquals("Title", payload.getString("title"))
        assertEquals("Body", payload.getString("body"))
        assertEquals("https://example.com", payload.getString("url"))
        assertEquals("value", payload.getJSObject("customKeys")?.getString("key"))
    }

    @Test
    fun mapsAnInAppMessage() {
        val result = MarketingCloudEvents.inAppMessage("iam-1", "Title", "")
        assertEquals("iam-1", result.getString("id"))
        assertEquals("Title", result.getString("title"))
        assertEquals(false, result.has("body"))
    }

    @Test
    fun mapsTheCloseReason() {
        fun closed(reason: String?, button: String?) =
            MarketingCloudEvents.inAppMessageClosed(MarketingCloudEvents.inAppMessage("iam-1", null, null), reason, button)
        assertEquals("button", closed("BUTTON", "b1").getString("reason"))
        assertEquals("b1", closed("BUTTON", "b1").getString("buttonId"))
        assertEquals("auto", closed("AUTO", null).getString("reason"))
        assertEquals(false, closed("AUTO", null).has("buttonId"))
        assertEquals("unknown", closed("UNKNOWN", null).getString("reason"))
        assertEquals("unknown", closed(null, "").getString("reason"))
    }

    @Test
    fun mapsARegistration() {
        val result = MarketingCloudEvents.registration(
            "device-1",
            "contact-1",
            "token-1",
            true,
            setOf("b", "a"),
            mapOf("plan" to "gold"),
        )
        assertEquals("device-1", result.getString("deviceId"))
        assertEquals("contact-1", result.getString("contactKey"))
        assertEquals("token-1", result.getString("systemToken"))
        assertEquals(true, result.getBoolean("pushEnabled"))
        assertEquals("[\"a\",\"b\"]", result.getJSONArray("tags").toString())
        assertEquals("gold", result.getJSObject("attributes")?.getString("plan"))
    }

    @Test
    fun leavesOutEmptyRegistrationFields() {
        val result = MarketingCloudEvents.registration(null, "", null, false, null, null)
        assertEquals(false, result.has("deviceId"))
        assertEquals(false, result.has("contactKey"))
        assertEquals(false, result.has("systemToken"))
        assertEquals(0, result.getJSONArray("tags").length())
        assertEquals(0, result.getJSObject("attributes")?.length())
    }
}
