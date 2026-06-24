<template>
  <article class="match-ticket">
    <div class="ticket-top">
      <span>{{ meta }}</span>
      <strong>{{ open ? '可下注' : '已截止' }}</strong>
    </div>

    <div class="ticket-teams">
      <TeamFlag :name="match.teamA" />
      <span class="vs-pill">VS</span>
      <TeamFlag :name="match.teamB" />
    </div>

    <div class="prob-stack" aria-label="胜平负概率">
      <span class="prob-home" :style="{ flex: homePercent }"></span>
      <span class="prob-draw" :style="{ flex: drawPercent }"></span>
      <span class="prob-away" :style="{ flex: awayPercent }"></span>
    </div>

    <div class="bet-controls">
      <button type="button" :class="{ active: selected === 1 }" :disabled="!open" @click="selected = 1">主胜</button>
      <button type="button" :class="{ active: selected === 0 }" :disabled="!open" @click="selected = 0">平局</button>
      <button type="button" :class="{ active: selected === 2 }" :disabled="!open" @click="selected = 2">客胜</button>
      <input v-model.number="amount" :disabled="!open" min="1" type="number" aria-label="投注积分">
      <button class="primary-action" type="button" :disabled="!open || pending" @click="submit">
        {{ pending ? '提交中' : '下注' }}
      </button>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import type { MatchItem } from '../types';
import { toNumber } from '../utils/format';
import TeamFlag from './TeamFlag.vue';

const props = defineProps<{
  match: MatchItem;
  pending?: boolean;
}>();

const emit = defineEmits<{
  bet: [payload: { matchId: string | number; betOn: number; amount: number }];
}>();

const selected = ref(1);
const amount = ref(10);
const open = computed(() => Number(props.match.status ?? 0) === 0);
const meta = computed(() => props.match.venue || props.match.matchTime || `Match #${props.match.id}`);
const home = computed(() => Math.round(toNumber(props.match.aiPredictA, 0.45) * 100));
const away = computed(() => Math.round(toNumber(props.match.aiPredictB, 0.35) * 100));
const draw = computed(() => Math.max(5, 100 - home.value - away.value));
const homePercent = computed(() => Math.max(1, home.value));
const awayPercent = computed(() => Math.max(1, away.value));
const drawPercent = computed(() => Math.max(1, draw.value));

function submit() {
  if (!open.value) return;
  emit('bet', {
    matchId: props.match.id,
    betOn: selected.value,
    amount: Math.max(1, Math.trunc(Number(amount.value) || 1))
  });
}
</script>
