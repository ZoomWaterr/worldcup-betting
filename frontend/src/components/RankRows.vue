<template>
  <div class="rank-rows">
    <div v-for="item in items" :key="`${item.rank}-${item.userId || item.username}`" class="rank-row" :class="{ mine: currentUserId && String(item.userId) === String(currentUserId) }">
      <span class="rank-num">#{{ item.rank }}</span>
      <span class="rank-name">{{ item.username }}</span>
      <strong>{{ item.points }} pts</strong>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { RankItem } from '../types';

defineProps<{
  items: RankItem[];
  currentUserId?: string | number;
}>();
</script>
