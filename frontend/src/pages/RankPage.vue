<template>
  <section class="grid gap-6">
    <div class="max-w-4xl">
      <div>
        <p class="font-display text-xs font-extrabold uppercase tracking-[0.24em] text-pitch-700">Live Leaderboard</p>
        <h1 class="mt-3 font-display text-5xl font-extrabold leading-[0.96] tracking-tight text-ink-900 md:text-7xl">
          积分荣耀榜
        </h1>
        <p class="mt-5 max-w-2xl text-base leading-7 text-ink-700">
          SSE 实时推送积分变化，GSAP 数字滚动用于突出下注收益和排名变化。
        </p>
      </div>
    </div>

    <Leaderboard />
  </section>
</template>

<script setup lang="ts">
import Leaderboard from '../components/Leaderboard.vue';
</script>
