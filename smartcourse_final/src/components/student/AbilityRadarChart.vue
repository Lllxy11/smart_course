<template>
  <div class="ability-radar-chart">
    <div ref="chartRef" class="chart"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import type { AbilityMap } from '@/services/studentDashboard.service'

interface Props {
  data: AbilityMap | null
}

const props = defineProps<Props>()

const chartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null

const initChart = () => {
  if (!chartRef.value) return

  if (chartInstance) {
    chartInstance.dispose()
  }

  chartInstance = echarts.init(chartRef.value)
  updateChart()
}

const updateChart = () => {
  if (!chartInstance || !props.data || !props.data.abilities.length) {
    if (chartInstance) {
      chartInstance.clear()
    }
    return
  }

  const abilities = props.data.abilities
  const indicator = abilities.map((ability) => ({
    name: ability.name,
    max: 100,
  }))

  const values = abilities.map((ability) => ability.value)

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: (params: any) => {
        const index = params.dataIndex
        const ability = abilities[index]
        return `
          <div style="padding: 8px;">
            <div style="font-weight: 600; margin-bottom: 8px;">${ability.name}</div>
            <div style="margin-bottom: 4px;">能力值: <span style="color: #409eff; font-weight: 600;">${ability.value}</span>/100</div>
            <div style="font-size: 12px; color: #909399; margin-top: 8px;">关联知识点:</div>
            <div style="font-size: 12px; color: #606266;">
              ${ability.knowledgePoints.length > 0 ? ability.knowledgePoints.join('、') : '暂无'}
            </div>
          </div>
        `
      },
    },
    radar: {
      indicator: indicator,
      center: ['50%', '55%'],
      radius: '70%',
      name: {
        textStyle: {
          color: '#606266',
          fontSize: 14,
          fontWeight: 500,
        },
      },
      splitArea: {
        areaStyle: {
          color: [
            'rgba(64, 158, 255, 0.05)',
            'rgba(64, 158, 255, 0.1)',
            'rgba(64, 158, 255, 0.15)',
            'rgba(64, 158, 255, 0.2)',
          ],
        },
      },
      splitLine: {
        lineStyle: {
          color: 'rgba(64, 158, 255, 0.2)',
        },
      },
      axisLine: {
        lineStyle: {
          color: 'rgba(64, 158, 255, 0.3)',
        },
      },
    },
    series: [
      {
        type: 'radar',
        data: [
          {
            value: values,
            name: '能力模型',
            areaStyle: {
              color: 'rgba(64, 158, 255, 0.3)',
            },
            lineStyle: {
              color: '#409eff',
              width: 2,
            },
            itemStyle: {
              color: '#409eff',
            },
            emphasis: {
              areaStyle: {
                color: 'rgba(64, 158, 255, 0.5)',
              },
            },
          },
        ],
      },
    ],
  }

  chartInstance.setOption(option)
}

// 监听窗口大小变化
const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize()
  }
}

watch(
  () => props.data,
  () => {
    nextTick(() => {
      updateChart()
      if (chartInstance) {
        chartInstance.resize()
      }
    })
  },
  { deep: true },
)

onMounted(() => {
  nextTick(() => {
    initChart()
    window.addEventListener('resize', handleResize)
  })
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.ability-radar-chart {
  width: 100%;
  height: 100%;
  min-height: 400px;
}

.chart {
  width: 100%;
  height: 100%;
  min-height: 400px;
}
</style>

