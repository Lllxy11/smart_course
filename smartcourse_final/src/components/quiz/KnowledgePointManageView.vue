<!-- 该文件用于试卷与题库功能--曹雨荷 -->
<!-- 基于现有API实现题目数量统计 -->
<template>
  <div class="knowledge-point-manage-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <h2 class="page-title">知识点管理</h2>
      <div class="header-actions">
        <el-button type="primary" @click="showCreateDialog = true" :icon="Plus">
          创建知识点
        </el-button>
        <el-button @click="loadKnowledgePoints(selectedCourseId!)" :loading="loading" :icon="Refresh">
          刷新
        </el-button>
      </div>
    </div>

    <!-- 课程信息提示 -->
    <el-alert
      v-if="selectedCourseId"
      :title="`当前课程：${getCourseName(selectedCourseId)}`"
      type="info"
      :closable="false"
      style="margin-bottom: 20px;"
    />
    <el-alert
      v-else
      title="课程ID未设置"
      type="warning"
      :closable="false"
      style="margin-bottom: 20px;"
    />

    <!-- 统计卡片 -->
    <div v-if="selectedCourseId && knowledgePoints.length > 0" class="statistics-cards">
      <div class="stat-card">
        <div class="stat-icon">📚</div>
        <div class="stat-content">
          <div class="stat-value">{{ knowledgePoints.length }}</div>
          <div class="stat-label">知识点总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">📝</div>
        <div class="stat-content">
          <div class="stat-value">{{ totalQuestionCount }}</div>
          <div class="stat-label">关联题目总数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">⚠️</div>
        <div class="stat-content">
          <div class="stat-value warning">{{ emptyKnowledgePointCount }}</div>
          <div class="stat-label">无题目知识点</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">📊</div>
        <div class="stat-content">
          <div class="stat-value">{{ averageQuestionCount.toFixed(1) }}</div>
          <div class="stat-label">平均题目数</div>
        </div>
      </div>
    </div>

    <!-- 知识点列表 -->
    <div v-if="selectedCourseId">
      <el-table
        :data="knowledgePoints"
        v-loading="loading"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="name" label="知识点名称" width="200" />
        <el-table-column prop="description" label="描述" show-overflow-tooltip />
        
        <!-- 关联题目数量列 -->
        <el-table-column label="关联题目" width="150" align="center">
          <template #default="{ row }">
            <div class="question-count-cell">
              <el-tag 
                :type="getQuestionCountType(row.questionCount)" 
                size="large"
                effect="plain"
              >
                <el-icon style="margin-right: 4px;"><Document /></el-icon>
                {{ row.questionCount || 0 }} 道题
              </el-tag>
              <el-button
                v-if="row.questionCount > 0"
                type="primary"
                link
                size="small"
                @click="viewQuestions(row)"
                style="margin-top: 4px;"
              >
                查看题目
              </el-button>
            </div>
          </template>
        </el-table-column>

        <!-- 题目覆盖率列 -->
        <el-table-column label="题目覆盖率" width="180" align="center">
          <template #default="{ row }">
            <el-progress 
              :percentage="getQuestionCoverage(row.questionCount)" 
              :color="getCoverageColor(row.questionCount)"
              :format="() => `${getQuestionCoverage(row.questionCount)}%`"
            />
            <div style="font-size: 12px; color: #909399; margin-top: 4px;">
              {{ getCoverageLabel(row.questionCount) }}
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              @click="handleViewDetail(row)"
              :icon="View"
            >
              查看
            </el-button>
            <el-button
              type="warning"
              size="small"
              @click="handleEdit(row)"
              :icon="Edit"
            >
              编辑
            </el-button>
            <el-button
              type="success"
              size="small"
              @click="addQuestions(row)"
              :icon="Plus"
            >
              添加题目
            </el-button>
            <el-button
              type="danger"
              size="small"
              @click="handleDelete(row)"
              :icon="Delete"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 空状态 -->
      <el-empty
        v-if="knowledgePoints.length === 0 && !loading"
        description="该课程暂无知识点"
      >
        <el-button type="primary" @click="showCreateDialog = true">创建知识点</el-button>
      </el-empty>
    </div>

    <!-- 选择课程提示 -->
    <div v-else class="select-course-prompt">
      <div class="prompt-icon">📖</div>
      <div class="prompt-text">请选择课程查看知识点</div>
    </div>

    <!-- 知识点详情弹窗 -->
    <el-dialog
      v-model="showDetailModal"
      title="知识点详情"
      width="600px"
    >
      <el-descriptions :column="1" border>
        <el-descriptions-item label="知识点名称">
          {{ selectedPoint?.name }}
        </el-descriptions-item>
        <el-descriptions-item label="描述">
          {{ selectedPoint?.description || '暂无描述' }}
        </el-descriptions-item>
        <el-descriptions-item label="关联题目数">
          <el-tag :type="getQuestionCountType(selectedPoint?.questionCount || 0)" size="large">
            {{ selectedPoint?.questionCount || 0 }} 道题目
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="题目覆盖率">
          <el-progress 
            :percentage="getQuestionCoverage(selectedPoint?.questionCount || 0)" 
            :color="getCoverageColor(selectedPoint?.questionCount || 0)"
          />
        </el-descriptions-item>
      </el-descriptions>

      <div v-if="selectedPoint && (selectedPoint.questionCount || 0) > 0" style="margin-top: 20px;">
        <el-divider content-position="left">操作建议</el-divider>
        <el-space direction="vertical" style="width: 100%;">
          <el-alert
            v-if="(selectedPoint?.questionCount || 0) < 5"
            title="题目数量较少"
            type="warning"
            :closable="false"
            show-icon
          >
            建议为该知识点添加更多题目以提高覆盖率
          </el-alert>
          <el-alert
            v-else-if="(selectedPoint?.questionCount || 0) >= 10"
            title="题目数量充足"
            type="success"
            :closable="false"
            show-icon
          >
            该知识点的题目数量充足，覆盖率良好
          </el-alert>
        </el-space>
      </div>

      <template #footer>
        <el-button @click="showDetailModal = false">关闭</el-button>
        <el-button 
          v-if="selectedPoint && (selectedPoint.questionCount || 0) > 0"
          type="primary" 
          @click="viewQuestions(selectedPoint)"
        >
          查看题目
        </el-button>
        <el-button type="success" @click="addQuestions(selectedPoint)">
          添加题目
        </el-button>
      </template>
    </el-dialog>

    <!-- 创建/编辑知识点弹窗 -->
    <el-dialog
      v-model="showCreateDialog"
      :title="editingPoint ? '编辑知识点' : '创建知识点'"
      width="500px"
      @close="resetForm"
    >
      <el-form :model="pointForm" label-width="100px">
        <el-form-item label="知识点名称" required>
          <el-input v-model="pointForm.name" placeholder="请输入知识点名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="pointForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入知识点描述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          {{ editingPoint ? '保存' : '创建' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 查看题目列表弹窗 -->
    <el-dialog
      v-model="showQuestionsDialog"
      :title="`${currentKnowledgePoint?.name} - 关联题目`"
      width="80%"
      :close-on-click-modal="false"
    >
      <div v-loading="loadingQuestions">
        <div v-if="relatedQuestions.length > 0">
          <el-table :data="relatedQuestions" stripe style="width: 100%">
            <el-table-column type="index" label="#" width="50" />
            <el-table-column label="题目内容" min-width="300">
              <template #default="{ row }">
                {{ parseQuestionContent(row.body) }}
              </template>
            </el-table-column>
            <el-table-column label="题型" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small">{{ getTypeLabel(row.type) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="难度" width="100" align="center">
              <template #default="{ row }">
                <el-rate 
                  v-model="row.difficulty" 
                  disabled 
                  show-score 
                  text-color="#ff9900"
                  score-template="{value}"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-empty v-else description="该知识点暂无关联题目" />
      </div>
      <template #footer>
        <el-button @click="showQuestionsDialog = false">关闭</el-button>
        <el-button type="primary" @click="addQuestions(currentKnowledgePoint)">
          添加题目
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
// 该文件用于试卷与题库功能--曹雨荷
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, View, Edit, Delete, Document } from '@element-plus/icons-vue'
import { knowledgePointService } from '../../services/knowledgePoint.service'
import { questionBankService } from '../../services/questionBank.service'
import { useKnowledgeGraphStore } from '@/stores/knowledgeGraphStore'
import { useAuthStore } from '@/stores/auth'
import { useRouter } from 'vue-router'
import courseService from '../../services/course.service'
import type { KnowledgePointResponse } from '../../types/knowledgePoint'
import type { Course } from '../../types/course'

const props = defineProps<{
  courseId?: number
}>()

const router = useRouter()

// 响应式数据
const courses = ref<Course[]>([])
const knowledgePoints = ref<KnowledgePointResponse[]>([])
const selectedCourseId = computed(() => props.courseId || null)
const loading = ref(false)

// 弹窗控制
const showDetailModal = ref(false)
const showCreateDialog = ref(false)
const showQuestionsDialog = ref(false)
const selectedPoint = ref<KnowledgePointResponse | null>(null)
const editingPoint = ref<KnowledgePointResponse | null>(null)
const submitting = ref(false)

// 题目相关
const relatedQuestions = ref<any[]>([])
const loadingQuestions = ref(false)
const currentKnowledgePoint = ref<KnowledgePointResponse | null>(null)

// 知识点表单
const pointForm = ref({
  name: '',
  description: ''
})

// Store
const knowledgeGraphStore = useKnowledgeGraphStore()
const authStore = useAuthStore()
const teacherId = computed(() => authStore.user?.teacherId || 0)

// 统计数据计算
const totalQuestionCount = computed(() => {
  return knowledgePoints.value.reduce((sum, kp) => sum + (kp.questionCount || 0), 0)
})

const emptyKnowledgePointCount = computed(() => {
  return knowledgePoints.value.filter(kp => !kp.questionCount || kp.questionCount === 0).length
})

const averageQuestionCount = computed(() => {
  if (knowledgePoints.value.length === 0) return 0
  return totalQuestionCount.value / knowledgePoints.value.length
})

// 方法
const loadCourses = async () => {
  try {
    courses.value = await courseService.getAllCourses()
  } catch (error) {
    console.error('加载课程失败:', error)
  }
}

const loadKnowledgePoints = async (courseId: number) => {
  try {
    loading.value = true
    const result = await knowledgePointService.getKnowledgePointsByCourse(courseId)
    knowledgePoints.value = Array.isArray(result.data) ? result.data : []
    
    // 使用现有API加载题目数量
    await loadQuestionCountsForAllKnowledgePoints(courseId)
    
    console.log('知识点数据（含题目数）:', knowledgePoints.value)
  } catch (error) {
    console.error('加载知识点失败:', error)
    knowledgePoints.value = []
  } finally {
    loading.value = false
  }
}

// 使用现有API：通过课程获取所有题目，然后按知识点分组统计
const loadQuestionCountsForAllKnowledgePoints = async (courseId: number) => {
  try {
    // 使用现有的 by-course API 获取该课程的所有题目
    const allQuestions = await questionBankService.getQuestionsByCourse({ courseId })
    
    // 按知识点ID分组统计题目数量
    const countMap: Record<number, number> = {}
    allQuestions.forEach((question: any) => {
      const kpId = question.knowledgePointId
      if (kpId) {
        countMap[kpId] = (countMap[kpId] || 0) + 1
      }
    })
    
    // 将统计结果更新到知识点数据中
    knowledgePoints.value.forEach((kp) => {
      kp.questionCount = countMap[kp.id] || 0
    })
    
    console.log('题目数量统计:', countMap)
  } catch (error) {
    console.error('统计题目数量失败:', error)
  }
}

// 查看题目列表（使用客户端过滤）
const viewQuestions = async (point: KnowledgePointResponse | null) => {
  if (!point || !selectedCourseId.value) return
  
  currentKnowledgePoint.value = point
  showQuestionsDialog.value = true
  loadingQuestions.value = true
  
  try {
    // 获取课程所有题目
    const allQuestions = await questionBankService.getQuestionsByCourse({ 
      courseId: selectedCourseId.value 
    })
    
    // 客户端过滤出该知识点的题目
    relatedQuestions.value = allQuestions.filter(
      (q: any) => q.knowledgePointId === point.id
    )
    
    console.log(`知识点 ${point.name} 的题目:`, relatedQuestions.value)
  } catch (error) {
    console.error('加载题目列表失败:', error)
    ElMessage.error('加载题目列表失败')
    relatedQuestions.value = []
  } finally {
    loadingQuestions.value = false
  }
}

// 跳转到题库页面并添加题目
const addQuestions = (point: KnowledgePointResponse | null) => {
  if (!point) return
  
  showDetailModal.value = false
  showQuestionsDialog.value = false
  
  // 跳转到题库管理页面
  router.push({
    name: 'QuestionBankManage',
    query: {
      courseId: selectedCourseId.value,
      knowledgePointId: point.id,
      action: 'create'
    }
  })
}

// 解析题目内容
const parseQuestionContent = (body: string) => {
  try {
    const parsed = JSON.parse(body)
    const content = parsed.stem || parsed.question || parsed.title || body
    return content.length > 100 ? content.substring(0, 100) + '...' : content
  } catch {
    return body.length > 100 ? body.substring(0, 100) + '...' : body
  }
}

// 获取题型标签
const getTypeLabel = (type: string) => {
  const typeMap: Record<string, string> = {
    'SINGLE_CHOICE': '单选题',
    'MULTI_CHOICE': '多选题',
    'FILL_IN_BLANK': '填空题',
    'SHORT_ANSWER': '简答题'
  }
  return typeMap[type] || type
}

// 根据题目数量返回标签类型
const getQuestionCountType = (count: number) => {
  if (count === 0) return 'info'
  if (count < 5) return 'warning'
  if (count < 10) return ''
  return 'success'
}

// 计算题目覆盖率
const getQuestionCoverage = (count: number) => {
  const maxCount = 10
  return Math.min(Math.round((count / maxCount) * 100), 100)
}

// 获取覆盖率颜色
const getCoverageColor = (count: number) => {
  const coverage = getQuestionCoverage(count)
  if (coverage < 30) return '#f56c6c'
  if (coverage < 60) return '#e6a23c'
  if (coverage < 80) return '#409eff'
  return '#67c23a'
}

// 获取覆盖率标签
const getCoverageLabel = (count: number) => {
  const coverage = getQuestionCoverage(count)
  if (coverage === 0) return '待完善'
  if (coverage < 30) return '覆盖不足'
  if (coverage < 60) return '基本覆盖'
  if (coverage < 80) return '覆盖良好'
  return '覆盖充分'
}

const getCourseName = (courseId: number) => {
  const course = courses.value.find((c) => c.courseId === courseId)
  return course?.name || '未知课程'
}

const handleViewDetail = (point: KnowledgePointResponse) => {
  selectedPoint.value = point
  showDetailModal.value = true
}

const handleEdit = (point: KnowledgePointResponse) => {
  editingPoint.value = point
  pointForm.value = {
    name: point.name,
    description: point.description || ''
  }
  showCreateDialog.value = true
}

const handleDelete = async (point: KnowledgePointResponse) => {
  try {
    if (point.questionCount && point.questionCount > 0) {
      await ElMessageBox.confirm(
        `该知识点关联了 ${point.questionCount} 道题目，删除后这些题目将失去知识点关联。确定要删除吗？`,
        '删除确认',
        {
          confirmButtonText: '确定删除',
          cancelButtonText: '取消',
          type: 'warning'
        }
      )
    } else {
      await ElMessageBox.confirm(
        `确定要删除知识点"${point.name}"吗？此操作不可恢复。`,
        '删除确认',
        {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }
      )
    }
    
    if (teacherId.value && point.id) {
      await knowledgeGraphStore.deleteKnowledgePoint(teacherId.value, point.id)
      ElMessage.success('删除成功')
      if (selectedCourseId.value) {
        await loadKnowledgePoints(selectedCourseId.value)
      }
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除知识点失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const handleSubmit = async () => {
  if (!pointForm.value.name.trim()) {
    ElMessage.warning('请输入知识点名称')
    return
  }
  
  if (!selectedCourseId.value) {
    ElMessage.warning('课程ID未设置')
    return
  }
  
  submitting.value = true
  try {
    const pointData = {
      name: pointForm.value.name.trim(),
      description: pointForm.value.description.trim(),
      courseId: selectedCourseId.value,
      parentId: null
    }
    
    if (editingPoint.value) {
      ElMessage.info('编辑功能待后端支持')
    } else {
      await knowledgeGraphStore.createKnowledgePoint(teacherId.value, pointData)
      ElMessage.success('创建成功')
      showCreateDialog.value = false
      resetForm()
      await loadKnowledgePoints(selectedCourseId.value)
    }
  } catch (error) {
    console.error('操作失败:', error)
    ElMessage.error('操作失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  pointForm.value = { name: '', description: '' }
  editingPoint.value = null
}

onMounted(() => {
  loadCourses()
  if (props.courseId) {
    loadKnowledgePoints(props.courseId)
  }
})
</script>

<style scoped>
.knowledge-point-manage-container {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title {
  margin: 0;
  font-size: 24px;
  color: #333;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.statistics-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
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
  font-size: 36px;
  margin-right: 16px;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #409eff;
  line-height: 1;
  margin-bottom: 8px;
}

.stat-value.warning {
  color: #e6a23c;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.question-count-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.select-course-prompt {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  text-align: center;
}

.prompt-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.prompt-text {
  font-size: 16px;
  color: #666;
}
</style>