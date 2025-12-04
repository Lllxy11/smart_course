<!-- 该文件用于试卷与题库功能--曹雨荷 -->
<template>
  <div class="quiz-manage-container">
    <!-- 统计卡片 -->
    <div v-if="statistics" class="statistics-section">
      <div class="stat-card">
        <div class="stat-icon">📋</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.total }}</div>
          <div class="stat-label">试卷总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">📝</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.avgQuestions }}</div>
          <div class="stat-label">平均题目数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">💯</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.avgScore }}</div>
          <div class="stat-label">平均总分</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">👤</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.creators }}</div>
          <div class="stat-label">创建者数量</div>
        </div>
      </div>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="filter-section">
        <!-- 可以添加搜索框 -->
        <input
          v-model="searchKeyword"
          placeholder="搜索试卷标题..."
          class="search-input"
          @input="handleSearch"
        />
      </div>

      <div class="action-section">
        <button @click="showSmartCreateDialog = true" class="smart-create-btn">
          <span class="btn-icon">🤖</span>
          智能组卷
        </button>
        <!-- <button @click="showCreateForm = true" class="create-btn">
          <span class="btn-icon">➕</span>
          手动创建
        </button> -->
      </div>
    </div>

    <!-- 试卷列表 -->
    <div class="quiz-list">
      <div class="list-header">
        <span class="header-item">试卷标题</span>
        <span class="header-item">创建者</span>
        <span class="header-item">题目数量</span>
        <span class="header-item">总分</span>
        <span class="header-item">创建时间</span>
        <span class="header-item">操作</span>
      </div>

      <div class="list-content">
        <div v-for="quiz in filteredQuizzes" :key="quiz.id" class="quiz-item">
          <div class="quiz-title">
            <span class="title-text">{{ quiz.title }}</span>
          </div>
          <div class="quiz-creator">{{ quiz.creatorName }}</div>
          <div class="quiz-count">
            <el-tag size="small" type="info">{{ quiz.questionCount }} 题</el-tag>
          </div>
          <div class="quiz-points">
            <el-tag size="small" type="success">{{ quiz.totalPoints }} 分</el-tag>
          </div>
          <div class="quiz-time">
            {{ formatDate(quiz.createdAt) }}
          </div>

          <div class="quiz-actions">
            <el-button
              size="small"
              type="primary"
              @click="handleViewDetail(quiz)"
              title="查看详情"
            >
              👁️ 查看
            </el-button>
            <el-button
              size="small"
              type="warning"
              @click="handleEdit(quiz)"
              title="编辑试卷"
            >
              ✏️ 编辑
            </el-button>
            <el-button
              size="small"
              type="success"
              @click="handleCopy(quiz)"
              title="复制试卷"
            >
              📋 复制
            </el-button>
            <el-button
              size="small"
              type="danger"
              @click="handleDelete(quiz)"
              title="删除试卷"
            >
              🗑️ 删除
            </el-button>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-if="filteredQuizzes.length === 0" class="empty-state">
          <div class="empty-icon">📭</div>
          <div class="empty-text">暂无试卷</div>
          <div class="empty-hint">
            <button @click="showSmartCreateDialog = true" class="empty-action-btn">
              点击开始智能组卷
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 手动创建试卷弹窗 -->
    <QuizForm
      v-if="showCreateForm || showEditForm"
      :quiz="editingQuiz"
      @close="closeForm"
      @success="handleFormSuccess"
    />

    <!-- 智能组卷弹窗 -->
    <CreateQuizFullForm
      v-if="showSmartCreateDialog"
      @close="showSmartCreateDialog = false"
      @success="handleSmartCreateSuccess"
    />

    <!-- 试卷详情弹窗 -->
    <QuizDetail 
      v-if="showDetailModal" 
      :quiz="selectedQuiz" 
      @close="showDetailModal = false" 
    />
  </div>
</template>

<script setup lang="ts">
// 该文件用于试卷与题库功能--曹雨荷
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { quizService } from '../../services/quiz.service'
import courseService from '../../services/course.service'
import type { QuizResponse, QuizDetailResponse } from '../../types/quiz'
import type { Course } from '../../types/course'
import QuizForm from './QuizForm.vue'
import QuizDetail from './QuizDetail.vue'
import CreateQuizFullForm from './CreateQuizFullForm.vue' // 引入智能组卷组件

// Props
const props = defineProps<{
  courseId?: number
}>()

// 统计信息接口
interface Statistics {
  total: number
  avgQuestions: number
  avgScore: number
  creators: number
}

// 响应式数据
const quizzes = ref<QuizResponse[]>([])
const courses = ref<Course[]>([])
const searchKeyword = ref('')

// 统计信息
const statistics = ref<Statistics | null>(null)

// 弹窗控制
const showCreateForm = ref(false)
const showEditForm = ref(false)
const showDetailModal = ref(false)
const showSmartCreateDialog = ref(false) // 智能组卷弹窗
const editingQuiz = ref<QuizResponse | null>(null)
const selectedQuiz = ref<QuizDetailResponse | null>(null)

// 计算属性：过滤后的试卷列表
const filteredQuizzes = computed(() => {
  if (!searchKeyword.value.trim()) {
    return quizzes.value
  }
  const keyword = searchKeyword.value.toLowerCase()
  return quizzes.value.filter(quiz =>
    quiz.title.toLowerCase().includes(keyword)
  )
})

// 计算统计信息
const calculateStatistics = () => {
  if (quizzes.value.length === 0) {
    statistics.value = null
    return
  }

  const total = quizzes.value.length
  const totalQuestions = quizzes.value.reduce((sum, q) => sum + q.questionCount, 0)
  const totalScore = quizzes.value.reduce((sum, q) => sum + q.totalPoints, 0)
  const creatorSet = new Set(quizzes.value.map(q => q.creatorId))

  statistics.value = {
    total,
    avgQuestions: Math.round(totalQuestions / total),
    avgScore: Math.round(totalScore / total),
    creators: creatorSet.size
  }
}

// 方法
const loadQuizzes = async () => {
  try {
    if (props.courseId) {
      const result = await quizService.getQuizByCourse({
        courseId: props.courseId,
      })
      quizzes.value = result.data
    } else {
      const result = await quizService.getQuizListByTeacher()
      quizzes.value = result.data
    }
    console.log('后端返回试卷数据:', quizzes.value)
    calculateStatistics()
  } catch (error) {
    console.error('加载试卷失败:', error)
    ElMessage.error('加载试卷失败')
  }
}

const loadCourses = async () => {
  try {
    courses.value = await courseService.getAllCourses()
  } catch (error) {
    console.error('加载课程失败:', error)
  }
}

const handleSearch = () => {
  // 搜索逻辑在 computed 中处理
}

const handleViewDetail = async (quiz: QuizResponse) => {
  try {
    const detail = await quizService.getQuizDetail({
      quizId: quiz.id,
    })
    console.log('接口返回的试卷详情 detail:', detail)
    selectedQuiz.value = detail.data
    console.log('赋值后的 selectedQuiz:', selectedQuiz.value)
    showDetailModal.value = true
  } catch (error) {
    console.error('获取试卷详情失败:', error)
    ElMessage.error('获取试卷详情失败')
  }
}

const handleEdit = (quiz: QuizResponse) => {
  editingQuiz.value = quiz
  showEditForm.value = true
}

// 新增：复制试卷
const handleCopy = async (quiz: QuizResponse) => {
  try {
    await ElMessageBox.prompt('请输入新试卷的标题', '复制试卷', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: quiz.title + ' (副本)',
      inputValidator: (value: string) => {
        if (!value || !value.trim()) {
          return '请输入试卷标题'
        }
        return true
      }
    })
    
    // 调用复制接口
    await quizService.copyQuiz({
      quizId: quiz.id,
      newTitle: (document.querySelector('.el-message-box__input input') as HTMLInputElement)?.value || quiz.title + ' (副本)'
    })
    
    ElMessage.success('复制成功')
    loadQuizzes()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('复制试卷失败:', error)
      ElMessage.error('复制失败')
    }
  }
}

const handleDelete = async (quiz: QuizResponse) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除试卷"${quiz.title}"吗？此操作不可恢复。`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await quizService.deleteQuiz({
      quizId: quiz.id,
    })
    
    ElMessage.success('删除成功')
    loadQuizzes()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除试卷失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const closeForm = () => {
  showCreateForm.value = false
  showEditForm.value = false
  editingQuiz.value = null
}

const handleFormSuccess = () => {
  closeForm()
  loadQuizzes()
}

// 新增：智能组卷成功回调
const handleSmartCreateSuccess = async () => {
  showSmartCreateDialog.value = false
  // ✅ 修复：延迟刷新，确保后端数据已保存
  await new Promise(resolve => setTimeout(resolve, 300))
  await loadQuizzes()
  ElMessage.success('试卷列表已刷新')
}

// 新增：格式化日期
const formatDate = (dateString: string | undefined) => {
  if (!dateString) return '-'
  try {
    const date = new Date(dateString)
    return date.toLocaleDateString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    })
  } catch {
    return '-'
  }
}

// 生命周期
onMounted(() => {
  loadQuizzes()
  loadCourses()
})
</script>

<style scoped>
.quiz-manage-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 统计卡片 */
.statistics-section {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 16px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition: all 0.3s;
}

.stat-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.stat-icon {
  font-size: 32px;
  margin-right: 12px;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
  line-height: 1;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 13px;
  color: #909399;
}

/* 工具栏 */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.filter-section {
  display: flex;
  gap: 8px;
  align-items: center;
}

.search-input {
  padding: 8px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  width: 250px;
  font-size: 14px;
}

.search-input:focus {
  outline: none;
  border-color: #409eff;
}

.action-section {
  display: flex;
  gap: 12px;
}

.smart-create-btn,
.create-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 20px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s;
}

.smart-create-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.smart-create-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(102, 126, 234, 0.5);
}

.create-btn {
  background: #409eff;
  color: white;
}

.create-btn:hover {
  background: #66b1ff;
}

.btn-icon {
  font-size: 16px;
}

/* 试卷列表 */
.quiz-list {
  flex: 1;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  background: white;
}

.list-header {
  display: grid;
  grid-template-columns: 2fr 120px 100px 100px 120px 280px;
  gap: 12px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
  font-weight: 600;
  font-size: 14px;
  color: #606266;
}

.header-item {
  text-align: center;
}

.list-content {
  max-height: 500px;
  overflow-y: auto;
}

.quiz-item {
  display: grid;
  grid-template-columns: 2fr 120px 100px 100px 120px 280px;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f5;
  align-items: center;
  transition: all 0.2s;
}

.quiz-item:hover {
  background: #f5f7fa;
}

.quiz-title {
  text-align: left;
}

.title-text {
  font-weight: 500;
  color: #303133;
  font-size: 14px;
}

.quiz-creator {
  text-align: center;
  color: #606266;
  font-size: 13px;
}

.quiz-count,
.quiz-points {
  text-align: center;
}

.quiz-time {
  text-align: center;
  color: #909399;
  font-size: 12px;
}

.quiz-actions {
  display: flex;
  gap: 6px;
  justify-content: center;
  flex-wrap: wrap;
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  text-align: center;
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-text {
  font-size: 16px;
  color: #909399;
  margin-bottom: 16px;
  font-weight: 500;
}

.empty-hint {
  margin-top: 8px;
}

.empty-action-btn {
  padding: 10px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.empty-action-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(102, 126, 234, 0.5);
}

/* 响应式 */
@media (max-width: 1400px) {
  .statistics-section {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .list-header,
  .quiz-item {
    grid-template-columns: 1.5fr 100px 80px 80px 100px 240px;
    font-size: 13px;
  }
}

@media (max-width: 768px) {
  .toolbar {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }
  
  .filter-section,
  .action-section {
    width: 100%;
    justify-content: stretch;
  }
  
  .statistics-section {
    grid-template-columns: 1fr;
  }
}
</style>