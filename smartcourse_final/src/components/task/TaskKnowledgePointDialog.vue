<template>
  <el-dialog
    v-model="dialogVisible"
    title="关联知识点"
    width="700px"
    :close-on-click-modal="false"
  >
    <div class="knowledge-point-dialog">
      <!-- 模式切换 -->
      <div class="mode-buttons">
        <el-button
          type="primary"
          :plain="mode !== 'ai'"
          @click="switchMode('ai')"
        >
          <el-icon><MagicStick /></el-icon>
          智能推荐知识点
        </el-button>

        <el-button
          type="success"
          :plain="mode !== 'manual'"
          @click="switchMode('manual')"
        >
          <el-icon><Collection /></el-icon>
          手动选择知识点
        </el-button>
      </div>

      <!-- AI 推荐模式 -->
      <div v-if="mode === 'ai'" class="panel">
        <div class="panel-header">
          <h4>AI智能推荐</h4>
          <el-button 
            type="primary" 
            size="small" 
            @click="generateRecommendations"
            :loading="recommendLoading"
          >
            <el-icon><Refresh /></el-icon>
            重新生成推荐
          </el-button>
        </div>

        <el-table
          :data="aiRecommendations"
          v-loading="recommendLoading"
          height="300"
          @selection-change="handleAISelection"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column prop="name" label="知识点" min-width="200" />
          <el-table-column label="置信度" width="120">
            <template #default="{ row }">
              <span :style="{ color: getScoreColor(row.score) }">
                {{ formatScore(row.score) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="getStatusTagType(row.status)" size="small">
                {{ getStatusText(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>

        <div v-if="aiRecommendations.length === 0 && !recommendLoading" class="empty-state">
          <el-empty description="暂无推荐知识点" />
        </div>
      </div>

      <!-- 手动选择模式 -->
      <div v-if="mode === 'manual'" class="panel">
        <div class="panel-header">
          <h4>手动选择知识点</h4>
          <el-input
            v-model="searchKeyword"
            placeholder="搜索知识点"
            clearable
            style="width: 200px"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>

        <el-table
          :data="filteredManualPoints"
          height="300"
          row-key="id"
        >
          <el-table-column label="选择" width="70">
            <template #default="{ row }">
              <el-checkbox
                :model-value="isManualSelected(row.id)"
                @change="toggleManualSelection(row.id)"
              />
            </template>
          </el-table-column>
          <el-table-column prop="name" label="知识点" />
          <el-table-column prop="description" label="描述" />
        </el-table>

        <div v-if="filteredManualPoints.length === 0" class="empty-state">
          <el-empty description="暂无知识点数据" />
        </div>
      </div>

      <!-- 已选知识点展示 -->
      <div class="selected-section" v-if="selectedPoints.length > 0">
        <h4>已选知识点 ({{ selectedPoints.length }})</h4>
        <div class="selected-tags">
          <el-tag
            v-for="point in selectedPoints"
            :key="point.id"
            closable
            @close="removeSelectedPoint(point.id)"
            type="success"
          >
            {{ point.name }}
          </el-tag>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="closeDialog">取消</el-button>
        <el-button type="primary" @click="confirmSelection" :loading="confirmLoading">
          确认关联 ({{ selectedPoints.length }})
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { 
  MagicStick, 
  Collection, 
  Refresh, 
  Search 
} from '@element-plus/icons-vue'
import { taskKnowledgePointService } from '@/services/taskKnowledgePoint.service'
import type { TaskKnowledgePointRecommendation } from '@/types/task'

interface KnowledgePoint {
  id: number
  name: string
  description: string
}

interface Props {
  visible: boolean
  taskId: number
  courseId: number
}

interface Emits {
  (e: 'update:visible', value: boolean): void
  (e: 'confirmed', kpIds: number[]): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const dialogVisible = ref(false)
const mode = ref<'ai' | 'manual'>('ai')
const recommendLoading = ref(false)
const confirmLoading = ref(false)
const searchKeyword = ref('')

// 数据
const aiRecommendations = ref<TaskKnowledgePointRecommendation[]>([])
const manualPoints = ref<KnowledgePoint[]>([])
const selectedPoints = ref<KnowledgePoint[]>([])
const aiSelected = ref<TaskKnowledgePointRecommendation[]>([])

// 监听visible变化
watch(() => props.visible, (val) => {
  dialogVisible.value = val
  if (val) {
    initializeDialog()
  }
})

// 监听dialogVisible变化
watch(dialogVisible, (val) => {
  emit('update:visible', val)
})

// 初始化弹窗
const initializeDialog = async () => {
  mode.value = 'ai'
  searchKeyword.value = ''
  selectedPoints.value = []
  aiSelected.value = []
  
  // 加载手动选择的知识点列表
  await loadManualPoints()
  // 自动生成AI推荐
  await generateRecommendations()
}

// 加载手动选择的知识点
const loadManualPoints = async () => {
  try {
    console.log("开始手动获取知识点")
    const response = await taskKnowledgePointService.getCourseKnowledgePoints(props.taskId)
    console.log(response.data)

    manualPoints.value = response || []
  } catch (error) {
    console.error('加载知识点列表失败:', error)
    ElMessage.error('加载知识点列表失败')
  }
}

// 生成AI推荐
const generateRecommendations = async () => {
  recommendLoading.value = true
  try {
    const response = await taskKnowledgePointService.recommendKnowledgePoints(props.taskId)
    aiRecommendations.value = response.data || []
  } catch (error) {
    console.error('生成推荐失败:', error)
    ElMessage.error('生成推荐失败')
  } finally {
    recommendLoading.value = false
  }
}

// 切换模式
const switchMode = (newMode: 'ai' | 'manual') => {
  mode.value = newMode
}

// AI选择处理
const handleAISelection = (selection: TaskKnowledgePointRecommendation[]) => {
  aiSelected.value = selection
  // 同步到selectedPoints
  selectedPoints.value = selection.map(item => ({
    id: item.kpId,
    name: item.name,
    description: ''
  }))
}

// 手动选择处理
const isManualSelected = (kpId: number) => {
  return selectedPoints.value.some(point => point.id === kpId)
}

const toggleManualSelection = (kpId: number) => {
  const existingIndex = selectedPoints.value.findIndex(point => point.id === kpId)
  
  if (existingIndex > -1) {
    // 取消选择
    selectedPoints.value.splice(existingIndex, 1)
  } else {
    // 添加选择
    const point = manualPoints.value.find(p => p.id === kpId)
    if (point) {
      selectedPoints.value.push(point)
    }
  }
}

// 移除已选知识点
const removeSelectedPoint = (kpId: number) => {
  const index = selectedPoints.value.findIndex(point => point.id === kpId)
  if (index > -1) {
    selectedPoints.value.splice(index, 1)
  }
  
  // 同步更新AI选择的列表
  if (mode.value === 'ai') {
    aiSelected.value = aiSelected.value.filter(item => item.kpId !== kpId)
  }
}

// 过滤手动选择列表
const filteredManualPoints = computed(() => {
  if (!searchKeyword.value) {
    return manualPoints.value
  }
  return manualPoints.value.filter(point => 
    point.name.includes(searchKeyword.value) || 
    (point.description && point.description.includes(searchKeyword.value))
  )
})

// 工具函数
const formatScore = (score?: number) => {
  if (score == null) return '-'
  return (score * 100).toFixed(0) + '%'
}

const getScoreColor = (score?: number) => {
  if (score == null) return '#95a5a6'
  if (score >= 0.85) return '#2ecc71'
  if (score >= 0.75) return '#e67e22'
  if (score >= 0.6) return '#b39b5f'
  return '#95a5a6'
}

const getStatusTagType = (status: string) => {
  const statusMap: Record<string, string> = {
    'PENDING': 'info',
    'ACCEPTED': 'success',
    'REJECTED': 'danger'
  }
  return statusMap[status] || 'info'
}

const getStatusText = (status: string) => {
  const statusMap: Record<string, string> = {
    'PENDING': '待确认',
    'ACCEPTED': '已接受',
    'REJECTED': '已拒绝'
  }
  return statusMap[status] || status
}

// 确认选择
const confirmSelection = async () => {
  if (selectedPoints.value.length === 0) {
    ElMessage.warning('请至少选择一个知识点')
    return
  }

  confirmLoading.value = true
  try {
    const kpIds = selectedPoints.value.map(point => point.id)
    
    if (mode.value === 'ai') {
      // 对于AI推荐，需要确认推荐记录
      const acceptedRecIds = aiSelected.value.map(item => item.id)
      await taskKnowledgePointService.confirmRecommendations(props.taskId, acceptedRecIds)
    } else {
      // 对于手动选择，直接关联
      await taskKnowledgePointService.manualAssociateKnowledgePoints(props.taskId, kpIds)
    }
    
    ElMessage.success('知识点关联成功')
    emit('confirmed', kpIds)
    closeDialog()
  } catch (error) {
    console.error('关联知识点失败:', error)
    ElMessage.error('关联知识点失败')
  } finally {
    confirmLoading.value = false
  }
}

// 关闭弹窗
const closeDialog = () => {
  dialogVisible.value = false
}
</script>

<style scoped>
.knowledge-point-dialog {
  .mode-buttons {
    display: flex;
    gap: 10px;
    margin-bottom: 20px;
  }

  .panel {
    border: 1px solid #ebeef5;
    border-radius: 6px;
    padding: 16px;
    background: #fafafa;
    margin-bottom: 20px;

    .panel-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16px;

      h4 {
        margin: 0;
        color: #303133;
      }
    }
  }

  .selected-section {
    margin-top: 20px;

    h4 {
      margin-bottom: 12px;
      color: #303133;
    }

    .selected-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;

      .el-tag {
        margin-bottom: 4px;
      }
    }
  }

  .empty-state {
    text-align: center;
    padding: 40px 0;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>