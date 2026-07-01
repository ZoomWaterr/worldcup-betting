<template>
  <div v-if="matchesQuery.isError.value" class="sticky top-16 z-20 mb-5 flex items-center gap-3 rounded-2xl border border-cup-500/25 bg-cup-300/20 px-4 py-3 text-sm text-ink-700 backdrop-blur">
    <span class="h-2 w-2 rounded-full bg-cup-500"></span>
    <span class="flex-1">接口降级中，当前展示示例数据。</span>
    <button class="rounded-full bg-white/65 px-3 py-1.5 text-xs font-bold text-cup-500 transition hover:bg-white" @click="matchesQuery.refetch()">重试</button>
  </div>

  <section class="grid gap-6">
    <div class="grid gap-6 lg:grid-cols-[minmax(0,1.05fr)_minmax(22rem,0.65fr)] lg:items-end">
      <div>
        <p class="font-display text-xs font-extrabold uppercase tracking-[0.24em] text-pitch-700">Prediction Arena</p>
        <h1 class="mt-3 max-w-3xl font-display text-5xl font-extrabold leading-[0.96] tracking-tight text-ink-900 md:text-7xl">
          世界杯预测竞技场
        </h1>
        <p class="mt-5 max-w-2xl text-base leading-7 text-ink-700">
          用 ELO 胜率、实时比分和个人积分做赛前判断。
        </p>
      </div>

      <div class="grid grid-cols-3 gap-3">
        <div class="arena-panel rounded-2xl p-4">
          <span class="text-xs font-bold uppercase tracking-[0.16em] text-ink-500">可下注</span>
          <strong class="mt-3 block font-display text-4xl font-extrabold text-pitch-900">{{ openMatches.length }}</strong>
        </div>
        <div class="arena-panel rounded-2xl p-4">
          <span class="text-xs font-bold uppercase tracking-[0.16em] text-ink-500">总赛事</span>
          <strong class="mt-3 block font-display text-4xl font-extrabold text-pitch-900">{{ matches.length }}</strong>
        </div>
        <div class="arena-panel rounded-2xl p-4">
          <span class="text-xs font-bold uppercase tracking-[0.16em] text-ink-500">状态</span>
          <strong class="mt-3 block font-display text-2xl font-extrabold uppercase" :class="matchesQuery.isError.value ? 'text-cup-500' : 'text-pitch-700'">{{ statusText }}</strong>
        </div>
      </div>
    </div>

    <div v-if="featured" class="arena-surface overflow-hidden rounded-[2rem] p-5 md:p-7">
      <div class="mb-5 flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="font-display text-xs font-extrabold uppercase tracking-[0.22em] text-pitch-700">Featured Match</p>
          <h2 class="mt-2 font-display text-3xl font-extrabold tracking-tight text-ink-900 md:text-4xl">{{ featured.teamA }} vs {{ featured.teamB }}</h2>
        </div>
        <span class="rounded-full bg-pitch-700 px-4 py-2 text-sm font-bold text-paper-50">赛前决策卡</span>
      </div>
      <MatchCard :match="featured" :match-index="'FEATURED'" :pending="betMutation.isPending.value" @bet="submitBet" />
    </div>

    <p v-if="message" class="rounded-2xl border border-pitch-700/15 bg-white/70 px-4 py-3 text-sm font-semibold text-pitch-700">{{ message }}</p>

    <div class="grid gap-4 xl:grid-cols-2">
      <MatchCard
        v-for="(match, index) in secondaryMatches"
        :key="String(match.id)"
        :match="match"
        :match-index="index + 1"
        :pending="betMutation.isPending.value"
        @bet="submitBet"
      />
    </div>

    <section class="arena-surface rounded-[2rem] p-5 md:p-7">
      <div class="mb-5 flex items-end justify-between gap-4">
        <div>
          <span class="font-display text-xs font-extrabold uppercase tracking-[0.22em] text-pitch-700">My Bets</span>
          <strong class="mt-1 block font-display text-2xl font-extrabold text-ink-900">{{ currentUser ? currentUser.username : '未登录' }}</strong>
        </div>
      </div>

      <StateBlock
        v-if="!currentUser"
        title="登录后显示下注记录"
        message="你仍然可以浏览赛程和胜率；下注时会跳转到登录页。"
      />
      <div v-else-if="historyQuery.isError.value" class="text-sm text-ink-500">下注记录暂时无法加载。</div>
      <div v-else class="grid gap-3">
        <div v-for="record in history" :key="`${record.matchId}-${record.betOn}-${record.amount}`" class="grid grid-cols-[1fr_auto_auto] items-center gap-4 rounded-2xl border border-pitch-900/10 bg-white/60 px-4 py-3">
          <span class="font-mono text-sm text-ink-500">Match #{{ record.matchId }}</span>
          <strong class="font-mono text-sm text-pitch-700">{{ record.amount }} pts</strong>
          <small class="font-mono text-xs text-cup-500">{{ record.reward || 0 }} reward</small>
        </div>
        <StateBlock v-if="!history.length" title="暂无记录" message="完成第一笔下注后会出现在这里。" />
      </div>
    </section>
  </section>
</template>

<script setup lang="ts">
import { useMutation, useQuery } from '@tanstack/vue-query';
import { computed, onMounted, onBeforeUnmount, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getCurrentUser, getUserHistory, listMatches, placeBet } from '../api/client';
import { subscribeLive } from '../api/live';
import MatchCard from '../components/MatchCard.vue';
import StateBlock from '../components/StateBlock.vue';
import { fallbackMatches } from '../data/fallback';
import type { MatchItem } from '../types';

const router = useRouter();
const message = ref('');
const currentUser = ref(getCurrentUser());

const matchesQuery = useQuery({ queryKey: ['matches'], queryFn: listMatches, retry: false });
const matches = computed(() => matchesQuery.data.value?.length ? matchesQuery.data.value : fallbackMatches);
const openMatches = computed(() => matches.value.filter((match: MatchItem) => Number(match.status ?? 0) === 0));
const featured = computed(() => openMatches.value[0] || matches.value[0]);
const secondaryMatches = computed(() => matches.value.filter((match: MatchItem) => match.id !== featured.value?.id));

// [改造三] 状态文案 + 动态颜色
const statusText = computed(() => {
  if (matchesQuery.isError.value) return 'fallback';
  if (matchesQuery.isPending.value) return 'loading';
  return 'online';
});

const historyQuery = useQuery({
  queryKey: ['bet-history', currentUser.value?.id],
  queryFn: getUserHistory,
  enabled: computed(() => Boolean(currentUser.value)),
  retry: false
});
const history = computed(() => historyQuery.data.value || []);

const betMutation = useMutation({
  mutationFn: (payload: { matchId: string | number; betOn: number; amount: number }) => placeBet(payload.matchId, payload.betOn, payload.amount),
  onSuccess: () => {
    message.value = '下注成功';
    historyQuery.refetch();
  },
  onError: (error: unknown) => {
    message.value = error instanceof Error ? error.message : '下注失败';
  }
});

function submitBet(payload: { matchId: string | number; betOn: number; amount: number }) {
  if (!currentUser.value) {
    router.push('/login');
    return;
  }
  betMutation.mutate(payload);
}

// SSE live订阅 — 赛事数据变化时自动刷新
let unsubLive: (() => void) | undefined;
onMounted(() => {
  unsubLive = subscribeLive((event) => {
    if (event.type === 'MATCH_UPDATED' || event.type === 'BET_PLACED') {
      matchesQuery.refetch();
      historyQuery.refetch();
    }
  });
});
onBeforeUnmount(() => {
  unsubLive?.();
});
</script>
