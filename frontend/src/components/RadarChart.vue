<template>
  <VChart class="radar-chart" :option="option" autoresize />
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { use } from 'echarts/core';
import { RadarChart } from 'echarts/charts';
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';
import VChart from 'vue-echarts';

use([RadarChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);

const props = defineProps<{
  label: string;
  values: number[];
}>();

const indicators = ['进攻', '防守', '状态', 'Elo', '稳定'].map((name) => ({ name, max: 100 }));

const option = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: { trigger: 'item' },
  radar: {
    indicator: indicators,
    radius: '68%',
    splitNumber: 4,
    axisName: { color: '#a9a18f', fontSize: 11 },
    axisLine: { lineStyle: { color: 'rgba(255,255,255,0.10)' } },
    splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
    splitArea: { show: false }
  },
  series: [
    {
      name: props.label,
      type: 'radar',
      data: [
        {
          value: props.values,
          name: props.label,
          areaStyle: { color: 'rgba(201,173,98,0.24)' },
          lineStyle: { color: '#c9ad62', width: 2 },
          itemStyle: { color: '#c9ad62' }
        }
      ]
    }
  ]
}));
</script>
