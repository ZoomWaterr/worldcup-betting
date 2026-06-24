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

test('animated homepage assets and scripts are preserved', async () => {
  await Promise.all([
    exists('index.html'),
    exists('sw.js'),
    exists('frames60'),
    exists('frames60-webp')
  ]);

  const home = await text('index.html');
  assert.match(home, /frames60-webp/);
  assert.match(home, /navigator\.serviceWorker\.register\('\.\/sw\.js'\)/);
  assert.match(home, /const texts = \["brazil", "france", "germany"\]/);
  assert.match(home, /href="app\.html#\/data"/);
  assert.match(home, /href="app\.html#\/bet"/);
  assert.match(home, /href="app\.html#\/rank"/);
  assert.match(home, /href="app\.html#\/login"/);
  assert.doesNotMatch(home, /glory-page/);
  assert.doesNotMatch(home, /groups-grid/);
  assert.doesNotMatch(home, /GROUPS_DATA/);
  assert.doesNotMatch(home, /death-group-feature/);
});

test('vue business app entry and compatibility routes exist', async () => {
  await Promise.all([
    exists('app.html'),
    exists('src/main.ts',
    ),
    exists('src/App.vue'),
    exists('src/router.ts'),
    exists('src/api/client.ts'),
    exists('src/pages/DataPage.vue'),
    exists('src/pages/BetPage.vue'),
    exists('src/pages/RankPage.vue'),
    exists('src/pages/LoginPage.vue'),
    exists('src/components/Leaderboard.vue'),
    exists('src/components/GroupData.vue')
  ]);

  assert.match(await text('data.html'), /app\.html#\/data/);
  assert.match(await text('bet.html'), /app\.html#\/bet/);
  assert.match(await text('rank.html'), /app\.html#\/rank/);
  assert.match(await text('login.html'), /app\.html#\/login/);
});

test('vue api client keeps the gateway and session contract', async () => {
  const client = await text('src/api/client.ts');
  assert.match(client, /http:\/\/localhost:9000/);
  assert.match(client, /wc_api_base/);
  assert.match(client, /wc_token/);
  assert.match(client, /wc_user/);
  assert.match(client, /Authorization/);
  assert.match(client, /Bearer/);
  assert.match(client, /\/user\/login/);
  assert.match(client, /\/user\/register/);
  assert.match(client, /\/user\/rank/);
  assert.match(client, /\/user\/stats/);
  assert.match(client, /\/match\/list/);
  assert.match(client, /\/bet\/place/);
  assert.match(client, /\/worldcup\/groups/);
  assert.match(client, /\/worldcup\/fixtures/);
  assert.match(client, /\/worldcup\/teams/);
  assert.match(client, /\/worldcup\/predict/);
});

test('leaderboard component keeps realtime motion contract', async () => {
  const source = await text('src/components/Leaderboard.vue');
  assert.match(source, /useQuery/);
  assert.match(source, /refetchInterval:\s*5000/);
  assert.match(source, /getLeaderboard/);
  assert.match(source, /user_france/);
  assert.match(source, /gsap\.to/);
  assert.match(source, /TransitionGroup/);
  assert.match(source, /leaderboard-flip/);
});

test('group data component keeps radar and scroll reveal contract', async () => {
  const source = await text('src/components/GroupData.vue');
  assert.match(source, /getMatchGroups/);
  assert.match(source, /useIntersectionObserver/);
  assert.match(source, /vue-echarts/);
  assert.match(source, /expo\.out/);
  assert.match(source, /radar/);
  assert.match(source, /Group Intelligence/);
});

test('vue world cup flag system exposes local assets for all tournament teams', async () => {
  const source = await text('src/utils/flagEmoji.ts');

  assert.match(source, /const TEAM_FLAG_CODE/);
  assert.match(source, /export function getFlagUrl/);
  assert.match(source, /export function getChineseName/);
  assert.match(source, /\/assets\/flags\/twemoji\//);
  assert.match(source, /'France': isoFlagCode\('FR'\)/);
  assert.match(source, /'Norway': isoFlagCode\('NO'\)/);
  assert.match(source, /'Mexico': isoFlagCode\('MX'\)/);
  assert.match(source, /'Senegal': isoFlagCode\('SN'\)/);
  assert.match(source, /'Scotland': '1f3f4-e0067-e0062-e0073-e0063-e0074-e007f'/);

  const expectedAssets = [
    'public/assets/flags/twemoji/1f1eb-1f1f7.svg',
    'public/assets/flags/twemoji/1f1f3-1f1f4.svg',
    'public/assets/flags/twemoji/1f1f2-1f1fd.svg',
    'public/assets/flags/twemoji/1f1f8-1f1f3.svg',
    'public/assets/flags/twemoji/1f3f4-e0067-e0062-e0073-e0063-e0074-e007f.svg'
  ];
  await Promise.all(expectedAssets.map((asset) => exists(asset)));
});

test('mysql seed keeps world cup backing tables', async () => {
  const sql = await readFile(path.resolve(root, '..', 'init.sql'), 'utf8');
  assert.match(sql, /CREATE TABLE wc_team/);
  assert.match(sql, /CREATE TABLE wc_group/);
  assert.match(sql, /CREATE TABLE wc_fixture/);
  assert.match(sql, /CREATE TABLE wc_group_standing/);
  assert.match(sql, /wc26-72/);
});
