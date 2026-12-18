import { WebPlugin } from '@capacitor/core';

import type { MarketingCloudPlugin, PermissionStatus } from './definitions';

export class MarketingCloudWeb extends WebPlugin implements MarketingCloudPlugin {
  async requestPermissions(): Promise<PermissionStatus> {
    throw this.unimplemented('Not implemented on web.');
  }
  async checkPermissions(): Promise<PermissionStatus> {
    throw this.unimplemented('Not implemented on web.');
  }
  async enablePush(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async disablePush(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async isPushEnabled(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getSystemToken(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async setContactKey(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getContactKey(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async setAttribute(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async clearAttribute(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getAttributes(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async addTags(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async removeTags(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getTags(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async refreshInbox(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getMessages(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getMessageCount(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async markRead(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async markDeleted(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async markAllRead(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async markAllDeleted(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async trackMessageOpened(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async setInAppMessagesPaused(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async showInAppMessage(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async setAnalyticsEnabled(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async isAnalyticsEnabled(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async setPiAnalyticsEnabled(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async isPiAnalyticsEnabled(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async trackEvent(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getDeviceId(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async setLogLevel(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
  async getSdkState(): Promise<never> {
    throw this.unimplemented('Not implemented on web.');
  }
}
