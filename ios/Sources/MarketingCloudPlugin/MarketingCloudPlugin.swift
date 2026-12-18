import Foundation
import Capacitor
import UserNotifications
import SFMCSDK
import MarketingCloudSDK
import PushFeatureSDK
import InboxFeatureSDK
import InAppMessagingFeatureSDK

@objc(MarketingCloudPlugin)
public class MarketingCloudPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "MarketingCloudPlugin"
    public let jsName = "MarketingCloud"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "requestPermissions", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "checkPermissions", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "enablePush", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "disablePush", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "isPushEnabled", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getSystemToken", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "setContactKey", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getContactKey", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "setAttribute", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "clearAttribute", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getAttributes", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "addTags", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "removeTags", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getTags", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "refreshInbox", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getMessages", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getMessageCount", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "markRead", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "markDeleted", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "markAllRead", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "markAllDeleted", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "trackMessageOpened", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "setInAppMessagesPaused", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "showInAppMessage", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "setAnalyticsEnabled", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "isAnalyticsEnabled", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "setPiAnalyticsEnabled", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "isPiAnalyticsEnabled", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "trackEvent", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getDeviceId", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "setLogLevel", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getSdkState", returnType: CAPPluginReturnPromise)
    ]

    private var configured = false
    private var accessToken = ""
    /// While true, in-app messages are not shown and emit `inAppMessageBlocked` instead.
    private var inAppMessagesPaused = false
    private let notificationHandler = MarketingCloudNotificationHandler()

    override public func load() {
        notificationHandler.plugin = self
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(didRegister(_:)),
            name: .capacitorDidRegisterForRemoteNotifications,
            object: nil
        )
        if getConfig().getBoolean("iosHandleNotifications", true) {
            bridge?.notificationRouter.pushNotificationHandler = notificationHandler
        }
        initializeSdk()
    }

    deinit {
        NotificationCenter.default.removeObserver(self)
    }

    private func initializeSdk() {
        let config = getConfig()
        guard let appId = config.getString("appId"),
              let accessToken = config.getString("accessToken"),
              let urlString = config.getString("serverUrl"),
              let url = URL(string: urlString) else {
            CAPLog.print("MarketingCloud: appId, accessToken and serverUrl are required in capacitor.config")
            return
        }

        var engagement = MarketingCloudSdkConfigBuilder(appId: appId)
            .setAccessToken(accessToken)
            .setMarketingCloudServerUrl(url)
            .setAnalyticsEnabled(config.getBoolean("analyticsEnabled", true))
            .setPIAnalyticsEnabled(config.getBoolean("piAnalyticsEnabled", false))
            .setDelayRegistrationUntilContactKeyIsSet(
                config.getBoolean("delayRegistrationUntilContactKeyIsSet", false))
        if let mid = config.getString("mid") {
            engagement = engagement.setMid(mid)
        }

        let push = PushFeatureConfigBuilder()
            .setURLHandlingDelegate(self)
            .build()
        let inbox = InboxFeatureConfigBuilder()
            .setMarkMessageReadOnInboxNotificationOpen(
                config.getBoolean("markMessageReadOnInboxNotificationOpen", true))
            .build()

        inAppMessagesPaused = config.getBoolean("inAppMessagesPaused", false)
        let inApp = InAppMessagingFeatureConfigBuilder()
            .setEventDelegate(self)
            .setURLHandlingDelegate(self)
            .build()

        let sdkConfig = ConfigBuilder()
            .setEngagement(config: engagement.build())
            .setPushFeature(config: push)
            .setInboxFeature(config: inbox)
            .setInAppMessagingFeature(config: inApp)
            .build()

        self.accessToken = accessToken
        configured = true
        SFMCSdk.initializeSdk(sdkConfig) { [weak self] statuses in
            for status in statuses where status.initStatus != .success {
                CAPLog.print("MarketingCloud: module \(status.moduleName.rawValue) failed to initialize")
            }
            MarketingCloudSdk.requestSdk { sdk in
                sdk?.setRegistrationCallback { [weak self] registration in
                    self?.emit("registrationUpdated", Self.registration(registration))
                }
            }
            InboxFeature.requestSdk { inbox in
                guard let self = self else { return }
                inbox?.registerInboxResponseDelegate(self)
            }
        }
    }

    @objc private func didRegister(_ notification: Notification) {
        guard configured, let token = notification.object as? Data else { return }
        PushFeature.requestSdk { $0?.setDeviceToken(token) }
    }

    func emit(_ event: String, _ data: [String: Any] = [:]) {
        notifyListeners(event, data: data, retainUntilConsumed: true)
    }

    // MARK: - Permissions

    @objc override public func checkPermissions(_ call: CAPPluginCall) {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            let state: String
            switch settings.authorizationStatus {
            case .authorized, .ephemeral, .provisional: state = "granted"
            case .denied: state = "denied"
            default: state = "prompt"
            }
            call.resolve(["notifications": state])
        }
    }

    @objc override public func requestPermissions(_ call: CAPPluginCall) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, error in
            if let error = error {
                call.reject(error.localizedDescription)
                return
            }
            if granted {
                DispatchQueue.main.async { UIApplication.shared.registerForRemoteNotifications() }
            }
            call.resolve(["notifications": granted ? "granted" : "denied"])
        }
    }

    // MARK: - SDK access

    private func ready(_ call: CAPPluginCall) -> Bool {
        if !configured {
            call.reject("Marketing Cloud is not configured. Check plugins.MarketingCloud in capacitor.config.")
        }
        return configured
    }

    private func engagement(_ call: CAPPluginCall, _ block: @escaping (any MarketingCloudSdkInterface) -> Void) {
        guard ready(call) else { return }
        MarketingCloudSdk.requestSdk { sdk in
            guard let sdk = sdk else {
                call.reject("Engagement module is unavailable")
                return
            }
            block(sdk)
        }
    }

    private func push(_ call: CAPPluginCall, _ block: @escaping (PushFeatureApi) -> Void) {
        guard ready(call) else { return }
        PushFeature.requestSdk { api in
            guard let api = api else {
                call.reject("Push module is unavailable")
                return
            }
            block(api)
        }
    }

    private func inbox(_ call: CAPPluginCall, _ block: @escaping (InboxFeatureApi) -> Void) {
        guard ready(call) else { return }
        InboxFeature.requestSdk { api in
            guard let api = api else {
                call.reject("Inbox module is unavailable")
                return
            }
            block(api)
        }
    }

    private func required(_ call: CAPPluginCall, _ name: String) -> String? {
        guard let value = call.getString(name), !value.isEmpty else {
            call.reject("\(name) is required")
            return nil
        }
        return value
    }

    // MARK: - Push

    @objc func enablePush(_ call: CAPPluginCall) {
        push(call) {
            $0.setPushEnabled(pushEnabled: true)
            call.resolve()
        }
    }

    @objc func disablePush(_ call: CAPPluginCall) {
        push(call) {
            $0.setPushEnabled(pushEnabled: false)
            call.resolve()
        }
    }

    @objc func isPushEnabled(_ call: CAPPluginCall) {
        push(call) { call.resolve(["enabled": $0.isPushEnabled()]) }
    }

    @objc func getSystemToken(_ call: CAPPluginCall) {
        push(call) { api in
            call.resolve(["token": (api.deviceToken() as Any?) ?? NSNull()])
        }
    }

    // MARK: - Contact

    @objc func setContactKey(_ call: CAPPluginCall) {
        guard let key = required(call, "contactKey"), ready(call) else { return }
        SFMCSdk.identity.edit { modifier in
            modifier.profileId = key
            return modifier
        }
        call.resolve()
    }

    @objc func getContactKey(_ call: CAPPluginCall) {
        guard ready(call) else { return }
        call.resolve(["contactKey": (SFMCSdk.identity.get()?.profileId as Any?) ?? NSNull()])
    }

    @objc func setAttribute(_ call: CAPPluginCall) {
        guard let key = required(call, "key"), ready(call) else { return }
        guard let value = call.getString("value") else {
            call.reject("value is required")
            return
        }
        SFMCSdk.identity.edit { modifier in
            modifier.addAttribute(key: key, value: value)
            return modifier
        }
        call.resolve()
    }

    @objc func clearAttribute(_ call: CAPPluginCall) {
        guard let key = required(call, "key"), ready(call) else { return }
        SFMCSdk.identity.edit { modifier in
            modifier.clearAttribute(key: key)
            return modifier
        }
        call.resolve()
    }

    @objc func getAttributes(_ call: CAPPluginCall) {
        guard ready(call) else { return }
        call.resolve(["attributes": SFMCSdk.identity.get()?.attributes ?? [:]])
    }

    @objc func addTags(_ call: CAPPluginCall) {
        guard let tags = call.getArray("tags", String.self) else {
            call.reject("tags is required")
            return
        }
        engagement(call) { sdk in
            _ = sdk.addTags(tags)
            call.resolve()
        }
    }

    @objc func removeTags(_ call: CAPPluginCall) {
        guard let tags = call.getArray("tags", String.self) else {
            call.reject("tags is required")
            return
        }
        engagement(call) { sdk in
            tags.forEach { _ = sdk.removeTag($0) }
            call.resolve()
        }
    }

    @objc func getTags(_ call: CAPPluginCall) {
        engagement(call) { sdk in
            call.resolve(["tags": (sdk.tags() ?? []).compactMap { $0 as? String }])
        }
    }

    // MARK: - Inbox

    @objc func refreshInbox(_ call: CAPPluginCall) {
        inbox(call) { api in
            api.refreshMessages { successful, _ in
                call.resolve(["successful": successful])
            }
        }
    }

    @objc func getMessages(_ call: CAPPluginCall) {
        let filter = call.getString("filter", "all")
        inbox(call) { api in
            DispatchQueue.global(qos: .userInitiated).async {
                let messages: [any InboxMessage]
                switch filter {
                case "unread": messages = api.getUnreadMessages()
                case "read": messages = api.getReadMessages()
                case "deleted": messages = api.getDeletedMessages()
                default: messages = api.getAllMessages()
                }
                call.resolve(["messages": messages.map { Self.serialize($0) }])
            }
        }
    }

    @objc func getMessageCount(_ call: CAPPluginCall) {
        let filter = call.getString("filter", "all")
        inbox(call) { api in
            DispatchQueue.global(qos: .userInitiated).async {
                let count: Int
                switch filter {
                case "unread": count = api.getUnreadMessagesCount()
                case "read": count = api.getReadMessagesCount()
                case "deleted": count = api.getDeletedMessagesCount()
                default: count = api.getAllMessagesCount()
                }
                call.resolve(["count": count])
            }
        }
    }

    @objc func markRead(_ call: CAPPluginCall) {
        guard let id = required(call, "id") else { return }
        inbox(call) { api in
            if api.markMessageRead(id: id) { call.resolve() } else { call.reject("Could not mark message as read") }
        }
    }

    @objc func markDeleted(_ call: CAPPluginCall) {
        guard let id = required(call, "id") else { return }
        inbox(call) { api in
            if api.markMessageDeleted(id: id) { call.resolve() } else { call.reject("Could not delete message") }
        }
    }

    @objc func markAllRead(_ call: CAPPluginCall) {
        inbox(call) { api in
            if api.markAllMessagesRead() { call.resolve() } else { call.reject("Could not mark messages as read") }
        }
    }

    @objc func markAllDeleted(_ call: CAPPluginCall) {
        inbox(call) { api in
            if api.markAllMessagesDeleted() { call.resolve() } else { call.reject("Could not delete messages") }
        }
    }

    @objc func trackMessageOpened(_ call: CAPPluginCall) {
        guard let id = required(call, "id") else { return }
        inbox(call) { api in
            DispatchQueue.global(qos: .userInitiated).async {
                guard let message = api.getAllMessages().first(where: { $0.messageId == id }) else {
                    call.reject("Message not found")
                    return
                }
                api.trackMessageOpenEvent(message)
                call.resolve()
            }
        }
    }

    private static func serialize(_ message: any InboxMessage) -> [String: Any] {
        var result: [String: Any] = [
            "id": message.messageId,
            "read": message.read,
            "deleted": message.deleted
        ]
        result["subject"] = message.subject?.text
        result["subtitle"] = message.subtitle?.text
        result["body"] = message.message?.text
        result["url"] = message.action.value
        result["imageUrl"] = message.media?.url
        result["customKeys"] = message.customKeys?.compactMapValues { $0 as? String }
        if let date = message.sendDate {
            let formatter = ISO8601DateFormatter()
            formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
            result["sentAt"] = formatter.string(from: date)
        }
        return result
    }

    // MARK: - In-app messages

    @objc func setInAppMessagesPaused(_ call: CAPPluginCall) {
        guard let paused = call.getBool("paused") else {
            call.reject("paused is required")
            return
        }
        guard ready(call) else { return }
        inAppMessagesPaused = paused
        call.resolve()
    }

    @objc func showInAppMessage(_ call: CAPPluginCall) {
        guard let id = required(call, "id"), ready(call) else { return }
        InAppMessagingFeature.requestSdk { api in
            guard let api = api else {
                call.reject("In-app messaging module is unavailable")
                return
            }
            api.showInAppMessage(messageId: id)
            call.resolve()
        }
    }

    static func inAppMessage(id: String, title: String?, body: String?) -> [String: Any] {
        var result: [String: Any] = ["id": id]
        if let title = title, !title.isEmpty { result["title"] = title }
        if let body = body, !body.isEmpty { result["body"] = body }
        return result
    }

    static func inAppMessageClosed(_ message: [String: Any], reason: InAppMessageDismissReason?, buttonId: String?) -> [String: Any] {
        var result = message
        switch reason {
        case .auto: result["reason"] = "auto"
        case .button: result["reason"] = "button"
        case .closed: result["reason"] = "closed"
        default: result["reason"] = "unknown"
        }
        if let buttonId = buttonId, !buttonId.isEmpty { result["buttonId"] = buttonId }
        return result
    }

    // MARK: - Analytics

    @objc func setAnalyticsEnabled(_ call: CAPPluginCall) {
        guard let enabled = call.getBool("enabled") else {
            call.reject("enabled is required")
            return
        }
        engagement(call) { sdk in
            sdk.setAnalyticsEnabled(enabled)
            call.resolve()
        }
    }

    @objc func isAnalyticsEnabled(_ call: CAPPluginCall) {
        engagement(call) { call.resolve(["enabled": $0.isAnalyticsEnabled()]) }
    }

    @objc func setPiAnalyticsEnabled(_ call: CAPPluginCall) {
        guard let enabled = call.getBool("enabled") else {
            call.reject("enabled is required")
            return
        }
        engagement(call) { sdk in
            sdk.setPiAnalyticsEnabled(enabled)
            call.resolve()
        }
    }

    @objc func isPiAnalyticsEnabled(_ call: CAPPluginCall) {
        engagement(call) { call.resolve(["enabled": $0.isPiAnalyticsEnabled()]) }
    }

    @objc func trackEvent(_ call: CAPPluginCall) {
        guard let name = required(call, "name"), ready(call) else { return }
        let (attributes, invalid) = Self.eventAttributes(call.getObject("attributes"))
        if let invalid = invalid {
            call.reject("attribute \(invalid) must be a string, number or boolean")
            return
        }
        guard let event = CustomEvent(name: name, attributes: attributes) else {
            call.reject("The SDK rejected the event")
            return
        }
        SFMCSdk.track(event: event)
        call.resolve()
    }

    /// Keeps the attribute types the SDK accepts. Returns the first unsupported key, if any.
    static func eventAttributes(_ raw: [String: Any]?) -> ([String: Any], String?) {
        var result: [String: Any] = [:]
        for (key, value) in raw ?? [:] {
            switch value {
            case is String, is NSNumber: result[key] = value
            default: return (result, key)
            }
        }
        return (result, nil)
    }

    // MARK: - Diagnostics

    @objc func getDeviceId(_ call: CAPPluginCall) {
        engagement(call) { sdk in
            call.resolve(["deviceId": (sdk.deviceIdentifier() as Any?) ?? NSNull()])
        }
    }

    @objc func setLogLevel(_ call: CAPPluginCall) {
        switch call.getString("level") {
        case "debug": SFMCSdk.setLogger(logLevel: .debug)
        case "warn": SFMCSdk.setLogger(logLevel: .warn)
        case "error": SFMCSdk.setLogger(logLevel: .error)
        case "none": SFMCSdk.setLogger(logLevel: .fault, logOutputter: nil)
        default:
            call.reject("level must be debug, warn, error or none")
            return
        }
        call.resolve()
    }

    @objc func getSdkState(_ call: CAPPluginCall) {
        guard ready(call) else { return }
        call.resolve(["state": Self.redact(SFMCSdk.state(), secret: accessToken)])
    }

    /// Only the fields apps need: the SDK's dictionary also carries signed strings and hardware ids.
    static func registration(_ raw: [AnyHashable: Any]) -> [String: Any] {
        func string(_ keys: String...) -> String? {
            keys.lazy.compactMap { raw[$0] as? String }.first { !$0.isEmpty }
        }
        var attributes: [String: String] = [:]
        if let list = raw["attributes"] as? [[String: Any]] {
            for item in list {
                if let key = (item["key"] ?? item["name"]) as? String, let value = item["value"] as? String {
                    attributes[key] = value
                }
            }
        } else if let map = raw["attributes"] as? [String: Any] {
            attributes = map.compactMapValues { $0 as? String }
        }
        let tags = (raw["tags"] as? [Any] ?? Array(raw["tags"] as? Set<AnyHashable> ?? []))
            .compactMap { $0 as? String }
            .sorted()
        var result: [String: Any] = ["tags": tags, "attributes": attributes]
        result["deviceId"] = string("deviceID", "deviceId")
        result["contactKey"] = string("subscriberKey", "contactKey")
        result["systemToken"] = string("device_Token", "deviceToken")
        result["pushEnabled"] = (raw["pushEnabled"] as? Bool) ?? (raw["pushEnabled"] as? NSNumber)?.boolValue
        return result
    }

    /// Hides the access token, which the SDK can include in its diagnostic output.
    static func redact(_ text: String, secret: String) -> String {
        secret.isEmpty ? text : text.replacingOccurrences(of: secret, with: "***")
    }
}

extension MarketingCloudPlugin: URLHandlingDelegate {
    public func sfmc_handleURL(_ url: URL, type: String) {
        emit("urlAction", ["url": url.absoluteString, "type": type])
    }
}

extension MarketingCloudPlugin: InboxResponseDelegate {
    public func inboxMessagesDidChange(_ messages: [any InboxMessage], source: MessageProducer) {
        emit("inboxUpdated")
    }
}

extension MarketingCloudPlugin: InAppMessageEventDelegate {
    private func describe(_ message: any InAppMessageDetails) -> [String: Any] {
        Self.inAppMessage(id: message.id, title: message.title?.text, body: message.body?.text)
    }

    public func shouldShow(inAppMessage message: any InAppMessageDetails) -> Bool {
        if inAppMessagesPaused { emit("inAppMessageBlocked", describe(message)) }
        return !inAppMessagesPaused
    }

    public func didShow(inAppMessage message: any InAppMessageDetails) {
        emit("inAppMessageShown", describe(message))
    }

    public func didClose(inAppMessage message: any InAppMessageDetails, action: InAppMessageCloseAction) {
        emit("inAppMessageClosed", Self.inAppMessageClosed(describe(message), reason: action.getDismissReason(), buttonId: action.getId()))
    }
}
