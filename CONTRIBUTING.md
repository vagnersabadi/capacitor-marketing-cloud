# Contributing

This guide provides instructions for contributing to this Capacitor plugin.

## Developing

### Local Setup

1. Fork and clone the repo.
1. Install the dependencies.

    ```shell
    npm install
    ```

1. Install SwiftLint if you're on macOS.

    ```shell
    brew install swiftlint
    ```

### Scripts

#### `npm run build`

Build the plugin web assets and generate plugin API documentation using [`@capacitor/docgen`](https://github.com/ionic-team/capacitor-docgen).

It will compile the TypeScript code from `src/` into ESM JavaScript in `dist/esm/`. These files are used in apps with bundlers when your plugin is imported.

Then, Rollup will bundle the code into a single file at `dist/plugin.js`. This file is used in apps without bundlers by including it as a script in `index.html`.

#### `npm run verify`

Build and validate the web and native projects.

This is useful to run in CI to verify that the plugin builds for all platforms.

#### `npm test` / `npm run test:ios`

`npm test` checks that every documented method exists on Android, iOS and web. Run `npm run build` first. The Android unit tests run as part of `npm run verify:android`.

`npm run test:ios` runs the iOS unit tests on the iPhone 17 simulator. Set `IOS_TEST_DESTINATION` to use another one.

#### `npm run lint` / `npm run fmt`

Check formatting and code quality, autoformat/autofix if possible.

This template is integrated with ESLint, Prettier, and SwiftLint. Using these tools is completely optional, but the [Capacitor Community](https://github.com/capacitor-community/) strives to have consistent code style and structure for easier cooperation.

## Commits and pull requests

The `main` branch is protected: every change goes through a pull request, which is squash-merged after the `web`, `android` and `ios` checks pass.

Write commit messages and pull request titles with [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/), for example:

```
feat(android): add setAttribute support for numbers
fix(ios): forward the device token after a cold start
docs: explain the CocoaPods sources
```

Common types are `feat`, `fix`, `docs`, `test`, `ci`, `build` and `chore`. Mark breaking changes with `!` after the type or with a `BREAKING CHANGE:` footer.

`npm install` sets up a pre-commit hook with [Husky](https://typicode.github.io/husky/) that formats the staged files with Prettier and fixes ESLint issues through [lint-staged](https://github.com/lint-staged/lint-staged).

## Publishing

There is a `prepublishOnly` hook in `package.json` which prepares the plugin before publishing, so all you need to do is run:

```shell
npm publish
```

> **Note**: The [`files`](https://docs.npmjs.com/cli/v7/configuring-npm/package-json#files) array in `package.json` specifies which files get published. If you rename files/directories or add files elsewhere, you may need to update it.
