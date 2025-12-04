<!-- 新增知识点掌握热图组件 -->
<template>
  <div class="knowledge-point-heatmap">
    <!-- 组件头部 -->
    <div class="heatmap-header">
      <div class="header-left">
        <h3>{{ title }}</h3>
        <p class="subtitle">{{ subtitle }}</p>
      </div>
      <div class="header-right">
        <button @click="refreshData" class="refresh-btn" :disabled="loading">
          <span v-if="loading">加载中...</span>
          <span v-else>刷新数据</span>
        </button>
      </div>
    </div>

    <!-- 统计信息卡片 -->
    <div class="stats-cards" v-if="heatmapData && !loading">
      <div class="stat-card">
        <div class="stat-icon">📊</div>
        <div class="stat-content">
          <div class="stat-value">{{ heatmapData.masteryData.length }}</div>
          <div class="stat-label">知识点总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">👥</div>
        <div class="stat-content">
          <div class="stat-value">{{ heatmapData.totalStudents }}</div>
          <div class="stat-label">学生总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">✅</div>
        <div class="stat-content">
          <div class="stat-value">{{ averageMasteryRate.toFixed(1) }}%</div>
          <div class="stat-label">平均掌握率</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">⚠️</div>
        <div class="stat-content">
          <div class="stat-value">{{ weakKnowledgePoints.length }}</div>
          <div class="stat-label">薄弱知识点</div>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <div class="loading-spinner"></div>
      <p>正在加载热图数据...</p>
    </div>

    <!-- 热图图表 -->
    <div v-else-if="heatmapData && chartData.length > 0" class="heatmap-content">
      <div class="chart-wrapper">
        <GradeChart
          :title="chartTitle"
          :data="chartData"
          type="heatmap"
          :heatmapXAxis="xAxisLabels"
          :heatmapYAxis="yAxisLabels"
        />
      </div>

      <!-- 薄弱知识点列表 -->
      <div class="weak-points-section" v-if="weakKnowledgePoints.length > 0">
        <h4>
          <span class="section-icon">⚠️</span>
          薄弱知识点分析
          <span class="count-badge">{{ weakKnowledgePoints.length }}</span>
        </h4>
        <div class="weak-points-list">
          <div
            v-for="point in weakKnowledgePoints"
            :key="point.knowledgePointId"
            class="weak-point-card"
          >
            <div class="card-header">
              <span class="point-name">{{ point.knowledgePointName }}</span>
              <span class="mastery-badge" :class="getMasteryClass(point.averageMasteryLevel)">
                {{ point.averageMasteryLevel.toFixed(1) }}%
              </span>
            </div>
            <div class="card-body">
              <div class="stat-row">
                <span class="label">掌握学生数：</span>
                <span class="value">{{ point.masteredStudents }}/{{ point.totalStudents }}</span>
              </div>
              <div class="stat-row">
                <span class="label">掌握率：</span>
                <span class="value">{{ point.masteryRate.toFixed(1) }}%</span>
              </div>
              <div class="stat-row">
                <span class="label">错误率：</span>
                <span class="value error">{{ point.errorRate.toFixed(1) }}%</span>
              </div>
              <div class="stat-row">
                <span class="label">错误次数：</span>
                <span class="value">{{ point.errorCount }}次</span>
              </div>
              <div v-if="point.typicalQuestionTypes" class="question-types">
                <span class="label">典型题型：</span>
                <span class="value">{{ point.typicalQuestionTypes }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 优秀知识点列表 -->
      <div class="excellent-points-section" v-if="excellentKnowledgePoints.length > 0">
        <h4>
          <span class="section-icon">🌟</span>
          优秀掌握知识点
          <span class="count-badge excellent">{{ excellentKnowledgePoints.length }}</span>
        </h4>
        <div class="excellent-points-grid">
          <div
            v-for="point in excellentKnowledgePoints"
            :key="point.knowledgePointId"
            class="excellent-point-card"
          >
            <div class="point-name">{{ point.knowledgePointName }}</div>
            <div class="mastery-value">{{ point.averageMasteryLevel.toFixed(1) }}%</div>
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: point.masteryRate + '%' }"></div>
            </div>
            <div class="mastery-info">
              掌握率：{{ point.masteryRate.toFixed(1) }}%
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 无数据提示 -->
    <div v-else-if="!loading" class="no-data">
      <div class="no-data-icon">📊</div>
      <p>暂无知识点掌握数据</p>
      <p class="hint">请确保课程中已添加知识点并完成相关任务</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { gradeAnalysisService } from '@/services/gradeAnalysis.service'
import GradeChart from './GradeChart.vue'
import type { KnowledgePointHeatmap } from '@/types/grade'

interface Props {
  courseId: number
  title?: string
  subtitle?: string
  autoLoad?: boolean
  weakThreshold?: number // 薄弱知识点阈值（掌握率低于此值视为薄弱）
  excellentThreshold?: number // 优秀知识点阈值（掌握率高于此值视为优秀）
}

const props = withDefaults(defineProps<Props>(), {
  title: '班级知识点掌握热图',
  subtitle: '可视化展示每个知识点在班级中的掌握情况',
  autoLoad: true,
  weakThreshold: 60,
  excellentThreshold: 85
})

const emit = defineEmits<{
  (e: 'dataLoaded', data: KnowledgePointHeatmap): void
  (e: 'error', error: any): void
}>()

const loading = ref(false)
const heatmapData = ref<KnowledgePointHeatmap | null>(null)

// 计算图表标题
const chartTitle = computed(() => {
  if (!heatmapData.value) return '知识点掌握热图'
  return `${heatmapData.value.courseName} - 知识点掌握热图`
})

// 准备热图数据
const chartData = computed(() => {
  if (!heatmapData.value) return []
  
  // 将知识点数据转换为热图数据格式
  // 注意：这里假设热图显示的是每个知识点的整体掌握情况
  // 如果需要显示学生×知识点的矩阵，需要后端提供更详细的数据
  return heatmapData.value.masteryData.map(point => ({
    knowledgePointName: point.knowledgePointName,
    studentName: '班级平均', // 简化版：显示班级平均水平
    masteryLevel: point.averageMasteryLevel,
    x: point.knowledgePointName,
    y: '平均掌握度',
    value: point.averageMasteryLevel
  }))
})

// X轴标签（知识点名称）
const xAxisLabels = computed(() => {
  if (!heatmapData.value) return []
  return heatmapData.value.masteryData.map(point => point.knowledgePointName)
})

// Y轴标签（这里简化为只显示平均值）
const yAxisLabels = computed(() => {
  return ['平均掌握度']
})

// 计算平均掌握率
const averageMasteryRate = computed(() => {
  if (!heatmapData.value || heatmapData.value.masteryData.length === 0) return 0
  const sum = heatmapData.value.masteryData.reduce((acc, point) => acc + point.masteryRate, 0)
  return sum / heatmapData.value.masteryData.length
})

// 薄弱知识点（掌握率低于阈值）
const weakKnowledgePoints = computed(() => {
  if (!heatmapData.value) return []
  return heatmapData.value.masteryData
    .filter(point => point.masteryRate < props.weakThreshold)
    .sort((a, b) => a.masteryRate - b.masteryRate) // 按掌握率从低到高排序
})

// 优秀知识点（掌握率高于阈值）
const excellentKnowledgePoints = computed(() => {
  if (!heatmapData.value) return []
  return heatmapData.value.masteryData
    .filter(point => point.masteryRate >= props.excellentThreshold)
    .sort((a, b) => b.masteryRate - a.masteryRate) // 按掌握率从高到低排序
})

// 获取掌握度等级样式类
const getMasteryClass = (masteryLevel: number): string => {
  if (masteryLevel >= 85) return 'excellent'
  if (masteryLevel >= 70) return 'good'
  if (masteryLevel >= 60) return 'fair'
  return 'weak'
}

// 加载热图数据
const loadHeatmapData = async () => {
  loading.value = true
  try {
    const data = await gradeAnalysisService.getKnowledgePointHeatmap(props.courseId)
    heatmapData.value = data
    emit('dataLoaded', data)
  } catch (error) {
    console.error('加载知识点热图失败:', error)
    emit('error', error)
  } finally {
    loading.value = false
  }
}

// 刷新数据
const refreshData = () => {
  loadHeatmapData()
}

// 监听课程ID变化
watch(() => props.courseId, () => {
  if (props.courseId) {
    loadHeatmapData()
  }
})

onMounted(() => {
  if (props.autoLoad && props.courseId) {
    loadHeatmapData()
  }
})

// 暴露方法给父组件
defineExpose({
  loadHeatmapData,
  refreshData
})
</script>

<style scoped>
.knowledge-point-heatmap {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.heatmap-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.header-left h3 {
  margin: 0 0 5px 0;
  color: #333;
  font-size: 20px;
  font-weight: 600;
}

.subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.header-right {
  display: flex;
  gap: 10px;
}

.refresh-btn {
  background: #409eff;
  color: white;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
}

.refresh-btn:hover:not(:disabled) {
  background: #66b1ff;
}

.refresh-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

.stats-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 15px;
}

.stat-card {
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  gap: 15px;
  transition: transform 0.3s, box-shadow 0.3s;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.stat-icon {
  font-size: 32px;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #409eff;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 13px;
  color: #666;
}

.loading-container {
  text-align: center;
  padding: 60px 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.loading-spinner {
  border: 4px solid #f3f3f3;
  border-top: 4px solid #409eff;
  border-radius: 50%;
  width: 40px;
  height: 40px;
  animation: spin 1s linear infinite;
  margin: 0 auto 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.heatmap-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.chart-wrapper {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
  min-height: 400px;
}

.weak-points-section,
.excellent-points-section {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
}

.weak-points-section h4,
.excellent-points-section h4 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 18px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-icon {
  font-size: 20px;
}

.count-badge {
  background: #f56c6c;
  color: white;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.count-badge.excellent {
  background: #67c23a;
}

.weak-points-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 15px;
}

.weak-point-card {
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  padding: 15px;
  background: #fafafa;
  transition: transform 0.3s, box-shadow 0.3s;
}

.weak-point-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e0e0e0;
}

.point-name {
  font-weight: 600;
  color: #333;
  font-size: 15px;
}

.mastery-badge {
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 500;
}

.mastery-badge.excellent {
  background: #d4edda;
  color: #155724;
}

.mastery-badge.good {
  background: #d1ecf1;
  color: #0c5460;
}

.mastery-badge.fair {
  background: #fff3cd;
  color: #856404;
}

.mastery-badge.weak {
  background: #f8d7da;
  color: #721c24;
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
}

.stat-row .label {
  color: #666;
}

.stat-row .value {
  font-weight: 500;
  color: #333;
}

.stat-row .value.error {
  color: #f56c6c;
}

.question-types {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid #e0e0e0;
  font-size: 13px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.question-types .label {
  color: #666;
  font-weight: 500;
}

.question-types .value {
  color: #409eff;
}

.excellent-points-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
}

.excellent-point-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 8px;
  padding: 15px;
  transition: transform 0.3s, box-shadow 0.3s;
}

.excellent-point-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(102, 126, 234, 0.4);
}

.excellent-point-card .point-name {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 8px;
}

.excellent-point-card .mastery-value {
  font-size: 24px;
  font-weight: 700;
  margin-bottom: 8px;
}

.progress-bar {
  width: 100%;
  height: 6px;
  background: rgba(255, 255, 255, 0.3);
  border-radius: 3px;
  overflow: hidden;
  margin-bottom: 8px;
}

.progress-fill {
  height: 100%;
  background: white;
  border-radius: 3px;
  transition: width 0.5s ease;
}

.mastery-info {
  font-size: 12px;
  opacity: 0.9;
}

.no-data {
  text-align: center;
  padding: 60px 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.no-data-icon {
  font-size: 64px;
  margin-bottom: 20px;
}

.no-data p {
  margin: 10px 0;
  color: #666;
}

.no-data .hint {
  font-size: 14px;
  color: #999;
}

@media (max-width: 768px) {
  .stats-cards {
    grid-template-columns: repeat(2, 1fr);
  }

  .weak-points-list,
  .excellent-points-grid {
    grid-template-columns: 1fr;
  }

  .heatmap-header {
    flex-direction: column;
    gap: 15px;
  }
}
</style>