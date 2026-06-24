<template>
  <div class="inline-flex rounded-full border border-pitch-900/10 bg-white/60 p-1" role="tablist">
    <button
      v-for="option in options"
      :key="option.value"
      type="button"
      class="rounded-full px-5 py-2 text-sm font-bold transition active:translate-y-px"
      :class="option.value === modelValue ? 'bg-pitch-700 text-paper-50 shadow-[0_8px_22px_rgba(31,98,52,0.22)]' : 'text-ink-600 hover:bg-pitch-100 hover:text-pitch-900'"
      @click="$emit('update:modelValue', option.value)"
    >
      {{ option.label }}
    </button>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  modelValue: string;
  options: Array<{ label: string; value: string }>;
}>();

defineEmits<{
  'update:modelValue': [value: string];
}>();
</script>
