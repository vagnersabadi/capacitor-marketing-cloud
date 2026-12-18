package com.getcapacitor.community.marketingcloud

import com.salesforce.marketingcloud.inboxmodels.InboxMessage
import java.util.Date
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class MarketingCloudPluginTest {
    @Test
    fun mapsAnInboxMessage() {
        val json = JSONObject()
            .put("id", "i1")
            .put("subject", "Subject")
            .put("inboxMessage", "Body")
            .put("sendDateUtc", "2026-01-02T03:04:05.678Z")
            .put("calculatedType", 1)
            .put("keys", JSONArray().put(JSONObject().put("key", "color").put("value", "blue")))
        val result = MarketingCloudPlugin.serialize(InboxMessage(json, false))
        assertEquals("i1", result.getString("id"))
        assertEquals("Subject", result.getString("subject"))
        assertEquals("Body", result.getString("body"))
        assertEquals("2026-01-02T03:04:05.678Z", result.getString("sentAt"))
        assertEquals("blue", result.getJSObject("customKeys")?.getString("color"))
        assertEquals(false, result.getBoolean("read"))
        assertEquals(false, result.getBoolean("deleted"))
    }

    @Test
    fun formatsDatesAsIso8601InUtc() {
        assertEquals("1970-01-01T00:00:00.000Z", MarketingCloudPlugin.iso(Date(0)))
        assertEquals("2026-01-02T03:04:05.678Z", MarketingCloudPlugin.iso(Date(1767323045678)))
    }

    @Test
    fun hidesTheAccessTokenInTheSdkState() {
        val state = """{"initConfig":"accessToken=secret123, mid=1","other":"secret123"}"""
        val expected = """{"initConfig":"accessToken=***, mid=1","other":"***"}"""
        assertEquals(expected, MarketingCloudSetup.redact(state, "secret123"))
    }

    @Test
    fun leavesTheStateAloneWithoutAToken() {
        assertEquals("state", MarketingCloudSetup.redact("state", ""))
    }

    @Test
    fun keepsSupportedEventAttributes() {
        val raw = com.getcapacitor.JSObject().put("text", "a").put("count", 2).put("ratio", 1.5).put("flag", true)
        val (attributes, invalid) = MarketingCloudPlugin.eventAttributes(raw)
        assertEquals(null, invalid)
        assertEquals(mapOf("text" to "a", "count" to 2, "ratio" to 1.5, "flag" to true), attributes)
    }

    @Test
    fun reportsAnUnsupportedEventAttribute() {
        val raw = com.getcapacitor.JSObject().put("nested", JSONObject().put("a", 1))
        assertEquals("nested", MarketingCloudPlugin.eventAttributes(raw).second)
        assertEquals(null, MarketingCloudPlugin.eventAttributes(null).second)
    }
}
