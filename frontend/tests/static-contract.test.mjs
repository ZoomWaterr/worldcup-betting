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
  assert.match(home, /const texts = \["usa", "canada", "mexico"\]/);
  assert.match(home, /荣耀集结/);
  assert.match(home, /开始竞猜/);
  assert.match(home, /class="cta-btn section-three-cta"/);
  assert.match(home, /href="app\.html#\/data"/);
  assert.match(home, /href="app\.html#\/bet"/);
  assert.match(home, /href="app\.html#\/rank"/);
  assert.match(home, /href="app\.html#\/login"/);
  assert.doesNotMatch(home, /hero-emblem/);
  assert.doesNotMatch(home, /请向下快速滑动/);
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

test('app shell shows authenticated user state in the top navigation', async () => {
  const source = await text('src/components/AppShell.vue');
  assert.match(source, /getCurrentUser/);
  assert.match(source, /clearSession/);
  assert.match(source, /currentUser/);
  assert.match(source, /user-avatar/);
  assert.match(source, /user-chip/);
  assert.match(source, /handleLogout/);
  assert.match(source, /watch\(/);
  assert.match(source, /storage/);
  assert.match(source, /v-if="currentUser"/);
  assert.match(source, /v-else/);
});

test('vue api client keeps the same-origin proxy and session contract', async () => {
  const client = await text('src/api/client.ts');
  const viteConfig = await text('vite.config.ts');

  assert.match(client, /const DEFAULT_BASE = ''/);
  assert.match(client, /baseURL: ''/);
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
  assert.match(viteConfig, /const gatewayTarget = 'http:\/\/localhost:9000'/);
  assert.match(viteConfig, /'\/user'[\s\S]*target: gatewayTarget/);
  assert.match(viteConfig, /'\/match'[\s\S]*target: gatewayTarget/);
  assert.match(viteConfig, /'\/bet'[\s\S]*target: gatewayTarget/);
  assert.match(viteConfig, /'\/worldcup'[\s\S]*target: gatewayTarget/);
  assert.match(viteConfig, /'\/sse'[\s\S]*target: gatewayTarget/);
});

test('resource services are protected from direct browser access', async () => {
  const gatewayFilter = await readFile(path.resolve(root, '..', 'gateway/src/main/java/com/ldy/gateway/filter/GlobalAuthFilter.java'), 'utf8');
  const userGuard = await readFile(path.resolve(root, '..', 'user-service/src/main/java/com/ldy/user/interceptor/UserAuthInterceptor.java'), 'utf8');
  const matchGuard = await readFile(path.resolve(root, '..', 'match-service/src/main/java/com/ldy/match/interceptor/GatewayOnlyInterceptor.java'), 'utf8');
  const matchWebConfig = await readFile(path.resolve(root, '..', 'match-service/src/main/java/com/ldy/match/config/WebConfig.java'), 'utf8');

  assert.match(gatewayFilter, /X-Gateway-Request/);
  assert.match(gatewayFilter, /worldcup-gateway/);
  assert.match(userGuard, /X-Gateway-Request/);
  assert.match(userGuard, /X-Internal-Service/);
  assert.match(userGuard, /SC_FORBIDDEN/);
  assert.match(matchGuard, /X-Gateway-Request/);
  assert.match(matchGuard, /X-Internal-Service/);
  assert.match(matchGuard, /SC_FORBIDDEN/);
  assert.match(matchWebConfig, /GatewayOnlyInterceptor/);
});

test('leaderboard component keeps realtime motion contract', async () => {
  const source = await text('src/components/Leaderboard.vue');
  assert.match(source, /useQuery/);
  assert.match(source, /refetchInterval:\s*30000/);
  assert.match(source, /getLeaderboard/);
  assert.match(source, /BOT_PLAYERS/);
  assert.match(source, /player_messi/);
  assert.match(source, /player_yamal/);
  assert.match(source, /refreshFromBackend/);
  assert.match(source, /applyBackendScores/);
  assert.match(source, /\/user\/points\/add/);
  assert.match(source, /subscribeLive/);
  assert.match(source, /BET_PLACED/);
  assert.match(source, /gsap\.to/);
  assert.match(source, /Flip\.getState/);
  assert.match(source, /scoreHistory/);
  assert.match(source, /HISTORY_MAX/);
  assert.match(source, /COLORS_TOP5/);
  assert.match(source, /countdown/);
  assert.match(source, /refreshFromBackend/);
  assert.match(source, /SCORE HISTORY/);
  assert.match(source, /VChart/);
  assert.match(source, /displayList/);
  assert.doesNotMatch(source, /isFallback/);
  assert.doesNotMatch(source, /fallback-banner/);
  assert.doesNotMatch(source, /isRefreshing/);
});

test('group data component keeps radar and scroll reveal contract', async () => {
  const dataPage = await text('src/pages/DataPage.vue');
  const source = await text('src/components/GroupData.vue');
  assert.match(dataPage, /refetchInterval:\s*30000/);
  assert.match(source, /getMatchGroups/);
  assert.match(source, /subscribeLive/);
  assert.match(source, /refetchInterval:\s*30000/);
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
