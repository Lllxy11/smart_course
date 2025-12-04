<template>
  <div class="grade-chart">
    <div class="chart-header">
      <h3>{{ title }}</h3>
    </div>
    <div class="chart-container">
      <!-- 修改点1: 绑定 style 确保有高度，添加 v-if 确保 DOM 存在 -->
      <div 
        ref="chartRef" 
        class="chart" 
        :style="{ height: height || '100%', minHeight: '300px' }"
      ></div>
    </div>
  </div>
</template>


<script setup lang="ts">
import { ref, onMounted, watch, nextTick, onUnmounted } from 'vue'
import * as echarts from 'echarts'

interface Props {
  title: string
  data: any[]
  type: 'bar' | 'line' | 'pie' | 'radar' | 'heatmap' | 'scatter'
  showControls?: boolean
  radarIndicators?: Array<{ name: string; max: number }>
  heatmapXAxis?: string[]
  heatmapYAxis?: string[]
  xAxisLabel?: string
  yAxisLabel?: string
  height?: string
}

const props = withDefaults(defineProps<Props>(), {
  showControls: false,
})

const chartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null
let resizeObserver: ResizeObserver | null = null

// --- 初始化逻辑 ---
const initChart = () => {
  if (!chartRef.value) return

  // 1. 检查容器是否有尺寸
  const width = chartRef.value.clientWidth
  const height = chartRef.value.clientHeight

  // 如果容器没有宽高，说明可能还在隐藏的 Tab 里
  // 这里直接返回，不初始化，交给 ResizeObserver 在未来有宽高时自动触发
  if (width === 0 || height === 0) {
    console.warn('[GradeChart] 容器宽高为 0，暂时跳过初始化，等待 ResizeObserver 唤醒...')
    return
  }

  // 2. 如果实例已存在，销毁旧的（防止内存泄漏）
  if (chartInstance) {
    chartInstance.dispose()
  }

  // 3. 初始化
  chartInstance = echarts.init(chartRef.value)
  updateChart()
}

// --- 更新图表数据 ---
const updateChart = () => {
  if (!chartInstance) return
  
  // 如果数据为空，清空图表或显示暂无数据
  if (!props.data || props.data.length === 0) {
    chartInstance.clear()
    chartInstance.setOption({
        title: { text: '暂无数据', left: 'center', top: 'center', textStyle: { color: '#999' } }
    })
    return
  }

  let option: any = {}

  try {
    switch (props.type) {
      case 'bar': option = getBarChartOption(); break
      case 'line': option = getLineChartOption(); break
      case 'pie': option = getPieChartOption(); break
      case 'radar': option = getRadarChartOption(); break
      case 'heatmap': option = getHeatmapChartOption(); break
      case 'scatter': option = getScatterChartOption(); break
      default: option = getBarChartOption()
    }
    // 使用 true (notMerge) 模式，确保旧配置完全被覆盖
    chartInstance.setOption(option, true)
  } catch (error) {
    console.error('[GradeChart] 图表配置生成失败:', error)
  }
}

// --- 热图配置 ---
const getHeatmapChartOption = () => {
  // 1. 获取坐标轴数据
  const xAxisData = props.heatmapXAxis && props.heatmapXAxis.length > 0 
      ? props.heatmapXAxis 
      : [...new Set(props.data.map(item => item.x || item.knowledgePointName))]

  const yAxisData = props.heatmapYAxis && props.heatmapYAxis.length > 0 
      ? props.heatmapYAxis 
      : [...new Set(props.data.map(item => item.y || item.studentName))]

  // 2. 转换数据格式 [xIndex, yIndex, value]
  const heatmapData = props.data.map(item => {
    const xVal = item.x || item.knowledgePointName
    const yVal = item.y || item.studentName
    
    const xIndex = xAxisData.indexOf(xVal)
    const yIndex = yAxisData.indexOf(yVal)
    
    const value = item.value !== undefined ? item.value : (item.masteryLevel || 0)

    return [xIndex, yIndex, value]
  })

  // 3. 计算最大最小值
  const values = heatmapData.map(item => item[2])
  let maxValue = 100
  let minValue = 0
  if (values.length > 0) {
      maxValue = Math.max(...values)
      minValue = Math.min(...values)
  }

  // 4. 返回配置
  return {
    tooltip: {
      position: 'top',
      formatter: (params: any) => {
        const xLabel = xAxisData[params.data[0]]
        const yLabel = yAxisData[params.data[1]]
        const value = params.data[2]
        return `${yLabel}<br/>${xLabel}: ${value ? value.toFixed(1) : 0}%`
      }
    },
    grid: {
      left: '60',
      right: '10%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: xAxisData,
      splitArea: { show: true },
      axisLabel: { rotate: 45, fontSize: 11, interval: 0 }
    },
    yAxis: {
      type: 'category',
      data: yAxisData,
      splitArea: { show: true },
      axisLabel: { fontSize: 11, interval: 0 }
    },
    visualMap: {
      min: minValue,
      max: maxValue,
      calculable: true,
      orient: 'vertical',
      right: '0',
      top: 'center',
      inRange: {
        color: ['#f0f9ff', '#bae6fd', '#7dd3fc', '#38bdf8', '#0ea5e9', '#0284c7', '#0369a1']
      }
    },
    series: [
      {
        name: '掌握度',
        type: 'heatmap',
        data: heatmapData,
        label: {
          show: true,
          formatter: (params: any) => params.data[2] ? params.data[2].toFixed(0) : '',
          fontSize: 10
        },
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        }
      }
    ]
  }
}

// 柱状图配置
const getBarChartOption = () => {
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow',
      },
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: props.data.map((item) => item.taskName || item.name || item.label),
      axisLabel: {
        rotate: 45,
        fontSize: 12
      },
      name: props.xAxisLabel || ''
    },
    yAxis: {
      type: 'value',
      name: props.yAxisLabel || '数量',
      nameTextStyle: {
        fontSize: 12
      }
    },
    series: [
      {
        data: props.data.map((item) => item.value !== undefined ? item.value : item.percentage),
        type: 'bar',
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#83bff6' },
            { offset: 0.5, color: '#188df0' },
            { offset: 1, color: '#188df0' }
          ])
        },
        barWidth: '60%'
      },
    ],
  }
}

// 饼图配置
const getPieChartOption = () => {
  return {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)',
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      fontSize: 12
    },
    series: [
      {
        name: props.title || '数据分布',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['60%', '50%'],
        data: props.data.map((item) => ({
          name: item.taskName || item.name || item.label,
          value: item.value !== undefined ? item.value : item.percentage,
        })),
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        },
        label: {
          formatter: '{b}: {d}%'
        }
      },
    ],
  }
}

// 折线图配置
const getLineChartOption = () => {
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'cross',
        label: {
          backgroundColor: '#6a7985'
        }
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: props.data.map((item) => {
        if (item.date && (item.date.includes('-') || item.date.includes('/'))) {
          return new Date(item.date).toLocaleDateString()
        }
        return item.date || item.taskTitle || item.taskName || item.label
      }),
      axisLabel: {
        fontSize: 12
      },
      name: props.xAxisLabel || ''
    },
    yAxis: {
      type: 'value',
      name: props.yAxisLabel || '分数',
      nameTextStyle: {
        fontSize: 12
      }
    },
    series: [
      {
        data: props.data.map((item) => item.score !== undefined ? parseFloat(item.score) : (item.value || 0)),
        type: 'line',
        smooth: true,
        lineStyle: {
          color: '#409eff',
          width: 3
        },
        itemStyle: {
          color: '#409eff'
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(64, 158, 255, 0.3)' },
            { offset: 1, color: 'rgba(64, 158, 255, 0.1)' }
          ])
        }
      },
    ],
  }
}

// --------------------------------------------------------------------
// 重点修改：雷达图配置 (修复 ECharts 5 textStyle 警告)
// --------------------------------------------------------------------
const getRadarChartOption = () => {
  // 如果没有提供指示器，从数据中自动生成
  const indicators = props.radarIndicators || props.data.map(item => ({
    name: item.name || item.knowledgePointName,
    max: 100
  }))

  return {
    tooltip: {
      trigger: 'item'
    },
    legend: {
      bottom: 10,
      left: 'center'
    },
    radar: {
      indicator: indicators,
      radius: '60%',
      center: ['50%', '50%'],
      splitNumber: 5,
      // 修复点：name 改为 axisName，并且把样式直接写在 axisName 里面，去掉 textStyle 嵌套
      axisName: {
        fontSize: 12,
        color: '#666'
      },
      splitArea: {
        areaStyle: {
          color: ['#fff', 'rgba(64, 158, 255, 0.05)']
        }
      }
    },
    series: [
      {
        name: '知识点掌握度',
        type: 'radar',
        data: [
          {
            // 确保数据结构正确
            value: props.data.map(item => item.value || item.masteryLevel || 0),
            name: '当前掌握度',
            areaStyle: {
              color: 'rgba(64, 158, 255, 0.3)'
            },
            lineStyle: {
              color: '#409eff',
              width: 2
            },
            itemStyle: {
              color: '#409eff'
            }
          }
        ]
      }
    ]
  }
}

// 散点图配置
const getScatterChartOption = () => {
  return {
    tooltip: {
      trigger: 'item',
      formatter: (params: any) => {
        return `${params.name}<br/>X: ${params.data[0]}<br/>Y: ${params.data[1]}`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      name: props.xAxisLabel || 'X轴',
      nameTextStyle: {
        fontSize: 12
      }
    },
    yAxis: {
      type: 'value',
      name: props.yAxisLabel || 'Y轴',
      nameTextStyle: {
        fontSize: 12
      }
    },
    series: [
      {
        type: 'scatter',
        data: props.data.map(item => [item.x || 0, item.y || 0]),
        symbolSize: (data: any) => {
          return Math.max(10, Math.min(30, data[1] / 2))
        },
        itemStyle: {
          color: '#409eff',
          opacity: 0.8
        },
        emphasis: {
          itemStyle: {
            color: '#67c23a',
            borderColor: '#333',
            borderWidth: 2
          }
        }
      }
    ]
  }
}

// --- 尺寸变化处理 ---
const handleResize = () => {
  if (!chartRef.value) return
  const width = chartRef.value.clientWidth
  const height = chartRef.value.clientHeight
  
  if (!chartInstance && width > 0 && height > 0) {
    initChart()
  } else if (chartInstance) {
    chartInstance.resize()
  }
}

// --- 监听器 ---
watch(() => [props.data, props.type, props.radarIndicators, props.heatmapXAxis, props.heatmapYAxis], () => {
  nextTick(() => {
    if (chartInstance) {
      updateChart()
    } else {
      initChart()
    }
  })
}, { deep: true })

// --- 生命周期 ---
onMounted(() => {
  nextTick(() => {
    initChart()
    if (chartRef.value && typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver(() => {
         handleResize()
      })
      resizeObserver.observe(chartRef.value)
    } else {
      window.addEventListener('resize', handleResize)
    }
  })
})

onUnmounted(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
  }
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.grade-chart {
  width: 100%;
  display: flex;
  flex-direction: column;
}

.chart-header {
  padding: 10px 0;
  flex-shrink: 0;
}

.chart-header h3 {
  margin: 0;
  color: #333;
  font-size: 16px;
  font-weight: 600;
}

.chart-container {
  flex: 1;
  width: 100%;
  position: relative;
}

.chart {
  width: 100%;
}
</style>