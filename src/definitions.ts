import type { PermissionState, PluginListenerHandle } from '@capacitor/core';

declare module '@capacitor/cli' {
  export interface PluginsConfig {
    /**
     * The SDK is initialised natively at app launch with these values.
     */
    MarketingCloud?: {
      appId?: string;
      accessToken?: string;
      /** Tenant specific endpoint. */
      serverUrl?: string;
      mid?: string;
      /** @default true */
      analyticsEnabled?: boolean;
      /** @default false */
      piAnalyticsEnabled?: boolean;
      /** @default false */
      delayRegistrationUntilContactKeyIsSet?: boolean;
      /** @default true */
      markMessageReadOnInboxNotificationOpen?: boolean;
      /**
       * Hold in-app messages from app launch until `setInAppMessagesPaused({ paused: false })`,
       * for example during onboarding.
       *
       * @default false
       */
      inAppMessagesPaused?: boolean;
      /** Android: drawable or mipmap resource name of the notification small icon. */
      androidSmallIcon?: string;
      /**
       * iOS: set to false when another plugin must handle notifications.
       *
       * @default true
       */
      iosHandleNotifications?: boolean;
    };
  }
}

export interface PermissionStatus {
  notifications: PermissionState;
}

export interface NotificationPayload {
  id?: string;
  title?: string;
  body?: string;
  url?: string;
  customKeys?: { [key: string]: string };
}

export interface UrlActionEvent {
  url: string;
  /** Source reported by the native SDK, such as `action`, `cloudPage` or `url`. */
  type: string;
}

export interface InboxMessage {
  id: string;
  subject?: string;
  subtitle?: string;
  body?: string;
  url?: string;
  imageUrl?: string;
  customKeys?: { [key: string]: string };
  /** ISO 8601. */
  sentAt?: string;
  read: boolean;
  deleted: boolean;
}

/** What the SDK last sent to Marketing Cloud for this device. */
export interface RegistrationEvent {
  deviceId?: string;
  contactKey?: string;
  /** FCM token on Android, APNs token on iOS. */
  systemToken?: string;
  pushEnabled?: boolean;
  tags: string[];
  attributes: { [key: string]: string };
}

export interface InAppMessageEvent {
  id: string;
  title?: string;
  body?: string;
}

export interface InAppMessageClosedEvent extends InAppMessageEvent {
  /** `auto` when the display time ran out, `button` for a message button, `closed` for the close button or a swipe. */
  reason: 'auto' | 'button' | 'closed' | 'unknown';
  /** The button that closed the message, when the SDK reports one. */
  buttonId?: string;
}

export type InboxFilter = 'all' | 'unread' | 'read' | 'deleted';

export type LogLevel = 'debug' | 'warn' | 'error' | 'none';

export interface MarketingCloudPlugin {
  /** Ask for permission to show notifications and, on iOS, register for remote notifications. */
  requestPermissions(): Promise<PermissionStatus>;
  checkPermissions(): Promise<PermissionStatus>;
  enablePush(): Promise<void>;
  disablePush(): Promise<void>;
  isPushEnabled(): Promise<{ enabled: boolean }>;
  /** FCM token on Android, APNs token on iOS. */
  getSystemToken(): Promise<{ token: string | null }>;

  setContactKey(options: { contactKey: string }): Promise<void>;
  getContactKey(): Promise<{ contactKey: string | null }>;
  setAttribute(options: { key: string; value: string }): Promise<void>;
  clearAttribute(options: { key: string }): Promise<void>;
  getAttributes(): Promise<{ attributes: { [key: string]: string } }>;
  addTags(options: { tags: string[] }): Promise<void>;
  removeTags(options: { tags: string[] }): Promise<void>;
  getTags(): Promise<{ tags: string[] }>;

  /** Fetch messages from the server. The server may throttle frequent calls. */
  refreshInbox(): Promise<{ successful: boolean }>;
  getMessages(options?: { filter?: InboxFilter }): Promise<{ messages: InboxMessage[] }>;
  getMessageCount(options?: { filter?: InboxFilter }): Promise<{ count: number }>;
  markRead(options: { id: string }): Promise<void>;
  markDeleted(options: { id: string }): Promise<void>;
  markAllRead(): Promise<void>;
  markAllDeleted(): Promise<void>;
  trackMessageOpened(options: { id: string }): Promise<void>;

  /**
   * While paused, the SDK does not show in-app messages. Each message it would have shown emits
   * `inAppMessageBlocked`, and can be shown later with `showInAppMessage()`. The state is kept in memory only.
   */
  setInAppMessagesPaused(options: { paused: boolean }): Promise<void>;
  /** Show an in-app message the SDK has downloaded, for example one that was blocked while paused. */
  showInAppMessage(options: { id: string }): Promise<void>;

  /**
   * Turn Marketing Cloud analytics on or off at runtime. This overrides `analyticsEnabled` in
   * `capacitor.config`. Turning it off makes the SDK discard the analytics it has stored.
   */
  setAnalyticsEnabled(options: { enabled: boolean }): Promise<void>;
  isAnalyticsEnabled(): Promise<{ enabled: boolean }>;
  /**
   * Turn Predictive Intelligence (Einstein) analytics on or off at runtime. This overrides
   * `piAnalyticsEnabled` in `capacitor.config`.
   */
  setPiAnalyticsEnabled(options: { enabled: boolean }): Promise<void>;
  isPiAnalyticsEnabled(): Promise<{ enabled: boolean }>;
  /**
   * Send a custom event, for example to trigger a journey or an in-app message.
   * Attribute values must be strings, numbers or booleans.
   */
  trackEvent(options: { name: string; attributes?: { [key: string]: string | number | boolean } }): Promise<void>;

  getDeviceId(): Promise<{ deviceId: string | null }>;
  setLogLevel(options: { level: LogLevel }): Promise<void>;
  /**
   * Raw diagnostic state of the native SDK, as text. It is JSON on Android, but not always valid JSON on iOS.
   *
   * The access token is masked, but the text still contains device and contact identifiers: do not log it in production.
   */
  getSdkState(): Promise<{ state: string }>;

  /** A push notification arrived. */
  addListener(
    eventName: 'notificationReceived',
    listenerFunc: (notification: NotificationPayload) => void,
  ): Promise<PluginListenerHandle>;
  /** The user tapped a notification. */
  addListener(
    eventName: 'notificationOpened',
    listenerFunc: (notification: NotificationPayload) => void,
  ): Promise<PluginListenerHandle>;
  /** The SDK asks the app to open a URL. */
  addListener(eventName: 'urlAction', listenerFunc: (event: UrlActionEvent) => void): Promise<PluginListenerHandle>;
  /** The inbox changed. Call `getMessages()` again. */
  addListener(eventName: 'inboxUpdated', listenerFunc: () => void): Promise<PluginListenerHandle>;
  /**
   * The SDK sent the device registration to Marketing Cloud, for example after the contact key,
   * tags, attributes or push token changed.
   */
  addListener(
    eventName: 'registrationUpdated',
    listenerFunc: (registration: RegistrationEvent) => void,
  ): Promise<PluginListenerHandle>;
  /** An in-app message appeared. */
  addListener(
    eventName: 'inAppMessageShown',
    listenerFunc: (message: InAppMessageEvent) => void,
  ): Promise<PluginListenerHandle>;
  /** An in-app message closed. Button URLs also arrive as `urlAction`. */
  addListener(
    eventName: 'inAppMessageClosed',
    listenerFunc: (message: InAppMessageClosedEvent) => void,
  ): Promise<PluginListenerHandle>;
  /** An in-app message was not shown because in-app messages are paused. */
  addListener(
    eventName: 'inAppMessageBlocked',
    listenerFunc: (message: InAppMessageEvent) => void,
  ): Promise<PluginListenerHandle>;
  removeAllListeners(): Promise<void>;
}
