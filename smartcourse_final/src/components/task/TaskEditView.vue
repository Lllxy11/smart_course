<!-- src/components/task/TaskEditView.vue -->
<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { 
  updateTask, 
  getResourcesByTask, 
  uploadTaskResources,
  deleteTaskResource,
  getAvailableQuizzes,
  getQuizDetail,
  getTaskDetailById,
  type TaskResponse,
  type TaskResourceResponse,
  type UpdateTaskRequest,
  type QuizResponse,
  type QuizDetailResponse,
  TaskType
} from '@/services/task'
import { useAuthStore } from '@/stores/auth'
import TaskKnowledgePointDialog from '@/components/task/TaskKnowledgePointDialog.vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const taskId = ref(Number(route.params.taskId))
const taskDetail = ref<TaskResponse | null>(null)
const originalTask = ref<any>(null)
const loading = ref(false)
const saving = ref(false)

// 原始资源列表（从数据库加载）
const originalResources = ref<TaskResourceResponse[]>([])
// 当前显示的现有资源列表（排除已标记删除的）
const resources = ref<TaskResourceResponse[]>([])
// 待删除资源列表
const filesToDelete = ref<TaskResourceResponse[]>([])
// 新上传的文件列表
const newFiles = ref<File[]>([])

// 试卷选择相关
const availableQuizzes = ref<QuizResponse[]>([])
const selectedQuizId = ref<number | null>(null)
const quizLoading = ref(false)

// 知识点关联相关
const knowledgePointDialogVisible = ref(false)

// 表单数据
const form = ref({
  title: '',
  description: '',
  dueDate: null as string | null,
  quizId: null as number | null
})

// 计算属性：是否是 QUIZ 类型任务
const isQuizType = computed(() => {
  return taskDetail.value?.type === TaskType.QUIZ
})

// 计算属性：当前显示的现有资源（排除待删除的）
const visibleResources = computed(() => {
  return originalResources.value.filter(resource => 
    !filesToDelete.value.some(deletedResource => deletedResource.id === resource.id)
  )
})

// 获取可用试卷列表
const loadAvailableQuizzes = async () => {
  if (!authStore.user?.id || !taskDetail.value) return

  quizLoading.value = true
  try {
    const teacherId = Number(authStore.user.teacherId)
    availableQuizzes.value = await getAvailableQuizzes(teacherId, taskDetail.value.courseId)
    console.log('[编辑页面] 加载可用试卷:', availableQuizzes.value)
  } catch (error) {
    console.error('[编辑页面] 加载试卷失败:', error)
    ElMessage.error('加载试卷列表失败')
  } finally {
    quizLoading.value = false
  }
}

// 获取任务详情
const fetchTaskDetail = async () => {
  try {
    loading.value = true
    
    const task = await getTaskDetailById(taskId.value)
    
    taskDetail.value = task
    originalTask.value = { ...task }
    
    // 初始化表单数据
    form.value = {
      title: task.title,
      description: task.description || '',
      dueDate: task.dueDate || null,
      quizId: task.quizId || null
    }

    // 如果是 QUIZ 类型，加载可用试卷
    if (task.type === TaskType.QUIZ) {
      await loadAvailableQuizzes()
    }

    // 只有报告类型才加载资源
    if (task.type === TaskType.REPORT) {
      await fetchResources()
    }
  } catch (err) {
    console.error('获取任务详情失败:', err)
    ElMessage.error('获取任务详情失败')
  } finally {
    loading.value = false
  }
}


// 监听任务类型变化
watch(() => taskDetail.value?.type, (newType) => {
  if (newType === TaskType.QUIZ) {
    loadAvailableQuizzes()
  } else {
    form.value.quizId = null
    availableQuizzes.value = []
  }
})

// 检查是否有更改
// 检查是否有更改
const hasChanges = computed(() => {
  if (!originalTask.value) return false
  
  const basicChanges = form.value.title !== originalTask.value.title ||
         form.value.description !== (originalTask.value.description || '') ||
         form.value.dueDate !== (originalTask.value.dueDate || null)

  // 如果是 QUIZ 类型，还要检查 quizId 是否有变化
  if (isQuizType.value) {
    return basicChanges || form.value.quizId !== (originalTask.value.quizId || null)
  }

  // 只有报告类型才检查资源是否有变化
  const resourceChanges = taskDetail.value?.type === TaskType.REPORT && 
    (filesToDelete.value.length > 0 || newFiles.value.length > 0)

  return basicChanges || resourceChanges
})


// 标记资源删除
const markResourceForDeletion = (resource: TaskResourceResponse) => {
  // 检查是否已经在待删除列表中
  if (!filesToDelete.value.some(r => r.id === resource.id)) {
    filesToDelete.value.push(resource)
    console.log(`标记删除资源: ${resource.name}`)
  }
}

// 取消资源删除
const cancelResourceDeletion = (resourceId: number) => {
  const index = filesToDelete.value.findIndex(r => r.id === resourceId)
  if (index > -1) {
    const resource = filesToDelete.value[index]
    filesToDelete.value.splice(index, 1)
    console.log(`取消删除资源: ${resource.name}`)
  }
}

// 处理文件变化
const handleFileChange = (file: any) => {
  newFiles.value.push(file.raw)
  console.log(`添加新文件: ${file.name}`)
}

// 处理文件移除
const handleFileRemove = (file: any) => {
  const index = newFiles.value.findIndex(f => f === file.raw)
  if (index > -1) {
    newFiles.value.splice(index, 1)
    console.log(`移除新文件: ${file.name}`)
  }
}


// 保存更改
const saveChanges = async () => {
  if (!taskDetail.value) return

  // 如果是 QUIZ 类型，验证是否选择了试卷
  if (isQuizType.value && !form.value.quizId) {
    ElMessage.warning('请选择试卷')
    return
  }

  try {
    saving.value = true

    console.log('开始更新任务，任务ID:', taskId.value)
    console.log('更新数据:', form.value)

    // 1. 更新任务基本信息
    const updateData: UpdateTaskRequest = {
      courseId: taskDetail.value.courseId, // 保持原有 courseId
      title: form.value.title,
      description: form.value.description,
      type: taskDetail.value.type, // 保持原有 type，不允许修改
      dueDate: form.value.dueDate
    }

    // 如果是 QUIZ 类型，添加 quizId
    if (isQuizType.value) {
      updateData.quizId = form.value.quizId
    }

    console.log('发送更新请求:', updateData)

    try {
      const response = await updateTask(taskId.value, updateData)
      console.log('任务更新成功:', response)
    } catch (updateError: any) {
      console.error('任务更新失败:', updateError)
      if (updateError.response?.status === 403) {
        ElMessage.error('无权编辑此任务')
        return
      }
      throw updateError
    }

    // 2. 处理资源删除（只有报告类型才处理）
    if (taskDetail.value.type === TaskType.REPORT && filesToDelete.value.length > 0) {
      console.log('开始从数据库删除资源:', filesToDelete.value.map(r => r.name))
      for (const resource of filesToDelete.value) {
        try {
          // 传递taskId参数
          await deleteTaskResource(resource.id, taskId.value)
          console.log(`资源 "${resource.name}" (ID: ${resource.id}) 从数据库删除成功`)
        } catch (deleteError) {
          console.error(`删除资源 "${resource.name}" (ID: ${resource.id}) 失败:`, deleteError)
          ElMessage.error(`删除资源 "${resource.name}" 失败`)
        }
      }
    }

    // 3. 处理新文件上传（只有报告类型才处理）
    if (taskDetail.value.type === TaskType.REPORT && newFiles.value.length > 0) {
      console.log('开始上传新文件:', newFiles.value.map(f => f.name))
      const teacherId = Number(authStore.user!.teacherId)
      try {
        await uploadTaskResources(taskId.value, teacherId, newFiles.value)
        console.log('文件上传成功')
      } catch (uploadError) {
        console.error('文件上传失败:', uploadError)
        ElMessage.error('文件上传失败')
      }
    }

    ElMessage.success('任务更新成功')

    // 4. 只有非测验类型才打开知识点关联弹窗
    if (taskDetail.value.type !== TaskType.QUIZ) {
      console.log('打开知识点关联弹窗')
      knowledgePointDialogVisible.value = true
    } else {
      // 测验类型直接返回任务管理页面
      if (taskDetail.value?.courseId) {
        router.push(`/teacher/course/${taskDetail.value.courseId}`)
      } else {
        router.back()
      }
    }

  } catch (error: any) {
    console.error('保存过程中出现错误:', error)
    
    if (error.response) {
      console.error('错误响应数据:', error.response.data)
      console.error('错误状态码:', error.response.status)
      console.error('错误头信息:', error.response.headers)
      
      const errorMessage = error.response.data?.message || error.response.data || '更新任务失败'
      ElMessage.error(`更新失败: ${errorMessage}`)
    } else if (error.request) {
      console.error('未收到响应:', error.request)
      ElMessage.error('网络错误，请检查网络连接')
    } else {
      console.error('错误信息:', error.message)
      ElMessage.error(`更新失败: ${error.message}`)
    }
  } finally {
    saving.value = false
  }
}



// 取消编辑
const cancelEdit = () => {
  router.back()
}

// 知识点关联确认后的处理
const handleKnowledgePointsConfirmed = async (kpIds: number[]) => {
  ElMessage.success('知识点关联更新成功')
  // 返回到任务管理页面
  if (taskDetail.value?.courseId) {
    router.push(`/teacher/course/${taskDetail.value.courseId}`)
  } else {
    router.back()
  }
}


// 获取资源列表
const fetchResources = async () => {
  try {
    const fetchedResources = await getResourcesByTask(taskId.value)
    originalResources.value = fetchedResources
    resources.value = fetchedResources
    console.log('获取资源列表:', fetchedResources.map(r => r.name))
  } catch (error) {
    console.error('获取资源失败:', error)
  }
}

onMounted(() => {
  fetchTaskDetail()
})
</script>

<template>
  <div class="task-edit-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-content">
        <h2 class="page-title">
          <el-icon><EditPen /></el-icon>
          编辑任务
        </h2>
        <div class="header-actions">
          <el-button @click="cancelEdit">取消</el-button>
          <el-button 
            type="primary" 
            @click="saveChanges" 
            :loading="saving"
            :disabled="!hasChanges"
          >
            保存更改
          </el-button>
        </div>
      </div>
    </div>

    <div class="edit-content" v-loading="loading">
      <!-- 基本信息编辑 -->
      <el-card class="form-section" shadow="never">
        <template #header>
          <div class="card-header">
            <span>基本信息</span>
          </div>
        </template>

        <el-form :model="form" label-width="100px">
          <el-form-item label="任务标题" required>
            <el-input v-model="form.title" placeholder="请输入任务标题" />
          </el-form-item>

          <el-form-item label="任务描述">
            <el-input 
              v-model="form.description" 
              type="textarea" 
              :rows="4" 
              placeholder="请输入任务描述"
            />
          </el-form-item>

          <!-- 试卷选择（仅 QUIZ 类型显示） -->
          <el-form-item v-if="isQuizType" label="关联试卷" required>
            <el-select 
              v-model="form.quizId" 
              placeholder="请选择试卷"
              clearable
              style="width: 100%"
              :loading="quizLoading"
            >
              <el-option
                v-for="quiz in availableQuizzes"
                :key="quiz.id"
                :label="`${quiz.title} (${quiz.questionCount}题, ${quiz.totalPoints}分)`"
                :value="quiz.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="截止时间">
            <el-date-picker
              v-model="form.dueDate"
              type="datetime"
              placeholder="选择截止时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="任务类型">
            <el-input 
              :value="taskDetail?.type === 'HOMEWORK' ? '作业' : 
                      taskDetail?.type === 'REPORT' ? '报告' : '测验'" 
              disabled 
            />
          </el-form-item>

          <el-form-item label="课程ID">
            <el-input 
              :value="taskDetail?.courseId" 
              disabled 
            />
          </el-form-item>
        </el-form>
      </el-card>


      <!-- 资源管理 - 只有报告类型才显示 -->
      <el-card class="resources-section" shadow="never" v-if="taskDetail?.type === TaskType.REPORT">
        <template #header>
          <div class="card-header">
            <span>任务资源</span>
          </div>
        </template>

        <!-- 现有资源列表 -->
        <div class="existing-resources" v-if="visibleResources.length > 0">
          <h4>现有资源</h4>
          <div class="resource-list">
            <div v-for="resource in visibleResources" :key="resource.id" class="resource-item">
              <div class="resource-info">
                <el-icon><Document /></el-icon>
                <span class="resource-name">{{ resource.name }}</span>
                <span class="resource-type">({{ resource.fileType || '未知类型' }})</span>
              </div>
              <el-button 
                type="danger" 
                size="small" 
                @click="markResourceForDeletion(resource)"
              >
                删除
              </el-button>
            </div>
          </div>
        </div>

        <!-- 待删除资源 -->
        <div class="deleted-resources" v-if="filesToDelete.length > 0">
          <h4>待删除资源</h4>
          <div class="resource-list">
            <div v-for="resource in filesToDelete" :key="resource.id" class="resource-item deleted">
              <div class="resource-info">
                <el-icon><Delete /></el-icon>
                <span class="resource-name">{{ resource.name }}</span>
                <span class="resource-type">({{ resource.fileType || '未知类型' }})</span>
              </div>
              <el-button 
                type="info" 
                size="small" 
                @click="cancelResourceDeletion(resource.id)"
              >
                取消删除
              </el-button>
            </div>
          </div>
        </div>

        <!-- 添加新资源 -->
        <div class="add-resources">
          <h4>添加新资源</h4>
          <el-upload
            :auto-upload="false"
            :multiple="true"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
          >
            <el-button type="primary">
              <el-icon><Plus /></el-icon>
              选择文件
            </el-button>
            <template #tip>
              <div class="upload-tip">已选择 {{ newFiles.length }} 个新文件</div>
            </template>
          </el-upload>
        </div>
      </el-card>


      <!-- 操作按钮 -->
      <div class="action-buttons">
        <el-button @click="cancelEdit" size="large">取消</el-button>
        <el-button 
          type="primary" 
          @click="saveChanges" 
          :loading="saving"
          :disabled="!hasChanges"
          size="large"
        >
          保存更改
        </el-button>
      </div>
    </div>

    <!-- 知识点关联弹窗 -->
    <TaskKnowledgePointDialog
      v-if="taskDetail?.courseId"
      v-model:visible="knowledgePointDialogVisible"
      :task-id="taskId"
      :course-id="taskDetail.courseId"
      @confirmed="handleKnowledgePointsConfirmed"
    />
  </div>
</template>

<style scoped>
.task-edit-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
}

.page-header {
  background: white;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.page-title {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #303133;
}

.edit-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-section,
.resources-section {
  background: white;
  border-radius: 8px;
}

.card-header {
  font-weight: 600;
  color: #303133;
}

.resource-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 16px 0;
}

.resource-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  transition: all 0.3s ease;
}

.resource-item.deleted {
  background: #fef0f0;
  border-color: #fbc4c4;
}

.resource-info {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}

.resource-name {
  font-weight: 500;
  color: #303133;
}

.resource-type {
  color: #909399;
  font-size: 12px;
}

.add-resources {
  margin-top: 20px;
}

.upload-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
  padding: 20px;
  background: white;
  border-radius: 8px;
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}

h4 {
  margin: 0 0 12px 0;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
}
</style>
