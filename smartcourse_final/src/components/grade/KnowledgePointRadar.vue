<template>
  <div class="knowledge-point-radar">
    <!-- 组件头部 -->
    <div class="radar-header">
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

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <div class="loading-spinner"></div>
      <p>正在加载雷达图数据...</p>
    </div>

    <!-- 雷达图内容 -->
    <div v-else-if="radarData && radarData.knowledgePoints && radarData.knowledgePoints.length > 0" class="radar-content">
      <!-- 学生信息卡片 -->
      <div class="student-info-card">
        <div class="info-header">
          <div class="avatar">{{ getInitials(radarData.studentName) }}</div>
          <div class="info-text">
            <h4>{{ radarData.studentName }}</h4>
            <p class="student-id">学号：{{ radarData.studentId || props.studentId }}</p>
          </div>
        </div>
        <div class="info-stats">
          <div class="stat">
            <span class="stat-value">{{ radarData.knowledgePoints.length }}</span>
            <span class="stat-label">知识点总数</span>
          </div>
          <div class="stat">
            <span class="stat-value">{{ averageMastery.toFixed(1) }}%</span>
            <span class="stat-label">平均掌握度</span>
          </div>
          <div class="stat">
            <span class="stat-value">{{ radarData.weakKnowledgePoints?.length || 0 }}</span>
            <span class="stat-label">薄弱知识点</span>
          </div>
        </div>
      </div>

      <!-- 雷达图 -->
      <div class="chart-wrapper">
        <GradeChart
          title="知识点掌握度雷达图"
          :data="chartData"
          type="radar"
          :radarIndicators="radarIndicators"
        />
        <!-- 图例说明 -->
        <div class="chart-legend">
          <div class="legend-item">
            <span class="legend-color excellent"></span>
            <span>优秀 (≥85%)</span>
          </div>
          <div class="legend-item">
            <span class="legend-color good"></span>
            <span>良好 (70-84%)</span>
          </div>
          <div class="legend-item">
            <span class="legend-color fair"></span>
            <span>中等 (60-69%)</span>
          </div>
          <div class="legend-item">
            <span class="legend-color weak"></span>
            <span>薄弱 (&lt;60%)</span>
          </div>
        </div>
      </div>

      <!-- 知识点详细列表 -->
      <div class="knowledge-points-section">
        <div class="section-tabs">
          <button
            :class="['tab-btn', { active: activeTab === 'all' }]"
            @click="activeTab = 'all'"
          >
            全部知识点 ({{ radarData.knowledgePoints.length }})
          </button>
          <button
            :class="['tab-btn', { active: activeTab === 'weak' }]"
            @click="activeTab = 'weak'"
          >
            薄弱知识点 ({{ radarData.weakKnowledgePoints?.length || 0 }})
          </button>
          <button
            :class="['tab-btn', { active: activeTab === 'excellent' }]"
            @click="activeTab = 'excellent'"
          >
            优秀掌握 ({{ excellentKnowledgePoints.length }})
          </button>
        </div>

        <!-- 全部知识点 -->
        <div v-show="activeTab === 'all'" class="knowledge-points-list">
          <div
            v-for="point in sortedKnowledgePoints"
            :key="point.knowledgePointId"
            class="knowledge-point-card"
          >
            <div class="card-header">
              <span class="point-name">{{ point.knowledgePointName }}</span>
              <span class="mastery-badge" :class="getMasteryClass(point.masteryLevel)">
                {{ point.masteryLevel.toFixed(1) }}%
              </span>
            </div>
            <div class="card-body">
              <div class="progress-bar">
                <div
                  class="progress-fill"
                  :class="getMasteryClass(point.masteryLevel)"
                  :style="{ width: point.masteryLevel + '%' }"
                ></div>
              </div>
              <div class="course-info">
                <span class="course-tag">{{ point.courseName }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 薄弱知识点 -->
        <div v-show="activeTab === 'weak'" class="weak-knowledge-points">
          <div v-if="!radarData.weakKnowledgePoints || radarData.weakKnowledgePoints.length === 0" class="empty-state">
            <div class="empty-icon">🎉</div>
            <p>太棒了！没有薄弱知识点</p>
          </div>
          <div
            v-else
            v-for="point in radarData.weakKnowledgePoints"
            :key="point.knowledgePointId"
            class="weak-point-card"
          >
            <div class="card-header">
              <span class="point-name">
                <span class="warning-icon">⚠️</span>
                {{ point.knowledgePointName }}
              </span>
              <span class="mastery-badge weak">
                {{ point.masteryLevel.toFixed(1) }}%
              </span>
            </div>
            <div class="card-body">
              <div class="progress-bar">
                <div
                  class="progress-fill weak"
                  :style="{ width: point.masteryLevel + '%' }"
                ></div>
              </div>
              <div class="course-info">
                <span class="course-tag">{{ point.courseName }}</span>
              </div>
              <div v-if="point.aiSuggestion" class="ai-suggestion">
                <div class="suggestion-header">
                  <span class="ai-icon">🤖</span>
                  <span class="suggestion-title">AI 学习建议</span>
                </div>
                <p class="suggestion-text">{{ point.aiSuggestion }}</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 优秀掌握 -->
        <div v-show="activeTab === 'excellent'" class="excellent-knowledge-points">
          <div v-if="excellentKnowledgePoints.length === 0" class="empty-state">
            <div class="empty-icon">💪</div>
            <p>继续努力，争取更多优秀掌握的知识点！</p>
          </div>
          <div
            v-for="point in excellentKnowledgePoints"
            :key="point.knowledgePointId"
            class="excellent-point-card"
          >
            <div class="card-icon">🌟</div>
            <div class="card-content">
              <div class="point-name">{{ point.knowledgePointName }}</div>
              <div class="mastery-value">{{ point.masteryLevel.toFixed(1) }}%</div>
              <div class="course-tag">{{ point.courseName }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 无数据提示 -->
    <div v-else-if="!loading" class="no-data">
      <div class="no-data-icon">📊</div>
      <p>暂无知识点数据</p>
      <p class="hint">请先完成相关课程任务以生成知识点分析</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { gradeAnalysisService } from '@/services/gradeAnalysis.service'
import GradeChart from './GradeChart.vue'
import type { KnowledgePointRadar } from '@/types/grade'

interface Props {
  studentId: number
  title?: string
  subtitle?: string
  autoLoad?: boolean
  weakThreshold?: number
  excellentThreshold?: number
}

const props = withDefaults(defineProps<Props>(), {
  title: '全课程知识点掌握雷达图',
  subtitle: '可视化展示跨课程的知识点掌握情况',
  autoLoad: true,
  weakThreshold: 60,
  excellentThreshold: 85
})

const emit = defineEmits<{
  (e: 'dataLoaded', data: any): void
  (e: 'error', error: any): void
}>()

const loading = ref(false)
const radarData = ref<any | null>(null)
const activeTab = ref<'all' | 'weak' | 'excellent'>('all')

// ------------------------------------------------------------------
// 修改点：直接返回原始对象数组
// GradeChart 会负责处理数据提取，不要在这里把它变成 [{value: [...]}]
// ------------------------------------------------------------------
const chartData = computed(() => {
  if (!radarData.value || !radarData.value.knowledgePoints || radarData.value.knowledgePoints.length === 0) {
    return []
  }
  // 直接返回原始的知识点数组
  return radarData.value.knowledgePoints
})

// 雷达图指示器 (Dimensions)
const radarIndicators = computed(() => {
  if (!radarData.value || !radarData.value.knowledgePoints) return []
  
  return radarData.value.knowledgePoints.map((point: any) => ({
    name: point.knowledgePointName,
    max: 100 
  }))
})

// 计算平均掌握度
const averageMastery = computed(() => {
  if (!radarData.value || !radarData.value.knowledgePoints || radarData.value.knowledgePoints.length === 0) return 0
  const sum = radarData.value.knowledgePoints.reduce((acc: number, point: any) => acc + point.masteryLevel, 0)
  return sum / radarData.value.knowledgePoints.length
})

// 优秀知识点（掌握度≥85%）
const excellentKnowledgePoints = computed(() => {
  if (!radarData.value || !radarData.value.knowledgePoints) return []
  return radarData.value.knowledgePoints
    .filter((point: any) => point.masteryLevel >= props.excellentThreshold)
    .sort((a: any, b: any) => b.masteryLevel - a.masteryLevel)
})

// 排序后的知识点列表（按掌握度从高到低）
const sortedKnowledgePoints = computed(() => {
  if (!radarData.value || !radarData.value.knowledgePoints) return []
  return [...radarData.value.knowledgePoints].sort((a: any, b: any) => b.masteryLevel - a.masteryLevel)
})

// 获取掌握度等级样式类
const getMasteryClass = (masteryLevel: number): string => {
  if (masteryLevel >= 85) return 'excellent'
  if (masteryLevel >= 70) return 'good'
  if (masteryLevel >= 60) return 'fair'
  return 'weak'
}

// 获取姓名首字母
const getInitials = (name: string): string => {
  if (!name) return 'S'
  return name.charAt(0).toUpperCase()
}

// 加载数据
const loadRadarData = async () => {
  if (!props.studentId) return
  
  loading.value = true
  try {
    console.log('正在请求全课程知识点雷达图数据，学生ID:', props.studentId)
    
    const data = await gradeAnalysisService.getAllCoursesKnowledgePointRadar(props.studentId)
    
    console.log('收到知识点雷达图数据:', data)
    radarData.value = data
    emit('dataLoaded', data)
  } catch (error) {
    console.error('加载知识点雷达图失败:', error)
    emit('error', error)
    radarData.value = null
  } finally {
    loading.value = false
  }
}

// 刷新数据
const refreshData = () => {
  loadRadarData()
}

// 监听学生ID变化
watch(() => props.studentId, (newVal) => {
  if (newVal) {
    loadRadarData()
  }
})

onMounted(() => {
  if (props.autoLoad && props.studentId) {
    loadRadarData()
  }
})

// 暴露方法给父组件
defineExpose({
  loadRadarData,
  refreshData
})
</script>

<style scoped>
.knowledge-point-radar {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.radar-header {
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

.radar-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.student-info-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 12px;
  padding: 25px;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.info-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 20px;
}

.avatar {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 700;
  backdrop-filter: blur(10px);
}

.info-text h4 {
  margin: 0 0 5px 0;
  font-size: 20px;
  font-weight: 600;
}

.student-id {
  margin: 0;
  font-size: 14px;
  opacity: 0.9;
}

.info-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.stat {
  text-align: center;
}

.stat-value {
  display: block;
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 5px;
}

.stat-label {
  display: block;
  font-size: 13px;
  opacity: 0.9;
}

.chart-wrapper {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
  min-height: 450px;
  /* 确保图表有足够空间 */
  display: flex;
  flex-direction: column; 
}

.chart-legend {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 15px;
  padding-top: 15px;
  border-top: 1px solid #e0e0e0;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #666;
}

.legend-color {
  width: 16px;
  height: 16px;
  border-radius: 3px;
}

.legend-color.excellent { background: linear-gradient(135deg, #667eea, #764ba2); }
.legend-color.good { background: linear-gradient(135deg, #00d2ff, #3a7bd5); }
.legend-color.fair { background: linear-gradient(135deg, #ffd89b, #19547b); }
.legend-color.weak { background: linear-gradient(135deg, #f093fb, #f5576c); }

.knowledge-points-section {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
}

.section-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  border-bottom: 2px solid #f0f0f0;
}

.tab-btn {
  background: none;
  border: none;
  padding: 12px 20px;
  cursor: pointer;
  font-size: 15px;
  color: #666;
  border-bottom: 3px solid transparent;
  transition: all 0.3s;
  position: relative;
  top: 2px;
}

.tab-btn:hover { color: #409eff; }
.tab-btn.active { color: #409eff; font-weight: 600; border-bottom-color: #409eff; }

.knowledge-points-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 15px;
}

.knowledge-point-card {
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  padding: 15px;
  background: #fafafa;
  transition: transform 0.3s, box-shadow 0.3s;
}

.knowledge-point-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.point-name {
  font-weight: 600;
  color: #333;
  font-size: 15px;
  flex: 1;
}

.mastery-badge {
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
  margin-left: 10px;
}

.mastery-badge.excellent { background: #d4edda; color: #155724; }
.mastery-badge.good { background: #d1ecf1; color: #0c5460; }
.mastery-badge.fair { background: #fff3cd; color: #856404; }
.mastery-badge.weak { background: #f8d7da; color: #721c24; }

.card-body { display: flex; flex-direction: column; gap: 10px; }

.progress-bar {
  width: 100%;
  height: 8px;
  background: #e0e0e0;
  border-radius: 4px;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.5s ease;
}

.progress-fill.excellent { background: linear-gradient(90deg, #667eea, #764ba2); }
.progress-fill.good { background: linear-gradient(90deg, #00d2ff, #3a7bd5); }
.progress-fill.fair { background: linear-gradient(90deg, #ffd89b, #19547b); }
.progress-fill.weak { background: linear-gradient(90deg, #f093fb, #f5576c); }

.course-info { display: flex; align-items: center; }

.course-tag {
  display: inline-block;
  padding: 4px 10px;
  background: #e8f4ff;
  color: #409eff;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.weak-knowledge-points {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.weak-point-card {
  border: 2px solid #f8d7da;
  border-radius: 8px;
  padding: 15px;
  background: #fff5f5;
}

.warning-icon { margin-right: 5px; }

.ai-suggestion {
  margin-top: 12px;
  padding: 12px;
  background: white;
  border-radius: 6px;
  border-left: 3px solid #409eff;
}

.suggestion-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.ai-icon { font-size: 18px; }
.suggestion-title { font-weight: 600; color: #409eff; font-size: 14px; }
.suggestion-text { margin: 0; font-size: 13px; color: #666; line-height: 1.6; }

.excellent-knowledge-points {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
}

.excellent-point-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  transition: transform 0.3s, box-shadow 0.3s;
}

.excellent-point-card:hover {
  transform: translateY(-4px) scale(1.02);
  box-shadow: 0 8px 20px rgba(102, 126, 234, 0.4);
}

.card-icon { font-size: 36px; margin-bottom: 10px; }
.card-content .point-name { font-size: 16px; font-weight: 600; margin-bottom: 8px; }
.mastery-value { font-size: 32px; font-weight: 700; margin-bottom: 8px; }
.card-content .course-tag { background: rgba(255, 255, 255, 0.3); color: white; backdrop-filter: blur(10px); }

.empty-state { text-align: center; padding: 40px 20px; color: #999; }
.empty-icon { font-size: 48px; margin-bottom: 15px; }
.empty-state p { margin: 0; font-size: 15px; }

.no-data {
  text-align: center;
  padding: 60px 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.no-data-icon { font-size: 64px; margin-bottom: 20px; }
.no-data p { margin: 10px 0; color: #666; }
.no-data .hint { font-size: 14px; color: #999; }

@media (max-width: 768px) {
  .info-stats { grid-template-columns: repeat(3, 1fr); gap: 10px; }
  .stat-value { font-size: 20px; }
  .stat-label { font-size: 11px; }
  .section-tabs { flex-wrap: wrap; }
  .knowledge-points-list, .excellent-knowledge-points { grid-template-columns: 1fr; }
  .radar-header { flex-direction: column; gap: 15px; }
}
</style>