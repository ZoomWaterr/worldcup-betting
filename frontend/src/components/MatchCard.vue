<template>
  <article class="rounded-[1.75rem] border border-pitch-900/10 bg-white/72 p-5 shadow-[0_14px_42px_rgba(31,98,52,0.08)] transition hover:-translate-y-0.5 hover:shadow-lift md:p-6">
    <div class="flex items-center justify-between gap-4">
      <span class="font-mono text-xs uppercase tracking-[0.16em] text-ink-500">{{ meta }}</span>
      <span class="inline-flex items-center gap-2 rounded-full px-3 py-1 text-xs font-bold" :class="open ? 'bg-pitch-100 text-pitch-700' : 'bg-ink-900/5 text-ink-500'">
        <span v-if="open" class="h-2 w-2 rounded-full bg-pitch-500"></span>
        {{ statusLabel }}
      </span>
    </div>

    <div class="mt-6 grid items-center gap-4 md:grid-cols-[minmax(0,1fr)_220px_minmax(0,1fr)]">
      <div class="flex min-w-0 items-center gap-3 md:justify-end md:text-right">
        <img v-if="homeFlag" :src="homeFlag" :alt="match.teamA" class="h-9 w-12 shrink-0 rounded-md object-cover shadow-sm ring-1 ring-ink-900/10" />
        <span class="truncate font-display text-2xl font-extrabold tracking-tight text-ink-900">{{ homeDisplayName }}</span>
      </div>

      <div class="rounded-2xl border border-pitch-900/10 bg-pitch-50/70 p-4">
        <div class="mb-3 flex items-center justify-between font-mono text-xs font-bold text-ink-500">
          <span>{{ homeWinRate }}%</span>
          <span>VS</span>
          <span>{{ awayWinRate }}%</span>
        </div>
        <div class="flex h-3 overflow-hidden rounded-full bg-white ring-1 ring-pitch-900/10">
          <div class="bg-pitch-600 transition-[width] duration-700" :style="{ width: homeWinRate + '%' }"></div>
          <div class="bg-cup-300 transition-[width] duration-700" :style="{ width: drawRate + '%' }"></div>
          <div class="bg-sky-700 transition-[width] duration-700" :style="{ width: awayWinRate + '%' }"></div>
        </div>
        <div class="mt-3 grid grid-cols-3 gap-2 text-center font-mono text-[11px] text-ink-500">
          <span>主胜</span>
          <span>平局 {{ drawRate }}%</span>
          <span>客胜</span>
        </div>
      </div>

      <div class="flex min-w-0 items-center gap-3">
        <span class="truncate font-display text-2xl font-extrabold tracking-tight text-ink-900">{{ awayDisplayName }}</span>
        <img v-if="awayFlag" :src="awayFlag" :alt="match.teamB" class="h-9 w-12 shrink-0 rounded-md object-cover shadow-sm ring-1 ring-ink-900/10" />
      </div>
    </div>

    <div class="mt-6 grid gap-3 border-t border-pitch-900/10 pt-5 md:grid-cols-[1fr_92px_auto] md:items-center">
      <div class="grid grid-cols-3 gap-2">
      <button
        v-for="opt in betOptions"
        :key="opt.key"
        type="button"
        class="rounded-full border px-4 py-2 text-sm font-bold transition active:translate-y-px"
        :class="selectedOption === opt.key ? 'border-pitch-700 bg-pitch-700 text-paper-50 shadow-[0_10px_24px_rgba(31,98,52,0.18)]' : 'border-pitch-900/10 bg-white/75 text-ink-700 hover:border-pitch-700/30 hover:bg-pitch-50'"
        :disabled="!open"
        @click="selectedOption = opt.key"
      >{{ opt.label }}</button>
      </div>

      <input
        class="w-full rounded-full border border-pitch-900/10 bg-white/80 px-4 py-2 text-center font-mono text-sm font-bold text-ink-900 outline-none transition focus:border-pitch-700/40 focus:ring-4 focus:ring-pitch-700/10"
        type="number"
        v-model.number="betAmount"
        :disabled="!open"
        placeholder="积分"
        min="1"
      />

      <button class="rounded-full bg-cup-500 px-6 py-2.5 text-sm font-extrabold text-ink-900 shadow-[0_10px_28px_rgba(201,151,43,0.22)] transition hover:bg-cup-300 active:translate-y-px disabled:opacity-45" type="button" :disabled="!open || pending" @click="submit">
        {{ pending ? '提交中' : '下注' }}
      </button>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import type { MatchItem } from '../types';
import { toNumber } from '../utils/format';
import { getFlagUrl, getChineseName } from '../utils/flagEmoji';

const props = defineProps<{ match: MatchItem; pending?: boolean }>();
const emit = defineEmits<{ bet: [payload: { matchId: string | number; betOn: number; amount: number }] }>();

const selectedOption = ref(1);
const betAmount = ref(10);
const open = computed(() => Number(props.match.status ?? 0) === 0);

const betOptions = [
  { key: 1, label: '主胜' },
  { key: 0, label: '平局' },
  { key: 2, label: '客胜' },
];

const meta = computed(() => props.match.venue || props.match.matchTime || `Match #${props.match.id}`);
const statusLabel = computed(() => (open.value ? '可下注' : '已截止'));
const dotClass = computed(() => (open.value ? 'gold' : ''));
const statusClass = computed(() => ({ open: open.value, closed: !open.value }));

const homeDisplayName = computed(() => getChineseName(props.match.teamA));
const awayDisplayName = computed(() => getChineseName(props.match.teamB));
const homeFlag = computed(() => getFlagUrl(props.match.teamA));
const awayFlag = computed(() => getFlagUrl(props.match.teamB));

const homeWinRate = computed(() => {
  const aiA = toNumber(props.match.aiPredictA, NaN);
  const aiB = toNumber(props.match.aiPredictB, NaN);
  if (!isNaN(aiA) && !isNaN(aiB)) {
    const t = aiA + aiB;
    if (t > 0) return Math.round((aiA / t) * 100);
  }
  const eloHome = toNumber(props.match.eloA, 1800);
  const eloAway = toNumber(props.match.eloB, 1800);
  return Math.round((1 / (1 + Math.pow(10, (eloAway - eloHome) / 400))) * 75);
});
const awayWinRate = computed(() => 75 - homeWinRate.value);
const drawRate = computed(() => Math.max(0, 100 - homeWinRate.value - awayWinRate.value));

function submit() {
  if (!open.value) return;
  emit('bet', {
    matchId: props.match.id,
    betOn: selectedOption.value,
    amount: Math.max(1, Math.trunc(Number(betAmount.value) || 1))
  });
}
</script>
