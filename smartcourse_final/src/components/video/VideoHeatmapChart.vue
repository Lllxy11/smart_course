<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useVideoAnalyticsStore } from '@/stores/videoAnalytics'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import { VideoPlay, Warning } from '@element-plus/icons-vue'

const props = defineProps<{
  courseId: number
  videoId?: number
}>()

const emit = defineEmits(['update:videoId'])
const analyticsStore = useVideoAnalyticsStore()

// 默认选中ID
const selectedVideoId = ref<number | null>(props.videoId ?? null)
const chartRef = ref<HTMLDivElement>()
let chartInstance: echarts.ECharts | null = null
let resizeObserver: ResizeObserver | null = null

// 1. 获取视频列表
const videoList = computed(() => analyticsStore.heatmapData?.videos || [])

// 2. 获取当前选中视频数据
const currentVideoData = computed(() => {
  if (!videoList.value.length) return null
  
  // 尝试匹配选中的ID
  if (selectedVideoId.value) {
    const target = videoList.value.find(v => v.videoId === selectedVideoId.value)
    if (target) return target
  }
  
  // 默认返回第一个
  return videoList.value[0]
})

// 3. 初始化/渲染图表
const initChart = () => {
  if (!chartRef.value) return

  // 🛑 关键判断：如果容器没有宽度（还在隐藏的Tab里），不要初始化，否则ECharts会报错或渲染为空
  if (chartRef.value.clientWidth === 0) {
    console.warn('图表容器宽度为0，跳过渲染 (等待Tab切换)')
    return
  }

  if (!currentVideoData.value) return

  // 销毁旧实例
  if (chartInstance) {
    chartInstance.dispose()
  }

  // 初始化
  chartInstance = echarts.init(chartRef.value)

  // 数据处理
  const heatmapData = currentVideoData.value.heatmap || []
  
  console.log('正在渲染热力图数据:', heatmapData) // 🔍 调试日志

  const timeSegments = heatmapData.map(item => item.timeSegment)
  const viewCounts = heatmapData.map(item => item.viewCount)
  const maxCount = Math.max(...viewCounts, 5)

  const option: EChartsOption = {
    title: {
      text: currentVideoData.value.videoName,
      left: 'center',
      textStyle: { fontSize: 14 }
    },
    tooltip: {
      trigger: 'axis',
      formatter: '{b} <br/> 观看: {c} 次',
      axisPointer: { type: 'shadow' }
    },
    grid: { left: '3%', right: '5%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      data: timeSegments,
      axisLabel: { rotate: 45, interval: 'auto' }
    },
    yAxis: { type: 'value', minInterval: 1 },
    visualMap: {
      top: 0,
      right: 0,
      orient: 'horizontal',
      min: 0,
      max: maxCount,
      inRange: { color: ['#D7E3F4', '#409EFF', '#F56C6C'] },
      text: ['高', '低'],
      calculable: true
    },
    series: [{
      type: 'bar',
      data: viewCounts,
      barWidth: '60%',
      itemStyle: { borderRadius: [3, 3, 0, 0] }
    }]
  }

  chartInstance.setOption(option)
}

// 4. 监听数据变化：自动选中第一个视频
watch(videoList, (list) => {
  if (list.length > 0 && !selectedVideoId.value) {
    selectedVideoId.value = list[0].videoId
    emit('update:videoId', selectedVideoId.value)
  }
}, { immediate: true })

// 5. 监听选中ID变化 -> 重绘
watch(selectedVideoId, (val) => {
  if (val) {
    emit('update:videoId', val)
    nextTick(() => initChart())
  }
})

// 6. 监听当前数据内容变化 -> 重绘
watch(currentVideoData, () => {
  nextTick(() => initChart())
})

// 7. 生命周期
onMounted(() => {
  // 使用 ResizeObserver 监听容器大小变化
  // 💡 这能自动解决 Tab 切换导致图表不显示的问题
  if (chartRef.value) {
    resizeObserver = new ResizeObserver((entries) => {
      for (const entry of entries) {
        // 只有当宽度 > 0 时才渲染（即 Tab 变为可见时）
        if (entry.contentRect.width > 0 && currentVideoData.value) {
          // 使用防抖或简单检查 chartInstance 是否需要 resize 或 init
          if (chartInstance) {
            chartInstance.resize()
          } else {
            initChart()
          }
        }
      }
    })
    resizeObserver.observe(chartRef.value)
  }
  
  // 初始尝试加载
  nextTick(() => initChart())
})

onBeforeUnmount(() => {
  if (resizeObserver && chartRef.value) {
    resizeObserver.unobserve(chartRef.value)
  }
  chartInstance?.dispose()
})
</script>

<template>
  <div class="video-heatmap-chart">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="header-title">📊 视频学习热力图</span>
            <el-tag v-if="videoList.length" size="small" effect="plain" class="ml-2">
              {{ videoList.length }} 个视频
            </el-tag>
          </div>

          <!-- 视频选择器 -->
          <el-select
            v-if="videoList.length > 0"
            v-model="selectedVideoId"
            placeholder="切换视频"
            style="width: 220px"
            @change="val => selectedVideoId = val"
          >
            <template #prefix><el-icon><VideoPlay /></el-icon></template>
            <el-option
              v-for="video in videoList"
              :key="video.videoId"
              :label="video.videoName"
              :value="video.videoId"
            />
          </el-select>
        </div>
      </template>

      <!-- 调试信息（如果在开发环境，方便排查） -->
      <!-- <div style="font-size: 12px; color: #ccc;">
        Debug: HasData={{ !!currentVideoData }} | Selected={{ selectedVideoId }}
      </div> -->

      <div v-if="analyticsStore.heatmapLoading" class="loading-box">
        <el-skeleton :rows="5" animated />
      </div>

      <el-empty
        v-else-if="!currentVideoData || !currentVideoData.heatmap || currentVideoData.heatmap.length === 0"
        description="暂无观看数据或未选择视频"
      >
        <template #image>
           <el-icon :size="60" color="#909399"><Warning /></el-icon>
        </template>
      </el-empty>

      <!-- 图表容器 -->
      <div v-else ref="chartRef" class="chart-container"></div>
    </el-card>
  </div>
</template>

<style scoped lang="scss">
.video-heatmap-chart {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    .header-title { font-weight: 600; }
    .ml-2 { margin-left: 8px; }
  }
  
  .loading-box { padding: 20px; }
  
  .chart-container {
    height: 400px;
    width: 100%;
    min-height: 400px; /* 确保最小高度 */
  }
}
</style>