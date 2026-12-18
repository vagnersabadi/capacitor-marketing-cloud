import { MarketingCloud } from '@capacitor-community/salesforce-marketing-cloud';

const $ = (id) => document.getElementById(id);
const value = (id) => $(id).value.trim();

function log(line) {
  const time = new Date().toLocaleTimeString([], { hour12: false });
  $('log').textContent += `${time} ${line}\n`;
  $('log').scrollTop = $('log').scrollHeight;
  console.log(`[example] ${line}`);
}

async function run(name, call) {
  try {
    log(`✓ ${name} ${JSON.stringify((await call()) ?? null)}`);
  } catch (error) {
    log(`✗ ${name} ${error.message}`);
  }
}

const checks = {
  checkPermissions: () => MarketingCloud.checkPermissions(),
  // The raw state contains device and contact identifiers: log a summary only. On iOS it is not always valid JSON.
  getSdkState: async () => {
    const { state } = await MarketingCloud.getSdkState();
    try {
      return { length: state.length, modules: Object.keys(JSON.parse(state).modules ?? {}) };
    } catch {
      return { length: state.length, modules: 'state is not valid JSON' };
    }
  },
  getDeviceId: () => MarketingCloud.getDeviceId(),
  isPushEnabled: () => MarketingCloud.isPushEnabled(),
  getSystemToken: () => MarketingCloud.getSystemToken(),
  getContactKey: () => MarketingCloud.getContactKey(),
  getAttributes: () => MarketingCloud.getAttributes(),
  getTags: () => MarketingCloud.getTags(),
  getMessages: () => MarketingCloud.getMessages(),
  getMessageCount: () => MarketingCloud.getMessageCount({ filter: 'unread' }),
  isAnalyticsEnabled: () => MarketingCloud.isAnalyticsEnabled(),
  isPiAnalyticsEnabled: () => MarketingCloud.isPiAnalyticsEnabled(),
};

const groups = {
  Push: {
    requestPermissions: () => MarketingCloud.requestPermissions(),
    checkPermissions: checks.checkPermissions,
    enablePush: () => MarketingCloud.enablePush(),
    disablePush: () => MarketingCloud.disablePush(),
    isPushEnabled: checks.isPushEnabled,
    getSystemToken: checks.getSystemToken,
  },
  Contact: {
    setContactKey: () => MarketingCloud.setContactKey({ contactKey: value('contactKey') }),
    getContactKey: checks.getContactKey,
    getAttributes: checks.getAttributes,
    addTags: () => MarketingCloud.addTags({ tags: [value('tag')] }),
    removeTags: () => MarketingCloud.removeTags({ tags: [value('tag')] }),
    getTags: checks.getTags,
  },
  Inbox: {
    refreshInbox: () => MarketingCloud.refreshInbox(),
    getMessages: checks.getMessages,
    getMessageCount: checks.getMessageCount,
    markRead: () => MarketingCloud.markRead({ id: value('messageId') }),
    markDeleted: () => MarketingCloud.markDeleted({ id: value('messageId') }),
    trackMessageOpened: () => MarketingCloud.trackMessageOpened({ id: value('messageId') }),
  },
  'In-app messages': {
    'setInAppMessagesPaused(true)': () => MarketingCloud.setInAppMessagesPaused({ paused: true }),
    'setInAppMessagesPaused(false)': () => MarketingCloud.setInAppMessagesPaused({ paused: false }),
    showInAppMessage: () => MarketingCloud.showInAppMessage({ id: value('messageId') }),
  },
  Analytics: {
    isAnalyticsEnabled: checks.isAnalyticsEnabled,
    'setAnalyticsEnabled(false)': () => MarketingCloud.setAnalyticsEnabled({ enabled: false }),
    'setAnalyticsEnabled(true)': () => MarketingCloud.setAnalyticsEnabled({ enabled: true }),
    isPiAnalyticsEnabled: checks.isPiAnalyticsEnabled,
    'trackEvent(example_event)': () =>
      MarketingCloud.trackEvent({ name: 'example_event', attributes: { source: 'example-app', count: 1, test: true } }),
  },
  Diagnostics: {
    getDeviceId: checks.getDeviceId,
    getSdkState: checks.getSdkState,
    'setLogLevel(debug)': () => MarketingCloud.setLogLevel({ level: 'debug' }),
  },
};

for (const [title, methods] of Object.entries(groups)) {
  const heading = document.createElement('h3');
  heading.textContent = title;
  $('buttons').append(heading);
  for (const [name, call] of Object.entries(methods)) {
    const button = document.createElement('button');
    button.textContent = name;
    button.addEventListener('click', () => run(name, call));
    $('buttons').append(button);
  }
}

$('check-all').addEventListener('click', async () => {
  for (const [name, call] of Object.entries(checks)) await run(name, call);
  log('checks finished');
});
$('clear').addEventListener('click', () => ($('log').textContent = ''));

for (const event of [
  'notificationReceived',
  'notificationOpened',
  'urlAction',
  'inboxUpdated',
  'registrationUpdated',
  'inAppMessageShown',
  'inAppMessageClosed',
  'inAppMessageBlocked',
]) {
  MarketingCloud.addListener(event, (data) => log(`• ${event} ${JSON.stringify(data ?? null)}`)).catch((error) =>
    log(`✗ addListener(${event}) ${error.message}`),
  );
}
log('ready');
