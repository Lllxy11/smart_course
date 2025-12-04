<template>
  <div class="grade-analysis-view">
    <div class="page-header">
      <h1>我的成绩分析</h1>
      <div class="header-actions">
        <button @click="goBack" class="back-btn">返回</button>
      </div>
    </div>

    <div class="course-selector">
      <label for="courseSelect">选择课程：</label>
      <select id="courseSelect" v-model="selectedCourseId" @change="loadGradeData" class="course-select">
        <option value="">请选择课程</option>
        <option v-for="course in courses" :key="course.id" :value="course.id">
          {{ course.name }}
        </option>
      </select>
    </div>

    <div v-if="loading" class="loading-container">
      <div class="loading-spinner"></div>
      <p>正在加载成绩数据...</p>
    </div>

    <div v-else-if="gradeData" class="grade-analysis-content">
      <!-- 成绩概览 -->
      <div class="grade-overview">
        <div class="overview-stats">
          <div class="stat-item">
            <div class="stat-value">{{ formatGrade(gradeData.currentGrade) }}</div>
            <div class="stat-label">当前成绩</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ formatPercentage(gradeData.completionRate) }}%</div>
            <div class="stat-label">完成度</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ gradeData.classRank }}</div>
            <div class="stat-label">班级排名</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ gradeData.totalStudents }}</div>
            <div class="stat-label">班级总人数</div>
          </div>
        </div>
      </div>

      <!-- 标签页切换 -->
      <div class="analysis-tabs">
        <button :class="['tab-btn', { active: activeTab === 'overview' }]" @click="activeTab = 'overview'">
          📊 成绩概览
        </button>
        <button :class="['tab-btn', { active: activeTab === 'knowledge' }]" @click="activeTab = 'knowledge'">
          🧠 知识点分析
        </button>
        <button :class="['tab-btn', { active: activeTab === 'personal' }]" @click="activeTab = 'personal'">
          👤 个人分析
        </button>
      </div>

      <!-- 标签页内容 -->
      <div class="tab-content">
        <!-- 成绩概览标签页 -->
        <div v-show="activeTab === 'overview'" class="overview-tab">
          <div class="charts-section">
            <div class="chart-container">
              <GradeChart 
                title="成绩分布统计"
                :data="gradeDistributionData"
                type="bar"
                yAxisLabel="数量"
                :showControls="false" 
              />
            </div>
            <div class="chart-container">
              <GradeChart 
                title="成绩分布比例"
                :data="gradeDistributionData"
                type="pie"
                :showControls="false" 
              />
            </div>
            <div class="chart-container full-width">
              <template v-if="gradeTrendData.length >= 3">
                <GradeChart 
                  title="成绩趋势变化"
                  :data="gradeTrendData"
                  type="line"
                  :showControls="false" 
                />
              </template>
              <template v-else>
                <div class="no-trend-data">
                  <div class="no-data-icon">📈</div>
                  <p>暂无足够数据展示成绩趋势</p>
                  <p class="hint">至少需要3次任务记录</p>
                </div>
              </template>
            </div>
          </div>

          <!-- 学习建议 -->
          <div v-if="gradeData.learningSuggestions && gradeData.learningSuggestions.length > 0" class="suggestions-section">
            <h3>💡 学习建议</h3>
            <div class="suggestions-list">
              <div v-for="(suggestion, index) in gradeData.learningSuggestions" :key="index" class="suggestion-item">
                {{ suggestion }}
              </div>
            </div>
          </div>
        </div>

        <!-- 知识点分析标签页 -->
        <div v-show="activeTab === 'knowledge'" class="knowledge-tab">
          <KnowledgePointRadar
            v-if="studentId"
            :studentId="studentId"
            @dataLoaded="handleRadarLoaded"
            @error="handleRadarError"
          />
        </div>

        <!-- 个人分析标签页 -->
        <div v-show="activeTab === 'personal'" class="personal-tab">
          <div v-if="loadingPersonalAnalysis" class="loading-container">
            <div class="loading-spinner"></div>
            <p>正在加载个人分析数据...</p>
          </div>
          <div v-else-if="personalAnalysisData" class="personal-analysis-content">
            <!-- 整体评价 -->
            <div class="analysis-section">
              <h3>🎯 整体评价</h3>
              <div class="overall-evaluation">
                <p>{{ personalAnalysisData.overallEvaluation }}</p>
              </div>
            </div>

            <!-- 学科表现 -->
            <div class="analysis-section" v-if="personalAnalysisData.subjectPerformances.length > 0">
              <h3>📚 学科表现</h3>
              <div class="subject-performance-grid">
                <div 
                  v-for="subject in personalAnalysisData.subjectPerformances" 
                  :key="subject.courseId" 
                  class="subject-card"
                >
                  <div class="subject-header">
                    <span class="subject-name">{{ subject.courseName }}</span>
                    <span class="subject-level" :class="'level-' + subject.level">{{ subject.level }}</span>
                  </div>
                  <div class="subject-score">{{ subject.score.toFixed(1) }}分</div>
                  <div v-if="subject.improvementRate" class="improvement-rate">
                    <span v-if="subject.improvementRate > 0" class="positive">
                      ↑ {{ subject.improvementRate.toFixed(1) }}%
                    </span>
                    <span v-else-if="subject.improvementRate < 0" class="negative">
                      ↓ {{ Math.abs(subject.improvementRate).toFixed(1) }}%
                    </span>
                    <span v-else class="neutral">
                      → 持平
                    </span>
                  </div>
                </div>
              </div>
            </div>

            <!-- 分析文本 -->
            <div class="analysis-section" v-if="personalAnalysisData.analysisText.length > 0">
              <h3>📋 详细分析</h3>
              <div class="analysis-text-list">
                <div v-for="(text, idx) in personalAnalysisData.analysisText" :key="idx" class="analysis-text-item">
                  {{ text }}
                </div>
              </div>
            </div>

            <!-- AI建议 -->
            <div class="analysis-section" v-if="personalAnalysisData.aiSuggestions.length > 0">
              <h3>🤖 AI 学习建议</h3>
              <div class="ai-suggestions-grid">
                <div v-for="(suggestion, idx) in personalAnalysisData.aiSuggestions" :key="idx" class="ai-suggestion-card">
                  <div class="suggestion-icon">💡</div>
                  <div class="suggestion-text">{{ suggestion }}</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-else-if="!loading && selectedCourseId" class="no-data">
      <div class="no-data-icon">📊</div>
      <p>暂无成绩数据</p>
      <p class="hint">请完成课程任务后查看成绩分析</p>
    </div>

    <div v-else class="initial-state">
      <div class="initial-content">
        <div class="initial-icon">📊</div>
        <h3>欢迎使用成绩分析</h3>
        <p>请从上方选择课程开始查看成绩分析</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useLearnStore } from '@/stores/learn'
import { storeToRefs } from 'pinia'
import { gradeAnalysisService } from '@/services/gradeAnalysis.service'
import GradeChart from '@/components/grade/GradeChart.vue'
import KnowledgePointRadar from '@/components/grade/KnowledgePointRadar.vue'

const router = useRouter()
const authStore = useAuthStore()
const { user } = storeToRefs(authStore)
const learnStore = useLearnStore()
const { courses: studentCourses } = storeToRefs(learnStore)

const loading = ref(false)
const courses = ref<Array<{id: number, name: string}>>([])
const selectedCourseId = ref<number | null>(null)
const gradeData = ref<any>(null)

// 标签页状态
const activeTab = ref<'overview' | 'knowledge' | 'personal'>('overview')

// 个人分析数据
const loadingPersonalAnalysis = ref(false)
const personalAnalysisData = ref<any>(null)

// 学生ID
const studentId = computed(() => user.value?.studentId)

// 成绩分布数据
const gradeDistributionData = computed(() => {
  if (!gradeData.value) return []
  const dist = gradeData.value.statistics?.gradeDistribution
  if (dist) {
    return [
      { taskName: '优秀(90-100)', value: dist['优秀'] || 0 },
      { taskName: '良好(80-89)', value: dist['良好'] || 0 },
      { taskName: '中等(70-79)', value: dist['中等'] || 0 },
      { taskName: '及格(60-69)', value: dist['及格'] || 0 },
      { taskName: '不及格(0-59)', value: dist['不及格'] || 0 }
    ]
  }
  return []
})

// 成绩趋势数据
const gradeTrendData = computed(() => {
  if (!gradeData.value || !gradeData.value.gradeTrend) return []
  const sorted = [...gradeData.value.gradeTrend].sort((a: any, b: any) => {
    return new Date(a.date).getTime() - new Date(b.date).getTime()
  })
  return sorted.map((trend: any) => ({
    date: `${trend.taskTitle}${trend.date ? ' ' + trend.date.slice(5, 10) : ''}`,
    score: formatGrade(trend.score),
    taskType: trend.taskType
  }))
})

const goBack = () => {
  router.go(-1)
}

// 加载课程列表
const loadCourses = async () => {
  try {
    const sid = studentId.value
    if (!sid) return
    await learnStore.getCurrntCourse(sid)
    courses.value = studentCourses.value.map(c => ({
      id: c.courseId,
      name: c.courseName
    }))
  } catch (error) {
    console.error('加载课程列表失败:', error)
  }
}

// 加载成绩数据
const loadGradeData = async () => {
  if (!selectedCourseId.value) return
  loading.value = true
  try {
    const sid = studentId.value
    if (!sid) {
      alert('未获取到学生ID，请重新登录')
      loading.value = false
      return
    }
    gradeData.value = await gradeAnalysisService.getStudentGradeAnalysis(sid, selectedCourseId.value)
  } catch (error) {
    console.error('加载成绩数据失败:', error)
  } finally {
    loading.value = false
  }
}

// 加载个人分析数据
const loadPersonalAnalysis = async () => {
  // 使用现有的学生成绩分析API来代替未实现的个人分析API
  if (!selectedCourseId.value) {
    console.warn('无法加载个人分析：未选择课程')
    loadingPersonalAnalysis.value = false
    return
  }
  
  const sid = studentId.value
  if (!sid) {
    console.warn('无法加载个人分析：未获取到学生ID')
    loadingPersonalAnalysis.value = false
    return
  }
  
  loadingPersonalAnalysis.value = true
  try {
    // 使用现有的学生成绩分析API
    const analysisData = await gradeAnalysisService.getStudentGradeAnalysis(sid, selectedCourseId.value)
    
    // 构造个人分析数据格式
    personalAnalysisData.value = {
      studentId: analysisData.studentId,
      studentName: analysisData.studentName,
      subjectPerformances: [{
        courseId: analysisData.courseId,
        courseName: analysisData.courseName,
        score: analysisData.currentGrade,
        level: analysisData.gradeLevel,
        improvementRate: 0 // 这个数据需要从API获取或计算
      }],
      analysisText: analysisData.learningSuggestions || [],
      aiSuggestions: analysisData.learningSuggestions || [],
      overallEvaluation: `您在${analysisData.courseName}课程中的成绩为${analysisData.currentGrade}分，等级为${analysisData.gradeLevel}。`
    }
  } catch (error) {
    console.error('加载个人分析失败:', error)
  } finally {
    loadingPersonalAnalysis.value = false
  }
}

// 雷达图加载回调
const handleRadarLoaded = (data: any) => {
  console.log('雷达图数据加载完成:', data)
}

const handleRadarError = (error: any) => {
  console.error('雷达图加载失败:', error)
}

const formatGrade = (grade: any): string => {
  if (grade === null || grade === undefined || grade === '') return '0.0'
  const num = parseFloat(grade)
  if (isNaN(num)) return '0.0'
  return num.toFixed(1)
}

const formatPercentage = (percentage: any): string => {
  if (percentage === null || percentage === undefined || percentage === '') return '0.0'
  const num = parseFloat(percentage)
  if (isNaN(num)) return '0.0'
  if (num <= 1) return (num * 100).toFixed(1)
  return num.toFixed(1)
}

// 监听标签页切换
watch(activeTab, (newTab) => {
  if (newTab === 'personal' && !personalAnalysisData.value) {
    loadPersonalAnalysis()
  }
})

onMounted(() => {
  loadCourses()
})
</script>

<style scoped>
.grade-analysis-view {
  padding: 20px;
  width: 100%;
  max-width: none;
  margin: 0;
  box-sizing: border-box;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-shrink: 0;
}

.page-header h1 {
  margin: 0;
  color: #333;
  font-size: 24px;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.back-btn {
  background: #6c757d;
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s;
}

.back-btn:hover {
  background: #5a6268;
}

.course-selector {
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.course-selector label {
  font-weight: 500;
  color: #333;
}

.course-select {
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 14px;
  min-width: 200px;
}

.loading-container {
  text-align: center;
  padding: 50px;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.loading-spinner {
  border: 4px solid #f3f3f3;
  border-top: 4px solid #007bff;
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

.grade-overview {
  margin-bottom: 20px;
  flex-shrink: 0;
}

.overview-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 15px;
}

.stat-item {
  background: white;
  padding: 15px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  text-align: center;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #007bff;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 12px;
  color: #666;
}

.grade-analysis-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* 标签页样式 */
.analysis-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  border-bottom: 2px solid #e0e0e0;
  flex-shrink: 0;
}

.tab-btn {
  background: none;
  border: none;
  padding: 12px 24px;
  cursor: pointer;
  font-size: 15px;
  color: #666;
  border-bottom: 3px solid transparent;
  transition: all 0.3s;
  position: relative;
  top: 2px;
  font-weight: 500;
}

.tab-btn:hover {
  color: #409eff;
}

.tab-btn.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: 600;
}

.tab-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.overview-tab,
.knowledge-tab,
.personal-tab {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.charts-section {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-bottom: 20px;
  width: 100%;
  flex: 1;
  min-height: 0;
}

.chart-container {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  min-height: 300px;
  width: 100%;
  display: flex;
  flex-direction: column;
}

.chart-container.full-width {
  grid-column: 1 / -1;
  min-height: 350px;
  width: 100%;
}

.no-trend-data {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 40px;
  color: #999;
}

.no-trend-data .no-data-icon {
  font-size: 48px;
  margin-bottom: 15px;
}

.no-trend-data p {
  margin: 5px 0;
}

.no-trend-data .hint {
  font-size: 13px;
  color: #bbb;
}

.suggestions-section {
  margin-top: 20px;
  width: 100%;
  flex-shrink: 0;
}

.suggestions-section h3 {
  margin-bottom: 15px;
  color: #333;
  font-size: 18px;
}

.suggestions-list {
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  width: 100%;
}

.suggestion-item {
  padding: 10px;
  background: #f8f9fa;
  border-radius: 6px;
  border-left: 4px solid #409eff;
  color: #333;
  margin-bottom: 10px;
}

.suggestion-item:last-child {
  margin-bottom: 0;
}

/* 个人分析标签页 */
.personal-analysis-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.analysis-section {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
}

.analysis-section h3 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 18px;
}

.overall-evaluation {
  padding: 15px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 8px;
  font-size: 15px;
  line-height: 1.6;
}

.overall-evaluation p {
  margin: 0;
}

.subject-performance-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
}

.subject-card {
  background: #f8f9fa;
  border-radius: 8px;
  padding: 15px;
  transition: transform 0.3s, box-shadow 0.3s;
}

.subject-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.subject-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.subject-name {
  font-weight: 600;
  color: #333;
  font-size: 15px;
}

.subject-level {
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.subject-level.level-优秀 {
  background: #d4edda;
  color: #155724;
}

.subject-level.level-良好 {
  background: #d1ecf1;
  color: #0c5460;
}

.subject-level.level-中等 {
  background: #fff3cd;
  color: #856404;
}

.subject-level.level-及格 {
  background: #f8d7da;
  color: #721c24;
}

.subject-score {
  font-size: 24px;
  font-weight: 700;
  color: #409eff;
  margin-bottom: 8px;
}

.improvement-rate {
  font-size: 13px;
  font-weight: 500;
}

.improvement-rate .positive {
  color: #67c23a;
}

.improvement-rate .negative {
  color: #f56c6c;
}

.improvement-rate .neutral {
  color: #909399;
}

.analysis-text-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.analysis-text-item {
  padding: 12px;
  background: #f8f9fa;
  border-radius: 6px;
  border-left: 3px solid #409eff;
  color: #666;
  line-height: 1.6;
}

.ai-suggestions-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 15px;
}

.ai-suggestion-card {
  display: flex;
  gap: 12px;
  padding: 15px;
  background: #e8f4ff;
  border-radius: 8px;
  border: 1px solid #b3d8ff;
}

.suggestion-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.suggestion-text {
  flex: 1;
  color: #333;
  line-height: 1.6;
  font-size: 14px;
}

.no-data {
  text-align: center;
  padding: 50px;
  color: #666;
  width: 100%;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.no-data-icon {
  font-size: 64px;
  margin-bottom: 20px;
}

.no-data p {
  margin: 10px 0;
}

.no-data .hint {
  font-size: 14px;
  color: #999;
}

.initial-state {
  text-align: center;
  padding: 50px;
  color: #666;
  width: 100%;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.initial-content {
  text-align: center;
}

.initial-icon {
  font-size: 48px;
  margin-bottom: 20px;
}

.initial-content h3 {
  margin-bottom: 10px;
  font-size: 24px;
}

.initial-content p {
  font-size: 16px;
}

@media (max-width: 768px) {
  .grade-analysis-view {
    padding: 15px;
  }

  .charts-section {
    grid-template-columns: 1fr;
  }

  .overview-stats {
    grid-template-columns: repeat(2, 1fr);
  }

  .page-header {
    flex-direction: column;
    gap: 10px;
    align-items: flex-start;
  }

  .analysis-tabs {
    overflow-x: auto;
    flex-wrap: nowrap;
  }

  .tab-btn {
    padding: 10px 16px;
    font-size: 14px;
    white-space: nowrap;
  }

  .subject-performance-grid,
  .ai-suggestions-grid {
    grid-template-columns: 1fr;
  }
}