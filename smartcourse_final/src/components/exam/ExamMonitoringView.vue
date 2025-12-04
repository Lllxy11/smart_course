<template>
  <div class="exam-monitoring">
    <div class="header">
      <h3>考试监控 - {{ examData?.taskTitle }}</h3>
      <div class="actions">
        <el-button size="small" @click="refresh" :loading="loading">刷新</el-button>
        <el-button size="small" @click="startAutoRefresh" v-if="!autoRefresh">
          开启自动刷新
        </el-button>
        <el-button size="small" @click="stopAutoRefresh" v-else>
          停止自动刷新
        </el-button>
      </div>
    </div>

    <div v-if="examData" class="monitoring-content">
      <!-- 统计信息 -->
      <div class="statistics">
        <el-card>
          <div class="stats-grid">
            <div class="stat-item">
              <div class="stat-label">总人数</div>
              <div class="stat-value">{{ examData.statistics.totalStudents }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">未开始</div>
              <div class="stat-value warning">{{ examData.statistics.notStartedCount }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">进行中</div>
              <div class="stat-value info">{{ examData.statistics.inProgressCount }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">已提交</div>
              <div class="stat-value success">{{ examData.statistics.submittedCount }}</div>
            </div>
            <div class="stat-item">
              <div class="stat-label">提交率</div>
              <div class="stat-value primary">
                {{ examData.statistics.submissionRate.toFixed(1) }}%
              </div>
            </div>
          </div>
        </el-card>
      </div>

      <!-- 学生列表 -->
      <el-card class="student-list-card">
        <template #header>
          <div class="card-header">
            <span>学生答题进度</span>
            <el-input
              v-model="searchKeyword"
              placeholder="搜索学生姓名或班级"
              style="width: 200px"
              clearable
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </div>
        </template>

        <el-table
          :data="filteredStudentList"
          v-loading="loading"
          style="width: 100%"
          stripe
        >
          <el-table-column prop="studentName" label="姓名" width="120" />
          <el-table-column prop="className" label="班级" width="120" />
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag
                :type="getStatusType(row.status)"
              >
                {{ getStatusText(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="答题时长" width="120">
            <template #default="{ row }">
              <span v-if="row.durationMinutes !== null && row.durationMinutes !== undefined">
                {{ row.durationMinutes }} 分钟
              </span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="180">
            <template #default="{ row }">
              <span v-if="row.submittedAt">
                {{ formatTime(row.submittedAt) }}
              </span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="得分" width="100">
            <template #default="{ row }">
              <span v-if="row.grade !== null && row.grade !== undefined">
                {{ row.grade }}
              </span>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <el-empty v-else description="暂无数据" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { getExamProgress } from '@/services/examMonitoring.service'
import type { ExamProgressResponse, StudentProgress } from '@/types/exam'

const props = defineProps<{
  taskId: number
}>()

const authStore = useAuthStore()
const loading = ref(false)
const examData = ref<ExamProgressResponse | null>(null)
const searchKeyword = ref('')
const autoRefresh = ref(false)
let refreshTimer: number | null = null

const filteredStudentList = computed(() => {
  if (!examData.value) return []
  if (!searchKeyword.value) return examData.value.studentProgressList

  const keyword = searchKeyword.value.toLowerCase()
  return examData.value.studentProgressList.filter(
    (student: StudentProgress) =>
      student.studentName.toLowerCase().includes(keyword) ||
      (student.className && student.className.toLowerCase().includes(keyword))
  )
})

const loadExamProgress = async () => {
  loading.value = true
  try {
    const teacherId = Number(authStore.user?.teacherId)
    if (!teacherId) {
      ElMessage.error('无法获取教师ID')
      return
    }

    const data = await getExamProgress(props.taskId, teacherId)
    examData.value = data
  } catch (error) {
    ElMessage.error('加载考试进度失败')
    console.error(error)
  } finally {
    loading.value = false
  }
}

const refresh = () => {
  loadExamProgress()
}

const startAutoRefresh = () => {
  autoRefresh.value = true
  refreshTimer = window.setInterval(() => {
    loadExamProgress()
  }, 5000) // 每5秒刷新一次
  ElMessage.success('已开启自动刷新')
}

const stopAutoRefresh = () => {
  autoRefresh.value = false
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
  ElMessage.info('已停止自动刷新')
}

const getStatusType = (status: string) => {
  switch (status) {
    case 'SUBMITTED':
      return 'success'
    case 'IN_PROGRESS':
      return 'warning'
    case 'NOT_STARTED':
      return 'info'
    default:
      return ''
  }
}

const getStatusText = (status: string) => {
  switch (status) {
    case 'SUBMITTED':
      return '已提交'
    case 'IN_PROGRESS':
      return '进行中'
    case 'NOT_STARTED':
      return '未开始'
    default:
      return status
  }
}

const formatTime = (timeStr: string) => {
  const date = new Date(timeStr)
  return date.toLocaleString('zh-CN')
}

onMounted(() => {
  loadExamProgress()
})

onUnmounted(() => {
  stopAutoRefresh()
})
</script>

<style scoped>
.exam-monitoring {
  padding: 20px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header h3 {
  margin: 0;
}

.actions {
  display: flex;
  gap: 10px;
}

.monitoring-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.statistics {
  margin-bottom: 20px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 20px;
}

.stat-item {
  text-align: center;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
}

.stat-value.success {
  color: #67c23a;
}

.stat-value.warning {
  color: #e6a23c;
}

.stat-value.info {
  color: #409eff;
}

.stat-value.primary {
  color: #409eff;
}

.student-list-card {
  margin-top: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

