// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "CapacitorCommunitySalesforceMarketingCloud",
    platforms: [.iOS(.v16)],
    products: [
        .library(
            name: "CapacitorCommunitySalesforceMarketingCloud",
            targets: ["MarketingCloudPlugin"])
    ],
    dependencies: [
        .package(url: "https://github.com/ionic-team/capacitor.git", from: "9.0.0"),
        .package(url: "https://github.com/salesforce-marketingcloud/sfmc-sdk-ios", .upToNextMinor(from: "5.0.0")),
        .package(url: "https://github.com/salesforce-marketingcloud/MarketingCloudSDK-iOS", from: "12.0.0"),
        .package(url: "https://github.com/salesforce-marketingcloud/push-feature-sdk-ios", from: "3.0.0"),
        .package(url: "https://github.com/salesforce-marketingcloud/inbox-feature-sdk-ios", from: "1.0.0"),
        .package(url: "https://github.com/salesforce-marketingcloud/iam-feature-sdk-ios", from: "2.0.0")
    ],
    targets: [
        .target(
            name: "MarketingCloudPlugin",
            dependencies: [
                .product(name: "Capacitor", package: "capacitor"),
                .product(name: "SFMCSDK", package: "sfmc-sdk-ios"),
                .product(name: "MarketingCloudSDK", package: "MarketingCloudSDK-iOS"),
                .product(name: "PushFeatureSDK", package: "push-feature-sdk-ios"),
                .product(name: "InboxFeatureSDK", package: "inbox-feature-sdk-ios"),
                .product(name: "InAppMessagingFeatureSDK", package: "iam-feature-sdk-ios")
            ],
            path: "ios/Sources/MarketingCloudPlugin"),
        .testTarget(
            name: "MarketingCloudPluginTests",
            dependencies: ["MarketingCloudPlugin"],
            path: "ios/Tests/MarketingCloudPluginTests")
    ]
)
