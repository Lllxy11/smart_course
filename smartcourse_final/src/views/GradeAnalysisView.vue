<template>
  <div class="grade-analysis-view">
    <!-- 页面头部 -->
    <div class="page-header">
      <h1>{{ isTeacher ? '成绩分析管理' : '我的成绩分析' }}</h1>
      <div class="header-actions">
        <button @click="goBack" class="back-btn">返回</button>
        <button v-if="isTeacher" @click="exportGradeReport" class="export-btn" :disabled="loading || !selectedCourseId">
          <span v-if="loading">导出中...</span>
          <span v-else>导出成绩报表</span>
        </button>
        <button v-if="isTeacher && selectedCourseId" @click="exportTeachingReview" class="export-btn" :disabled="exportingReview">
          <span v-if="exportingReview">导出教学回顾...</span>
          <span v-else>导出教学回顾</span>
        </button>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <div class="loading-spinner"></div>
      <p>正在加载成绩数据...</p>
    </div>

    <!-- 成绩分析内容 -->
    <div v-else-if="gradeData" class="grade-analysis-content">
      <!-- 成绩概览 -->
      <div class="grade-overview">
        <div class="overview-stats">
          <div class="stat-item">
            <div class="stat-value">{{ isTeacher ? gradeData.totalStudents : formatGrade(gradeData.currentGrade) }}</div>
            <div class="stat-label">{{ isTeacher ? '总学生数' : '当前成绩' }}</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ isTeacher ? formatGrade(gradeData.averageScore) : formatPercentage(gradeData.gradePercentage) + '%' }}</div>
            <div class="stat-label">{{ isTeacher ? '平均分' : '完成度' }}</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ isTeacher ? formatGrade(gradeData.highestScore) : gradeData.classRank }}</div>
            <div class="stat-label">{{ isTeacher ? '最高分' : '班级排名' }}</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ isTeacher ? formatGrade(gradeData.lowestScore) : gradeData.totalStudents }}</div>
            <div class="stat-label">{{ isTeacher ? '最低分' : '班级总人数' }}</div>
          </div>
        </div>
      </div>

      <!-- 教师端：标签页切换 -->
      <div v-if="isTeacher" class="analysis-tabs">
        <button :class="['tab-btn', { active: activeTab === 'overview' }]" @click="activeTab = 'overview'">
          📊 成绩概览
        </button>
        <button :class="['tab-btn', { active: activeTab === 'distribution' }]" @click="activeTab = 'distribution'">
          📈 成绩分布
        </button>
        <button :class="['tab-btn', { active: activeTab === 'knowledge' }]" @click="activeTab = 'knowledge'">
          🧠 知识点分析
        </button>
        <button :class="['tab-btn', { active: activeTab === 'teaching' }]" @click="activeTab = 'teaching'">
          📝 教学回顾
        </button>
      </div>

      <!-- 标签页内容 -->
      <div v-if="isTeacher" class="tab-content">
        <!-- 成绩概览标签页 -->
        <div v-show="activeTab === 'overview'" class="overview-tab">
          <div class="charts-section">
            <div class="chart-container">
              <GradeChart title="成绩分布统计" :data="gradeDistributionData" type="bar" :showControls="false" />
            </div>
            <div class="chart-container">
              <GradeChart title="成绩分布比例" :data="gradeDistributionData" type="pie" :showControls="false" />
            </div>
            <div class="chart-container full-width">
              <GradeChart title="学生成绩排名分布" :data="gradeTrendData" type="line" :showControls="false" />
            </div>
          </div>

          <!-- 学生成绩列表 -->
          <div v-if="gradeData.studentGrades" class="student-grades-section">
            <h3>学生成绩列表</h3>
            <div class="grades-table-container">
              <table class="grades-table">
                <thead>
                  <tr>
                    <th>排名</th>
                    <th>学生姓名</th>
                    <th>总成绩</th>
                    <th>百分比</th>
                    <th>等级</th>
                    <th v-if="!loadingStudentAnalysis">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="student in gradeData.studentGrades" :key="student.studentId">
                    <td>{{ student.rank }}</td>
                    <td>{{ student.studentName }}</td>
                    <td>{{ formatGrade(student.totalScore) }}/{{ formatGrade(student.maxScore) }}</td>
                    <td>{{ formatPercentage(student.percentage) }}%</td>
                    <td>
                      <span class="grade-badge" :class="'grade-' + getGradeClass(student.grade)">
                        {{ student.grade }}
                      </span>
                    </td>
                    <td v-if="!loadingStudentAnalysis">
                      <button @click="viewStudentAnalysis(student.studentId)" class="view-btn detail">
                        成绩详情
                      </button>
                      <button @click="viewStudentProfile(student.studentId)" class="view-profile-btn">
                        查看档案
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <!-- 成绩分布标签页 -->
        <div v-show="activeTab === 'distribution'" class="distribution-tab">
          <div v-if="loadingDistribution" class="loading-container">
            <div class="loading-spinner"></div>
            <p>正在加载成绩分布数据...</p>
          </div>
          <div v-else-if="classDistributionData" class="distribution-content">
            <div class="distribution-stats">
              <div class="stat-card">
                <div class="stat-label">平均分</div>
                <div class="stat-value">{{ classDistributionData.averageGrade.toFixed(1) }}</div>
              </div>
              <div class="stat-card">
                <div class="stat-label">中位数</div>
                <div class="stat-value">{{ classDistributionData.medianGrade.toFixed(1) }}</div>
              </div>
              <div class="stat-card">
                <div class="stat-label">标准差</div>
                <div class="stat-value">{{ classDistributionData.standardDeviation.toFixed(2) }}</div>
              </div>
              <div class="stat-card">
                <div class="stat-label">学生总数</div>
                <div class="stat-value">{{ classDistributionData.totalStudents }}</div>
              </div>
            </div>

            <div class="charts-grid">
              <div class="chart-box">
                <GradeChart
                  title="成绩区间分布"
                  :data="gradeRangeChartData"
                  type="bar"
                  yAxisLabel="学生数量"
                />
              </div>
              <div class="chart-box">
                <GradeChart
                  title="等级分布"
                  :data="gradeDistributionChartData"
                  type="pie"
                />
              </div>
            </div>
          </div>
        </div>

        <!-- 知识点分析标签页 -->
        <div v-show="activeTab === 'knowledge'" class="knowledge-tab">
          <KnowledgePointHeatmap
            v-if="selectedCourseId"
            :courseId="selectedCourseId"
            @dataLoaded="handleHeatmapLoaded"
            @error="handleHeatmapError"
          />
        </div>

        <!-- 教学回顾标签页 -->
        <div v-show="activeTab === 'teaching'" class="teaching-tab">
          <div v-if="loadingTeachingReview" class="loading-container">
            <div class="loading-spinner"></div>
            <p>正在生成教学回顾...</p>
          </div>
          <div v-else-if="teachingReviewData" class="teaching-review-content">
            <!-- 班级表现概况 -->
            <div class="review-section">
              <h3>📊 班级表现概况</h3>
              <div class="performance-cards">
                <div class="perf-card">
                  <div class="perf-label">班级平均分</div>
                  <div class="perf-value">{{ teachingReviewData.classPerformance.classAverage.toFixed(1) }}</div>
                </div>
                <div class="perf-card">
                  <div class="perf-label">最高分</div>
                  <div class="perf-value">{{ teachingReviewData.classPerformance.highestScore.toFixed(1) }}</div>
                </div>
                <div class="perf-card">
                  <div class="perf-label">最低分</div>
                  <div class="perf-value">{{ teachingReviewData.classPerformance.lowestScore.toFixed(1) }}</div>
                </div>
                <div class="perf-card">
                  <div class="perf-label">完成率</div>
                  <div class="perf-value">{{ teachingReviewData.classPerformance.completionRate.toFixed(1) }}%</div>
                </div>
              </div>
            </div>

            <!-- 薄弱知识点 -->
            <div class="review-section" v-if="teachingReviewData.weakKnowledgePoints.length > 0">
              <h3>⚠️ 薄弱知识点分析</h3>
              <div class="weak-points-grid">
                <div v-for="point in teachingReviewData.weakKnowledgePoints" :key="point.knowledgePointId" class="weak-point-item">
                  <div class="point-header">
                    <span class="point-name">{{ point.knowledgePointName }}</span>
                    <span class="error-rate">错误率: {{ point.errorRate.toFixed(1) }}%</span>
                  </div>
                  <div class="point-details">
                    <div class="detail-item">
                      <span class="label">平均掌握度:</span>
                      <span class="value">{{ point.averageMasteryLevel.toFixed(1) }}%</span>
                    </div>
                    <div class="detail-item">
                      <span class="label">错误次数:</span>
                      <span class="value">{{ point.errorCount }}次</span>
                    </div>
                    <div v-if="point.typicalQuestionTypes" class="detail-item">
                      <span class="label">典型题型:</span>
                      <span class="value">{{ point.typicalQuestionTypes }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 学生分层 -->
            <div class="review-section" v-if="teachingReviewData.studentLayers.length > 0">
              <h3>👥 学生分层分析</h3>
              <div class="student-layers">
                <div v-for="layer in teachingReviewData.studentLayers" :key="layer.layerName" class="layer-card">
                  <div class="layer-header">
                    <span class="layer-name">{{ layer.layerName }}</span>
                    <!-- 替换toFixed -->
                    <span class="layer-count">{{ layer.studentCount }}人 ({{ safeToFixed(layer.percentage) }}%)</span>
                  </div>
                  <div class="layer-body">
                    <!-- 替换toFixed -->
                    <div class="layer-score">平均分: {{ safeToFixed(layer.averageScore) }}</div>
                    <div class="layer-characteristics">
                      <div v-for="(char, idx) in layer.characteristics" :key="idx" class="characteristic-tag">
                        {{ char }}
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 教学建议 -->
            <div class="review-section" v-if="teachingReviewData.teachingSuggestions.length > 0">
              <h3>💡 教学建议</h3>
              <div class="suggestions-list">
                <div
                  v-for="(suggestion, idx) in teachingReviewData.teachingSuggestions"
                  :key="idx"
                  class="suggestion-card"
                  :class="'priority-' + suggestion.priority.toLowerCase()"
                >
                  <div class="suggestion-header">
                    <span class="category">{{ suggestion.category }}</span>
                    <span class="priority-badge">{{ suggestion.priority }}</span>
                  </div>
                  <div class="suggestion-content">{{ suggestion.suggestion }}</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 学生端：图表区域 -->
      <div v-if="!isTeacher" class="charts-section">
        <div class="chart-container">
          <GradeChart title="成绩分布统计" :data="gradeDistributionData" type="bar" yLabel="数量" :showControls="false" />
        </div>
        <div class="chart-container">
          <GradeChart title="成绩分布比例" :data="gradeDistributionData" type="pie" :showControls="false" />
        </div>
        <div class="chart-container full-width">
          <GradeChart title="成绩趋势变化" :data="gradeTrendData" type="line" :showControls="false" />
        </div>
      </div>

      <!-- 学生端：学习建议 -->
      <div v-if="!isTeacher && gradeData.learningSuggestions" class="suggestions-section">
        <h3>学习建议</h3>
        <div class="suggestions-list">
          <div v-for="(suggestion, index) in gradeData.learningSuggestions" :key="index" class="suggestion-item">
            {{ suggestion }}
          </div>
        </div>
      </div>
    </div>

    <!-- 无数据提示 -->
    <div v-else-if="!loading && selectedCourseId" class="no-data">
      <p>暂无成绩数据</p>
    </div>

    <!-- 初始状态提示 -->
    <div v-else class="initial-state">
      <div class="initial-content">
        <div class="initial-icon">📊</div>
        <h3>欢迎使用成绩分析</h3>
        <p>请从上方选择课程开始查看成绩分析</p>
      </div>
    </div>

    <div v-if="showStudentAnalysis" class="modal-overlay" @click="closeStudentAnalysis">
  <div class="modal-content analysis-modal" @click.stop>
    <div class="modal-header">
      <h3>{{ selectedStudentAnalysis?.studentName || '学生' }} - 成绩详细分析</h3>
      <button @click="closeStudentAnalysis" class="close-btn">✕</button>
    </div>
    
    <div class="modal-body">
      <div v-if="loadingStudentAnalysisDetail" class="loading-container">
        <div class="loading-spinner"></div>
        <p>正在加载详细分析...</p>
      </div>
      
      <div v-else-if="selectedStudentAnalysis" class="analysis-detail-content">
        <div class="chart-section">
          <div class="chart-container full-width" style="height: 300px;">
            <GradeChart 
              title="该生成绩趋势变化" 
              :data="selectedStudentTrendData" 
              type="line" 
              :showControls="false" 
            />
          </div>
        </div>

        <div class="stats-grid">
          <div class="stat-card-small">
            <span class="label">当前成绩</span>
            <span class="value highlight">{{ formatGrade(selectedStudentAnalysis.currentGrade) }}</span>
          </div>
          <div class="stat-card-small">
            <span class="label">班级排名</span>
            <span class="value">{{ selectedStudentAnalysis.classRank }}/{{ selectedStudentAnalysis.totalStudents }}</span>
          </div>
          <div class="stat-card-small">
            <span class="label">完成率</span>
            <span class="value">{{ formatPercentage(selectedStudentAnalysis.completionRate) }}%</span>
          </div>
          <div class="stat-card-small">
            <span class="label">等级</span>
            <span class="value grade-badge" :class="'grade-' + getGradeClass(selectedStudentAnalysis.gradeLevel)">
              {{ selectedStudentAnalysis.gradeLevel }}
            </span>
          </div>
        </div>

        <div class="detail-section" v-if="selectedStudentAnalysis.taskTypeGrades">
          <h4>各类型任务表现</h4>
          <div class="task-types-grid">
            <div v-for="(data, type) in selectedStudentAnalysis.taskTypeGrades" :key="type" class="task-type-card">
              <div class="type-header">
                <span class="type-name">{{ data.taskType }}</span>
                <span class="type-count">{{ data.taskCount }}个任务</span>
              </div>
              <div class="type-body">
                <div class="progress-bg">
                  <div class="progress-bar" :style="{ width: data.completionRate + '%' }"></div>
                </div>
                <div class="type-stats">
                  <span>均分: {{ formatGrade(data.averageScore) }}</span>
                  <span>完成: {{ data.completionRate.toFixed(0) }}%</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="detail-section" v-if="selectedStudentAnalysis.learningSuggestions">
          <h4>AI 学习建议</h4>
          <div class="suggestions-list">
            <div v-for="(suggestion, idx) in selectedStudentAnalysis.learningSuggestions" :key="idx" class="suggestion-item">
              {{ suggestion }}
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</div>

    <!-- 学生档案弹窗 -->
    <div v-if="showStudentProfile" class="modal-overlay" @click="closeStudentProfile">
      <div class="modal-content" @click.stop>
        <div class="modal-header">
          <h3>学生档案</h3>
          <button @click="closeStudentProfile" class="close-btn">✕</button>
        </div>
        <div class="modal-body">
          <div v-if="loadingStudentProfile" class="loading-container">
            <div class="loading-spinner"></div>
            <p>正在加载学生档案...</p>
          </div>
          <div v-else-if="studentProfileData" class="student-profile">
            <!-- 基本信息 -->
            <div class="profile-section">
              <h4>基本信息</h4>
              <div class="info-grid">
                <div class="info-item">
                  <span class="label">姓名:</span>
                  <span class="value">{{ studentProfileData.studentName }}</span>
                </div>
                <div class="info-item">
                  <span class="label">学号:</span>
                  <span class="value">{{ studentProfileData.studentNumber }}</span>
                </div>
                <div class="info-item">
                  <span class="label">平均分:</span>
                  <!-- 替换toFixed -->
                  <span class="value">{{ safeToFixed(studentProfileData.averageScore) }}</span>
                </div>
                <div class="info-item">
                  <span class="label">完成率:</span>
                  <!-- 替换toFixed -->
                  <span class="value">{{ safeToFixed(studentProfileData.completionRate) }}%</span>
                </div>
              </div>
            </div>

            <!-- 优劣势分析 -->
            <div class="profile-section">
              <h4>优势与劣势</h4>
              <div class="strengths-weaknesses">
                <div class="strength-box">
                  <h5>✅ 优势</h5>
                  <ul>
                    <li v-for="(strength, idx) in studentProfileData.strengths" :key="idx">{{ strength }}</li>
                  </ul>
                </div>
                <div class="weakness-box">
                  <h5>⚠️ 劣势</h5>
                  <ul>
                    <li v-for="(weakness, idx) in studentProfileData.weaknesses" :key="idx">{{ weakness }}</li>
                  </ul>
                </div>
              </div>
            </div>

            <!-- 学科表现 -->
            <div class="profile-section" v-if="studentProfileData.subjectPerformances.length > 0">
              <h4>学科表现</h4>
              <div class="subject-performance">
                <div v-for="subject in studentProfileData.subjectPerformances" :key="subject.courseId" class="subject-item">
                  <div class="subject-name">{{ subject.courseName }}</div>
                  <!-- 替换toFixed -->
                  <div class="subject-score">{{ safeToFixed(subject.score) }}</div>
                  <div class="subject-level" :class="'level-' + subject.level.toLowerCase()">{{ subject.level }}</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { gradeAnalysisService } from '@/services/gradeAnalysis.service'
import GradeChart from '@/components/grade/GradeChart.vue'
import KnowledgePointHeatmap from '@/components/grade/KnowledgePointHeatmap.vue'
import type { CourseGradeReport, GradeAnalysisResponse } from '@/types/grade'
import { useAuthStore } from '@/stores/auth'
import { useLearnStore } from '@/stores/learn'
import { storeToRefs } from 'pinia'

const props = defineProps<{
  courseId?: number
}>()

const route = useRoute()
const router = useRouter()

const isTeacher = computed(() => {
  const path = route.path
  return path.includes('/teacher') || path.includes('/teacher/dashboard')
})

const loading = ref(false)
const courses = ref<Array<{id: number, name: string}>>([])
const selectedCourseId = computed(() => props.courseId || null)
const gradeData = ref<any>(null)

// 新增：标签页状态
const activeTab = ref<'overview' | 'distribution' | 'knowledge' | 'teaching'>('overview')

// 新增：各标签页数据
const loadingDistribution = ref(false)
const classDistributionData = ref<any>(null)

const loadingTeachingReview = ref(false)
const teachingReviewData = ref<any>(null)
const exportingReview = ref(false)

// 学生档案相关
const showStudentProfile = ref(false)
const loadingStudentProfile = ref(false)
const loadingStudentAnalysis = ref(false)
const studentProfileData = ref<any>(null)

const authStore = useAuthStore()
const { user } = storeToRefs(authStore)
const learnStore = useLearnStore()
const { courses: studentCourses, loading: courseLoading } = storeToRefs(learnStore)

// 控制学生详情分析弹窗
const showStudentAnalysis = ref(false)
const loadingStudentAnalysisDetail = ref(false)
// 存储选中学生的详细分析数据 (对应 API 1 的响应结构)
const selectedStudentAnalysis = ref<any>(null)
// 点击“成绩详情”按钮触发
const viewStudentAnalysis = async (studentId: number) => {
  if (!selectedCourseId.value) return
  
  showStudentAnalysis.value = true
  loadingStudentAnalysisDetail.value = true
  selectedStudentAnalysis.value = null // 重置数据

  try {
    // 调用 API 1: 获取特定学生在特定课程中的详细成绩分析 
    // 复用已有的 service 方法，该方法在学生端逻辑中已被使用 [cite: 314]
    selectedStudentAnalysis.value = await gradeAnalysisService.getStudentGradeAnalysis(studentId, selectedCourseId.value)
  } catch (error) {
    console.error('加载学生详细分析失败:', error)
  } finally {
    loadingStudentAnalysisDetail.value = false
  }
}

// 关闭详情弹窗
const closeStudentAnalysis = () => {
  showStudentAnalysis.value = false
  selectedStudentAnalysis.value = null
}

// --- 新增一个计算属性，用于处理弹窗中的趋势图数据 ---
// 将 API 返回的 gradeTrend 转换为图表组件需要的数据格式 [cite: 1, 311]
const selectedStudentTrendData = computed(() => {
  if (!selectedStudentAnalysis.value || !selectedStudentAnalysis.value.gradeTrend) return []
  
  return selectedStudentAnalysis.value.gradeTrend.map((trend: any) => ({
    date: trend.date,
    score: formatGrade(trend.score),
    taskTitle: trend.taskTitle
  }))
})

// 计算成绩分布数据
const gradeDistributionData = computed(() => {
  if (!gradeData.value) return []

  if (isTeacher.value && gradeData.value.gradeDistribution) {
    return [
      { taskName: '优秀(90-100)', percentage: gradeData.value.gradeDistribution.excellent },
      { taskName: '良好(80-89)', percentage: gradeData.value.gradeDistribution.good },
      { taskName: '中等(70-79)', percentage: gradeData.value.gradeDistribution.fair },
      { taskName: '及格(60-69)', percentage: gradeData.value.gradeDistribution.pass },
      { taskName: '不及格(0-59)', percentage: gradeData.value.gradeDistribution.fail }
    ]
  }

  return []
})

// 计算成绩趋势数据
const gradeTrendData = computed(() => {
  if (!gradeData.value) return []

  if (isTeacher.value && gradeData.value.studentGrades) {
    const sortedStudents = [...gradeData.value.studentGrades].sort((a, b) => b.percentage - a.percentage)
    return sortedStudents.map((student: any, index: number) => ({
      date: `第${index + 1}名`,
      score: student.percentage,
      taskTitle: student.studentName
    }))
  } else if (!isTeacher.value && gradeData.value.gradeTrend) {
    return gradeData.value.gradeTrend.map((trend: any) => ({
      date: trend.date,
      score: formatGrade(trend.score),
      taskTitle: trend.taskTitle
    }))
  }

  return []
})

// 成绩区间图表数据
const gradeRangeChartData = computed(() => {
  if (!classDistributionData.value) return []
  return classDistributionData.value.gradeRanges.map((range: any) => ({
    taskName: range.range,
    value: range.count,
    percentage: range.percentage
  }))
})

// 等级分布图表数据
const gradeDistributionChartData = computed(() => {
  if (!classDistributionData.value) return []
  const dist = classDistributionData.value.gradeDistribution
  return Object.keys(dist).map(key => ({
    taskName: key,
    value: dist[key]
  }))
})

const goBack = () => {
  router.go(-1)
}

const getGradeClass = (gradeLevel: string) => {
  const gradeMap: Record<string, string> = {
    优秀: 'excellent', 良好: 'good', 中等: 'fair', 及格: 'pass', 不及格: 'fail',
    A: 'excellent', B: 'good', C: 'fair', D: 'pass', F: 'fail',
  }
  return gradeMap[gradeLevel] || 'default'
}

const loadCourses = async () => {
  if (props.courseId && selectedCourseId.value) {
    await loadGradeData()
  }
}

const loadGradeData = async () => {
  if (!selectedCourseId.value) {
    console.warn('课程ID未设置，无法加载成绩数据')
    return
  }
  loading.value = true
  try {
    if (isTeacher.value) {
      gradeData.value = await gradeAnalysisService.getCourseGradeReport(selectedCourseId.value)
    } else {
      const studentId = user.value?.studentId
      if (!studentId) {
        alert('未获取到学生ID，请重新登录')
        loading.value = false
        return
      }
      gradeData.value = await gradeAnalysisService.getStudentGradeAnalysis(studentId, selectedCourseId.value)
    }
  } catch (error) {
    console.error('加载成绩数据失败:', error)
  } finally {
    loading.value = false
  }
}

// 加载成绩分布数据
const loadClassDistribution = async () => {
  if (!selectedCourseId.value) return
  loadingDistribution.value = true
  try {
    classDistributionData.value = await gradeAnalysisService.getClassGradeDistribution(selectedCourseId.value)
  } catch (error) {
    console.error('加载成绩分布失败:', error)
  } finally {
    loadingDistribution.value = false
  }
}

// 加载教学回顾
const loadTeachingReview = async () => {
  if (!selectedCourseId.value) return
  loadingTeachingReview.value = true
  try {
    teachingReviewData.value = await gradeAnalysisService.generateTeachingReview(selectedCourseId.value)
  } catch (error) {
    console.error('加载教学回顾失败:', error)
  } finally {
    loadingTeachingReview.value = false
  }
}

// 查看学生档案
const viewStudentProfile = async (studentId: number) => {
  showStudentProfile.value = true
  loadingStudentProfile.value = true
  try {
    studentProfileData.value = await gradeAnalysisService.generateStudentProfile(studentId)
  } catch (error) {
    console.error('加载学生档案失败:', error)
    alert('加载学生档案失败')
  } finally {
    loadingStudentProfile.value = false
  }
}

const closeStudentProfile = () => {
  showStudentProfile.value = false
  studentProfileData.value = null
}

// 导出成绩报表
const exportGradeReport = async () => {
  if (!selectedCourseId.value) {
    alert('课程ID未设置')
    return
  }

  loading.value = true
  try {
    const blob = await gradeAnalysisService.exportCourseGradeReport(selectedCourseId.value)
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `course_grade_report_${selectedCourseId.value}.xlsx`
    document.body.appendChild(a)
    a.click()
    window.URL.revokeObjectURL(url)
    document.body.removeChild(a)
  } catch (error: any) {
    console.error('导出失败:', error)
    alert('导出失败，请重试')
  } finally {
    loading.value = false
  }
}

// 导出教学回顾
const exportTeachingReview = async () => {
  if (!selectedCourseId.value) return
  exportingReview.value = true
  try {
    const blob = await gradeAnalysisService.exportTeachingReview(selectedCourseId.value)
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `teaching_review_${selectedCourseId.value}.xlsx`
    document.body.appendChild(a)
    a.click()
    window.URL.revokeObjectURL(url)
    document.body.removeChild(a)
  } catch (error) {
    console.error('导出教学回顾失败:', error)
    alert('导出失败')
  } finally {
    exportingReview.value = false
  }
}

// 热图加载回调
const handleHeatmapLoaded = (data: any) => {
  console.log('热图数据加载完成:', data)
}

const handleHeatmapError = (error: any) => {
  console.error('热图加载失败:', error)
}

const formatGrade = (grade: any): string => {
  if (grade === null || grade === undefined || grade === '') return '0.0'
  const num = parseFloat(grade)
  return isNaN(num) ? '0.0' : num.toFixed(1)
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
  if (!isTeacher.value || !selectedCourseId.value) return
  
  if (newTab === 'distribution' && !classDistributionData.value) {
    loadClassDistribution()
  } else if (newTab === 'teaching' && !teachingReviewData.value) {
    loadTeachingReview()
  }
})

//解决教学回顾页面问题
const safeToFixed = (value: any, decimals: number = 1): string => {
  if (value === null || value === undefined || value === '') return '0.' + '0'.repeat(decimals)
  const num = parseFloat(String(value))
  if (isNaN(num)) return '0.' + '0'.repeat(decimals)
  return num.toFixed(decimals)
}

onMounted(() => {
  setTimeout(() => {
    loadCourses()
  }, 100)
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
}

.back-btn:hover {
  background: #5a6268;
}

.export-btn {
  background: #007bff;
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
}

.export-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

.export-btn:hover:not(:disabled) {
  background: #0056b3;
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

/* 成绩概览标签页 */
.overview-tab {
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

.student-grades-section {
  margin-top: 20px;
  width: 100%;
  flex-shrink: 0;
}

.student-grades-section h3 {
  margin-bottom: 15px;
  color: #333;
  font-size: 18px;
}

.grades-table-container {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  width: 100%;
}

.grades-table {
  width: 100%;
  border-collapse: collapse;
}

.grades-table th,
.grades-table td {
  padding: 10px 12px;
  text-align: left;
  border-bottom: 1px solid #eee;
  color: #333;
}

.grades-table th {
  background: #f8f9fa;
  font-weight: 600;
  color: #333;
}

.grades-table tr:hover {
  background: #f8f9fa;
}

.grade-badge {
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.grade-excellent {
  background: #d4edda;
  color: #155724;
}

.grade-good {
  background: #d1ecf1;
  color: #0c5460;
}

.grade-fair {
  background: #fff3cd;
  color: #856404;
}

.grade-pass {
  background: #f8d7da;
  color: #721c24;
}

.grade-fail {
  background: #f8d7da;
  color: #721c24;
}

.grade-default {
  background: #e2e3e5;
  color: #383d41;
}

.view-profile-btn {
  background: #409eff;
  color: white;
  border: none;
  padding: 6px 12px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
}

.view-profile-btn:hover {
  background: #66b1ff;
}

/* 成绩分布标签页 */
.distribution-tab {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.distribution-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.distribution-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 15px;
}

.stat-card {
  background: white;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  text-align: center;
}

.stat-card .stat-label {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.stat-card .stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #409eff;
}

.charts-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.chart-box {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
  min-height: 400px;
}

/* 知识点标签页 */
.knowledge-tab {
  display: flex;
  flex-direction: column;
}

/* 教学回顾标签页 */
.teaching-tab {
  display: flex;
  flex-direction: column;
}

.teaching-review-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.review-section {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 20px;
}

.review-section h3 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 18px;
}

.performance-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 15px;
}

.perf-card {
  text-align: center;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 6px;
}

.perf-label {
  font-size: 13px;
  color: #666;
  margin-bottom: 8px;
}

.perf-value {
  font-size: 24px;
  font-weight: 700;
  color: #409eff;
}

.weak-points-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 15px;
}

.weak-point-item {
  background: #fff5f5;
  border: 1px solid #f8d7da;
  border-radius: 8px;
  padding: 15px;
}

.point-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid #f0f0f0;
}

.point-name {
  font-weight: 600;
  color: #333;
}

.error-rate {
  color: #f56c6c;
  font-size: 13px;
  font-weight: 500;
}

.point-details {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}

.detail-item .label {
  color: #666;
}

.detail-item .value {
  font-weight: 500;
  color: #333;
}

.student-layers {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 15px;
}

.layer-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 8px;
  padding: 15px;
}

.layer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.layer-name {
  font-weight: 600;
  font-size: 16px;
}

.layer-count {
  font-size: 13px;
  opacity: 0.9;
}

.layer-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.layer-score {
  font-size: 14px;
  opacity: 0.9;
}

.layer-characteristics {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.characteristic-tag {
  background: rgba(255, 255, 255, 0.3);
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 12px;
  backdrop-filter: blur(10px);
}

.suggestions-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.suggestion-card {
  background: white;
  border-left: 4px solid #409eff;
  border-radius: 6px;
  padding: 15px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.suggestion-card.priority-高 {
  border-left-color: #f56c6c;
  background: #fff5f5;
}

.suggestion-card.priority-中 {
  border-left-color: #e6a23c;
  background: #fef8f0;
}

.suggestion-card.priority-低 {
  border-left-color: #67c23a;
  background: #f5fff5;
}

.suggestion-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.category {
  font-weight: 600;
  color: #333;
  font-size: 15px;
}

.priority-badge {
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
  background: #409eff;
  color: white;
}

.suggestion-content {
  color: #666;
  line-height: 1.6;
  font-size: 14px;
}

/* 学生端样式 */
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

/* 弹窗样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 12px;
  width: 90%;
  max-width: 800px;
  max-height: 80vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #e0e0e0;
}

.modal-header h3 {
  margin: 0;
  color: #333;
  font-size: 20px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #666;
  padding: 0;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
}

.close-btn:hover {
  background: #f0f0f0;
}

.modal-body {
  padding: 20px;
  overflow-y: auto;
  flex: 1;
}

.student-profile {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.profile-section {
  background: #f8f9fa;
  border-radius: 8px;
  padding: 15px;
}

.profile-section h4 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 16px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  padding: 8px;
  background: white;
  border-radius: 4px;
}

.info-item .label {
  color: #666;
  font-size: 14px;
}

.info-item .value {
  font-weight: 500;
  color: #333;
  font-size: 14px;
}

.strengths-weaknesses {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
}

.strength-box,
.weakness-box {
  background: white;
  border-radius: 6px;
  padding: 15px;
}

.strength-box h5,
.weakness-box h5 {
  margin: 0 0 10px 0;
  font-size: 15px;
}

.strength-box ul,
.weakness-box ul {
  margin: 0;
  padding-left: 20px;
}

.strength-box li,
.weakness-box li {
  margin-bottom: 6px;
  font-size: 14px;
  color: #666;
}

.subject-performance {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.subject-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  background: white;
  border-radius: 6px;
}

.subject-name {
  flex: 1;
  font-weight: 500;
  color: #333;
}

.subject-score {
  font-size: 18px;
  font-weight: 600;
  color: #409eff;
  margin: 0 15px;
}

.subject-level {
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 13px;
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

/* 响应式设计 */
@media (max-width: 768px) {
  .grade-analysis-view {
    padding: 15px;
  }

  .charts-section,
  .charts-grid {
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

  .info-grid,
  .strengths-weaknesses {
    grid-template-columns: 1fr;
  }

  .modal-content {
    width: 95%;
    max-height: 90vh;
  }
}
/* 操作列按钮布局 */
.action-buttons {
  display: flex;
  gap: 8px;
}

.view-btn {
  padding: 6px 12px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  border: none;
  color: white;
  transition: opacity 0.3s;
}

.view-btn.detail {
  background-color: #007bff; /* 蓝色：详情 */
}

.view-btn.profile {
  background-color: #17a2b8; /* 青色：档案 */
}

.view-btn:hover {
  opacity: 0.9;
}

/* 弹窗内部布局 */
.analysis-modal {
  max-width: 900px; /* 比档案弹窗稍宽，以便放图表 */
}

.analysis-detail-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}

.stat-card-small {
  background: #f8f9fa;
  padding: 15px;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.stat-card-small .value.highlight {
  color: #007bff;
  font-size: 24px;
  font-weight: bold;
}

.task-types-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 15px;
}

.task-type-card {
  border: 1px solid #eee;
  padding: 15px;
  border-radius: 8px;
}

.progress-bg {
  height: 6px;
  background: #eee;
  border-radius: 3px;
  margin: 10px 0;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background: #28a745;
}

.type-stats {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #666;
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>