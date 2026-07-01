<template>
  <section class="leaderboard-page">
    <div class="leaderboard-hero">
      <div>
        <p class="eyebrow">LIVE TABLE</p>
        <h1>实时积分排行</h1>
        <p class="hero-copy">下注、命中、翻盘都会推高积分。</p>
      </div>

      <div class="refresh-console" :class="{ 'is-flashing': isFlashing }">
        <span class="live-dot"></span>
        <div>
          <strong>实时积分争夺</strong>
          <small>每{{ SIM_TICK_MS / 1000 }}秒波动 · {{ countdown }}s</small>
        </div>
      </div>
    </div>

    <div class="leaderboard-grid">
      <section class="rank-panel">
        <div class="panel-heading">
          <span>RANKING</span>
          <strong>{{ displayList.length }} players</strong>
        </div>

        <div ref="listRef" class="rank-list">
          <article
            v-for="item in displayList"
            :key="item.username"
            class="rank-item"
            :class="[rankClass(item.rank), { 'is-you': item.username === currentUsername }]"
            :data-username="item.username"
          >
            <div class="rank-badge">#{{ item.rank }}</div>

            <div class="player-meta">
              <strong>
                {{ item.username }}
                <span v-if="item.username === currentUsername" class="badge-you">YOU</span>
                <span v-if="item.isReal && item.username !== currentUsername" class="badge-real">REAL</span>
              </strong>
              <small>
                <span :class="['trend', item.trend]">{{ trendSymbol(item.trend) }}</span>
                {{ rankLabel(item.rank) }}
              </small>
            </div>

            <div class="score-block">
              <strong class="score-value">{{ item.score.toLocaleString('en-US') }}</strong>
              <small :class="item.delta >= 0 ? 'positive' : 'negative'">
                {{ item.delta >= 0 ? '+' : '' }}{{ item.delta }}
              </small>
            </div>
          </article>
        </div>
      </section>

      <aside class="history-panel">
        <div class="panel-heading">
          <span>SCORE HISTORY · TOP 5</span>
          <strong>last {{ HISTORY_MAX }} ticks</strong>
        </div>

        <div class="chart-legend">
          <span v-for="(item, index) in displayList.slice(0, 5)" :key="item.username">
            <i :style="{ backgroundColor: COLORS_TOP5[index] }"></i>
            {{ item.username }}
          </span>
        </div>

        <VChart class="history-chart" :option="chartOption" autoresize />
      </aside>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useQuery } from '@tanstack/vue-query';
import { LineChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { use } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import gsap from 'gsap';
import { Flip } from 'gsap/Flip';
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import VChart from 'vue-echarts';
import { getCurrentUser, getLeaderboard, http } from '../api/client';
import { subscribeLive } from '../api/live';
import type { LeaderboardItem } from '../types';

use([LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);
gsap.registerPlugin(Flip);

type Trend = 'up' | 'down' | 'stable';

type DisplayUser = {
  rank: number;
  username: string;
  score: number;
  delta: number;
  trend: Trend;
  userId?: string | number;
  isReal?: boolean;
};

const COLORS_TOP5 = ['#FFD700', '#ff334e', '#4cc9f0', '#22c55e', '#ff8c2a'];
const HISTORY_MAX = 20;
const SIM_TICK_MS = 2000;
const SYNC_TICKS = 15; // sync real user score back to backend every 15 ticks (~30s)

// 10 bot players that always compete
const BOT_PLAYERS: DisplayUser[] = [
  { rank: 0, username: 'player_messi', score: 1520, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_cr7', score: 1488, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_ney', score: 1436, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_mbappe', score: 1370, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_haaland', score: 1318, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_debruyne', score: 1242, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_salah', score: 1196, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_vinicius', score: 1168, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_bellingham', score: 1120, delta: 0, trend: 'stable', isReal: false },
  { rank: 0, username: 'player_yamal', score: 1086, delta: 0, trend: 'stable', isReal: false },
];

const displayList = ref<DisplayUser[]>([]);
const isFlashing = ref(false);
const countdown = ref(0);
const scoreHistory = ref<Record<string, number[]>>({});
const historyLabels = ref<string[]>([]);
const listRef = ref<HTMLElement | null>(null);
const tickCount = ref(0);

const leaderboardQuery = useQuery({
  queryKey: ['leaderboard'],
  queryFn: getLeaderboard,
  refetchInterval: 30000,
  retry: false,
});

const currentUser = computed(() => getCurrentUser());
const currentUsername = computed(() => currentUser.value?.username || '');

watch(
  () => leaderboardQuery.data.value,
  (items) => {
    if (items?.length && displayList.value.length) {
      void applyBackendScores(items);
    }
  },
);

const chartOption = computed(() => ({
  backgroundColor: 'transparent',
  animationDuration: 400,
  tooltip: {
    trigger: 'axis',
    backgroundColor: 'rgba(15,15,15,0.96)',
    borderColor: 'rgba(255,215,0,0.34)',
    textStyle: { color: '#fff7e6' },
  },
  legend: { show: false },
  grid: { left: 34, right: 18, top: 20, bottom: 34 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: historyLabels.value,
    axisLabel: { color: '#9f8f83', fontSize: 11 },
    axisLine: { lineStyle: { color: 'rgba(255,215,0,0.18)' } },
    axisTick: { show: false },
  },
  yAxis: {
    type: 'value',
    axisLabel: { color: '#9f8f83', fontSize: 11 },
    splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
  },
  series: displayList.value.slice(0, 5).map((item, index) => ({
    name: item.username,
    type: 'line',
    smooth: true,
    symbol: 'circle',
    symbolSize: index === 0 ? 7 : 5,
    data: scoreHistory.value[item.username] || [],
    lineStyle: {
      width: index === 0 ? 4 : 2,
      color: COLORS_TOP5[index],
      type: index === 0 ? 'solid' : 'dashed',
    },
    itemStyle: { color: COLORS_TOP5[index] },
    areaStyle: index === 0 ? { color: 'rgba(255,215,0,0.10)' } : undefined,
  })),
}));

let simTimer: number | undefined;
let countdownTimer: number | undefined;
let flashTimer: number | undefined;
let unsubLive: (() => void) | undefined;
let lastBackendSignature = '';

// ---- lifecycle ----

onMounted(async () => {
  // build initial hybrid pool
  await initPool();
  seedHistory();
  // start the simulation engine
  startSimulation();
  // subscribe to SSE live events
  unsubLive = subscribeLive((event) => {
    if (event.type === 'BET_PLACED' || event.type === 'MATCH_UPDATED' || event.type === 'ODDS_CHANGED') {
      void refreshFromBackend();
    }
  });
});

onBeforeUnmount(() => {
  if (simTimer) window.clearInterval(simTimer);
  if (countdownTimer) window.clearInterval(countdownTimer);
  if (flashTimer) window.clearTimeout(flashTimer);
  unsubLive?.();
});

// ---- hybrid pool ----

async function initPool() {
  // Start with bots
  const pool: DisplayUser[] = BOT_PLAYERS.map((b) => ({ ...b }));

  // Try to merge real backend users
  try {
    const result = await leaderboardQuery.refetch();
    const realItems = (result.data as LeaderboardItem[]) || [];
    for (const ri of realItems) {
      const existing = pool.find((p) => p.username === ri.username);
      if (existing) {
        existing.score = ri.score;
        existing.userId = ri.userId;
        existing.isReal = true;
      } else {
        pool.push({
          rank: 0,
          username: ri.username,
          score: ri.score,
          delta: 0,
          trend: 'stable',
          userId: ri.userId,
          isReal: true,
        });
      }
    }
  } catch {
    // backend unavailable — use bots only, that's fine
  }

  // Ensure current logged-in user is in the pool
  if (currentUser.value) {
    const cu = currentUser.value;
    const existing = pool.find((p) => p.username === cu.username);
    if (!existing) {
      pool.push({
        rank: 0,
        username: cu.username,
        score: 1030 + Math.floor(Math.random() * 60),
        delta: 0,
        trend: 'stable',
        userId: cu.id,
        isReal: true,
      });
    } else {
      existing.isReal = true;
      if (!existing.userId) existing.userId = cu.id;
    }
  }

  // Sort and assign ranks
  rankAndSort(pool);
  displayList.value = pool;
}

async function refreshFromBackend() {
  try {
    const result = await leaderboardQuery.refetch();
    const realItems = (result.data as LeaderboardItem[]) || [];
    if (realItems.length) {
      await applyBackendScores(realItems);
    }
  } catch {
    // Keep the live simulation moving if the backend refresh misses.
  }
}

async function applyBackendScores(realItems: LeaderboardItem[]) {
  if (!displayList.value.length) return;
  const signature = realItems
    .map((item) => `${item.userId ?? ''}:${item.username}:${item.score}`)
    .sort()
    .join('|');
  if (signature === lastBackendSignature) return;
  lastBackendSignature = signature;

  const previousByName = new Map(displayList.value.map((u) => [u.username, u]));
  const next = displayList.value.map((item) => ({ ...item }));

  for (const ri of realItems) {
    const existing = next.find((p) => p.username === ri.username);
    const isCurrentUser = ri.username === currentUsername.value;
    if (existing) {
      const previousScore = existing.score;
      existing.score = isCurrentUser ? Math.max(existing.score, ri.score) : ri.score;
      existing.delta = existing.score - previousScore;
      existing.userId = ri.userId ?? existing.userId;
      existing.isReal = true;
    } else {
      next.push({
        rank: 0,
        username: ri.username,
        score: ri.score,
        delta: 0,
        trend: 'stable',
        userId: ri.userId,
        isReal: true,
      });
    }
  }

  rankAndSort(next);
  next.forEach((item) => {
    const prev = previousByName.get(item.username);
    item.trend = prev ? rankTrend(prev.rank, item.rank) : 'stable';
  });

  await animateUpdate(() => {
    displayList.value = next;
  });
  appendHistory();
}

function rankAndSort(list: DisplayUser[]) {
  list.sort((a, b) => b.score - a.score || a.username.localeCompare(b.username));
  list.forEach((item, i) => {
    item.rank = i + 1;
  });
}

// ---- simulation engine ----

function startSimulation() {
  countdown.value = SIM_TICK_MS / 1000;
  countdownTimer = window.setInterval(() => {
    countdown.value = Math.max(0, countdown.value - 1);
  }, 1000);

  simTimer = window.setInterval(() => {
    void runTick();
    countdown.value = SIM_TICK_MS / 1000;
  }, SIM_TICK_MS);
}

async function runTick() {
  tickCount.value++;
  const previousByName = new Map(displayList.value.map((u) => [u.username, u]));

  // Simulate score changes for every player
  const boosted = new Set<string>();
  const next = displayList.value.map((item) => {
    let gain: number;

    if (item.isReal && item.username === currentUsername.value) {
      // Logged-in user gets a slightly better chance (more engaging)
      const chance = 0.62;
      gain = Math.random() < chance
        ? 10 + Math.floor(Math.random() * 42)
        : -Math.floor(Math.random() * 8);
    } else {
      // Higher ranks are more volatile (fighting for #1!)
      const chance = item.rank <= 3 ? 0.55 : item.rank <= 6 ? 0.48 : 0.40;
      gain = Math.random() < chance
        ? 6 + Math.floor(Math.random() * 36)
        : -Math.floor(Math.random() * 12);
    }

    if (gain > 0) boosted.add(item.username);
    return {
      ...item,
      score: Math.max(200, item.score + gain),
      delta: gain,
    };
  });

  // Guarantee at least one player goes up
  if (!boosted.size && next.length) {
    const leader = next[0];
    leader.score += 18;
    leader.delta = 18;
  }

  // Re-rank
  rankAndSort(next);

  // Assign trend
  next.forEach((item) => {
    const prev = previousByName.get(item.username);
    item.trend = prev ? rankTrend(prev.rank, item.rank) : 'stable';
  });

  // Animate
  await animateUpdate(() => {
    displayList.value = next;
  });

  appendHistory();

  // Periodically sync logged-in user's score back to backend
  if (tickCount.value % SYNC_TICKS === 0) {
    syncRealUserScore();
  }
}

async function animateUpdate(update: () => void) {
  const state = listRef.value ? Flip.getState(listRef.value.querySelectorAll('.rank-item')) : null;
  const previousScores = new Map(displayList.value.map((u) => [u.username, u.score]));

  update();
  await nextTick();

  if (state) {
    Flip.from(state, {
      duration: 0.48,
      ease: 'power3.out',
      stagger: 0.03,
      absolute: true,
    });
  }

  animateScores(previousScores);
  pulseLiveState();
}

function animateScores(previousScores: Map<string, number>) {
  if (!listRef.value) return;
  listRef.value.querySelectorAll<HTMLElement>('.rank-item').forEach((row) => {
    const username = row.dataset.username || '';
    const target = displayList.value.find((u) => u.username === username);
    const scoreNode = row.querySelector<HTMLElement>('.score-value');
    if (!target || !scoreNode) return;

    const model = { value: previousScores.get(username) ?? target.score };
    gsap.to(model, {
      value: target.score,
      duration: 0.6,
      ease: 'power3.out',
      onUpdate: () => {
        scoreNode.textContent = Math.round(model.value).toLocaleString('en-US');
      },
    });

    gsap.fromTo(
      row,
      { filter: 'brightness(1.3)' },
      { filter: 'brightness(1)', duration: 0.5, ease: 'power3.out' },
    );
  });
}

// ---- backend sync ----

function syncRealUserScore() {
  const cu = currentUser.value;
  if (!cu?.id) return;
  const entry = displayList.value.find((u) => u.username === cu.username);
  if (!entry) return;

  // Only sync if there's been meaningful movement
  const backendScore = leaderboardQuery.data.value?.find(
    (ri: LeaderboardItem) => ri.username === cu.username,
  )?.score;
  if (backendScore !== undefined) {
    const delta = entry.score - backendScore;
    if (Math.abs(delta) < 10) return; // too small, skip
    http
      .put('/user/points/add', { userId: Number(cu.id), delta })
      .catch(() => {
        // silent fail — simulation keeps going
      });
  }
}

// ---- history (chart data) ----

function seedHistory() {
  const initial: Record<string, number[]> = {};
  displayList.value.slice(0, 5).forEach((u) => {
    initial[u.username] = [u.score];
  });
  scoreHistory.value = initial;
  historyLabels.value = ['0s'];
}

function appendHistory() {
  const next = { ...scoreHistory.value };
  displayList.value.slice(0, 5).forEach((u) => {
    const vals = [...(next[u.username] || [])];
    vals.push(u.score);
    next[u.username] = vals.slice(-HISTORY_MAX);
  });

  const elapsed = tickCount.value * (SIM_TICK_MS / 1000);
  const labels = [...historyLabels.value, `${elapsed}s`].slice(-HISTORY_MAX);
  historyLabels.value = labels;
  scoreHistory.value = next;
}

// ---- helpers ----

function pulseLiveState() {
  isFlashing.value = true;
  if (flashTimer) window.clearTimeout(flashTimer);
  flashTimer = window.setTimeout(() => {
    isFlashing.value = false;
  }, 500);
}

function rankTrend(prevRank: number, nextRank: number): Trend {
  if (nextRank < prevRank) return 'up';
  if (nextRank > prevRank) return 'down';
  return 'stable';
}

function trendSymbol(trend: Trend): string {
  if (trend === 'up') return '▲';
  if (trend === 'down') return '▼';
  return '●';
}

function rankClass(rank: number): string {
  if (rank === 1) return 'rank-gold';
  if (rank === 2) return 'rank-silver';
  if (rank === 3) return 'rank-bronze';
  return 'rank-standard';
}

function rankLabel(rank: number): string {
  if (rank === 1) return '领跑全场';
  if (rank <= 3) return '领奖台席位';
  if (rank <= 8) return '冲刺区';
  return '追赶区';
}
</script>

<style scoped>
.leaderboard-page {
  display: grid;
  gap: 1.25rem;
  color: #fff7e6;
}

.leaderboard-hero {
  display: grid;
  gap: 1.5rem;
  align-items: end;
  padding: clamp(1.25rem, 3vw, 2.25rem);
  border: 1px solid rgba(255, 215, 0, 0.18);
  border-radius: 1.5rem;
  background:
    linear-gradient(120deg, rgba(255, 215, 0, 0.13), transparent 34%),
    linear-gradient(145deg, rgba(193, 18, 31, 0.30), transparent 48%),
    #0f0f0f;
  box-shadow: 0 24px 70px rgba(0, 0, 0, 0.36);
}

@media (min-width: 880px) {
  .leaderboard-hero {
    grid-template-columns: minmax(0, 1fr) auto;
  }
}

.eyebrow,
.panel-heading span {
  margin: 0;
  color: #ffd700;
  font-family: var(--font-display);
  font-size: 0.78rem;
  font-weight: 800;
  letter-spacing: 0.22em;
}

.leaderboard-hero h1 {
  margin: 0.45rem 0 0;
  color: #fff7e6;
  font-family: var(--font-display);
  font-size: clamp(3rem, 8vw, 6.8rem);
  font-weight: 900;
  line-height: 0.95;
}

.hero-copy {
  max-width: 42rem;
  margin: 1rem 0 0;
  color: #cdbfb4;
  line-height: 1.75;
}

.refresh-console {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 0.85rem;
  align-items: center;
  min-width: min(100%, 24rem);
  padding: 0.85rem;
  border: 1px solid rgba(255, 215, 0, 0.18);
  border-radius: 1rem;
  background: rgba(8, 8, 8, 0.72);
}

.refresh-console.is-flashing {
  box-shadow: 0 0 0 1px rgba(255, 215, 0, 0.26), 0 0 36px rgba(255, 51, 78, 0.22);
}

.live-dot {
  width: 0.72rem;
  height: 0.72rem;
  border-radius: 999px;
  background: #22c55e;
  box-shadow: 0 0 0 6px rgba(34, 197, 94, 0.13), 0 0 20px rgba(34, 197, 94, 0.55);
}

.refresh-console strong,
.refresh-console small {
  display: block;
}

.refresh-console strong {
  font-weight: 900;
}

.refresh-console small {
  margin-top: 0.12rem;
  color: #a9998d;
  font-family: var(--font-mono);
  font-size: 0.76rem;
}

.leaderboard-grid {
  display: grid;
  gap: 1.25rem;
}

@media (min-width: 1080px) {
  .leaderboard-grid {
    grid-template-columns: minmax(0, 1.04fr) minmax(22rem, 0.7fr);
    align-items: stretch;
  }
}

.rank-panel,
.history-panel {
  min-width: 0;
  border: 1px solid rgba(255, 215, 0, 0.14);
  border-radius: 1.35rem;
  background: #121011;
  box-shadow: 0 20px 62px rgba(0, 0, 0, 0.28);
}

.rank-panel {
  padding: clamp(1rem, 2vw, 1.35rem);
}

.history-panel {
  display: grid;
  grid-template-rows: auto auto minmax(18rem, 1fr);
  gap: 1rem;
  padding: clamp(1rem, 2vw, 1.35rem);
}

.panel-heading {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  align-items: center;
  margin-bottom: 1rem;
}

.panel-heading strong {
  color: #a9998d;
  font-family: var(--font-mono);
  font-size: 0.78rem;
  text-transform: uppercase;
}

.rank-list {
  display: grid;
  gap: 0.72rem;
}

.rank-item {
  display: grid;
  grid-template-columns: 4.5rem minmax(0, 1fr) auto;
  gap: 1rem;
  align-items: center;
  min-height: 5.25rem;
  padding: 0.85rem 1rem;
  border: 1px solid rgba(255, 247, 230, 0.10);
  border-radius: 1rem;
  background: #181416;
}

.rank-item.rank-gold {
  border-color: rgba(255, 215, 0, 0.42);
  background:
    linear-gradient(95deg, rgba(255, 215, 0, 0.20), transparent 38%),
    #1d1712;
}

.rank-item.rank-silver {
  border-color: rgba(225, 230, 235, 0.28);
  background:
    linear-gradient(95deg, rgba(190, 198, 210, 0.16), transparent 38%),
    #17181d;
}

.rank-item.rank-bronze {
  border-color: rgba(255, 140, 42, 0.36);
  background:
    linear-gradient(95deg, rgba(255, 140, 42, 0.17), transparent 38%),
    #1b1411;
}

.rank-item.is-you {
  box-shadow: 0 0 0 2px rgba(77, 201, 240, 0.5), 0 0 20px rgba(77, 201, 240, 0.15);
  border-color: rgba(77, 201, 240, 0.5);
}

.player-meta .badge-you {
  display: inline-block;
  margin-left: 0.35rem;
  padding: 0.12rem 0.45rem;
  border-radius: 999px;
  background: #4cc9f0;
  color: #000;
  font-size: 0.65rem;
  font-weight: 900;
  vertical-align: middle;
}

.player-meta .badge-real {
  display: inline-block;
  margin-left: 0.35rem;
  padding: 0.12rem 0.45rem;
  border-radius: 999px;
  background: #22c55e;
  color: #000;
  font-size: 0.62rem;
  font-weight: 800;
  vertical-align: middle;
}

.rank-badge {
  display: grid;
  place-items: center;
  height: 3.35rem;
  border-radius: 0.82rem;
  background: #0f0f0f;
  color: #ffd700;
  font-family: var(--font-mono);
  font-size: 1rem;
  font-weight: 900;
  box-shadow: inset 0 0 0 1px rgba(255, 215, 0, 0.18);
}

.player-meta {
  min-width: 0;
}

.player-meta strong,
.score-block strong {
  display: block;
  color: #fff7e6;
  font-family: var(--font-display);
  font-size: 1.25rem;
  font-weight: 900;
}

.player-meta strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.player-meta small {
  display: flex;
  gap: 0.45rem;
  align-items: center;
  margin-top: 0.22rem;
  color: #a9998d;
}

.trend.up {
  color: #22c55e;
}

.trend.down {
  color: #ff334e;
}

.trend.stable {
  color: #ffd700;
}

.score-block {
  text-align: right;
}

.score-block strong {
  font-family: var(--font-mono);
  font-size: clamp(1.35rem, 3vw, 1.9rem);
}

.score-block small {
  display: block;
  margin-top: 0.16rem;
  font-family: var(--font-mono);
  font-weight: 900;
}

.score-block small.positive {
  color: #22c55e;
}

.score-block small.negative {
  color: #ff334e;
}

.chart-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 0.55rem;
}

.chart-legend span {
  display: inline-flex;
  gap: 0.38rem;
  align-items: center;
  border: 1px solid rgba(255, 247, 230, 0.10);
  border-radius: 999px;
  padding: 0.35rem 0.58rem;
  color: #cdbfb4;
  font-size: 0.76rem;
  font-weight: 800;
}

.chart-legend i {
  width: 0.55rem;
  height: 0.55rem;
  border-radius: 999px;
}

.history-chart {
  width: 100%;
  min-height: 18rem;
}

@media (max-width: 640px) {
  .rank-item {
    grid-template-columns: 3.6rem minmax(0, 1fr);
  }

  .score-block {
    grid-column: 2;
    text-align: left;
  }
}
</style>
