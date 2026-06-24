<template>
  <div
    class="rounded-2xl border p-5"
    :class="toneClass"
  >
    <p class="text-xs font-bold uppercase tracking-[0.18em]">{{ kicker }}</p>
    <h2 class="mt-2 font-display text-xl font-extrabold text-ink-900">{{ title }}</h2>
    <p class="mt-2 max-w-2xl text-sm leading-6 text-ink-700">{{ message }}</p>
    <button
      v-if="actionLabel"
      class="mt-4 rounded-full border border-pitch-700/20 bg-white/65 px-4 py-2 text-sm font-bold text-pitch-700 transition hover:bg-pitch-100 active:translate-y-px"
      type="button"
      @click="$emit('action')"
    >
      {{ actionLabel }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';

const props = defineProps<{
  kicker?: string;
  title: string;
  message: string;
  actionLabel?: string;
  tone?: 'neutral' | 'warn' | 'error';
}>();

const resolvedTone = props.tone || 'neutral';
const toneClass = computed(() => ({
  'border-pitch-700/12 bg-white/65 text-ink-500': resolvedTone === 'neutral',
  'border-cup-500/28 bg-cup-300/18 text-cup-500': resolvedTone === 'warn',
  'border-red-500/25 bg-red-50 text-red-700': resolvedTone === 'error'
}));

defineEmits<{
  action: [];
}>();
</script>
