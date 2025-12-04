<template>
  <div class="student-dashboard-overview">
    <!-- 加载状态 -->
    <el-skeleton v-if="loading" :rows="8" animated />
    
    <!-- 错误状态 -->
    <el-alert
      v-else-if="error"
      :title="error"
      type="error"
      :closable="false"
      show-icon
    />

    <!-- 主要内容 -->
    <div v-else class="overview-content">
      <!-- 统计卡片区 -->
      <div class="stats-cards">
        <!-- 学习进度卡片 -->
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">学习进度</span>
            </div>
          </template>
          <div class="stat-content">
            <div class="stat-item">
              <div class="stat-label">已选课程</div>
              <div class="stat-value">{{ dashboardData?.learningProgress?.enrolledCourses || 0 }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">进行中</div>
              <div class="stat-value">{{ dashboardData?.learningProgress?.inProgressCourses || 0 }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">已完成</div>
              <div class="stat-value">{{ dashboardData?.learningProgress?.completedCourses || 0 }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">完成率</div>
              <div class="stat-value highlight">
                {{
                  dashboardData?.learningProgress?.enrolledCourses > 0
                    ? Math.round(
                        (dashboardData.learningProgress.completedCourses /
                          dashboardData.learningProgress.enrolledCourses) *
                          100
                      )
                    : 0
                }}%
              </div>
            </div>
          </div>
        </el-card>

        <!-- 任务完成卡片 -->
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">任务完成</span>
            </div>
          </template>
          <div class="stat-content">
            <div class="stat-item">
              <div class="stat-label">总任务数</div>
              <div class="stat-value">{{ dashboardData?.taskCompletion?.totalTasks || 0 }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">已完成</div>
              <div class="stat-value success">{{ dashboardData?.taskCompletion?.completedTasks || 0 }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">待完成</div>
              <div class="stat-value warning">{{ dashboardData?.taskCompletion?.pendingTasks || 0 }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">已逾期</div>
              <div class="stat-value danger">{{ dashboardData?.taskCompletion?.overdueTasks || 0 }}</div>
            </div>
          </div>
        </el-card>

        <!-- 任务完成率卡片 -->
        <el-card class="stat-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">任务完成率</span>
            </div>
          </template>
          <div class="completion-rate">
            <div class="rate-circle">
              <el-progress
                type="circle"
                :percentage="dashboardData?.taskCompletion?.completionRate || 0"
                :width="120"
                :stroke-width="8"
                color="#409eff"
              />
            </div>
            <div class="rate-text">
              <div class="rate-label">总体完成率</div>
              <div class="rate-value">{{ dashboardData?.taskCompletion?.completionRate || 0 }}%</div>
            </div>
          </div>
        </el-card>
      </div>

      <!-- 图表区 -->
      <div class="charts-section">
        <!-- 成绩趋势图 -->
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">成绩趋势</span>
            </div>
          </template>
          <GradeChart
            v-if="gradeTrendData.length > 0"
            title=""
            :data="gradeTrendData"
            type="line"
          />
          <el-empty v-else description="暂无成绩数据" :image-size="100" />
        </el-card>

        <!-- 课程进度图 -->
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">课程学习进度</span>
            </div>
          </template>
          <div ref="courseProgressChartRef" class="chart-container"></div>
        </el-card>

        <!-- 任务完成情况饼图 -->
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">任务完成情况</span>
            </div>
          </template>
          <div ref="taskStatusChartRef" class="chart-container"></div>
        </el-card>

        <!-- 任务类型分布图 -->
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">任务类型分布</span>
            </div>
          </template>
          <div ref="taskTypeChartRef" class="chart-container"></div>
        </el-card>
      </div>

      <!-- AI 个性化学习建议 -->
      <el-card class="ai-recommendations-card">
        <template #header>
          <div class="card-header">
            <span class="card-title">
              <el-icon><MagicStick /></el-icon>
              AI 驱动的个性化学习建议
            </span>
          </div>
        </template>
        <div v-if="loadingAI" class="loading-ai">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>AI 正在分析您的学习数据，生成个性化建议...</span>
        </div>
        <div v-else-if="aiRecommendations" class="ai-recommendations-content">
          <div v-if="aiRecommendations.analysisSummary" class="analysis-summary">
            <el-alert
              :title="aiRecommendations.analysisSummary"
              type="info"
              :closable="false"
              show-icon
            />
          </div>
          <div class="suggestions-list">
            <div
              v-for="suggestion in aiRecommendations.suggestions"
              :key="suggestion.id"
              class="suggestion-item"
              :class="`priority-${suggestion.priority}`"
              @click="openSuggestion(suggestion)"
              style="cursor: pointer;"
            >
              <div class="suggestion-header">
                <el-tag
                  :type="suggestion.priority === 'high' ? 'danger' : suggestion.priority === 'medium' ? 'warning' : 'info'"
                  size="small"
                >
                  {{ suggestion.priority === 'high' ? '高优先级' : suggestion.priority === 'medium' ? '中优先级' : '低优先级' }}
                </el-tag>
                <span class="knowledge-point">{{ suggestion.knowledgePoint }}</span>
              </div>
              <div class="suggestion-content">{{ suggestion.suggestion }}</div>
              <div v-if="suggestion.relatedResources && suggestion.relatedResources.length > 0" class="related-resources">
                <div class="resources-title">推荐资源：</div>
                <div class="resources-list">
                  <el-tag
                    v-for="(resource, index) in suggestion.relatedResources"
                    :key="index"
                    :type="resource.type === 'video' ? 'primary' : resource.type === 'document' ? 'success' : 'warning'"
                    size="small"
                    style="margin-right: 8px; margin-bottom: 8px;"
                  >
                    {{ resource.type === 'video' ? '视频' : resource.type === 'document' ? '文档' : '练习' }}: {{ resource.name }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无 AI 学习建议" :image-size="100" />
      </el-card>
      <!-- 建议详情弹窗 -->
      <el-dialog v-model="suggestionDialogVisible" title="相关学习资源" width="600px">
        <div v-if="selectedSuggestion">
          <p style="margin-bottom: 12px;">{{ selectedSuggestion.suggestion }}</p>
          <el-divider />
          <div v-if="suggestionLinks.length > 0">
            <el-descriptions :column="1" border>
              <el-descriptions-item
                v-for="(link, idx) in suggestionLinks"
                :key="idx"
                :label="link.type === 'video' ? '视频' : link.type === 'task' ? '练习' : '文档'"
              >
                <a 
                  v-if="link.url" 
                  :href="link.url" 
                  :target="link.url.includes('/download/') ? '_blank' : (link.url.startsWith('http') ? '_blank' : '_self')"
                  :rel="link.url.startsWith('http') ? 'noopener noreferrer' : ''"
                  @click="handleResourceClick(link, $event)"
                  :style="{ color: link.url ? '#409eff' : '#909399', textDecoration: 'underline', cursor: 'pointer' }"
                >
                  {{ link.name || '未命名资源' }}
                </a>
                <span v-else style="color: #909399;">{{ link.name || '未命名资源' }}（暂无链接）</span>
              </el-descriptions-item>
            </el-descriptions>
          </div>
          <div v-else style="color: #909399;">暂无资源链接</div>
        </div>
        <template #footer>
          <el-button @click="suggestionDialogVisible = false">关闭</el-button>
        </template>
      </el-dialog>

      <!-- 能力图谱可视化 -->
      <el-card class="ability-map-card">
        <template #header>
          <div class="card-header">
            <span class="card-title">能力图谱可视化</span>
            <span v-if="abilityMap" class="overall-score">
              综合能力: <strong>{{ abilityMap.overallScore }}</strong>/100
            </span>
          </div>
        </template>
        <div v-if="loadingAbility" class="loading-ability">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载能力图谱数据中...</span>
        </div>
        <div v-else-if="abilityMap" class="ability-map-content">
          <AbilityRadarChart :data="abilityMap" />
        </div>
        <el-empty v-else description="暂无能力图谱数据" :image-size="100" />
      </el-card>

      <!-- 课程详情列表 -->
      <el-card class="courses-card">
        <template #header>
          <div class="card-header">
            <span class="card-title">课程详情</span>
          </div>
        </template>
        <el-table :data="dashboardData?.learningProgress?.courseProgress" stripe style="width: 100%">
          <el-table-column prop="courseName" label="课程名称" min-width="200" />
          <el-table-column label="学习进度" width="200">
            <template #default="{ row }">
              <el-progress :percentage="row.progress" :stroke-width="8" />
            </template>
          </el-table-column>
          <el-table-column label="资源进度" width="150">
            <template #default="{ row }">
              {{ row.completedResources }}/{{ row.totalResources }}
            </template>
          </el-table-column>
          <el-table-column label="任务进度" width="150">
            <template #default="{ row }">
              {{ row.completedTasks }}/{{ row.totalTasks }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button
                type="primary"
                link
                @click="goToCourse(row.courseId)"
              >
                查看详情
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading, MagicStick } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import {
  studentDashboardService,
  type StudentDashboardData,
  type AILearningRecommendation,
  type LearningSuggestion,
  type AbilityMap,
} from '@/services/studentDashboard.service'
import GradeChart from '@/components/grade/GradeChart.vue'
import AbilityRadarChart from './AbilityRadarChart.vue'
import * as echarts from 'echarts'

const router = useRouter()
const authStore = useAuthStore()

// 数据状态
const loading = ref(false)
const error = ref('')
const dashboardData = ref<StudentDashboardData | null>(null)

// AI 学习建议数据
const loadingAI = ref(false)
const aiRecommendations = ref<AILearningRecommendation | null>(null)
const suggestionDialogVisible = ref(false)
const selectedSuggestion = ref<LearningSuggestion | null>(null)

const fallbackLinks = [
  { type: 'video', name: '软件工程课程讲解', url: 'https://www.bilibili.com/video/BV1Wx411u7Sx' },
  { type: 'document', name: '软件需求规格说明模板', url: 'https://martinfowler.com/articles/agileManifesto.html' },
  { type: 'task', name: '测试用例设计指南', url: 'https://www.guru99.com/test-case-template.html' },
]

// 能力图谱数据
const loadingAbility = ref(false)
const abilityMap = ref<AbilityMap | null>(null)

// 图表引用
const courseProgressChartRef = ref<HTMLElement>()
const taskStatusChartRef = ref<HTMLElement>()
const taskTypeChartRef = ref<HTMLElement>()

// 图表实例
let courseProgressChart: echarts.ECharts | null = null
let taskStatusChart: echarts.ECharts | null = null
let taskTypeChart: echarts.ECharts | null = null

// 成绩趋势数据（用于折线图）
const gradeTrendData = computed(() => {
  if (!dashboardData.value?.gradeTrend) return []
  return dashboardData.value.gradeTrend.map((item) => ({
    date: item.date,
    taskName: item.taskName,
    score: item.percentage,
    maxScore: 100,
  }))
})

// 获取学生ID
const studentId = computed(() => {
  return authStore.user?.studentId || authStore.user?.id || 0
})

// 获取 Dashboard 数据
const fetchDashboardData = async () => {
  if (!studentId.value) {
    error.value = '无法获取学生ID，请重新登录'
    return
  }

  loading.value = true
  error.value = ''

  try {
    // 尝试获取完整 Dashboard 数据
    try {
      dashboardData.value = await studentDashboardService.getDashboardData(studentId.value)
    } catch (e) {
      // 如果完整接口不存在，则分别获取各个模块数据
      console.warn('Dashboard 完整接口不可用，尝试分别获取数据')
      const [learningProgress, gradeTrend, taskCompletion] = await Promise.all([
        studentDashboardService.getLearningProgress(studentId.value).catch(() => null),
        studentDashboardService.getGradeTrend(studentId.value).catch(() => null),
        studentDashboardService.getTaskCompletion(studentId.value).catch(() => null),
      ])

      dashboardData.value = {
        learningProgress: learningProgress || {
          totalCourses: 0,
          enrolledCourses: 0,
          completedCourses: 0,
          inProgressCourses: 0,
          courseProgress: [],
        },
        gradeTrend: gradeTrend || [],
        taskCompletion: taskCompletion || {
          totalTasks: 0,
          completedTasks: 0,
          pendingTasks: 0,
          overdueTasks: 0,
          completionRate: 0,
          tasksByType: [],
          tasksByStatus: [],
        },
        courseStats: [],
      }
    }

    // 初始化图表
    nextTick(() => {
      initCharts()
    })

    // 获取 AI 学习建议
    fetchAILearningSuggestions()

    // 获取能力图谱
    fetchAbilityMap()
  } catch (err: any) {
    console.error('获取 Dashboard 数据失败:', err)
    error.value = err.message || '获取数据失败，请稍后重试'
    ElMessage.error(error.value)
  } finally {
    loading.value = false
  }
}

// 数据变化时重新初始化图表，避免容器为空白
watch(
  () => dashboardData.value,
  () => {
    nextTick(() => {
      initCharts()
    })
  },
  { deep: true },
)

// 初始化图表
const initCharts = () => {
  initCourseProgressChart()
  initTaskStatusChart()
  initTaskTypeChart()
}

// 初始化课程进度图表
const initCourseProgressChart = () => {
  if (!courseProgressChartRef.value || !dashboardData.value) return

  if (courseProgressChart) {
    courseProgressChart.dispose()
  }

  courseProgressChart = echarts.init(courseProgressChartRef.value)

  const courseProgress = dashboardData.value.learningProgress?.courseProgress || []
  
  const option = {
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
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      data: courseProgress.map((item) => item.courseName),
      axisLabel: {
        rotate: 45,
        fontSize: 12,
      },
    },
    yAxis: {
      type: 'value',
      name: '进度 (%)',
      max: 100,
    },
    series: [
      {
        name: '学习进度',
        type: 'bar',
        data: courseProgress.map((item) => item.progress),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#83bff6' },
            { offset: 0.5, color: '#188df0' },
            { offset: 1, color: '#188df0' },
          ]),
        },
        label: {
          show: true,
          position: 'top',
          formatter: '{c}%',
        },
      },
    ],
  }

  courseProgressChart.setOption(option)
}

// 初始化任务状态饼图
const initTaskStatusChart = () => {
  if (!taskStatusChartRef.value || !dashboardData.value) return

  if (taskStatusChart) {
    taskStatusChart.dispose()
  }

  taskStatusChart = echarts.init(taskStatusChartRef.value)

  const taskCompletion = dashboardData.value.taskCompletion
  if (!taskCompletion || taskCompletion.tasksByStatus.length === 0) {
    taskStatusChart.setOption({
      title: {
        text: '暂无数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#999',
          fontSize: 14,
        },
      },
    })
    return
  }

  const data = taskCompletion.tasksByStatus.map((item) => ({
    name: item.status === 'completed' ? '已完成' : item.status === 'pending' ? '待完成' : '已逾期',
    value: item.count,
  }))

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)',
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      top: 'middle',
    },
    series: [
      {
        name: '任务状态',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['60%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2,
        },
        label: {
          show: true,
          formatter: '{b}: {c}\n({d}%)',
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold',
          },
        },
        data: data.map((item, index) => ({
          ...item,
          itemStyle: {
            color: index === 0 ? '#67c23a' : index === 1 ? '#e6a23c' : '#f56c6c',
          },
        })),
      },
    ],
  }

  taskStatusChart.setOption(option)
}

// 初始化任务类型分布图
const initTaskTypeChart = () => {
  if (!taskTypeChartRef.value || !dashboardData.value) return

  if (taskTypeChart) {
    taskTypeChart.dispose()
  }

  taskTypeChart = echarts.init(taskTypeChartRef.value)

  const taskCompletion = dashboardData.value.taskCompletion
  if (!taskCompletion || taskCompletion.tasksByType.length === 0) {
    taskTypeChart.setOption({
      title: {
        text: '暂无数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#999',
          fontSize: 14,
        },
      },
    })
    return
  }

  const tasksByType = taskCompletion.tasksByType
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow',
      },
    },
    legend: {
      data: ['已完成', '待完成', '已逾期'],
      top: 'top',
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      data: tasksByType.map((item) => item.type),
    },
    yAxis: {
      type: 'value',
      name: '任务数量',
    },
    series: [
      {
        name: '已完成',
        type: 'bar',
        stack: '总量',
        data: tasksByType.map((item) => item.completed),
        itemStyle: {
          color: '#67c23a',
        },
      },
      {
        name: '待完成',
        type: 'bar',
        stack: '总量',
        data: tasksByType.map((item) => item.pending),
        itemStyle: {
          color: '#e6a23c',
        },
      },
      {
        name: '已逾期',
        type: 'bar',
        stack: '总量',
        data: tasksByType.map((item) => item.overdue),
        itemStyle: {
          color: '#f56c6c',
        },
      },
    ],
  }

  taskTypeChart.setOption(option)
}

// 窗口大小变化时调整图表
const handleResize = () => {
  if (courseProgressChart) courseProgressChart.resize()
  if (taskStatusChart) taskStatusChart.resize()
  if (taskTypeChart) taskTypeChart.resize()
}

// 跳转到课程详情
const goToCourse = (courseId: number) => {
  router.push(`/learn/${courseId}`)
}

// 获取 AI 学习建议
const fetchAILearningSuggestions = async () => {
  if (!studentId.value) return

  loadingAI.value = true
  try {
    aiRecommendations.value = await studentDashboardService.getAILearningSuggestions(studentId.value)
  } catch (error: any) {
    console.error('获取 AI 学习建议失败:', error)
    // 不显示错误提示，允许失败
  } finally {
    loadingAI.value = false
  }
}

const openSuggestion = (suggestion: LearningSuggestion) => {
  selectedSuggestion.value = suggestion
  suggestionDialogVisible.value = true
}

const handleResourceClick = (link: any, event: Event) => {
  // 如果是下载链接（包含/download/），直接打开，不阻止默认行为
  if (link.url && link.url.includes('/download/')) {
    // 不阻止默认行为，让浏览器直接下载
    return
  }
  
  event.preventDefault()
  // 如果是内部路由链接，使用router导航
  if (link.url && link.url.startsWith('/') && !link.url.startsWith('http')) {
    router.push(link.url)
  }
}

const suggestionLinks = computed(() => {
  if (!selectedSuggestion.value) return []
  const links = selectedSuggestion.value.relatedResources || []
  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api'
  
  // 处理资源链接：确保URL是完整的、可访问的
  const processedLinks = links.map((r) => {
    // 如果有URL，确保它是完整的
    if (r.url) {
      // 如果URL已经是完整URL（http/https开头），直接使用
      if (r.url.startsWith('http://') || r.url.startsWith('https://')) {
        return r
      }
      
      // 如果URL是相对路径（以/api/开头），添加基础URL
      if (r.url.startsWith('/api/')) {
        const baseUrl = API_BASE_URL.endsWith('/api') ? API_BASE_URL : API_BASE_URL
        return { ...r, url: `${baseUrl}${r.url}` }
      }
      
      // 如果URL是/uploads/开头的相对路径，且有resourceId，构建下载链接
      if (r.url.startsWith('/uploads/') && r.resourceId) {
        return { ...r, url: `${API_BASE_URL}/resources/download/${r.resourceId}` }
      }
      
      // 如果URL是其他相对路径，添加基础URL
      return { ...r, url: `${API_BASE_URL}${r.url.startsWith('/') ? '' : '/'}${r.url}` }
    }
    
    // 如果没有URL但有resourceId，构建下载链接
    if (r.resourceId) {
      // 对于所有资源类型，都使用下载API
      return { ...r, url: `${API_BASE_URL}/resources/download/${r.resourceId}` }
    }
    
    // 如果既没有URL也没有resourceId，返回原对象（前端会显示名称但不可点击）
    return r
  })
  
  // 如果有处理后的有效链接，返回它们
  if (processedLinks.length > 0) return processedLinks
  
  // 否则返回fallback链接
  return fallbackLinks
})

// 获取能力图谱
const fetchAbilityMap = async () => {
  if (!studentId.value) return

  loadingAbility.value = true
  try {
    abilityMap.value = await studentDashboardService.getAbilityMap(studentId.value)
  } catch (error: any) {
    console.error('获取能力图谱失败:', error)
    // 不显示错误提示，允许失败
  } finally {
    loadingAbility.value = false
  }
}

onMounted(() => {
  fetchDashboardData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (courseProgressChart) {
    courseProgressChart.dispose()
    courseProgressChart = null
  }
  if (taskStatusChart) {
    taskStatusChart.dispose()
    taskStatusChart = null
  }
  if (taskTypeChart) {
    taskTypeChart.dispose()
    taskTypeChart = null
  }
})
</script>

<style scoped>
.student-dashboard-overview {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 200px);
}

.overview-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 统计卡片区 */
.stats-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 20px;
}

.stat-card {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 8px;
}

.stat-content {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  padding: 10px 0;
}

.stat-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.stat-value.highlight {
  color: #409eff;
}

.stat-value.success {
  color: #67c23a;
}

.stat-value.warning {
  color: #e6a23c;
}

.stat-value.danger {
  color: #f56c6c;
}

.completion-rate {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 30px;
  padding: 20px 0;
}

.rate-text {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rate-label {
  font-size: 14px;
  color: #909399;
}

.rate-value {
  font-size: 32px;
  font-weight: 600;
  color: #409eff;
}

/* 图表区 */
.charts-section {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(500px, 1fr));
  gap: 20px;
}

.chart-card {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.chart-container {
  width: 100%;
  height: 350px;
  min-height: 350px;
}

/* 课程详情卡片 */
.courses-card {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

/* AI 学习建议卡片 */
.ai-recommendations-card {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.loading-ai,
.loading-ability {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 40px 0;
  color: #909399;
}

.ai-recommendations-content {
  padding: 10px 0;
}

.analysis-summary {
  margin-bottom: 20px;
}

.suggestions-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.suggestion-item {
  padding: 16px;
  border-radius: 8px;
  border-left: 4px solid #409eff;
  background: #f8f9fa;
  transition: all 0.3s;
}

.suggestion-item.priority-high {
  border-left-color: #f56c6c;
  background: #fef0f0;
}

.suggestion-item.priority-medium {
  border-left-color: #e6a23c;
  background: #fdf6ec;
}

.suggestion-item.priority-low {
  border-left-color: #909399;
  background: #f4f4f5;
}

.suggestion-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.suggestion-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.knowledge-point {
  font-weight: 600;
  font-size: 15px;
  color: #303133;
}

.suggestion-content {
  color: #606266;
  line-height: 1.6;
  margin-bottom: 12px;
  font-size: 14px;
}

.related-resources {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #e4e7ed;
}

.resources-title {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}

.resources-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

/* 能力图谱卡片 */
.ability-map-card {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.overall-score {
  font-size: 14px;
  color: #606266;
}

.overall-score strong {
  color: #409eff;
  font-size: 18px;
}

.ability-map-content {
  padding: 20px 0;
  height: 450px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .stats-cards {
    grid-template-columns: 1fr;
  }

  .charts-section {
    grid-template-columns: 1fr;
  }

  .stat-content {
    grid-template-columns: 1fr;
  }

  .completion-rate {
    flex-direction: column;
    gap: 20px;
  }
}
</style>
