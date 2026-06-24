<template>
  <section class="arena-surface rounded-[2rem] p-5 md:p-7">
    <div class="mb-5 flex flex-wrap items-end justify-between gap-4">
      <div>
        <span class="font-display text-xs font-extrabold uppercase tracking-[0.22em] text-pitch-700">Leaderboard</span>
        <strong class="mt-1 block font-display text-3xl font-extrabold tracking-tight text-ink-900">实时推送</strong>
      </div>
      <button class="rounded-full border border-pitch-700/20 bg-white/70 px-4 py-2 text-sm font-bold text-pitch-700 transition hover:bg-pitch-100 active:translate-y-px disabled:opacity-45" type="button" :disabled="leaderboardQuery.isFetching.value" @click="leaderboardQuery.refetch()">
        {{ leaderboardQuery.isFetching.value ? '同步中' : '手动刷新' }}
      </button>
    </div>

    <StateBlock
      v-if="leaderboardQuery.isError.value"
      tone="warn"
      kicker="Fallback"
      title="排行榜接口暂不可用"
      message="当前显示本地动效样例；后端恢复后会自动使用 /user/rank 的真实数据。"
      action-label="重试"
      @action="leaderboardQuery.refetch"
    />

    <TransitionGroup name="leaderboard-flip" tag="div" class="relative grid gap-3">
      <article
        v-for="item in leaderboardItems"
        :key="item.username"
        class="grid grid-cols-[72px_1fr_auto] items-center gap-4 rounded-[1.35rem] border px-4 py-4 transition"
        :class="[
          item.rank <= 3 ? 'border-cup-500/28 bg-cup-300/18 shadow-[0_10px_30px_rgba(201,151,43,0.10)]' : 'border-pitch-900/10 bg-white/66',
          item.username === currentUsername ? 'ring-2 ring-pitch-700/20' : ''
        ]"
      >
        <div class="flex h-12 w-12 items-center justify-center rounded-2xl font-mono text-sm font-bold" :class="item.rank <= 3 ? 'bg-cup-500 text-ink-900' : 'bg-pitch-100 text-pitch-700'">
          #{{ item.rank }}
        </div>

        <div class="min-w-0">
          <strong class="block truncate font-display text-xl font-extrabold text-ink-900">{{ item.username }}</strong>
          <small class="text-sm text-ink-500">{{ item.username === currentUsername ? '当前登录用户' : rankLabel(item.rank) }}</small>
        </div>

        <div class="text-right">
          <AnimatedScore :value="item.score" />
          <small class="block font-mono text-xs uppercase tracking-[0.16em] text-ink-500">score</small>
        </div>
      </article>
    </TransitionGroup>
  </section>
</template>

<script setup lang="ts">
import { useQuery } from '@tanstack/vue-query';
import gsap from 'gsap';
import { computed, defineComponent, h, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { getLeaderboard } from '../api/client';
import { subscribeLive } from '../api/live';
import { fallbackLeaderboard } from '../data/fallback';
import type { LeaderboardItem } from '../types';
import StateBlock from './StateBlock.vue';

const currentUsername = computed(() => {
  try {
    const raw = localStorage.getItem('wc_user');
    if (raw) return JSON.parse(raw).username || 'user_france';
  } catch {}
  return 'user_france';
});

const leaderboardQuery = useQuery({
  queryKey: ['leaderboard'],
  queryFn: getLeaderboard,
  refetchInterval: 5000,
  retry: false
});

const currentUserFallback: LeaderboardItem = { rank: 9, username: currentUsername.value, score: 996 };

const leaderboardItems = computed(() => {
  const source = leaderboardQuery.data.value?.length ? leaderboardQuery.data.value : fallbackLeaderboard;
  const normalized: LeaderboardItem[] = source.map((item) => {
    const next: LeaderboardItem = {
      rank: Number(item.rank),
      username: item.username,
      score: Number(item.score ?? 0)
    };
    if (item.userId !== undefined) {
      next.userId = item.userId;
    }
    return next;
  });

  if (!normalized.some((item) => item.username === currentUsername.value)) {
    normalized.push(currentUserFallback);
  }

  return normalized
    .sort((a, b) => a.rank - b.rank)
    .slice(0, 12);
});

function rankLabel(rank: number): string {
  if (rank <= 3) return '领奖台席位';
  if (rank <= 8) return '晋级区';
  return '追赶区';
}

const AnimatedScore = defineComponent({
  name: 'AnimatedScore',
  props: {
    value: {
      type: Number,
      required: true
    }
  },
  setup(props) {
    const displayValue = ref(props.value);

    watch(
      () => props.value,
      (nextValue, oldValue) => {
        const state = { value: Number(oldValue ?? nextValue) };
        gsap.to(state, {
          value: nextValue,
          duration: 1.45,
          ease: 'expo.out',
          onUpdate: () => {
            displayValue.value = Math.round(state.value);
          }
        });
      }
    );

    return () => h('span', { class: 'score-number block text-2xl font-extrabold text-pitch-900' }, displayValue.value.toLocaleString('en-US'));
  }
});

// SSE live — 积分变动时自动刷新排行
let unsubLive: (() => void) | undefined;
onMounted(() => {
  unsubLive = subscribeLive((event) => {
    if (event.type === 'BET_PLACED' || event.type === 'MATCH_UPDATED') {
      leaderboardQuery.refetch();
    }
  });
});
onBeforeUnmount(() => {
  unsubLive?.();
});
</script>
