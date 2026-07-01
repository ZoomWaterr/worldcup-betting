<template>
  <section ref="sectionRef" class="arena-surface rounded-[2rem] p-5 md:p-7">
    <div class="mb-5 flex flex-wrap items-end justify-between gap-4">
      <div>
        <span class="font-display text-xs font-extrabold uppercase tracking-[0.22em] text-pitch-700">Group Intelligence</span>
        <strong class="mt-1 block font-display text-3xl font-extrabold tracking-tight text-ink-900">{{ activeGroup?.code || '--' }} 组 ELO 雷达</strong>
      </div>
      <button class="rounded-full border border-pitch-700/20 bg-white/70 px-4 py-2 text-sm font-bold text-pitch-700 transition hover:bg-pitch-100 active:translate-y-px disabled:opacity-45" type="button" :disabled="groupQuery.isFetching.value" @click="groupQuery.refetch()">
        {{ groupQuery.isFetching.value ? '同步中' : '刷新数据' }}
      </button>
    </div>

    <StateBlock
      v-if="groupQuery.isError.value"
      tone="warn"
      kicker="Fallback"
      title="小组接口暂不可用"
      message="当前显示本地样例；后端恢复后会自动使用 /worldcup/groups 的真实数据。"
      action-label="重试"
      @action="groupQuery.refetch"
    />

    <div class="mt-5 flex gap-2 overflow-x-auto pb-2" aria-label="小组切换">
      <button
        v-for="group in normalizedGroups"
        :key="group.code"
        type="button"
        class="shrink-0 rounded-full border px-4 py-2 text-sm font-bold transition active:translate-y-px"
        :class="group.code === activeGroupCode ? 'border-pitch-700 bg-pitch-700 text-paper-50 shadow-[0_8px_22px_rgba(31,98,52,0.20)]' : 'border-pitch-900/10 bg-white/65 text-ink-600 hover:bg-pitch-100 hover:text-pitch-900'"
        @click="activeGroupCode = group.code"
      >
        {{ group.code }}组
      </button>
    </div>

    <div class="mt-6 grid gap-5 xl:grid-cols-[minmax(0,1.25fr)_minmax(20rem,0.75fr)]">
      <div class="overflow-hidden rounded-[1.5rem] border border-pitch-900/10 bg-white/72">
        <table class="w-full border-collapse text-left text-sm">
          <thead class="bg-pitch-50 text-xs uppercase tracking-[0.12em] text-ink-500">
            <tr>
              <th class="px-4 py-3">#</th>
              <th class="px-4 py-3">球队</th>
              <th class="px-4 py-3">积分</th>
              <th class="px-4 py-3">场</th>
              <th class="px-4 py-3">胜</th>
              <th class="px-4 py-3">平</th>
              <th class="px-4 py-3">负</th>
              <th class="px-4 py-3">净胜</th>
              <th class="px-4 py-3">ELO</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(team, index) in activeTeams"
              :key="team.key"
              :ref="(el) => setRowRef(el, index)"
              class="cursor-pointer border-t border-pitch-900/8 transition hover:bg-pitch-50/80"
              :class="{ 'bg-cup-300/18': selectedTeam?.key === team.key }"
              @click="selectedTeam = team"
            >
              <td class="px-4 py-4 font-mono text-xs text-ink-500">0{{ index + 1 }}</td>
              <td class="px-4 py-4"><TeamFlag :name="team.cn" /></td>
              <td class="px-4 py-4 font-mono font-bold text-pitch-700">{{ team.points }}</td>
              <td class="px-4 py-4 text-ink-600">{{ team.played }}</td>
              <td class="px-4 py-4 text-ink-600">{{ team.wins }}</td>
              <td class="px-4 py-4 text-ink-600">{{ team.draws }}</td>
              <td class="px-4 py-4 text-ink-600">{{ team.losses }}</td>
              <td class="px-4 py-4 font-mono font-bold" :class="goalDiffClass(team)">{{ formatSigned(team.goalsFor - team.goalsAgainst) }}</td>
              <td class="px-4 py-4 font-mono font-bold text-cup-500">{{ team.elo }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <aside ref="chartRef" class="arena-panel rounded-[1.5rem] p-5">
        <div class="flex items-end justify-between gap-4">
          <div>
            <span class="text-sm font-bold text-ink-500">{{ selectedTeam?.cn || selectedTeam?.key || 'Team' }}</span>
            <strong class="mt-1 block font-display text-5xl font-extrabold text-pitch-900">{{ selectedTeam?.elo || '--' }}</strong>
            <small class="font-mono text-xs uppercase tracking-[0.16em] text-cup-500">ELO 评分</small>
          </div>
          <div class="rounded-full bg-pitch-100 px-3 py-1 text-xs font-bold text-pitch-700">{{ activeGroup?.code || '--' }} 组</div>
        </div>
        <VChart class="group-radar-chart" :option="radarOption" autoresize />
      </aside>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useQuery } from '@tanstack/vue-query';
import { useIntersectionObserver } from '@vueuse/core';
import { RadarChart as EChartsRadarChart } from 'echarts/charts';
import { LegendComponent, TooltipComponent } from 'echarts/components';
import { use } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import gsap from 'gsap';
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch, watchEffect } from 'vue';
import VChart from 'vue-echarts';
import { getMatchGroups } from '../api/client';
import { subscribeLive } from '../api/live';
import { fallbackMatchGroups } from '../data/fallback';
import type { MatchGroupTeam, TeamView, WorldCupGroup, WorldCupStanding, WorldCupTeam } from '../types';
import { formatSigned, toNumber } from '../utils/format';
import StateBlock from './StateBlock.vue';
import TeamFlag from './TeamFlag.vue';

use([EChartsRadarChart, LegendComponent, TooltipComponent, CanvasRenderer]);

type NormalizedGroup = {
  code: string;
  city?: string;
  teams: TeamView[];
};

const groupQuery = useQuery({
  queryKey: ['match-groups'],
  queryFn: getMatchGroups,
  refetchInterval: 30000,
  retry: false
});

const activeGroupCode = ref('I');
const selectedTeam = ref<TeamView | null>(null);
const sectionRef = ref<HTMLElement | null>(null);
const chartRef = ref<HTMLElement | null>(null);
const rowRefs = ref<HTMLElement[]>([]);
const hasRevealed = ref(false);
let unsubLive: (() => void) | undefined;

onMounted(() => {
  unsubLive = subscribeLive((event) => {
    if (event.type === 'MATCH_UPDATED' || event.type === 'ODDS_CHANGED') {
      groupQuery.refetch();
    }
  });
});

onBeforeUnmount(() => {
  unsubLive?.();
});

/* Merge standings into teams when the real /worldcup/groups API is used. */
function normalizeGroup(g: any): NormalizedGroup {
  const code = g.groupCode || g.group || 'A';
  const standingMap = new Map<string, WorldCupStanding>();
  (g.standings || []).forEach((s: WorldCupStanding) => {
    const tid = s.team?.teamId || s.team?.sourceName || '';
    if (tid) standingMap.set(tid, s);
  });

  const teams: TeamView[] = (g.teams || []).map((team: any) => {
    const tid = team.teamId || team.sourceName || '';
    const standing = standingMap.get(tid);
    return normalizeTeamFromSource(team, standing, code);
  });

  teams.sort((a, b) => b.points - a.points || b.elo - a.elo);
  return { code, city: g.city || g.summary, teams };
}

/* Unified normalizer: handles both real WorldCupTeam and legacy MatchGroupTeam. */
function normalizeTeamFromSource(team: any, standing?: WorldCupStanding, groupCode?: string): TeamView {
  const key = team.sourceName || team.teamId || team.team || team.teamName || team.name || '';
  const cn = team.nameZh || key;
  const elo = toNumber(team.eloRating ?? team.elo, 1500);
  return {
    key,
    cn,
    group: groupCode || (team as any).groupCode || '',
    points: toNumber(standing?.points ?? (team as any).points),
    played: toNumber(standing?.played ?? (team as any).played),
    wins: toNumber(standing?.wins ?? (team as any).wins),
    draws: toNumber(standing?.draws ?? (team as any).draws),
    losses: toNumber(standing?.losses ?? (team as any).losses),
    goalsFor: toNumber(standing?.goalsFor ?? (team as any).goalsFor),
    goalsAgainst: toNumber(standing?.goalsAgainst ?? (team as any).goalsAgainst),
    elo,
    attack: toNumber(
      team.attackScore ?? team.attack,
      Math.round(elo / 25)
    ),
    defense: toNumber(
      team.defenseScore ?? team.defense,
      Math.round(elo / 28)
    ),
    form: toNumber(
      team.adjustedFormScore ?? team.form,
      Math.round(elo / 30)
    ),
  };
}

const normalizedGroups = computed<NormalizedGroup[]>(() => {
  const data = groupQuery.data.value;
  if (!groupQuery.isPending.value && !groupQuery.isError.value && !data?.length) return fallbackMatchGroups.map((g: any) => ({
    code: g.groupCode || g.group || 'A',
    city: g.city,
    teams: (g.teams || []).map((t: any) => normalizeTeamFromSource(t, undefined, g.groupCode || g.group))
  }));
  if (groupQuery.isError.value) return fallbackMatchGroups.map((g: any) => ({
    code: g.groupCode || g.group || 'A',
    city: g.city,
    teams: (g.teams || []).map((t: any) => normalizeTeamFromSource(t, undefined, g.groupCode || g.group))
  }));
  if (!data?.length) return [];

  return data.map(g => normalizeGroup(g));
});

const activeGroup = computed(() => normalizedGroups.value.find((group) => group.code === activeGroupCode.value) || normalizedGroups.value[0]);
const activeTeams = computed(() => activeGroup.value?.teams || []);

const radarValues = computed(() => {
  const team = selectedTeam.value || activeTeams.value[0];
  if (!team) return [50, 50, 50, 50, 50];
  return [
    Math.min(100, team.attack),
    Math.min(100, team.defense),
    Math.min(100, team.form),
    Math.min(100, Math.round(team.elo / 22)),
    Math.min(100, Math.round((team.points + team.wins * 2 + 4) * 10))
  ];
});

const radarOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: {
    trigger: 'item',
    backgroundColor: 'rgba(251,251,244,.96)',
    borderColor: 'rgba(31,98,52,.22)',
    textStyle: { color: '#13201a' }
  },
  legend: { show: false },
  radar: {
    indicator: ['进攻', '防守', '状态', 'ELO', '积分势能'].map((name) => ({ name, max: 100 })),
    radius: '68%',
    splitNumber: 4,
    axisName: { color: '#365046', fontSize: 11 },
    axisLine: { lineStyle: { color: 'rgba(31,98,52,0.18)' } },
    splitLine: { lineStyle: { color: 'rgba(31,98,52,0.14)' } },
    splitArea: {
      areaStyle: {
        color: ['rgba(63,143,75,0.05)', 'rgba(245,214,111,0.12)']
      }
    }
  },
  series: [
    {
      name: selectedTeam.value?.key || 'team',
      type: 'radar',
      symbol: 'circle',
      symbolSize: 5,
      data: [
        {
          value: radarValues.value,
          name: selectedTeam.value?.key || 'Team',
          areaStyle: {
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 1,
              y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(63,143,75,.30)' },
                { offset: 1, color: 'rgba(245,214,111,.22)' }
              ]
            }
          },
          lineStyle: {
            width: 2,
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 1,
              y2: 0,
              colorStops: [
                { offset: 0, color: '#1f6234' },
                { offset: 0.55, color: '#3f8f4b' },
                { offset: 1, color: '#c9972b' }
              ]
            }
          },
          itemStyle: { color: '#c9972b' }
        }
      ]
    }
  ]
}));

function setRowRef(el: unknown, index: number) {
  if (el instanceof HTMLElement) {
    rowRefs.value[index] = el;
  }
}

function goalDiffClass(team: TeamView) {
  const diff = team.goalsFor - team.goalsAgainst;
  if (diff > 0) return 'text-pitch-700';
  if (diff < 0) return 'text-red-600';
  return 'text-ink-500';
}

async function playReveal() {
  await nextTick();
  const rows = rowRefs.value.filter(Boolean);
  if (rows.length) {
    gsap.fromTo(
      rows,
      { opacity: 0, x: -18, rotateY: -4, filter: 'blur(6px)' },
      { opacity: 1, x: 0, rotateY: 0, filter: 'blur(0px)', duration: 0.42, stagger: 0.045, ease: 'expo.out' }
    );
  }

  if (chartRef.value) {
    gsap.fromTo(
      chartRef.value,
      { opacity: 0, scale: 0.96, y: 14, filter: 'blur(8px)' },
      { opacity: 1, scale: 1, y: 0, filter: 'blur(0px)', duration: 0.5, ease: 'expo.out' }
    );
  }
}

const { stop } = useIntersectionObserver(
  sectionRef,
  ([entry]) => {
    if (!entry.isIntersecting || hasRevealed.value) return;
    hasRevealed.value = true;
    playReveal();
    stop();
  },
  { threshold: 0.18 }
);

watchEffect(() => {
  if (!normalizedGroups.value.find((group) => group.code === activeGroupCode.value)) {
    activeGroupCode.value = normalizedGroups.value[0]?.code || 'A';
  }
  if (!selectedTeam.value || !activeTeams.value.find((team) => team.key === selectedTeam.value?.key)) {
    selectedTeam.value = activeTeams.value[0] || null;
  }
});

watch(activeGroupCode, async () => {
  rowRefs.value = [];
  await playReveal();
});
</script>
