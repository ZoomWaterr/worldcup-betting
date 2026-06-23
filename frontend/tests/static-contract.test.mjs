import { readFile, stat } from 'node:fs/promises';
import { test } from 'node:test';
import assert from 'node:assert/strict';
import path from 'node:path';

const root = path.resolve(import.meta.dirname, '..');

async function text(relativePath) {
  return readFile(path.join(root, relativePath), 'utf8');
}

async function exists(relativePath) {
  const item = await stat(path.join(root, relativePath));
  assert.ok(item.isFile() || item.isDirectory(), `${relativePath} should exist`);
}

test('frontend contains required static pages and source assets', async () => {
  await Promise.all([
    exists('index.html'),
    exists('login.html'),
    exists('bet.html'),
    exists('rank.html'),
    exists('api/index.js'),
    exists('styles/app.css'),
    exists('js/ui.js'),
    exists('js/home-stats.js'),
    exists('js/login.js'),
    exists('js/bet.js'),
    exists('js/rank.js'),
    exists('sw.js'),
    exists('frames60'),
    exists('frames60-webp')
  ]);
});

test('api client matches the backend contract', async () => {
  const api = await text('api/index.js');
  assert.match(api, /http:\/\/localhost:9000/);
  assert.match(api, /localStorage\.setItem\('wc_token'/);
  assert.match(api, /localStorage\.setItem\('wc_user'/);
  assert.match(api, /userInfo/);
  assert.match(api, /betOn/);
  assert.doesNotMatch(api, /choice/);
  assert.match(api, /\/bet\/place/);
  assert.match(api, /\/user\/rank/);
});

test('homepage preserves reference animation while adding betting integration', async () => {
  const home = await text('index.html');
  assert.match(home, /frames60-webp/);
  assert.match(home, /navigator\.serviceWorker\.register\('\.\/sw\.js'\)/);
  assert.match(home, /const texts = \["brazil", "france", "germany"\]/);
  assert.match(home, /href="bet\.html"/);
  assert.match(home, /href="rank\.html"/);
  assert.match(home, /href="login\.html"/);
  assert.match(home, /home-stats\.js/);
});

test('betting page posts numeric betOn values and renders all states', async () => {
  const page = await text('js/bet.js');
  const api = await text('api/index.js');
  assert.match(page, /submitBet\(match,\s*1,\s*input\)/);
  assert.match(page, /submitBet\(match,\s*2,\s*input\)/);
  assert.match(api, /body:\s*\{\s*matchId,\s*betOn,\s*amount\s*\}/);
  assert.match(page, /renderLoading/);
  assert.match(page, /renderEmpty/);
  assert.match(page, /renderError/);
  assert.match(page, /renderHistory/);
});

test('rank page refreshes and uses FLIP movement animation', async () => {
  const page = await text('js/rank.js');
  assert.match(page, /setInterval\(refreshRank,\s*5000\)/);
  assert.match(page, /getBoundingClientRect/);
  assert.match(page, /animate\(\[/);
});
