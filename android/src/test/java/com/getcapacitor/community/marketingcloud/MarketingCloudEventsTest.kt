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
}
