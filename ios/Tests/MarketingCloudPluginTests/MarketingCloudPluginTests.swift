import UserNotifications
import XCTest
@testable import MarketingCloudPlugin

final class MarketingCloudPluginTests: XCTestCase {
    private func payload(_ userInfo: [AnyHashable: Any]) -> [String: Any] {
        let content = UNMutableNotificationContent()
        content.title = "Title"
        content.body = "Body"
        content.userInfo = userInfo
        let request = UNNotificationRequest(identifier: "m1", content: content, trigger: nil)
        return MarketingCloudNotificationHandler().payload(request)
    }

    func testMapsANotification() {
        let result = payload([:])
        XCTAssertEqual(result["id"] as? String, "m1")
        XCTAssertEqual(result["title"] as? String, "Title")
        XCTAssertEqual(result["body"] as? String, "Body")
        XCTAssertNil(result["url"])
    }

    func testKeepsOnlyCustomKeys() {
        let result = payload(["aps": ["alert": "x"], "_m": "internal", "key": "value", "number": 1])
        XCTAssertEqual(result["customKeys"] as? [String: String], ["key": "value"])
    }

    func testReadsTheUrlFromOpenDirectOrCloudPage() {
        XCTAssertEqual(payload(["_od": "https://a.example"])["url"] as? String, "https://a.example")
        XCTAssertEqual(payload(["_x": "https://b.example"])["url"] as? String, "https://b.example")
        XCTAssertEqual(payload(["_od": "https://a.example", "_x": "https://b.example"])["url"] as? String, "https://a.example")
    }

    func testHidesTheAccessTokenInTheSdkState() {
        XCTAssertEqual(MarketingCloudPlugin.redact("token: secret123, again secret123", secret: "secret123"), "token: ***, again ***")
        XCTAssertEqual(MarketingCloudPlugin.redact("state", secret: ""), "state")
    }

    func testMapsAnInAppMessage() {
        let result = MarketingCloudPlugin.inAppMessage(id: "iam-1", title: "Title", body: "")
        XCTAssertEqual(result["id"] as? String, "iam-1")
        XCTAssertEqual(result["title"] as? String, "Title")
        XCTAssertNil(result["body"])
    }

    func testMapsTheCloseReason() {
        let message = MarketingCloudPlugin.inAppMessage(id: "iam-1", title: nil, body: nil)
        let button = MarketingCloudPlugin.inAppMessageClosed(message, reason: .button, buttonId: "b1")
        XCTAssertEqual(button["reason"] as? String, "button")
        XCTAssertEqual(button["buttonId"] as? String, "b1")
        XCTAssertEqual(MarketingCloudPlugin.inAppMessageClosed(message, reason: .auto, buttonId: nil)["reason"] as? String, "auto")
        XCTAssertEqual(MarketingCloudPlugin.inAppMessageClosed(message, reason: .closed, buttonId: "")["reason"] as? String, "closed")
        XCTAssertNil(MarketingCloudPlugin.inAppMessageClosed(message, reason: .closed, buttonId: "")["buttonId"])
        XCTAssertEqual(MarketingCloudPlugin.inAppMessageClosed(message, reason: nil, buttonId: nil)["reason"] as? String, "unknown")
    }

    func testKeepsSupportedEventAttributes() {
        let (attributes, invalid) = MarketingCloudPlugin.eventAttributes(["text": "a", "count": 2, "flag": true])
        XCTAssertNil(invalid)
        XCTAssertEqual(attributes["text"] as? String, "a")
        XCTAssertEqual(attributes["count"] as? Int, 2)
        XCTAssertEqual(attributes["flag"] as? Bool, true)
    }

    func testReportsAnUnsupportedEventAttribute() {
        XCTAssertEqual(MarketingCloudPlugin.eventAttributes(["nested": ["a": 1]]).1, "nested")
        XCTAssertNil(MarketingCloudPlugin.eventAttributes(nil).1)
    }

    func testMapsARegistration() {
        let result = MarketingCloudPlugin.registration([
            "deviceID": "device-1",
            "subscriberKey": "contact-1",
            "device_Token": "token-1",
            "pushEnabled": true,
            "tags": ["b", "a"],
            "attributes": [["key": "plan", "value": "gold"], ["name": "city", "value": "Rio"]],
            "signedString": "secret",
            "hwid": "hardware"
        ])
        XCTAssertEqual(result["deviceId"] as? String, "device-1")
        XCTAssertEqual(result["contactKey"] as? String, "contact-1")
        XCTAssertEqual(result["systemToken"] as? String, "token-1")
        XCTAssertEqual(result["pushEnabled"] as? Bool, true)
        XCTAssertEqual(result["tags"] as? [String], ["a", "b"])
        XCTAssertEqual(result["attributes"] as? [String: String], ["plan": "gold", "city": "Rio"])
        XCTAssertEqual(Set(result.keys), ["deviceId", "contactKey", "systemToken", "pushEnabled", "tags", "attributes"])
    }

    func testLeavesOutEmptyRegistrationFields() {
        let result = MarketingCloudPlugin.registration(["subscriberKey": "", "attributes": ["plan": "gold"]])
        XCTAssertNil(result["contactKey"])
        XCTAssertNil(result["deviceId"])
        XCTAssertEqual(result["tags"] as? [String], [])
        XCTAssertEqual(result["attributes"] as? [String: String], ["plan": "gold"])
    }
}
