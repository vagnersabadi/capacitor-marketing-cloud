import { existsSync } from 'node:fs';

import type { CapacitorConfig } from '@capacitor/cli';

if (existsSync('.env')) process.loadEnvFile('.env');

const config: CapacitorConfig = {
  appId: 'com.getcapacitor.community.marketingcloud.example',
  appName: 'Marketing Cloud Example',
  webDir: 'dist',
  plugins: {
    MarketingCloud: {
      appId: process.env.MC_APP_ID || undefined,
      accessToken: process.env.MC_ACCESS_TOKEN || undefined,
      serverUrl: process.env.MC_SERVER_URL || undefined,
      mid: process.env.MC_MID || undefined,
    },
  },
};

export default config;
