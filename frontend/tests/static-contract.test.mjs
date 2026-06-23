import { readFile, stat } from 'node:fs/promises';
import { test } from 'node:test';
import assert from 'node:assert/strict';
import path from 'node:path';
import vm from 'node:vm';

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
    exists('js/worldcup-flags.js'),
    exists('js/home-stats.js'),
    exists('js/login.js'),
    exists('js/bet.js'),
    exists('js/rank.js'),
    exists('sw.js'),
    exists('frames60'),
    exists('frames60-webp')
  ]);
});

test('global world cup flag system exposes all 48 teams', async () => {
  const source = await text('js/worldcup-flags.js');
  const context = { window: {} };
  vm.runInNewContext(source, context);

  assert.equal(Object.keys(context.window.FLAGS).length, 48);
  assert.equal(Object.keys(context.window.TEAM_CN).length, 48);
  assert.equal(Object.keys(context.window.TEAMS).length, 48);
  assert.equal(context.window.FLAGS.France, '🇫🇷');
  assert.equal(context.window.TEAM_CN.Norway, '挪威');
  assert.equal(context.window.TEAMS.Mexico.cn, '墨西哥');
  assert.match(context.window.FLAG_ASSET_BASE, /\.\/assets\/flags\/twemoji/);
  assert.match(context.window.flagImageUrl('Mexico'), /assets\/flags\/twemoji\/1f1f2-1f1fd\.svg$/);
  assert.match(context.window.flagImageUrl('Scotland'), /1f3f4-e0067-e0062-e0073-e0063-e0074-e007f\.svg$/);
  assert.match(context.window.teamDisplay('Senegal'), /<img class="team-display-flag"/);
  assert.match(context.window.teamDisplay('Senegal'), /assets\/flags\/twemoji/);
  assert.match(context.window.teamDisplay('Senegal'), /🇸🇳/);
  assert.match(context.window.teamDisplay('Senegal'), /塞内加尔/);

  const flagAssets = new Set(Object.keys(context.window.FLAGS).map((name) => context.window.flagImageUrl(name).replace(/^\.\//, '')));
  await Promise.all([...flagAssets].map((asset) => exists(asset)));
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
  assert.match(page, /submitBet\(match,\s*0,\s*input\)/);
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

test('world cup data modules are backed by gateway resources and mysql seed tables', async () => {
  const api = await text('api/index.js');
  const home = await text('index.html');
  const dataPage = await text('data.html');
  const betPage = await text('bet.html');
  const loginPage = await text('login.html');
  const rankPage = await text('rank.html');
  const sql = await readFile(path.resolve(root, '..', 'init.sql'), 'utf8');

  assert.match(api, /\/worldcup\/groups/);
  assert.match(api, /\/worldcup\/fixtures/);
  assert.match(api, /\/worldcup\/teams/);
  assert.match(api, /\/worldcup\/predict/);
  assert.match(home, /worldcup-flags\.js/);
  assert.match(betPage, /worldcup-flags\.js/);
  assert.match(loginPage, /worldcup-flags\.js/);
  assert.match(rankPage, /worldcup-flags\.js/);
  assert.match(home, /href="data\.html"/);
  assert.match(dataPage, /worldcup-data\.css/);
  assert.match(dataPage, /worldcup-flags\.js/);
  assert.match(dataPage, /wc-group-tabs/);
  assert.match(dataPage, /wc-group-board/);
  assert.match(dataPage, /wc-fixtures/);
  assert.match(dataPage, /wc-team-detail/);
  assert.match(dataPage, /wc-bracket/);
  assert.match(dataPage, /worldcup-data\.js/);

  assert.match(sql, /CREATE TABLE wc_team/);
  assert.match(sql, /CREATE TABLE wc_group/);
  assert.match(sql, /CREATE TABLE wc_fixture/);
  assert.match(sql, /CREATE TABLE wc_group_standing/);
  assert.match(sql, /wc26-72/);
});
