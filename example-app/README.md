# Example app

Calls the main plugin methods and shows the results and events in an on-screen log.

## Run

```bash
# in the plugin folder
npm install && npm run build
# in example-app
npm install
npm run sync
npx cap run android
npx cap run ios
```

Without credentials the app still opens, and the SDK methods reject with "Marketing Cloud is not configured".

The plugin is installed as a packed copy (see `.npmrc`). After changing the plugin, run `npm run plugin:update`.

## Use a real MobilePush app

Use test credentials only. The files below are ignored by git.

1. Copy `.env.example` to `.env`, fill it in and run `npm run sync`.
2. Android: put `google-services.json` in `android/app/`.
3. iOS: in Xcode, select your team and add the **Push Notifications** capability. Upload the APNs key to Marketing Cloud.

The app ids in the Firebase and Apple projects must match `appId` in `capacitor.config.ts` and in the native projects.
