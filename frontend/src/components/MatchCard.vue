<template>
  <article class="rounded-[1.75rem] p-5 shadow-[0_18px_52px_rgba(0,0,0,0.28)] transition hover:-translate-y-0.5 hover:shadow-lift md:p-6 relative"
    :class="open ? '' : 'ended-card'"
  >
    <div class="flex items-center justify-between gap-4">
      <span class="match-meta">MATCH #{{ matchIndex ?? match.id }}</span>
      <span class="inline-flex items-center gap-2 rounded-full px-3 py-1 text-xs font-bold status-label"
        :class="open ? 'status-open' : 'status-ended'"
      >
        <span v-if="open" class="status-dot"></span>
        <span v-if="!open && match.scoreA != null" class="score-result">{{ match.scoreA }} : {{ match.scoreB }}</span>
        {{ statusLabel }}
      </span>
    </div>

    <div class="mt-6 grid items-center gap-4 md:grid-cols-[minmax(0,1fr)_220px_minmax(0,1fr)]">
      <div class="flex min-w-0 items-center gap-3 md:justify-end md:text-right">
        <img v-if="homeFlag" :src="homeFlag" :alt="match.teamA" class="team-flag" />
        <span class="truncate font-display text-[22px] font-semibold tracking-[0.01em] text-white">{{ homeDisplayName }}</span>
      </div>

      <div class="rounded-2xl border border-cup-500/14 bg-[rgba(255,255,255,0.04)] p-4">
        <div class="mb-3 flex items-center justify-between">
          <span class="rate-num">{{ homeWinRate }}%</span>
          <span class="vs-text">VS</span>
          <span class="rate-num">{{ awayWinRate }}%</span>
        </div>
        <div class="elo-bar">
          <div class="elo-home" :style="{ width: homeWinRate + '%' }"></div>
          <div class="elo-draw" :style="{ width: drawRate + '%' }"></div>
          <div class="elo-away" :style="{ width: awayWinRate + '%' }"></div>
        </div>
        <div class="mt-3 grid grid-cols-3 gap-2 text-center text-[11px] font-bold">
          <span class="text-[#c1121f] font-bold">主胜</span>
          <span class="text-[#ffd700] font-bold">平局 {{ drawRate }}%</span>
          <span class="text-[#0a57a8] font-bold">客胜</span>
        </div>
      </div>

      <div class="flex min-w-0 items-center gap-3">
        <span class="truncate font-display text-[22px] font-semibold tracking-[0.01em] text-white">{{ awayDisplayName }}</span>
        <img v-if="awayFlag" :src="awayFlag" :alt="match.teamB" class="team-flag" />
      </div>
    </div>

    <div class="mt-6 grid gap-3 border-t border-pitch-900/10 pt-5 md:grid-cols-[1fr_92px_auto] md:items-center">
      <div class="grid grid-cols-3 gap-2">
        <button
          v-for="opt in betOptions"
          :key="opt.key"
          type="button"
          class="rounded-full border px-4 py-2 text-sm transition active:translate-y-px bet-btn"
          :class="optionClass(opt)"
          :disabled="!open"
          @click="selectedOption = opt.key"
        >{{ opt.label }}</button>
      </div>

      <input
        class="bet-input"
        type="number"
        v-model.number="betAmount"
        :disabled="!open"
        placeholder="积分"
        min="1"
      />

      <button class="rounded-full bg-gold px-6 py-2.5 text-[15px] font-extrabold text-black shadow-[0_10px_28px_rgba(255,215,0,0.24)] transition hover:bg-[#ffe033] hover:scale-104 active:translate-y-px disabled:opacity-45" type="button" :disabled="!open || pending" @click="submit">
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

const props = defineProps<{ match: MatchItem; pending?: boolean; matchIndex?: number | string }>();
const emit = defineEmits<{ bet: [payload: { matchId: string | number; betOn: number; amount: number }] }>();

const selectedOption = ref(1);
const betAmount = ref(10);
const open = computed(() => Number(props.match.status ?? 0) === 0);

const betOptions = [
  { key: 1, label: '主胜', tone: 'home' },
  { key: 0, label: '平局', tone: 'draw' },
  { key: 2, label: '客胜', tone: 'away' },
];

const meta = computed(() => props.match.venue || props.match.matchTime || `Match #${props.match.id}`);
const statusLabel = computed(() => (open.value ? '可下注' : '已结束'));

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

/* 按钮全部统一金色系 */
function optionClass(opt: { key: number; tone: string }) {
  const selected = selectedOption.value === opt.key;
  return selected
    ? 'border-gold bg-gold text-black font-semibold'
    : 'border-white/12 bg-white/5 text-white/55 hover:bg-gold/8 hover:border-gold/35 hover:text-gold';
}

function submit() {
  if (!open.value) return;
  emit('bet', {
    matchId: props.match.id,
    betOn: selectedOption.value,
    amount: Math.max(1, Math.trunc(Number(betAmount.value) || 1))
  });
}
</script>

<style scoped>
/* ── 卡片背景层次 ── */
article {
  background: #181818;
  border: 1px solid rgba(255, 255, 255, 0.10);
}
.ended-card {
  /* 已结束卡片不做模糊，保持清晰可读 */
}

/* ── 顶部 MATCH 编号 ── */
.match-meta {
  font-family: 'Oswald', sans-serif;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: rgba(255, 255, 255, 0.25);
  text-transform: uppercase;
}

/* ── 状态标签 ── */
.status-label.status-open {
  background: rgba(255, 215, 0, 0.12);
  border: 1px solid rgba(255, 215, 0, 0.30);
  color: #ffd700;
}
.status-label.status-ended {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.30);
}
.score-result {
  font-family: 'Oswald', monospace;
  font-size: 12px;
  letter-spacing: 0.06em;
  color: #ffd700;
}
.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ffd700;
  animation: dotBreathe 2s ease-in-out infinite;
}
@keyframes dotBreathe {
  0%, 100% { box-shadow: 0 0 0 0 rgba(255, 215, 0, 0.35); }
  50% { box-shadow: 0 0 0 5px rgba(255, 215, 0, 0); }
}

/* ── 国旗 ── */
.team-flag {
  width: 36px;
  height: auto;
  border-radius: 3px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.5);
  object-fit: cover;
}

/* ── ELO 热度条 ── */
.elo-bar {
  height: 6px;
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.08);
  overflow: hidden;
  display: flex;
}
.elo-home {
  background: #c1121f;
  height: 100%;
  transition: width 0.5s;
}
.elo-draw {
  background: rgba(255, 215, 0, 0.55);
  height: 100%;
  transition: width 0.5s;
}
.elo-away {
  background: #0a57a8;
  height: 100%;
  transition: width 0.5s;
}
.rate-num {
  font-family: 'Oswald', sans-serif;
  font-size: 13px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.7);
}
.vs-text {
  color: rgba(255, 255, 255, 0.35);
  font-size: 11px;
  letter-spacing: 0.1em;
}

/* ── 投注按钮统一金色 ── */
.bet-btn {
  font-weight: 500;
}
.bg-gold {
  background: #ffd700;
}
.border-gold {
  border-color: #ffd700;
}
.border-white\/12 {
  border-color: rgba(255, 255, 255, 0.12);
}
.bg-white\/5 {
  background: rgba(255, 255, 255, 0.05);
}
.text-white\/55 {
  color: rgba(255, 255, 255, 0.55);
}
.text-gold {
  color: #ffd700;
}
.hover\:bg-gold\/8:hover {
  background: rgba(255, 215, 0, 0.08);
}
.hover\:border-gold\/35:hover {
  border-color: rgba(255, 215, 0, 0.35);
}
.hover\:text-gold:hover {
  color: #ffd700;
}
.hover\:scale-104:hover {
  transform: scale(1.04);
}

/* ── 积分输入框 ── */
.bet-input {
  width: 100%;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.06);
  padding: 10px 16px;
  text-align: center;
  font-family: 'Oswald', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: #ffffff;
  outline: none;
  transition: border-color 0.2s;
}
.bet-input:focus {
  border-color: rgba(255, 215, 0, 0.50);
}
</style>
