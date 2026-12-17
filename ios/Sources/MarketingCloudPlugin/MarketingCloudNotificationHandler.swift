import Foundation
import Capacitor
import UserNotifications
import PushFeatureSDK

class MarketingCloudNotificationHandler: NSObject, NotificationHandlerProtocol {
    weak var plugin: MarketingCloudPlugin?

    func willPresent(notification: UNNotification) -> UNNotificationPresentationOptions {
        plugin?.emit("notificationReceived", payload(notification.request))
        return [.banner, .list, .sound, .badge]
    }

    func didReceive(response: UNNotificationResponse) {
        PushFeature.requestSdk { $0?.setNotificationResponse(response) }
        if response.actionIdentifier == UNNotificationDefaultActionIdentifier {
            plugin?.emit("notificationOpened", payload(response.notification.request))
        }
    }

    private func payload(_ request: UNNotificationRequest) -> [String: Any] {
        let userInfo = request.content.userInfo
        var customKeys: [String: String] = [:]
        for (key, value) in userInfo {
            if let key = key as? String, !key.hasPrefix("_"), key != "aps", let value = value as? String {
                customKeys[key] = value
            }
        }
        var result: [String: Any] = [
            "id": request.identifier,
            "title": request.content.title,
            "body": request.content.body,
            "customKeys": customKeys
        ]
        result["url"] = (userInfo["_od"] as? String) ?? (userInfo["_x"] as? String)
        return result
    }
}
