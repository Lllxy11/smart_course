<script setup lang="ts">
import { ref, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { Clock, DataAnalysis, ChatDotRound,QuestionFilled } from '@element-plus/icons-vue'
import * as echarts from 'echarts'

// 接收父组件传递的统一数据结构
// 对应 Store 中的 displayReportData
const props = defineProps<{
  courseId: number
  reportData: any 
}>()

const chartRef = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null

// 初始化或更新图表
const initChart = () => {
  if (!chartRef.value || !props.reportData?.chartData) return
  
  // 如果图表实例已存在，先销毁，防止内存泄漏
  if (chartInstance) {
    chartInstance.dispose()
  }

  // 初始化 ECharts
  chartInstance = echarts.init(chartRef.value)
  
  const rawData = props.reportData.chartData
  
  // 数据转换：将 [{"x":45,"y":65}] 转换为 [[45, 65]] 格式
  // 增加空值检查，防止数据为空时报错
  const data = Array.isArray(rawData) 
    ? rawData.map((item: any) => [item.x, item.y]) 
    : []

  const option = {
    title: { 
      text: '视频完成率与成绩关联分布',
      left: 'center',
      textStyle: { fontSize: 14, fontWeight: 'normal' }
    },
    tooltip: {
      trigger: 'item',
      formatter: (params: any) => {
        return `完成率: ${params.data[0]}%<br/>成绩: ${params.data[1]}分`
      }
    },
    grid: { top: 40, right: 30, bottom: 30, left: 50 },
    xAxis: { 
      name: '完成率(%)', 
      type: 'value', 
      min: 0, 
      max: 100,
      nameLocation: 'middle',
      nameGap: 25
    },
    yAxis: { 
      name: '成绩', 
      type: 'value', 
      min: 0, 
      max: 100 
    },
    series: [{
      symbolSize: 10,
      data: data,
      type: 'scatter',
      itemStyle: {
        color: '#409EFF',
        shadowBlur: 2,
        shadowColor: 'rgba(0, 0, 0, 0.2)'
      },
      // 添加趋势线（可选，简单视觉辅助）
      markLine: {
        animation: false,
        lineStyle: {
          type: 'dashed',
          color: '#909399'
        },
        data: [
          { type: 'average', name: '平均成绩', valueIndex: 1 },
          { type: 'average', name: '平均完成率', valueIndex: 0 }
        ]
      }
    }]
  }
  
  chartInstance.setOption(option)
}

// 监听数据变化，重新渲染图表
watch(() => props.reportData, async (newVal) => {
  if (newVal && newVal.chartData && newVal.chartData.length > 0) {
    await nextTick()
    initChart()
  }
}, { deep: true, immediate: true })

// 窗口大小改变时重绘图表
const handleResize = () => chartInstance?.resize()

onMounted(() => {
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
})
</script>

<template>
  <div class="behavior-analysis-report">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="header-title">🤖 AI行为分析报告</span>
            <el-tag v-if="reportData?.type === 'instant'" type="danger" effect="plain" size="small">实时分析</el-tag>
            <el-tag v-else-if="reportData?.type === 'history'" type="info" effect="plain" size="small">历史归档</el-tag>
          </div>
          <span class="course-id">课程ID: {{ courseId }}</span>
        </div>
      </template>
      
      <div v-if="reportData">
        <!-- 1. 报告摘要 (通用) -->
        <div class="report-section summary-section">
          <h4 class="section-title">📊 分析摘要</h4>
          <div class="summary-content">
            {{ reportData.summary }}
          </div>
        </div>

        <!-- 2. AI 建议 (实时分析特有) -->
        <div v-if="reportData.comment" class="report-section">
          <h4 class="section-title">
            <el-icon><ChatDotRound /></el-icon> AI 教学建议
          </h4>
          <el-alert
            :title="reportData.comment"
            type="success"
            :closable="false"
            show-icon
          />
        </div>

        <!-- 3. 关联性指标 (实时分析特有) -->
        <div v-if="reportData.correlation !== undefined && reportData.correlation !== null" class="report-section">
          <el-row :gutter="20">
            <el-col :span="8">
              <el-statistic 
                title="相关系数 (Correlation)" 
                :value="reportData.correlation" 
                :precision="2"
              >
                <template #suffix>
                  <el-tooltip content="值越接近1表示正相关越强，接近-1表示负相关，0表示无相关" placement="top">
                    <el-icon style="margin-left: 4px; cursor: help"><QuestionFilled /></el-icon>
                  </el-tooltip>
                </template>
              </el-statistic>
            </el-col>
            <el-col :span="16">
              <div class="correlation-desc">
                <el-tag :type="reportData.correlation > 0.6 ? 'success' : 'warning'">
                  {{ reportData.correlation > 0.6 ? '显著强相关' : '中低度相关' }}
                </el-tag>
                <span class="desc-text">该数值反映了"视频看完"与"考高分"之间的联系紧密程度。</span>
              </div>
            </el-col>
          </el-row>
        </div>

        <!-- 4. 图表区域 (实时分析特有) -->
        <div v-if="reportData.chartData && reportData.chartData.length > 0" class="report-section">
          <h4 class="section-title">
            <el-icon><DataAnalysis /></el-icon> 数据可视化
          </h4>
          <div ref="chartRef" class="chart-container"></div>
        </div>
        
        <!-- 5. 详细指标表格 (历史报告特有) -->
        <div v-if="reportData.details" class="report-section">
          <el-divider content-position="left">详细指标分析</el-divider>
          <el-table :data="reportData.details" stripe border size="small">
            <el-table-column prop="metric" label="指标名称" width="150" />
            <el-table-column prop="correlation" label="相关系数" width="100" align="center">
              <template #default="{ row }">
                <span :class="Math.abs(row.correlation) > 0.5 ? 'strong-corr' : ''">
                  {{ row.correlation.toFixed(2) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="interpretation" label="AI 解读" />
          </el-table>
        </div>

        <!-- 底部时间戳 -->
        <div class="report-meta">
          <el-icon><Clock /></el-icon>
          生成时间: {{ new Date(reportData.generatedAt).toLocaleString('zh-CN') }}
        </div>
      </div>
      
      <el-empty v-else description="暂无报告数据" />
    </el-card>
  </div>
</template>

<style scoped lang="scss">
.behavior-analysis-report {
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    
    .header-left {
      display: flex;
      align-items: center;
      gap: 10px;
      
      .header-title {
        font-size: 18px;
        font-weight: 600;
        color: #303133;
      }
    }
    
    .course-id {
      font-size: 12px;
      color: #909399;
    }
  }
  
  .report-section {
    margin-bottom: 24px;
    
    .section-title {
      font-size: 15px;
      font-weight: 600;
      color: #606266;
      margin-bottom: 12px;
      display: flex;
      align-items: center;
      gap: 6px;
    }

    .summary-content {
      background-color: #f4f4f5;
      padding: 12px 16px;
      border-radius: 4px;
      color: #606266;
      line-height: 1.6;
      border-left: 4px solid #909399;
    }
  }

  .correlation-desc {
    height: 100%;
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 8px;
    
    .desc-text {
      font-size: 12px;
      color: #909399;
    }
  }

  .chart-container {
    width: 100%;
    height: 350px;
    border: 1px solid #ebeef5;
    border-radius: 4px;
    padding: 10px;
  }
  
  .strong-corr {
    font-weight: bold;
    color: #409EFF;
  }
  
  .report-meta {
    display: flex;
    justify-content: flex-end;
    align-items: center;
    gap: 6px;
    color: #C0C4CC;
    font-size: 12px;
    margin-top: 30px;
    border-top: 1px solid #ebeef5;
    padding-top: 10px;
  }
}
</style>