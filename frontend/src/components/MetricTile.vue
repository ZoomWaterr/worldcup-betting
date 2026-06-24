<template>
  <section class="arena-panel rounded-2xl p-5">
    <span class="text-xs font-bold uppercase tracking-[0.18em] text-ink-500">{{ label }}</span>
    <strong class="mt-3 block font-display text-4xl font-extrabold leading-none text-pitch-900">{{ value }}</strong>
    <small v-if="note" class="mt-3 block text-sm text-ink-500">{{ note }}</small>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  label: string;
  value: string | number;
  note?: string;
}>();
</script>
