<template>
  <section class="grid gap-6">
    <div class="grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(22rem,0.62fr)] lg:items-end">
      <div>
        <p class="font-display text-xs font-extrabold uppercase tracking-[0.24em] text-pitch-700">World Cup Intelligence</p>
        <h1 class="mt-3 max-w-3xl font-display text-5xl font-extrabold leading-[0.96] tracking-tight text-ink-900 md:text-7xl">
          赛事情报室
        </h1>
        <p class="mt-5 max-w-2xl text-base leading-7 text-ink-700">
          小组积分、球队强度、ELO 与雷达图集中在一个页面，给竞猜页提供赛前判断依据。
        </p>
      </div>

      <div class="grid grid-cols-3 gap-3">
        <MetricTile label="小组" :value="overview.groups.value" />
        <MetricTile label="球队" :value="overview.teams.value" />
        <MetricTile label="赛程" :value="overview.fixtures.value" />
      </div>
    </div>

    <details class="arena-surface rounded-[1.5rem] p-5">
      <summary class="cursor-pointer font-display text-lg font-extrabold text-pitch-900">ELO 评分是什么？</summary>
      <div class="mt-4 grid gap-3 text-sm leading-7 text-ink-700 md:grid-cols-[1.2fr_0.8fr]">
        <p class="max-w-3xl">
          ELO 是一个衡量球队<strong>历史累积实力</strong>的评分系统。每场比赛后，胜方从负方"赢走"分数，差值越大说明实力差距越明显。
        </p>
        <ul class="grid gap-2 rounded-2xl bg-white/60 p-4 font-mono text-xs text-ink-700">
          <li><strong>2100+</strong> 世界顶级</li>
          <li><strong>1900–2099</strong> 争冠热门</li>
          <li><strong>1700–1899</strong> 淘汰赛级别</li>
          <li><strong>&lt; 1700</strong> 中下游</li>
        </ul>
        <p class="md:col-span-2">
          点击表格中的球队行，右侧雷达图会展示该队的<strong>进攻、防守、状态、ELO、积分势能</strong>五项指标。
          积分榜按积分排序，同分按 ELO 排。
        </p>
      </div>
    </details>

    <GroupData />
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useQuery } from '@tanstack/vue-query';
import { getWorldCupOverview } from '../api/client';
import GroupData from '../components/GroupData.vue';
import MetricTile from '../components/MetricTile.vue';

const overviewQuery = useQuery({
  queryKey: ['worldcup-overview'],
  queryFn: getWorldCupOverview,
  refetchInterval: 30000,
  retry: false
});

const overview = {
  groups: computed(() => overviewQuery.data.value?.groups ?? overviewQuery.data.value?.groupCount ?? 12),
  teams: computed(() => overviewQuery.data.value?.teams ?? overviewQuery.data.value?.teamCount ?? 48),
  fixtures: computed(() => overviewQuery.data.value?.fixtures ?? overviewQuery.data.value?.fixtureCount ?? 104),
};
</script>
