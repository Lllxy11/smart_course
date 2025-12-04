<!-- 该文件用于试卷与题库功能--曹雨荷 -->
<template>
  <div class="question-bank-container">
    <!-- 统计卡片 -->
    <div v-if="statistics" class="statistics-section">
      <div class="stat-card">
        <div class="stat-icon">📝</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.total }}</div>
          <div class="stat-label">题目总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">📊</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.byType.length }}</div>
          <div class="stat-label">题型种类</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">🎯</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.knowledgePoints }}</div>
          <div class="stat-label">覆盖知识点</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">⭐</div>
        <div class="stat-content">
          <div class="stat-value">{{ statistics.avgDifficulty.toFixed(1) }}</div>
          <div class="stat-label">平均难度</div>
        </div>
      </div>
    </div>

    <!-- 工具栏 - ✅ 优化布局 -->
    <div class="toolbar">
      <div class="toolbar-row">
        <!-- 搜索区域 -->
        <div class="search-section">
          <el-input
            v-model="searchKeyword"
            placeholder="输入关键词搜索题目..."
            clearable
            @keyup.enter="handleKeywordSearch"
            style="width: 300px"
          >
            <template #append>
              <el-button @click="handleKeywordSearch" :icon="Search">搜索</el-button>
            </template>
          </el-input>
        </div>

        <!-- 操作按钮区域 -->
        <div class="action-section">
          <el-button type="primary" @click="showCreateForm = true">
            <el-icon><Plus /></el-icon>
            新建题目
          </el-button>
          <el-button 
            @click="handleBatchExport" 
            :disabled="selectedIds.length === 0"
            :icon="Download"
          >
            导出 ({{ selectedIds.length }})
          </el-button>
          <el-button 
            type="danger"
            @click="handleBatchDelete" 
            :disabled="selectedIds.length === 0"
            :icon="Delete"
          >
            删除 ({{ selectedIds.length }})
          </el-button>
        </div>
      </div>

      <!-- 筛选条件区域 - ✅ 使用Element Plus组件优化 -->
      <div class="filter-section">
        <el-form :inline="true" class="filter-form">
          <el-form-item label="题型">
            <el-select v-model="filterType" placeholder="全部题型" clearable style="width: 150px">
              <el-option label="全部题型" value="" />
              <el-option label="单选题" value="SINGLE_CHOICE" />
              <el-option label="多选题" value="MULTI_CHOICE" />
              <el-option label="填空题" value="FILL_IN_BLANK" />
              <el-option label="简答题" value="SHORT_ANSWER" />
            </el-select>
          </el-form-item>

          <el-form-item label="知识点">
            <el-select v-model="filterKnowledgePointId" placeholder="全部知识点" clearable style="width: 200px">
              <el-option label="全部知识点" value="" />
              <el-option 
                v-for="kp in knowledgePoints" 
                :key="kp.id" 
                :label="`${kp.name} (${kp.questionCount || 0}题)`"
                :value="kp.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="难度">
            <el-select v-model="filterDifficulty" placeholder="全部难度" clearable style="width: 120px">
              <el-option label="全部难度" value="" />
              <el-option label="难度 1" value="1" />
              <el-option label="难度 2" value="2" />
              <el-option label="难度 3" value="3" />
              <el-option label="难度 4" value="4" />
              <el-option label="难度 5" value="5" />
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="handleSearch" :icon="Search">筛选</el-button>
            <el-button @click="handleResetFilter" :icon="Refresh">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>

    <!-- 题目列表 -->
    <div class="question-list">
      <div class="list-header">
        <label class="checkbox-wrapper">
          <input type="checkbox" :checked="isAllSelected" @change="handleSelectAll" />
          <span>全选</span>
        </label>
        <span class="header-item">题目内容</span>
        <span class="header-item">题型</span>
        <span class="header-item">难度</span>
        <span class="header-item">知识点</span>
        <span class="header-item">课程</span>
        <span class="header-item">操作</span>
      </div>

      <div class="list-content">
        <div v-for="question in questions" :key="question.id" class="question-item">
          <label class="checkbox-wrapper">
            <input type="checkbox" :value="question.id" v-model="selectedIds" />
          </label>

          <div class="question-content">
            <div class="question-text" :title="getQuestionText(question.body)">
              {{ getQuestionText(question.body) }}
            </div>
          </div>

          <div class="question-type">
            <span class="type-badge" :class="`type-${question.type.toLowerCase()}`">
              {{ getTypeText(question.type) }}
            </span>
          </div>

          <div class="question-difficulty">
            <span class="difficulty-stars">
              <span 
                v-for="i in 5" 
                :key="i"
                class="star"
                :class="{ active: i <= question.difficulty }"
              >
                ★
              </span>
            </span>
          </div>

          <!-- 新增：知识点列 -->
          <div class="question-knowledge-point">
            {{ question.knowledgePointName || '-' }}
          </div>

          <div class="question-course">{{ question.courseName }}</div>

          <div class="question-actions">
            <button @click="handleViewDetail(question)" class="action-btn view-btn" title="查看详情">
              👁️
            </button>
            <button @click="handleEdit(question)" class="action-btn edit-btn" title="编辑">
              ✏️
            </button>
            <button @click="handleDelete(question)" class="action-btn delete-btn" title="删除">
              🗑️
            </button>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-if="questions.length === 0" class="empty-state">
          <div class="empty-icon">📭</div>
          <div class="empty-text">暂无题目</div>
          <div class="empty-hint">点击"新建题目"开始创建</div>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div class="pagination">
      <button
        @click="handlePageChange(currentPage - 1)"
        :disabled="currentPage <= 0"
        class="page-btn"
      >
        上一页
      </button>
      <span class="page-info">
        第 {{ currentPage + 1 }} / {{ totalPages || 1 }} 页 · 共 {{ totalQuestions }} 题
      </span>
      <button
        @click="handlePageChange(currentPage + 1)"
        :disabled="currentPage >= totalPages - 1"
        class="page-btn"
      >
        下一页
      </button>
    </div>

    <!-- 新建/编辑题目弹窗 -->
    <QuestionForm
      v-if="showCreateForm || showEditForm"
      :question="editingQuestion"
      :courses="courses"
      @close="closeForm"
      @success="handleFormSuccess"
    />

    <!-- 题目详情弹窗 -->
    <QuestionDetail
      v-if="showDetailModal"
      :question="selectedQuestion"
      @close="showDetailModal = false"
    />
  </div>
</template>

<script setup lang="ts">
// 该文件用于试卷与题库功能--曹雨荷
import { ref, computed, onMounted, watch, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Delete, Download, Refresh } from '@element-plus/icons-vue'
import { questionBankService } from '../../services/questionBank.service'
import { knowledgePointService } from '../../services/knowledgePoint.service'
import courseService from '../../services/course.service'
import type { QuestionType, Difficulty } from '../../types/question'
import type { Course } from '../../types/course'
import type { KnowledgePointResponse } from '../../types/knowledgePoint'
import QuestionForm from './QuestionForm.vue'
import QuestionDetail from './QuestionDetail.vue'

// Props
const props = defineProps<{
  courseId?: number
}>()

// 定义后端返回的题目数据结构
interface BackendQuestionData {
  id: number
  courseId: number
  type: QuestionType
  body: string
  difficulty: Difficulty
  knowledgePointId: number
  courseName: string
  knowledgePointName: string
  createdAt?: string
  updatedAt?: string
}

// 统计信息接口
interface Statistics {
  total: number
  byType: Array<{ type: string; count: number }>
  knowledgePoints: number
  avgDifficulty: number
}

// 响应式数据
const questions = ref<BackendQuestionData[]>([])
const courses = ref<Course[]>([])
const knowledgePoints = ref<KnowledgePointResponse[]>([])
const selectedIds = ref<number[]>([])
const searchKeyword = ref('')
const filterCourseId = computed(() => props.courseId ? String(props.courseId) : '')
const filterType = ref<QuestionType | ''>('')
const filterKnowledgePointId = ref<number | ''>('') // 新增
const filterDifficulty = ref<number | ''>('') // 新增
const currentPage = ref(0)
const totalPages = ref(0)
const totalQuestions = ref(0) // 新增
const pageSize = ref(10)

// 统计信息
const statistics = ref<Statistics | null>(null)

// 弹窗控制
const showCreateForm = ref(false)
const showEditForm = ref(false)
const showDetailModal = ref(false)
const editingQuestion = ref<BackendQuestionData | null>(null)
const selectedQuestion = ref<BackendQuestionData | null>(null)

// 计算属性
const isAllSelected = computed(() => {
  return (
    questions.value &&
    questions.value.length > 0 &&
    selectedIds.value.length === questions.value.length
  )
})

// 方法
const loadQuestions = async () => {
  try {
    // ✅ 修复：将所有筛选条件发送到后端，而不是在客户端过滤
    const requestData = {
      page: currentPage.value,
      size: pageSize.value,
      courseId: props.courseId || (filterCourseId.value !== '' ? Number(filterCourseId.value) : null),
      type: filterType.value !== '' ? filterType.value : null,
      knowledgePointId: filterKnowledgePointId.value !== '' ? Number(filterKnowledgePointId.value) : null, // ✅ 添加
      difficulty: filterDifficulty.value !== '' ? Number(filterDifficulty.value) : null, // ✅ 添加
      keyword: searchKeyword.value || null, // ✅ 添加关键词搜索
    }
    const response = await questionBankService.searchQuestions({
      data: requestData,
    })
    console.log('后端返回题目数据:', response)
    
    // ✅ 修复：直接使用后端返回的数据，不再进行客户端过滤
    questions.value = response.content || []
    totalPages.value = response.totalPages
    // ✅ 修复：使用total字段或content长度作为总数
    totalQuestions.value = (response as any).totalElements || (response as any).total || response.content?.length || 0
    
    // 更新统计信息
    updateStatistics()
  } catch (error) {
    console.error('加载题目失败:', error)
    ElMessage.error('加载题目失败')
  }
}

// 新增：加载知识点列表
const loadKnowledgePoints = async () => {
  if (!props.courseId) return
  
  try {
    const result = await knowledgePointService.getKnowledgePointsByCourse(props.courseId)
    knowledgePoints.value = Array.isArray(result.data) ? result.data : []
    
    // 统计每个知识点的题目数量
    const allQuestions = await questionBankService.getQuestionsByCourse({ 
      courseId: props.courseId 
    })
    const countMap: Record<number, number> = {}
    allQuestions.forEach((q: any) => {
      if (q.knowledgePointId) {
        countMap[q.knowledgePointId] = (countMap[q.knowledgePointId] || 0) + 1
      }
    })
    
    knowledgePoints.value.forEach(kp => {
      kp.questionCount = countMap[kp.id] || 0
    })
  } catch (error) {
    console.error('加载知识点失败:', error)
  }
}

const loadCourses = async () => {
  try {
    courses.value = await courseService.getAllCourses()
  } catch (error) {
    console.error('加载课程失败:', error)
  }
}

// 新增：更新统计信息
const updateStatistics = () => {
  if (questions.value.length === 0) {
    statistics.value = null
    return
  }
  
  // 按题型统计
  const typeMap: Record<string, number> = {}
  let totalDifficulty = 0
  const knowledgePointSet = new Set<number>()
  
  questions.value.forEach(q => {
    typeMap[q.type] = (typeMap[q.type] || 0) + 1
    totalDifficulty += q.difficulty
    if (q.knowledgePointId) {
      knowledgePointSet.add(q.knowledgePointId)
    }
  })
  
  statistics.value = {
    total: questions.value.length,
    byType: Object.entries(typeMap).map(([type, count]) => ({ type, count })),
    knowledgePoints: knowledgePointSet.size,
    avgDifficulty: totalDifficulty / questions.value.length
  }
}

const handleSearch = () => {
  currentPage.value = 0
  loadQuestions()
}

// 新增：重置筛选
const handleResetFilter = () => {
  filterType.value = ''
  filterKnowledgePointId.value = ''
  filterDifficulty.value = ''
  searchKeyword.value = ''
  currentPage.value = 0
  loadQuestions()
}

const handleKeywordSearch = async () => {
  console.log('搜索关键词：', searchKeyword.value)
  if (!searchKeyword.value.trim()) {
    handleSearch()
    return
  }
  try {
    const result = await questionBankService.searchByKeyword({
      keyword: searchKeyword.value,
    })
    console.log('关键词搜索API返回：', result)
    questions.value = Array.isArray(result) ? result : result.content
    currentPage.value = 0
    totalPages.value = 1
    totalQuestions.value = questions.value.length
    updateStatistics()
  } catch (error) {
    console.error('关键词搜索失败:', error)
    ElMessage.error('搜索失败')
  }
}

const handlePageChange = (page: number) => {
  currentPage.value = page
  loadQuestions()
}

const handleSelectAll = () => {
  if (isAllSelected.value) {
    selectedIds.value = []
  } else {
    selectedIds.value = questions.value.map((q) => q.id)
  }
}

// 新增：批量导出
const handleBatchExport = () => {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请先选择要导出的题目')
    return
  }
  
  try {
    const selectedQuestions = questions.value.filter(q => selectedIds.value.includes(q.id))
    
    // 导出为JSON格式
    const exportData = {
      exportTime: new Date().toISOString(),
      courseId: props.courseId,
      count: selectedQuestions.length,
      questions: selectedQuestions.map(q => ({
        id: q.id,
        type: q.type,
        content: getQuestionText(q.body),
        body: q.body,
        difficulty: q.difficulty,
        knowledgePoint: q.knowledgePointName,
        course: q.courseName
      }))
    }
    
    // 创建下载
    const dataStr = JSON.stringify(exportData, null, 2)
    const blob = new Blob([dataStr], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `题库导出_${new Date().getTime()}.json`
    link.click()
    URL.revokeObjectURL(url)
    
    ElMessage.success(`已导出 ${selectedQuestions.length} 道题目`)
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败')
  }
}

const handleBatchDelete = async () => {
  if (selectedIds.value.length === 0) return

  if (!confirm(`确定要删除选中的 ${selectedIds.value.length} 道题目吗？此操作不可恢复。`)) return

  try {
    await questionBankService.batchDeleteQuestions({
      ids: selectedIds.value,
    })
    selectedIds.value = []
    ElMessage.success('删除成功')
    loadQuestions()
  } catch (error) {
    console.error('批量删除失败:', error)
    ElMessage.error('删除失败')
  }
}

const handleViewDetail = async (question: BackendQuestionData) => {
  console.log('--- 开始查看详情 ---');
  
  // 保持原始对象作为后备（如果接口调用失败）
  const baseQuestion = question;

  try {
    // 1. 调用接口获取最新数据。此时 latestResponse 将是纯净的题目 JSON 对象
    const latestResponse = await questionBankService.getQuestionDetail({ 
        id: question.id,
        // 根据后端要求，可能需要 teacherId 或其他参数
    }); 
    
    if (!latestResponse || !latestResponse.id) {
        // 如果返回了 null 或空对象，可能是后端逻辑错误
        ElMessage.error('API返回数据无效，请联系管理员。');
        selectedQuestion.value = baseQuestion;
        showDetailModal.value = true;
        return;
    }
    
    // 2. 赋值并打开弹窗
    selectedQuestion.value = latestResponse; 
    showDetailModal.value = true;
    
  } catch (error) {
    console.error('获取题目详情失败:', error);
    ElMessage.error('网络或服务器错误，无法加载详情。');
    
    // 失败处理：使用原始列表对象作为后备
    selectedQuestion.value = baseQuestion;
    showDetailModal.value = true;
  }
}

const handleEdit = (question: BackendQuestionData) => {
  editingQuestion.value = question
  showEditForm.value = true
}

const handleDelete = async (question: BackendQuestionData) => {
  if (!confirm('确定要删除这道题目吗？此操作不可恢复。')) return

  try {
    await questionBankService.deleteQuestion({
      id: question.id,
    })
    ElMessage.success('删除成功')
    loadQuestions()
  } catch (error) {
    console.error('删除题目失败:', error)
    ElMessage.error('删除失败')
  }
}

const closeForm = () => {
  showCreateForm.value = false
  showEditForm.value = false
  editingQuestion.value = null
}

const handleFormSuccess = () => {
  closeForm()
  loadQuestions()
  if (props.courseId) {
    loadKnowledgePoints() // 刷新知识点统计
  }
}

const getQuestionText = (body: string) => {
  try {
    const parsed = JSON.parse(body)
    return parsed.stem || parsed.question || parsed.content || body
  } catch {
    return body
  }
}

const getTypeText = (type: QuestionType | string) => {
  const typeMap: Record<string, string> = {
    SINGLE_CHOICE: '单选',
    MULTI_CHOICE: '多选',
    FILL_IN_BLANK: '填空',
    SHORT_ANSWER: '简答',
  }
  return typeMap[type] || type
}

// 生命周期
onMounted(() => {
  loadQuestions()
  loadCourses()
  if (props.courseId) {
    loadKnowledgePoints()
  }
})

// 监听courseId变化
watch(() => props.courseId, () => {
  if (props.courseId) {
    loadKnowledgePoints()
    handleResetFilter()
  }
})
</script>

<style scoped>
.question-bank-container {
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
  flex-wrap: wrap;
  gap: 12px;
}

.search-section {
  display: flex;
  gap: 8px;
}

.search-input {
  padding: 8px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  width: 220px;
  font-size: 14px;
}

.search-input:focus {
  outline: none;
  border-color: #409eff;
}

.search-btn {
  padding: 8px 16px;
  background: #409eff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.search-btn:hover {
  background: #66b1ff;
}

.filter-section {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.filter-select {
  padding: 8px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  min-width: 130px;
  font-size: 14px;
  background: white;
}

.filter-btn {
  padding: 8px 16px;
  background: #67c23a;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.filter-btn:hover {
  background: #85ce61;
}

.reset-btn {
  padding: 8px 16px;
  background: #909399;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.reset-btn:hover {
  background: #a6a9ad;
}

.action-section {
  display: flex;
  gap: 8px;
}

.create-btn {
  padding: 8px 16px;
  background: #409eff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.create-btn:hover {
  background: #66b1ff;
}

.export-btn {
  padding: 8px 16px;
  background: #e6a23c;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.export-btn:hover:not(:disabled) {
  background: #ebb563;
}

.export-btn:disabled {
  background: #f5dab1;
  cursor: not-allowed;
}

.delete-btn {
  padding: 8px 16px;
  background: #f56c6c;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.delete-btn:hover:not(:disabled) {
  background: #f78989;
}

.delete-btn:disabled {
  background: #fab6b6;
  cursor: not-allowed;
}

/* 题目列表 */
.question-list {
  flex: 1;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  background: white;
}

.list-header {
  display: grid;
  grid-template-columns: 40px 2fr 100px 120px 150px 120px 100px;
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

.question-item {
  display: grid;
  grid-template-columns: 40px 2fr 100px 120px 150px 120px 100px;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f5;
  align-items: center;
  transition: all 0.2s;
}

.question-item:hover {
  background: #f5f7fa;
}

.checkbox-wrapper {
  display: flex;
  align-items: center;
  gap: 4px;
  justify-content: center;
}

.question-content {
  text-align: left;
}

.question-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: #303133;
}

.question-type {
  text-align: center;
}

.type-badge {
  padding: 4px 8px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 500;
}

.type-single_choice {
  background: #e1f3d8;
  color: #67c23a;
}

.type-multi_choice {
  background: #fef0f0;
  color: #f56c6c;
}

.type-fill_in_blank {
  background: #fdf6ec;
  color: #e6a23c;
}

.type-short_answer {
  background: #ecf5ff;
  color: #409eff;
}

.question-difficulty {
  text-align: center;
}

.difficulty-stars {
  display: inline-flex;
  gap: 2px;
}

.star {
  color: #dcdfe6;
  font-size: 14px;
}

.star.active {
  color: #f7ba2a;
}

.question-knowledge-point {
  text-align: center;
  font-size: 13px;
  color: #606266;
}

.question-course {
  text-align: center;
  font-size: 13px;
  color: #606266;
}

.question-actions {
  display: flex;
  gap: 6px;
  justify-content: center;
}

.action-btn {
  padding: 6px 10px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 16px;
  transition: all 0.2s;
  background: transparent;
}

.view-btn:hover {
  background: #ecf5ff;
}

.edit-btn:hover {
  background: #f0f9ff;
}

.delete-btn:hover {
  background: #fef0f0;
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
  margin-bottom: 8px;
  font-weight: 500;
}

.empty-hint {
  font-size: 14px;
  color: #c0c4cc;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: white;
  border-radius: 8px;
}

.page-btn {
  padding: 8px 16px;
  border: 1px solid #dcdfe6;
  background: white;
  cursor: pointer;
  border-radius: 4px;
  font-size: 14px;
  transition: all 0.3s;
}

.page-btn:hover:not(:disabled) {
  color: #409eff;
  border-color: #409eff;
}

.page-btn:disabled {
  background: #f5f7fa;
  cursor: not-allowed;
  color: #c0c4cc;
}

.page-info {
  color: #606266;
  font-size: 14px;
}

/* 响应式 */
@media (max-width: 1400px) {
  .statistics-section {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .list-header,
  .question-item {
    grid-template-columns: 40px 1.5fr 80px 100px 120px 100px 90px;
    font-size: 13px;
  }
}

@media (max-width: 768px) {
  .toolbar {
    flex-direction: column;
    align-items: stretch;
  }
  
  .search-section,
  .filter-section,
  .action-section {
    width: 100%;
  }
  
  .statistics-section {
    grid-template-columns: 1fr;
  }
}
</style>