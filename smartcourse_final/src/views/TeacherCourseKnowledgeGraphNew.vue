<template>
  <div class="knowledge-graph-new-view">
    <!-- 搜索栏 -->
    <div v-if="!loading && normalizedNodes.length > 0" class="search-bar">
      <el-input
        v-model="searchQuery"
        placeholder="搜索知识点（支持标题和描述）"
        clearable
        size="default"
        @input="handleSearch"
        @clear="handleSearchClear"
        @keyup.enter="handleSearchEnter"
        style="width: 300px;"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <span v-if="searchQuery" class="search-result-count">
        <span v-if="matchedNodeIds.length > 0" style="color: #67c23a;">
          找到 {{ matchedNodeIds.length }} 个匹配结果
        </span>
        <span v-else style="color: #f56c6c;">
          未找到匹配的知识点
        </span>
      </span>
      <el-button
        v-if="searchQuery && matchedNodeIds.length > 0"
        size="small"
        type="primary"
        @click="locateFirstResult"
        style="margin-left: 10px;"
      >
        定位到第一个结果
      </el-button>
      <el-button
        v-if="searchQuery && matchedNodeIds.length > 1"
        size="small"
        @click="navigateToNext"
        style="margin-left: 5px;"
      >
        下一个 ({{ currentSearchIndex + 1 }}/{{ matchedNodeIds.length }})
      </el-button>
    </div>
    
    <div v-if="loading" class="loading-container">
      <el-icon class="is-loading" :size="40"><Loading /></el-icon>
      <span>知识图谱加载中...</span>
    </div>
    
    <!-- ✅ 修改：不使用 el-empty 的插槽 -->
    <div v-else-if="!normalizedNodes || normalizedNodes.length === 0" class="empty-container">
      <div class="empty-content">
        <el-empty description="暂无知识点数据" :image-size="200" />
        
        <!-- ✅ 按钮放在 el-empty 外面 -->
        <div class="empty-actions">
          <el-button 
            type="warning" 
            size="large"
            @click="handleAIGenerateClick"
          >
            <el-icon><MagicStick /></el-icon>
            AI 智能生成知识图谱
          </el-button>
        </div>
        
        <p class="empty-tip">
          💡 使用 AI 快速生成课程知识图谱
        </p>
      </div>
    </div>
    
    <KnowledgeGraphCanvas
      v-else
      ref="graphCanvasRef"
      :nodes="normalizedNodes"
      :edges="edges"
      :loading="loading"
      :teacher-id="teacherId"
      :course-id="courseId"
      :matched-node-ids="matchedNodeIds"
      @node-click="handleNodeClick"
      @node-drag="handleNodeDrag"
      @layout-reset="handleLayoutReset"
      @save="handleSave"
      @ai-update-click="handleUpdateGraph"
    />
    
    <ResourceSelectionDialog
      v-model:visible="resourceDialogVisible"
      :resources="courseResources"
      :loading="loadingResources"
      @confirm="handleResourceConfirm"
    />
  </div>
</template>
<script setup lang="ts">
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useCourseStore } from '@/stores/course'
import { useAuthStore } from '@/stores/auth'
import { ElMessage,ElMessageBox } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import KnowledgeGraphCanvas from '@/components/knowledge-graph/KnowledgeGraphCanvas.vue'
import newKnowledgeGraphAPI from '@/api/newKnowledgeGraphAPI'
import knowledgeGraphAPI from '@/api/knowledgeGraphAPI'
import { useKnowledgeGraphStore } from '@/stores/knowledgeGraphStore'
import ResourceSelectionDialog from '@/components/knowledge-graph/ResourceSelectionDialog.vue'

// 状态变量
const knowledgeGraphStore = useKnowledgeGraphStore()
// 添加调试
console.log('🔍 Store 实例:', knowledgeGraphStore)
console.log('🔍 getAllResource 方法:', knowledgeGraphStore.getAllResource)
console.log('🔍 Store 所有方法:', Object.keys(knowledgeGraphStore))

const resourceDialogVisible=ref(false)
const loadingResources=ref(false)
const isUpdating=ref(false)
const courseResources=computed(()=>knowledgeGraphStore.courseResource)
const route = useRoute()
const authStore = useAuthStore()
// 搜索相关状态
const searchQuery = ref('')
const matchedNodeIds = ref<string[]>([])
const currentSearchIndex = ref(0)
const teacherId = computed(() => {
  const id = authStore.user?.teacherId || 0
  console.log('教师ID:', id)
  return id
})
const courseId = computed(() => {
  if (props.courseId) {
    return props.courseId
  }
  const routeCourseId = route.params.courseId
  return routeCourseId ? parseInt(routeCourseId as string) : 0
})


// ✅ 新增：更新知识图谱方法
const handleUpdateGraph = async () => {
  try {
    // 确认对话框
    await ElMessageBox.confirm(
      '确定要更新知识图谱吗？这将基于最新的资源重新生成知识图谱。',
      '确认更新',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    )
    
    console.log('=== 开始更新知识图谱 ===')
    console.log('teacherId:', teacherId.value)
    console.log('courseId:', courseId.value)
    
    // 设置加载状态
    isUpdating.value = true
    
    // 调用 Store 方法
    await knowledgeGraphStore.updateAIGraphByResources(
      teacherId.value,
      courseId.value
    )

    loadGraph()
    
    ElMessage.success('知识图谱更新成功！')
    console.log('=== 知识图谱更新完成 ===')
    
  } catch (error: any) {
    // 用户取消操作
    if (error === 'cancel') {
      console.log('用户取消更新操作')
      return
    }
    
    console.error('更新知识图谱失败:', error)
    ElMessage.error(error.message || '更新知识图谱失败，请重试')
  } finally {
    isUpdating.value = false
  }
}
async function handleAIGenerateClick() {
  loadingResources.value=true;
  await knowledgeGraphStore.getAllResource(courseId.value,teacherId.value)
  
  console.log(2222)
  console.log(teacherId.value)
  loadingResources.value=false;

  resourceDialogVisible.value=true;
  
}
const handleResourceConfirm = async (resourceIds: number[]) => {
  console.log('========== 父组件 handleResourceConfirm 开始 ==========')
  console.log('父组件: 函数被调用了！')
  console.log('父组件: resourceIds =', resourceIds)
  console.log('父组件: teacherId.value =', teacherId.value)
  console.log('父组件: courseId.value =', courseId.value)
  
  try {
    await knowledgeGraphStore.generateAIGraphByResources(
      teacherId.value,
      courseId.value,
      resourceIds
    )
    loadGraph()
    console.log('父组件: Store 方法执行完成')
  } catch (error) {
    console.error('父组件: 发生错误 =', error)
  }
  
  console.log('========== 父组件 handleResourceConfirm 结束 ==========')
}

// 接收 props
const props = defineProps<{
  teacherId?: number
  courseId?: number
}>()


const courseStore = useCourseStore()

// 本地数据状态
const localNodes = ref<any[]>([])
const localEdges = ref<any[]>([])
const loading = ref(false)
const graphCanvasRef = ref<InstanceType<typeof KnowledgeGraphCanvas> | null>(null)

// // 优先使用 props，如果没有则从路由参数获取
// const teacherId = computed(() => {
//   if (props.teacherId) {
//     return props.teacherId
//   }
//   const routeTeacherId = route.params.teacherId
//   return routeTeacherId ? parseInt(routeTeacherId as string) : (authStore.user?.teacherId || 0)
// })


// 节点和边数据
const nodes = computed(() => localNodes.value)
const edges = computed(() => localEdges.value)
console.log("nodes:"+nodes)
// 规范化节点数据（确保位置不为null）
const normalizedNodes = computed(() => {
  if (!Array.isArray(nodes.value)) {
    return []
  }

  // 如果节点位置为 null，使用默认布局算法
  const nodesWithPosition = nodes.value.map((node, index) => {
    let positionX = node.positionX
    let positionY = node.positionY

    // 检查是否需要使用默认布局（位置为 null 或 undefined）
    const needsDefaultLayout = 
      (positionX === null || positionX === undefined) || 
      (positionY === null || positionY === undefined)

    if (needsDefaultLayout) {
      // 使用圆形布局，根据节点数量计算位置
      const totalNodes = nodes.value.length
      const angle = (2 * Math.PI * index) / totalNodes
      const radius = Math.max(200, totalNodes * 40) // 最小半径 200px，根据节点数量调整
      positionX = positionX ?? (600 + radius * Math.cos(angle)) // 中心点 600, 400
      positionY = positionY ?? (400 + radius * Math.sin(angle))
    } else {
      // 确保位置是数字类型
      positionX = Number(positionX) || 600
      positionY = Number(positionY) || 400
    }

    return {
      ...node,
      id: node.id,
      title: node.title,
      description: node.description,
      type: node.type,
      courseId: node.courseId,
      positionX,
      positionY,
      resources: node.resources || [],
      tasks:node.tasks || []
    }
  })

  return nodesWithPosition
})
// ✅ 添加调试
watch(() => normalizedNodes.value, (newVal) => {
  console.log('normalizedNodes 变化:', newVal)
  console.log('normalizedNodes.length:', newVal?.length)
}, { immediate: true })

watch(() => loading.value, (newVal) => {
  console.log('loading 状态:', newVal)
}, { immediate: true })


// 搜索功能
function handleSearch() {
  if (!searchQuery.value.trim()) {
    matchedNodeIds.value = []
    currentSearchIndex.value = 0
    return
  }
  
  const query = searchQuery.value.trim().toLowerCase()
  const matched: string[] = []
  
  // 搜索所有节点（匹配标题和描述）
  normalizedNodes.value.forEach(node => {
    const titleMatch = node.title?.toLowerCase().includes(query)
    const descMatch = node.description?.toLowerCase().includes(query)
    
    if (titleMatch || descMatch) {
      matched.push(node.id)
    }
  })
  
  matchedNodeIds.value = matched
  currentSearchIndex.value = 0
  
  // 如果有匹配结果，自动定位到第一个
  if (matched.length > 0) {
    nextTick(() => {
      locateToNode(matched[0])
    })
  }
}

function handleSearchClear() {
  matchedNodeIds.value = []
  currentSearchIndex.value = 0
}

function handleSearchEnter() {
  if (matchedNodeIds.value.length > 0) {
    navigateToNext()
  }
}

function locateFirstResult() {
  console.log("开始定位")
  if (matchedNodeIds.value.length > 0) {
    currentSearchIndex.value = 0
    locateToNode(matchedNodeIds.value[0])
    console.log()
  }
}

function navigateToNext() {
  console.log("开始定位")
  if (matchedNodeIds.value.length === 0) return
  
  currentSearchIndex.value = (currentSearchIndex.value + 1) % matchedNodeIds.value.length
  locateToNode(matchedNodeIds.value[currentSearchIndex.value])
}

function locateToNode(nodeId: string) {
  if (!graphCanvasRef.value) return
  
  const node = normalizedNodes.value.find(n => n.id === nodeId)
  if (!node) return
  
  // 调用画布组件的定位方法
  if ('locateToNode' in graphCanvasRef.value) {
    (graphCanvasRef.value as any).locateToNode(nodeId)
  }
}

// 节点点击事件
function handleNodeClick(node: any) {
  console.log('节点点击:', node)
  // 可以在这里添加节点点击后的处理逻辑
}

// 节点拖拽事件
function handleNodeDrag(node: any, position: { positionX: number, positionY: number }) {
  // 更新本地节点位置
  const localNode = localNodes.value.find(n => n.id === node.id)
  if (localNode) {
    localNode.positionX = position.positionX
    localNode.positionY = position.positionY
  }
}

// 布局重置事件
function handleLayoutReset(layoutNodes: any[]) {
  // 更新本地节点位置
  layoutNodes.forEach(layoutNode => {
    const localNode = localNodes.value.find(n => n.id === layoutNode.id)
    if (localNode) {
      localNode.positionX = layoutNode.positionX
      localNode.positionY = layoutNode.positionY
    }
  })
}

// 保存事件
async function handleSave(data: { nodes: any[], edges: any[] }) {
  try {
    loading.value = true
    
    // 调用新API保存
    const response = await newKnowledgeGraphAPI.updateCourseKnowledgeGraph(
      teacherId.value,
      courseId.value,
      data
    )
    
    const responseData = response.data
    
    // 处理虚拟ID映射（如果响应中包含virtualIdMapping）
    if (responseData.virtualIdMapping) {
      const virtualIdMapping = responseData.virtualIdMapping
      
      // 更新节点数据中的虚拟ID为真实ID
      data.nodes.forEach(node => {
        if (virtualIdMapping[node.id]) {
          node.id = virtualIdMapping[node.id]
        }
      })
      
      // 更新边数据中的虚拟ID为真实ID
      data.edges.forEach(edge => {
        if (virtualIdMapping[edge.source]) {
          edge.source = virtualIdMapping[edge.source]
        }
        if (virtualIdMapping[edge.target]) {
          edge.target = virtualIdMapping[edge.target]
        }
      })
      
      // 通知子组件更新节点ID
      if (graphCanvasRef.value && 'updateNodeIds' in graphCanvasRef.value) {
        (graphCanvasRef.value as any).updateNodeIds(virtualIdMapping)
      }
    }
    
    // 更新本地数据
    localNodes.value = data.nodes.map(node => ({
      ...node,
      courseId: courseId.value
    }))
    localEdges.value = data.edges
    
    // 重置快照（保存成功后）
    if (graphCanvasRef.value && 'resetSnapshot' in graphCanvasRef.value) {
      (graphCanvasRef.value as any).resetSnapshot()
    }
    
    ElMessage.success(responseData?.message || '保存成功')
  } catch (error: any) {
    console.error('保存失败:', error)
    const errorMessage = error.response?.data?.message || error.message || '保存失败'
    ElMessage.error(errorMessage)
  } finally {
    loading.value = false
  }
}

// 加载知识图谱数据
async function loadGraph() {
  if (!teacherId.value || !courseId.value) {
    console.error('无法加载知识图谱：参数无效', {
      teacherId: teacherId.value,
      courseId: courseId.value
    })
    ElMessage.error('知识图谱参数错误，请检查课程ID和教师ID')
    return
  }
  
  console.log('开始加载知识图谱:', {
    teacherId: teacherId.value,
    courseId: courseId.value
  })
  
  try {
    loading.value = true
    
    console.log('准备调用API，参数:', {
      teacherId: teacherId.value,
      courseId: courseId.value,
      apiUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
    })
    
    let response
    try {
      // 优先使用新API
      console.log('尝试使用新API...')
      response = await newKnowledgeGraphAPI.getCourseKnowledgeGraph(
        teacherId.value,
        courseId.value
      )
      console.log('新API调用成功')
    } catch (newApiError: any) {
      // 如果新API返回404，尝试使用旧API作为降级方案
      if (newApiError.response?.status === 404) {
        console.warn('新API不可用(404)，尝试使用旧API作为降级方案...')
        try {
          response = await knowledgeGraphAPI.getCourseKnowledgeGraph(
            teacherId.value,
            courseId.value
          )
          console.log('旧API调用成功')
          ElMessage.warning('新API尚未实现，已使用旧API加载数据')
        } catch (oldApiError: any) {
          // 旧API也失败，抛出错误
          throw newApiError // 抛出新API的错误，因为这是预期的API
        }
      } else {
        // 其他错误直接抛出
        throw newApiError
      }
    }
    
    console.log('API响应:', response)
    
    // 更新本地数据
    localNodes.value = response.data.nodes || []
    localEdges.value = response.data.edges || []
    
    // 加载后检查数据
    console.log('加载完成，节点数量:', localNodes.value.length)
    console.log('加载完成，边数量:', localEdges.value.length)
    
    if (localNodes.value.length === 0) {
      ElMessage.warning('该课程暂无知识点数据')
    }
  } catch (error: any) {
    console.error('加载知识图谱失败:', error)
    console.error('错误详情:', {
      status: error.response?.status,
      statusText: error.response?.statusText,
      url: error.config?.url,
      message: error.response?.data?.message || error.message,
      data: error.response?.data
    })
    
    let errorMessage = '加载知识图谱失败'
    if (error.response) {
      if (error.response.status === 404) {
        const apiUrl = error.config?.url || '未知'
        errorMessage = `API端点不存在 (404): ${apiUrl}\n\n请确认：\n1. 后端服务是否已启动\n2. 后端是否已实现新知识图谱API\n3. API路径是否正确`
      } else {
        errorMessage = error.response.data?.message || `请求失败 (${error.response.status})`
      }
    } else if (error.message) {
      errorMessage = error.message
    }
    
    ElMessage.error(errorMessage)
  } finally {
    loading.value = false
  }
}

// 组件挂载时加载数据
onMounted(() => {
  console.log('新知识图谱组件挂载，参数:', {
    teacherId: teacherId.value,
    courseId: courseId.value,
    propsTeacherId: props.teacherId,
    propsCourseId: props.courseId,
  })
  
  // 验证参数
  if (!teacherId.value || !courseId.value) {
    console.error('知识图谱参数错误:', {
      teacherId: teacherId.value,
      courseId: courseId.value
    })
    ElMessage.error('知识图谱参数错误，请检查课程ID和教师ID')
    return
  }
  
  loadGraph()
})
</script>

<style scoped>
.knowledge-graph-new-view {
  height: 100vh;
  max-height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.search-bar {
  display: flex;
  align-items: center;
  padding: 15px 20px;
  background: white;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  z-index: 100;
  
  .search-result-count {
    margin-left: 15px;
    font-size: 14px;
    color: #606266;
  }
}
.loading-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 15px;
  color: #6062c6;
  font-size: 14px;
}

.empty-container {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.empty-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
  max-width: 600px;
}

.empty-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
}

.empty-tip {
  color: #909399;
  font-size: 14px;
  text-align: center;
  line-height: 1.5;
  margin: 0;
}
</style>
