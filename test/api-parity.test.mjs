import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

const read = (path) => readFileSync(new URL(`../${path}`, import.meta.url), 'utf8');
const names = (source, pattern) => [...source.matchAll(pattern)].map((match) => match[1]).sort();

// Built by `npm run build`. Listeners are implemented by Capacitor itself.
const documented = JSON.parse(read('dist/docs.json'))
  .api.methods.map((method) => method.name)
  .filter((name) => !['addListener', 'removeAllListeners'].includes(name))
  .sort();

// Event names, from the `addListener` overloads.
const events = JSON.parse(read('dist/docs.json'))
  .api.methods.filter((method) => method.name === 'addListener')
  .map((method) => method.signature.match(/eventName: '(\w+)'/)[1])
  .sort();
const emitted = (source) => [...new Set(names(source, /emit\(\s*"(\w+)"/g))].sort();

const swift = read('ios/Sources/MarketingCloudPlugin/MarketingCloudPlugin.swift');
const kotlin = read('android/src/main/java/com/getcapacitor/community/marketingcloud/MarketingCloudPlugin.kt');

test('the API is documented', () => assert.ok(documented.length > 0));

test('Android implements every method', () => {
  assert.deepEqual(names(kotlin, /@PluginMethod\s+(?:override )?fun (\w+)\(/g), documented);
});

test('iOS registers every method', () => {
  assert.deepEqual(names(swift, /CAPPluginMethod\(name: "(\w+)"/g), documented);
});

test('iOS implements every method', () => {
  assert.deepEqual(names(swift, /@objc (?:override public )?func (\w+)\(_ call: CAPPluginCall\)/g), documented);
});

test('web implements every method', () => {
  assert.deepEqual(names(read('src/web.ts'), /async (\w+)\(/g), documented);
});

test('Android emits every event', () => {
  const android = ['MarketingCloudPlugin.kt', 'MarketingCloudSetup.kt']
    .map((file) => read(`android/src/main/java/com/getcapacitor/community/marketingcloud/${file}`))
    .join('\n');
  assert.deepEqual(emitted(android), events);
});

test('iOS emits every event', () => {
  const ios = ['MarketingCloudPlugin.swift', 'MarketingCloudNotificationHandler.swift']
    .map((file) => read(`ios/Sources/MarketingCloudPlugin/${file}`))
    .join('\n');
  assert.deepEqual(emitted(ios), events);
});
