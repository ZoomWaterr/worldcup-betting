<template>
  <span class="inline-flex min-w-0 items-center gap-2">
    <img
      v-if="flagImgUrl"
      :src="flagImgUrl"
      :alt="displayName"
      class="h-5 w-7 shrink-0 rounded-[3px] object-cover shadow-sm ring-1 ring-ink-900/10"
      loading="lazy"
      decoding="async"
    >
    <span class="truncate font-semibold text-ink-900">{{ displayName }}</span>
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { getChineseName, getFlagUrl } from '../utils/flagEmoji';

const props = defineProps<{
  name: string;
  compact?: boolean;
}>();

const flagImgUrl = computed(() => getFlagUrl(props.name));

const displayName = computed(() => {
  if (props.compact) return props.name;
  return getChineseName(props.name);
});
</script>
