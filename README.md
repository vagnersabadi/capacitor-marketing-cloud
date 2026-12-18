# @capacitor-community/salesforce-marketing-cloud

Capacitor 9 plugin for Salesforce Marketing Cloud Engagement (MobilePush): push, contact and inbox.

> **Unofficial.** Not affiliated with, endorsed by or supported by Salesforce.

## Status

Early draft (0.1.0), not published.

- The TypeScript code builds and passes ESLint.
- The Android code builds (debug and release) with Marketing Cloud SDK 12.
- The iOS code builds with Marketing Cloud SDK 12 through Swift Package Manager and CocoaPods.
- Unit tests cover event buffering, message mapping and API parity between platforms. They do not contact Marketing Cloud.
- The [example app](example-app/README.md) runs on an Android 15 emulator and an iOS 26.5 simulator. Permissions, contact key, tags and inbox calls were checked with placeholder credentials.
- **Push delivery and a real inbox have not been tested**, and nothing has run on a physical device yet.
- Not included yet: geofence/beacon.
- In-app messages have not been seen on screen yet: that needs a message published from a real Marketing Cloud account.

Requirements: Capacitor 9, Node 24+, Android minSdk 26 and compileSdk 37, iOS 16+. Built with Xcode 26.5; other versions have not been tested.

## Install (local, while unpublished)

```bash
# in the plugin folder
npm install && npm run build
# in your app
npm install ../capacitor-marketing-cloud
npx cap sync
```

## Configuration

`capacitor.config.ts`. Keep real values out of public repositories.

```ts
plugins: {
  MarketingCloud: {
    appId: process.env.MC_APP_ID,
    accessToken: process.env.MC_ACCESS_TOKEN,
    serverUrl: process.env.MC_SERVER_URL,
    mid: process.env.MC_MID,
    androidSmallIcon: 'ic_stat_notification',
  },
},
```

Run `npx cap sync` after changing it: the native code reads the copied file.

## Android

1. Put `google-services.json` in `android/app/`.
2. The plugin adds the Salesforce Maven repository. If your project uses `dependencyResolutionManagement` in `settings.gradle`, add `https://salesforce-marketingcloud.github.io/MarketingCloudSDK-Android/repository` there.
3. Only one `FirebaseMessagingService` receives messages. If your app already has one (for example through `@capacitor/push-notifications`), remove the SDK service from your app manifest and forward from yours with `MarketingCloudPush.handleMessage(message)` and `MarketingCloudPush.onNewToken(token)`:

```xml
<service
    android:name="com.salesforce.marketingcloud.pushfeature.push.PushMessagingService"
    tools:node="remove" />
```

## iOS

1. Enable the **Push Notifications** capability and, for silent pushes, the **Remote notifications** background mode. Upload your APNs key to Marketing Cloud.
2. Forward the device token in `AppDelegate.swift`:

```swift
func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
    NotificationCenter.default.post(name: .capacitorDidRegisterForRemoteNotifications, object: deviceToken)
}

func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
    NotificationCenter.default.post(name: .capacitorDidFailToRegisterForRemoteNotifications, object: error)
}
```

3. CocoaPods only: add both sources to the top of your `Podfile`.

```ruby
source 'https://github.com/salesforce-marketingcloud/cocoapods-specs'
source 'https://cdn.cocoapods.org/'
```

4. If another plugin must handle notifications, set `iosHandleNotifications: false`. Notification events and open analytics from this plugin then stop on iOS.

## Usage

```ts
import { MarketingCloud } from '@capacitor-community/salesforce-marketing-cloud';

await MarketingCloud.addListener('urlAction', ({ url }) => router.navigateByUrl(url));
await MarketingCloud.setContactKey({ contactKey: 'customer-123' });
await MarketingCloud.requestPermissions();
await MarketingCloud.refreshInbox();
const { messages } = await MarketingCloud.getMessages({ filter: 'unread' });
```

`url` comes from the push payload: validate it before navigating.

## API

<docgen-index>

* [`requestPermissions()`](#requestpermissions)
* [`checkPermissions()`](#checkpermissions)
* [`enablePush()`](#enablepush)
* [`disablePush()`](#disablepush)
* [`isPushEnabled()`](#ispushenabled)
* [`getSystemToken()`](#getsystemtoken)
* [`setContactKey(...)`](#setcontactkey)
* [`getContactKey()`](#getcontactkey)
* [`setAttribute(...)`](#setattribute)
* [`clearAttribute(...)`](#clearattribute)
* [`getAttributes()`](#getattributes)
* [`addTags(...)`](#addtags)
* [`removeTags(...)`](#removetags)
* [`getTags()`](#gettags)
* [`refreshInbox()`](#refreshinbox)
* [`getMessages(...)`](#getmessages)
* [`getMessageCount(...)`](#getmessagecount)
* [`markRead(...)`](#markread)
* [`markDeleted(...)`](#markdeleted)
* [`markAllRead()`](#markallread)
* [`markAllDeleted()`](#markalldeleted)
* [`trackMessageOpened(...)`](#trackmessageopened)
* [`setInAppMessagesPaused(...)`](#setinappmessagespaused)
* [`showInAppMessage(...)`](#showinappmessage)
* [`setAnalyticsEnabled(...)`](#setanalyticsenabled)
* [`isAnalyticsEnabled()`](#isanalyticsenabled)
* [`setPiAnalyticsEnabled(...)`](#setpianalyticsenabled)
* [`isPiAnalyticsEnabled()`](#ispianalyticsenabled)
* [`trackEvent(...)`](#trackevent)
* [`getDeviceId()`](#getdeviceid)
* [`setLogLevel(...)`](#setloglevel)
* [`getSdkState()`](#getsdkstate)
* [`addListener('notificationReceived', ...)`](#addlistenernotificationreceived-)
* [`addListener('notificationOpened', ...)`](#addlistenernotificationopened-)
* [`addListener('urlAction', ...)`](#addlistenerurlaction-)
* [`addListener('inboxUpdated', ...)`](#addlistenerinboxupdated-)
* [`addListener('registrationUpdated', ...)`](#addlistenerregistrationupdated-)
* [`addListener('inAppMessageShown', ...)`](#addlistenerinappmessageshown-)
* [`addListener('inAppMessageClosed', ...)`](#addlistenerinappmessageclosed-)
* [`addListener('inAppMessageBlocked', ...)`](#addlistenerinappmessageblocked-)
* [`removeAllListeners()`](#removealllisteners)
* [Interfaces](#interfaces)
* [Type Aliases](#type-aliases)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### requestPermissions()

```typescript
requestPermissions() => Promise<PermissionStatus>
```

Ask for permission to show notifications and, on iOS, register for remote notifications.

**Returns:** <code>Promise&lt;<a href="#permissionstatus">PermissionStatus</a>&gt;</code>

--------------------


### checkPermissions()

```typescript
checkPermissions() => Promise<PermissionStatus>
```

**Returns:** <code>Promise&lt;<a href="#permissionstatus">PermissionStatus</a>&gt;</code>

--------------------


### enablePush()

```typescript
enablePush() => Promise<void>
```

--------------------


### disablePush()

```typescript
disablePush() => Promise<void>
```

--------------------


### isPushEnabled()

```typescript
isPushEnabled() => Promise<{ enabled: boolean; }>
```

**Returns:** <code>Promise&lt;{ enabled: boolean; }&gt;</code>

--------------------


### getSystemToken()

```typescript
getSystemToken() => Promise<{ token: string | null; }>
```

FCM token on Android, APNs token on iOS.

**Returns:** <code>Promise&lt;{ token: string | null; }&gt;</code>

--------------------


### setContactKey(...)

```typescript
setContactKey(options: { contactKey: string; }) => Promise<void>
```

| Param         | Type                                 |
| ------------- | ------------------------------------ |
| **`options`** | <code>{ contactKey: string; }</code> |

--------------------


### getContactKey()

```typescript
getContactKey() => Promise<{ contactKey: string | null; }>
```

**Returns:** <code>Promise&lt;{ contactKey: string | null; }&gt;</code>

--------------------


### setAttribute(...)

```typescript
setAttribute(options: { key: string; value: string; }) => Promise<void>
```

| Param         | Type                                         |
| ------------- | -------------------------------------------- |
| **`options`** | <code>{ key: string; value: string; }</code> |

--------------------


### clearAttribute(...)

```typescript
clearAttribute(options: { key: string; }) => Promise<void>
```

| Param         | Type                          |
| ------------- | ----------------------------- |
| **`options`** | <code>{ key: string; }</code> |

--------------------


### getAttributes()

```typescript
getAttributes() => Promise<{ attributes: { [key: string]: string; }; }>
```

**Returns:** <code>Promise&lt;{ attributes: { [key: string]: string; }; }&gt;</code>

--------------------


### addTags(...)

```typescript
addTags(options: { tags: string[]; }) => Promise<void>
```

| Param         | Type                             |
| ------------- | -------------------------------- |
| **`options`** | <code>{ tags: string[]; }</code> |

--------------------


### removeTags(...)

```typescript
removeTags(options: { tags: string[]; }) => Promise<void>
```

| Param         | Type                             |
| ------------- | -------------------------------- |
| **`options`** | <code>{ tags: string[]; }</code> |

--------------------


### getTags()

```typescript
getTags() => Promise<{ tags: string[]; }>
```

**Returns:** <code>Promise&lt;{ tags: string[]; }&gt;</code>

--------------------


### refreshInbox()

```typescript
refreshInbox() => Promise<{ successful: boolean; }>
```

Fetch messages from the server. The server may throttle frequent calls.

**Returns:** <code>Promise&lt;{ successful: boolean; }&gt;</code>

--------------------


### getMessages(...)

```typescript
getMessages(options?: { filter?: InboxFilter | undefined; } | undefined) => Promise<{ messages: InboxMessage[]; }>
```

| Param         | Type                                                              |
| ------------- | ----------------------------------------------------------------- |
| **`options`** | <code>{ filter?: <a href="#inboxfilter">InboxFilter</a>; }</code> |

**Returns:** <code>Promise&lt;{ messages: InboxMessage[]; }&gt;</code>

--------------------


### getMessageCount(...)

```typescript
getMessageCount(options?: { filter?: InboxFilter | undefined; } | undefined) => Promise<{ count: number; }>
```

| Param         | Type                                                              |
| ------------- | ----------------------------------------------------------------- |
| **`options`** | <code>{ filter?: <a href="#inboxfilter">InboxFilter</a>; }</code> |

**Returns:** <code>Promise&lt;{ count: number; }&gt;</code>

--------------------


### markRead(...)

```typescript
markRead(options: { id: string; }) => Promise<void>
```

| Param         | Type                         |
| ------------- | ---------------------------- |
| **`options`** | <code>{ id: string; }</code> |

--------------------


### markDeleted(...)

```typescript
markDeleted(options: { id: string; }) => Promise<void>
```

| Param         | Type                         |
| ------------- | ---------------------------- |
| **`options`** | <code>{ id: string; }</code> |

--------------------


### markAllRead()

```typescript
markAllRead() => Promise<void>
```

--------------------


### markAllDeleted()

```typescript
markAllDeleted() => Promise<void>
```

--------------------


### trackMessageOpened(...)

```typescript
trackMessageOpened(options: { id: string; }) => Promise<void>
```

| Param         | Type                         |
| ------------- | ---------------------------- |
| **`options`** | <code>{ id: string; }</code> |

--------------------


### setInAppMessagesPaused(...)

```typescript
setInAppMessagesPaused(options: { paused: boolean; }) => Promise<void>
```

While paused, the SDK does not show in-app messages. Each message it would have shown emits
`inAppMessageBlocked`, and can be shown later with `showInAppMessage()`. The state is kept in memory only.

| Param         | Type                              |
| ------------- | --------------------------------- |
| **`options`** | <code>{ paused: boolean; }</code> |

--------------------


### showInAppMessage(...)

```typescript
showInAppMessage(options: { id: string; }) => Promise<void>
```

Show an in-app message the SDK has downloaded, for example one that was blocked while paused.

| Param         | Type                         |
| ------------- | ---------------------------- |
| **`options`** | <code>{ id: string; }</code> |

--------------------


### setAnalyticsEnabled(...)

```typescript
setAnalyticsEnabled(options: { enabled: boolean; }) => Promise<void>
```

Turn Marketing Cloud analytics on or off at runtime. This overrides `analyticsEnabled` in
`capacitor.config`. Turning it off makes the SDK discard the analytics it has stored.

| Param         | Type                               |
| ------------- | ---------------------------------- |
| **`options`** | <code>{ enabled: boolean; }</code> |

--------------------


### isAnalyticsEnabled()

```typescript
isAnalyticsEnabled() => Promise<{ enabled: boolean; }>
```

**Returns:** <code>Promise&lt;{ enabled: boolean; }&gt;</code>

--------------------


### setPiAnalyticsEnabled(...)

```typescript
setPiAnalyticsEnabled(options: { enabled: boolean; }) => Promise<void>
```

Turn Predictive Intelligence (Einstein) analytics on or off at runtime. This overrides
`piAnalyticsEnabled` in `capacitor.config`.

| Param         | Type                               |
| ------------- | ---------------------------------- |
| **`options`** | <code>{ enabled: boolean; }</code> |

--------------------


### isPiAnalyticsEnabled()

```typescript
isPiAnalyticsEnabled() => Promise<{ enabled: boolean; }>
```

**Returns:** <code>Promise&lt;{ enabled: boolean; }&gt;</code>

--------------------


### trackEvent(...)

```typescript
trackEvent(options: { name: string; attributes?: { [key: string]: string | number | boolean; } | undefined; }) => Promise<void>
```

Send a custom event, for example to trigger a journey or an in-app message.
Attribute values must be strings, numbers or booleans.

| Param         | Type                                                                                         |
| ------------- | -------------------------------------------------------------------------------------------- |
| **`options`** | <code>{ name: string; attributes?: { [key: string]: string \| number \| boolean; }; }</code> |

--------------------


### getDeviceId()

```typescript
getDeviceId() => Promise<{ deviceId: string | null; }>
```

**Returns:** <code>Promise&lt;{ deviceId: string | null; }&gt;</code>

--------------------


### setLogLevel(...)

```typescript
setLogLevel(options: { level: LogLevel; }) => Promise<void>
```

| Param         | Type                                                      |
| ------------- | --------------------------------------------------------- |
| **`options`** | <code>{ level: <a href="#loglevel">LogLevel</a>; }</code> |

--------------------


### getSdkState()

```typescript
getSdkState() => Promise<{ state: string; }>
```

Raw diagnostic state of the native SDK, as text. It is JSON on Android, but not always valid JSON on iOS.

The access token is masked, but the text still contains device and contact identifiers: do not log it in production.

**Returns:** <code>Promise&lt;{ state: string; }&gt;</code>

--------------------


### addListener('notificationReceived', ...)

```typescript
addListener(eventName: 'notificationReceived', listenerFunc: (notification: NotificationPayload) => void) => Promise<PluginListenerHandle>
```

A push notification arrived.

| Param              | Type                                                                                           |
| ------------------ | ---------------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'notificationReceived'</code>                                                            |
| **`listenerFunc`** | <code>(notification: <a href="#notificationpayload">NotificationPayload</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('notificationOpened', ...)

```typescript
addListener(eventName: 'notificationOpened', listenerFunc: (notification: NotificationPayload) => void) => Promise<PluginListenerHandle>
```

The user tapped a notification.

| Param              | Type                                                                                           |
| ------------------ | ---------------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'notificationOpened'</code>                                                              |
| **`listenerFunc`** | <code>(notification: <a href="#notificationpayload">NotificationPayload</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('urlAction', ...)

```typescript
addListener(eventName: 'urlAction', listenerFunc: (event: UrlActionEvent) => void) => Promise<PluginListenerHandle>
```

The SDK asks the app to open a URL.

| Param              | Type                                                                          |
| ------------------ | ----------------------------------------------------------------------------- |
| **`eventName`**    | <code>'urlAction'</code>                                                      |
| **`listenerFunc`** | <code>(event: <a href="#urlactionevent">UrlActionEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('inboxUpdated', ...)

```typescript
addListener(eventName: 'inboxUpdated', listenerFunc: () => void) => Promise<PluginListenerHandle>
```

The inbox changed. Call `getMessages()` again.

| Param              | Type                        |
| ------------------ | --------------------------- |
| **`eventName`**    | <code>'inboxUpdated'</code> |
| **`listenerFunc`** | <code>() =&gt; void</code>  |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('registrationUpdated', ...)

```typescript
addListener(eventName: 'registrationUpdated', listenerFunc: (registration: RegistrationEvent) => void) => Promise<PluginListenerHandle>
```

The SDK sent the device registration to Marketing Cloud, for example after the contact key,
tags, attributes or push token changed.

| Param              | Type                                                                                       |
| ------------------ | ------------------------------------------------------------------------------------------ |
| **`eventName`**    | <code>'registrationUpdated'</code>                                                         |
| **`listenerFunc`** | <code>(registration: <a href="#registrationevent">RegistrationEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('inAppMessageShown', ...)

```typescript
addListener(eventName: 'inAppMessageShown', listenerFunc: (message: InAppMessageEvent) => void) => Promise<PluginListenerHandle>
```

An in-app message appeared.

| Param              | Type                                                                                  |
| ------------------ | ------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'inAppMessageShown'</code>                                                      |
| **`listenerFunc`** | <code>(message: <a href="#inappmessageevent">InAppMessageEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('inAppMessageClosed', ...)

```typescript
addListener(eventName: 'inAppMessageClosed', listenerFunc: (message: InAppMessageClosedEvent) => void) => Promise<PluginListenerHandle>
```

An in-app message closed. Button URLs also arrive as `urlAction`.

| Param              | Type                                                                                              |
| ------------------ | ------------------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'inAppMessageClosed'</code>                                                                 |
| **`listenerFunc`** | <code>(message: <a href="#inappmessageclosedevent">InAppMessageClosedEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('inAppMessageBlocked', ...)

```typescript
addListener(eventName: 'inAppMessageBlocked', listenerFunc: (message: InAppMessageEvent) => void) => Promise<PluginListenerHandle>
```

An in-app message was not shown because in-app messages are paused.

| Param              | Type                                                                                  |
| ------------------ | ------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'inAppMessageBlocked'</code>                                                    |
| **`listenerFunc`** | <code>(message: <a href="#inappmessageevent">InAppMessageEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### removeAllListeners()

```typescript
removeAllListeners() => Promise<void>
```

--------------------


### Interfaces


#### PermissionStatus

| Prop                | Type                                                        |
| ------------------- | ----------------------------------------------------------- |
| **`notifications`** | <code><a href="#permissionstate">PermissionState</a></code> |


#### InboxMessage

| Prop             | Type                                    | Description |
| ---------------- | --------------------------------------- | ----------- |
| **`id`**         | <code>string</code>                     |             |
| **`subject`**    | <code>string</code>                     |             |
| **`subtitle`**   | <code>string</code>                     |             |
| **`body`**       | <code>string</code>                     |             |
| **`url`**        | <code>string</code>                     |             |
| **`imageUrl`**   | <code>string</code>                     |             |
| **`customKeys`** | <code>{ [key: string]: string; }</code> |             |
| **`sentAt`**     | <code>string</code>                     | ISO 8601.   |
| **`read`**       | <code>boolean</code>                    |             |
| **`deleted`**    | <code>boolean</code>                    |             |


#### PluginListenerHandle

| Prop         | Type                                      |
| ------------ | ----------------------------------------- |
| **`remove`** | <code>() =&gt; Promise&lt;void&gt;</code> |


#### NotificationPayload

| Prop             | Type                                    |
| ---------------- | --------------------------------------- |
| **`id`**         | <code>string</code>                     |
| **`title`**      | <code>string</code>                     |
| **`body`**       | <code>string</code>                     |
| **`url`**        | <code>string</code>                     |
| **`customKeys`** | <code>{ [key: string]: string; }</code> |


#### UrlActionEvent

| Prop       | Type                | Description                                                                |
| ---------- | ------------------- | -------------------------------------------------------------------------- |
| **`url`**  | <code>string</code> |                                                                            |
| **`type`** | <code>string</code> | Source reported by the native SDK, such as `action`, `cloudPage` or `url`. |


#### RegistrationEvent

What the SDK last sent to Marketing Cloud for this device.

| Prop              | Type                                    | Description                              |
| ----------------- | --------------------------------------- | ---------------------------------------- |
| **`deviceId`**    | <code>string</code>                     |                                          |
| **`contactKey`**  | <code>string</code>                     |                                          |
| **`systemToken`** | <code>string</code>                     | FCM token on Android, APNs token on iOS. |
| **`pushEnabled`** | <code>boolean</code>                    |                                          |
| **`tags`**        | <code>string[]</code>                   |                                          |
| **`attributes`**  | <code>{ [key: string]: string; }</code> |                                          |


#### InAppMessageEvent

| Prop        | Type                |
| ----------- | ------------------- |
| **`id`**    | <code>string</code> |
| **`title`** | <code>string</code> |
| **`body`**  | <code>string</code> |


#### InAppMessageClosedEvent

| Prop           | Type                                                     | Description                                                                                                    |
| -------------- | -------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| **`reason`**   | <code>'auto' \| 'button' \| 'closed' \| 'unknown'</code> | `auto` when the display time ran out, `button` for a message button, `closed` for the close button or a swipe. |
| **`buttonId`** | <code>string</code>                                      | The button that closed the message, when the SDK reports one.                                                  |


### Type Aliases


#### PermissionState

<code>'prompt' | 'prompt-with-rationale' | 'granted' | 'denied'</code>


#### InboxFilter

<code>'all' | 'unread' | 'read' | 'deleted'</code>


#### LogLevel

<code>'debug' | 'warn' | 'error' | 'none'</code>

</docgen-api>
