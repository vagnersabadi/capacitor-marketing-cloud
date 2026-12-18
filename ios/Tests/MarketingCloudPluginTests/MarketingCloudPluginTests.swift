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
}
