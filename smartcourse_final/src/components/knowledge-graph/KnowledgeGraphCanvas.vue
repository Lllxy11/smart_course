<template>

  <div class="knowledge-graph-canvas-container">
    <!-- 缩放控制栏 -->
    <div class="zoom-controls">
      <el-slider
        v-model="zoomLevel"
        :min="0.1"
        :max="3"
        :step="0.1"
        :format-tooltip="formatZoomTooltip"
        @change="handleZoomChange"
        style="width: 200px;"
      />
      <span class="zoom-value">{{ Math.round(zoomLevel * 100) }}%</span>
      <el-button size="small" @click="resetZoom">重置缩放</el-button>
      <el-select 
        v-model="currentLayoutType" 
        size="small" 
        style="width: 150px; margin-left: 10px;"
        :disabled="isLayouting"
        @change="handleLayoutChange"
      >
        <el-option label="力导向布局" value="force-directed" />
        <el-option label="圆形布局" value="circle" />
        <el-option label="层次布局" value="hierarchical" />
        <el-option label="网格布局" value="grid" />
      </el-select>
      <!-- 布局加载状态 -->
        <div v-if="isLayouting" class="layout-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>布局加载中...</span>
      </div>
      <el-button 
        size="small" 
        type="primary"
        @click="handleSave"
        style="margin-left: auto;"
      >
        保存
      </el-button>
      <el-button 
        size="small" 
        type="info"
        @click="showSettingsDialog = true"
        style="margin-left: 10px;"
        :icon="Setting"
      >
        设置
      </el-button>
      <el-button 
        size="small" 
        type="info"
        @click="undo"
        :disabled="!canUndo"
        style="margin-left: 10px;"
      >
        撤回
      </el-button>
      <el-button 
        size="small" 
        type="success"
        @click="showCreateNodeDialog = true"
        style="margin-left: 10px;"
      >
        <el-icon><Plus /></el-icon>
        创建节点
      </el-button>
      <el-button 
        size="small" 
        type="primary"
        @click="handleUpdateGraph"
        :loading="isUpdating"
        :disabled="isUpdating"
        style="margin-left: 10px;"
      >
        <el-icon v-if="!isUpdating"><Refresh /></el-icon>
        {{ isUpdating ? '更新中...' : '更新' }}
      </el-button>
    </div>
 
    <!-- 未保存提示 -->
    <div v-if="isChange && showUnsavedNoticeInSettings" class="unsaved-notice">
      <el-icon><Warning /></el-icon>
      <span>还有变化未保存</span>
    </div>

    <!-- 主内容区（画布 + 编辑面板） -->
    <div class="main-content-wrapper">
      <!-- 画布容器 -->
      <div 
        class="canvas-wrapper"
        :class="{ 'canvas-shrinked': selectedNode !== null }"
        ref="canvasWrapper"
        @wheel.prevent="handleWheel"
        @mousedown="handleMouseDown"
        @mousemove="handleMouseMove"
        @mouseup="handleMouseUp"
        @mouseleave="handleMouseUp"
        @dblclick="handleCanvasDoubleClick"
      >
      <svg
        class="graph-svg"
        ref="graphSvg"
        :width="svgWidth"
        :height="svgHeight"
        :viewBox="viewBox"
      >
        <!-- 定义箭头标记 -->
        <defs>
          <marker
            id="arrowhead"
            markerWidth="10"
            markerHeight="10"
            refX="9"
            refY="3"
            orient="auto"
          >
            <polygon points="0 0, 10 3, 0 6" fill="#999" />
          </marker>
        </defs>

        <!-- 绘制连接线 -->
        <g class="edges-layer">
          <line
            v-for="(edge, index) in allEdges"
            :key="`edge-${edge.source}-${edge.target}`"
            :x1="getNodeCenter(edge.source).x"
            :y1="getNodeCenter(edge.source).y"
            :x2="getNodeCenter(edge.target).x"
            :y2="getNodeCenter(edge.target).y"
            :stroke="getEdgeColor(edge)"
            :stroke-width="2"
            :stroke-dasharray="getEdgeDashArray(edge)"
            marker-end="url(#arrowhead)"
          />
        </g>

        <!-- 绘制节点（未选中的先绘制） -->
        <g class="nodes-layer">
          <g
            v-for="node in sortedNodes"
            :key="node?.id || `node-${node?.title || 'unknown'}`"
            :transform="`translate(${node.x}, ${node.y})`"
            class="node-group"
              :style="{ zIndex: (isDraggingNode && draggingNode && node.id === draggingNode.id) ? 2000 : ((node as any).selected ? 1000 : 1) }"
            >
            <!-- 圆形节点 -->
            <circle
              :r="nodeRadius"
              :fill="getNodeFill(node)"
              :stroke="getNodeStrokeColor(node)"
              :stroke-width="getNodeStrokeWidth(node)"
              :stroke-dasharray="getNodeDashArray(node)"
              :class="['node-circle', { 'node-selected': (node as any).selected }]"
              @mousedown.stop="handleNodeMouseDown(node, $event)"
              @click.stop="handleNodeClick(node, $event)"
            />
            <!-- 节点文字（支持两行显示） -->
            <text
              :y="0"
              text-anchor="middle"
              :font-size="fontSize"
              :fill="getNodeTextColor(node)"
              class="node-text"
              @mousedown.stop="handleNodeMouseDown(node, $event)"
              @click.stop="handleNodeClick(node, $event)"
            >
              <tspan
                v-for="(line, index) in getTextLines(node.title)"
                :key="index"
                :x="0"
                :dy="index === 0 ? -fontSize * 0.3 : fontSize * 1.2"
              >
                {{ line }}
              </tspan>
            </text>
          </g>
        </g>
      </svg>
      </div>
      
      <!-- 右侧编辑面板 -->
      <div v-if="selectedNode" class="edit-panel">
        <div class="edit-panel-header">
          <h3>编辑知识点</h3>
          <el-button 
            text 
            @click="closeEditPanel"
            :icon="Close"
          />
        </div>
        
        <div class="edit-panel-content">
          <!-- 基本信息 -->
          <el-card class="info-card">
            <template #header>
              <div style="display: flex; justify-content: space-between; align-items: center;">
                <span>基本信息</span>
                <el-button
                  type="danger"
                  text
                  size="small"
                  @click="handleDeleteNode"
                >
                  <el-icon><Delete /></el-icon>
                  删除节点
                </el-button>
              </div>
            </template>
            
            <div class="form-item">
              <label>知识点名称</label>
              <el-input
                v-model="editingNode.title"
                placeholder="请输入知识点名称"
                @input="handleTitleChange"
              />
            </div>
            
            <div class="form-item">
              <label>知识点描述</label>
              <el-input
                v-model="editingNode.description"
                type="textarea"
                :rows="3"
                placeholder="请输入知识点描述"
                @input="handleDescriptionChange"
              />
            </div>
          </el-card>
          
          <!-- 关联关系（AI 自动分析，只读显示） -->
          <el-card class="info-card">
            <template #header>
              <span>关联关系 <el-tag size="small" type="info">AI 自动分析</el-tag></span>
            </template>
            
            <div class="related-nodes">
              <el-tag
                v-for="(connectedNodeId, index) in editingNode.parentIds"
                :key="index"
                style="margin: 4px;"
              >
                {{ getNodeTitle(connectedNodeId) }}
              </el-tag>
              
              <el-empty 
                v-if="!editingNode.parentIds || editingNode.parentIds.length === 0" 
                description="暂无关联节点（AI 未检测到关联关系）" 
                :image-size="60" 
              />
            </div>
          </el-card>
          
          <!-- 关联资源（只读）
          <el-card class="info-card">
            <template #header>
              <span>关联资源</span>
            </template>
            
            <div v-if="editingNode.resources && editingNode.resources.length > 0" class="resources-list">
              <div
                v-for="resource in editingNode.resources"
                :key="resource.id"
                class="resource-item"
              >
                <el-icon><Document /></el-icon>
                <span>{{ resource.name }}</span>
                <el-tag size="small" type="info">{{ resource.type }}</el-tag>
              </div>
            </div>
            <el-empty v-else description="暂无关联资源" :image-size="80" />
          </el-card> -->
        <!-- 关联资源（只读） -->
<el-card class="info-card">
  <template #header>
    <span>关联资源</span>
  </template>

  <div v-if="editingNode.resources && editingNode.resources.length > 0" class="resources-list">
    <div
      v-for="resource in editingNode.resources"
      :key="resource.id"
      class="resource-item"
    >
      <!-- 只有非视频资源显示下载按钮 -->
      <el-button
        v-if="resource.type !== 'video'"
        @click="handleDownloadResource(resource)"
        type="primary"
        size="small"
        icon="el-icon-download"
      >
        下载
      </el-button>
      
      <el-icon><Document /></el-icon>
      <span>{{ resource.name }}</span>
      <el-tag size="small" type="info">{{ resource.type }}</el-tag>
    </div>
  </div>

  <el-empty v-else description="暂无关联资源" :image-size="80" />
</el-card>
<el-card class="info-card">
  <template #header>
    <span>关联任务</span>
  </template>

  <div v-if="editingNode.tasks && editingNode.tasks.length > 0" class="tasks-list">
    <div
      v-for="task in editingNode.tasks"
      :key="task.id"
      class="resource-item"
    >
      <el-icon><Document /></el-icon>
      <span>{{ task.title }}</span>
      
    </div>
  </div>

  <el-empty v-else description="暂无关联资源" :image-size="80" />
</el-card>
        </div>
      </div>
      
      <!-- 关联关系由 AI 自动分析，已移除手动选择功能 -->
      
      <!-- 创建节点对话框 -->
      <el-dialog
        v-model="showCreateNodeDialog"
        title="创建新节点"
        width="500px"
      >
        <div class="form-item">
          <label>知识点名称</label>
          <el-input
            v-model="newNodeTitle"
            placeholder="请输入知识点名称"
          />
        </div>
        <div class="form-item" style="margin-top: 16px;">
          <label>知识点描述</label>
          <el-input
            v-model="newNodeDescription"
            type="textarea"
            :rows="3"
            placeholder="请输入知识点描述"
          />
        </div>
        <template #footer>
          <el-button @click="showCreateNodeDialog = false">取消</el-button>
          <el-button type="primary" @click="handleCreateNode">确定</el-button>
        </template>
      </el-dialog>
      
      <!-- 设置对话框 -->
      <el-dialog
        v-model="showSettingsDialog"
        title="详细设置"
        width="500px"
      >
        <div class="settings-content">
          <div class="setting-item" style="margin-bottom: 20px;">
            <label>删除模式（未保存时）：</label>
            <el-radio-group v-model="deleteMode">
              <el-radio value="dashed">虚线模式（边变虚线，节点边框虚线+灰色填充）</el-radio>
              <el-radio value="hidden">完全隐藏（边和节点都消失）</el-radio>
            </el-radio-group>
          </div>
          <div class="setting-item" style="margin-bottom: 20px;">
            <label>编辑节点关系后是否自动布局：</label>
            <el-switch v-model="autoLayoutAfterEdit" />
          </div>
          <div class="setting-item" style="margin-bottom: 20px;">
            <label>新连接线颜色：</label>
            <div style="display: flex; align-items: center; gap: 10px;">
              <el-switch v-model="newEdgeUseCustomColor" />
              <span style="font-size: 12px;">使用自定义颜色</span>
              <el-color-picker 
                v-model="newEdgeColor" 
                :disabled="!newEdgeUseCustomColor"
                size="small"
              />
            </div>
          </div>
          <div class="setting-item" style="margin-bottom: 20px;">
            <label>断开线颜色：</label>
            <el-color-picker v-model="disconnectedEdgeColor" size="small" />
          </div>
          <div class="setting-item">
            <label>显示未保存提示：</label>
            <el-switch v-model="showUnsavedNoticeInSettings" />
          </div>
        </div>
        <template #footer>
          <el-button @click="showSettingsDialog = false">关闭</el-button>
        </template>
      </el-dialog>
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { Close, Plus, Warning, Document, Setting, Delete, Loading,Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useKnowledgeGraphStore } from '@/stores/knowledgeGraphStore'
import * as cola from 'webcola'
import ResourceSelectionDialog from '@/components/knowledge-graph/ResourceSelectionDialog.vue';
import { MagicStick } from '@element-plus/icons-vue'

const knowledgeGraphStore=useKnowledgeGraphStore()
interface GraphNode {
  id: string
  title: string
  description: string
  type: string | null
  courseId: number
  positionX: number | null
  positionY: number | null
  resources: any[] | null
  tasks: any[] | null
}

interface GraphEdge {
  source: string
  target: string
  relationship: string
  color?: 'green' | 'red' | 'default' // 连接线颜色状态
}

const props = defineProps<{
  nodes: GraphNode[]
  edges: GraphEdge[]
  loading?: boolean
  matchedNodeIds?: string[] 
}>()
console.log(props.nodes)
console.log(props.matchedNodeIds)
// // ✅ 确保这个函数存在
// const handleAIGenerateClick = () => {
//   console.log('AI 生成按钮被点击')  // 添加调试日志
//   emit('ai-generate-click')
// }
const handleUpdateGraph = () => {
  console.log('AI 生成按钮被点击')  // 添加调试日志
  emit('ai-update-click')
}
// ✅ 新增：更新状态
const isUpdating = ref(false)
const emit = defineEmits<{
  'node-click': [node: GraphNode]
  'node-drag': [node: GraphNode, position: { positionX: number, positionY: number }]
  'layout-reset': [nodes: GraphNode[]]
  'save': [data: { nodes: GraphNode[], edges: GraphEdge[] }]
  'save-success': []
  // 'ai-generate-click':[]
  'ai-update-click':[]
}>()

// 更新节点ID（用于处理虚拟ID到真实ID的映射）
function updateNodeIds(virtualIdMapping: Record<string, string>) {
  // 更新可编辑节点数组中的虚拟ID
  editableNodes.value.forEach(node => {
    if (virtualIdMapping[node.id]) {
      node.id = virtualIdMapping[node.id]
    }
  })
  
  // 更新临时边中的虚拟ID
  tempEdges.value.forEach(edge => {
    if (virtualIdMapping[edge.source]) {
      edge.source = virtualIdMapping[edge.source]
    }
    if (virtualIdMapping[edge.target]) {
      edge.target = virtualIdMapping[edge.target]
    }
  })
  
  // 更新断开边集合中的虚拟ID
  const newDisconnectedEdgesSet = new Set<string>()
  disconnectedEdgesSet.value.forEach(edgeKey => {
    const [source, target] = edgeKey.split('-')
    const newSource = virtualIdMapping[source] || source
    const newTarget = virtualIdMapping[target] || target
    newDisconnectedEdgesSet.add(`${newSource}-${newTarget}`)
  })
  disconnectedEdgesSet.value = newDisconnectedEdgesSet
  
  // 更新断开节点集合中的虚拟ID
  const newDisconnectedNodes = new Set<string>()
  disconnectedNodes.value.forEach(nodeId => {
    newDisconnectedNodes.add(virtualIdMapping[nodeId] || nodeId)
  })
  disconnectedNodes.value = newDisconnectedNodes
  
  // 如果当前选中的节点ID是虚拟ID，更新它
  if (selectedNodeId.value && virtualIdMapping[selectedNodeId.value]) {
    selectedNodeId.value = virtualIdMapping[selectedNodeId.value]
    const updatedNode = editableNodes.value.find(n => n.id === selectedNodeId.value)
    if (updatedNode) {
      selectedNode.value = updatedNode
      if (editingNode.value) {
        editingNode.value.id = updatedNode.id
      }
    }
  }
  
  // 更新快照中的节点ID
  originalNodesSnapshot.value.forEach(node => {
    if (virtualIdMapping[node.id]) {
      node.id = virtualIdMapping[node.id]
    }
  })
}

// 定位到指定节点（用于搜索功能）
function locateToNode(nodeId: string) {
  if (isAnimating.value) return // 如果正在动画中，不执行新的定位
  
  const nodesToUse = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  const node = nodesToUse.find(n => n.id === nodeId)
  if (!node) return
  
  const nodeX = node.positionX ?? 0
  const nodeY = node.positionY ?? 0
  
  // 获取SVG的中心点（在SVG坐标系中）
  const svgCenterX = svgWidth.value / 2
  const svgCenterY = svgHeight.value / 2
  
  // 计算目标位置
  const targetPanX = nodeX - svgCenterX
  const targetPanY = nodeY - svgCenterY
  
  // 计算起始位置
  const startPanX = panX.value
  const startPanY = panY.value
  
  // 如果距离很近，直接设置，不需要动画
  const distance = Math.sqrt(
    Math.pow(targetPanX - startPanX, 2) + Math.pow(targetPanY - startPanY, 2)
  )
  
  if (distance < 10) {
    panX.value = targetPanX
    panY.value = targetPanY
    return
  }
  
  // 执行平滑动画
  isAnimating.value = true
  const duration = 500 // 动画时长（毫秒）
  const startTime = Date.now()
  
  function animate() {
    const elapsed = Date.now() - startTime
    const progress = Math.min(elapsed / duration, 1)
    
    // 使用缓动函数（ease-out）
    const easeOut = 1 - Math.pow(1 - progress, 3)
    
    panX.value = startPanX + (targetPanX - startPanX) * easeOut
    panY.value = startPanY + (targetPanY - startPanY) * easeOut
    
    if (progress < 1) {
      requestAnimationFrame(animate)
    } else {
      isAnimating.value = false
      panX.value = targetPanX
      panY.value = targetPanY
    }
  }
  
  requestAnimationFrame(animate)
}
// 暴露方法给父组件
defineExpose({
  resetSnapshot: () => {
    // 更新快照为当前状态（保存后的状态）
    saveSnapshot()
    // 保存成功后，清除更改标记
    isChange.value = false
    showUnsavedNotice.value = true // 重置为true，下次有变化时再显示
  },
  updateNodeIds,
  locateToNode

})

// 画布尺寸
const canvasWrapper = ref<HTMLElement | null>(null)
const graphSvg = ref<SVGElement | null>(null)
const svgWidth = ref(1200)
const svgHeight = ref(800)

// 缩放和平移
const zoomLevel = ref(1)
const panX = ref(0)
const panY = ref(0)
const isAnimating = ref(false) // 是否正在动画中
// 画布拖拽状态
const isDraggingCanvas = ref(false)
const dragStartX = ref(0)
const dragStartY = ref(0)
const dragStartPanX = ref(0)
const dragStartPanY = ref(0)

// 节点拖拽状态
const isDraggingNode = ref(false)
const draggingNode = ref<GraphNode | null>(null)
const dragNodeStartX = ref(0)
const dragNodeStartY = ref(0)
const dragNodeStartPositionX = ref(0)
const dragNodeStartPositionY = ref(0)
let dragStartTimer: number | null = null // 拖拽开始定时器

// 节点半径（固定大小，缩小到原来的2/3）
const nodeRadius = 40

// 选中的节点
const selectedNodeId = ref<string | null>(null)
const selectedNode = ref<GraphNode | null>(null)


// 编辑相关状态
const editingNode = ref<{
  id: string
  title: string
  description: string
  parentIds: string[]
  resources: any[]
  tasks: any[]
} | null>(null)
console.log(editingNode)
const originalNodeData = ref<any>(null) // 保存原始数据用于对比
const hasChanges = ref(false)
// 已移除手动添加关联节点功能，关联关系由 AI 自动分析
const showSettingsDialog = ref(false)
const showCreateNodeDialog = ref(false)
const newNodeTitle = ref('')
const newNodeDescription = ref('')
import type { ResourceType, ClassResource } from '@/types/class_resource'
import axios from 'axios'
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'
const baseUrl = import.meta.env.VITE_BASE_API || ''  // 根据你的环境配置
console.log(baseUrl)
const getFullUrl = (resourceUrl: string) => baseUrl + resourceUrl
// 根据资源类型获取文件扩展名
const getFileExtension = (type: ResourceType) => {
  switch(type) {
    case 'pdf': return '.pdf';
    case 'doc': return '.docx';
    case 'ppt': return '.ppt';
    default: return '';
  }
}
// 根据资源类型获取MIME类型
const getMimeType = (type: ResourceType) => {
  switch(type) {
    case 'pdf': return 'application/pdf';
    case 'doc': return 'application/vnd.openxmlformats-officedocument.wordprocessingml.document';
    case 'ppt': return 'application/vnd.ms-powerpoint';
    default: return 'application/octet-stream';
  }
}
//下载其他资源用的
const handleDownloadResource = async (resource: ClassResource) => {
  // // 如果是视频资源，直接使用video标签播放，不下载
  if (resource.type === 'video') {
    return;
  }

  const fileUrl = resource.url.startsWith('http')
    ? resource.url
    : `${API_BASE_URL}${resource.url.startsWith('/') ? '' : '/'}${resource.url}`;

  const fileName = `${resource.name}${getFileExtension(resource.type)}`;

  try {
    const response = await axios.get(fileUrl, {
      responseType: 'blob',
      headers: {
        'Cache-Control': 'no-cache',
      }
    });

    // 从响应头获取正确的Content-Type，处理拼写错误
    const contentType = response.headers['content-type'] ||
                       response.headers['Content-Type'] ||
                       getMimeType(resource.type);

    const blob = new Blob([response.data], { type: contentType });
    const url = window.URL.createObjectURL(blob);

    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', fileName);
    link.style.display = 'none';

    document.body.appendChild(link);
    link.click();

    // 清理
    setTimeout(() => {
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
    }, 100);

  } catch (error) {
    console.error('下载失败:', error);
    // 可以添加用户提示

  }
}
// 删除模式：'dashed' - 虚线模式，'hidden' - 完全隐藏
// 简化的更改标记
const isChange = ref(false) // 是否有未保存的更改

// 设置项（从localStorage加载）
const SETTINGS_KEY = 'knowledge-graph-settings'

// 加载设置
function loadSettings() {
  try {
    const saved = localStorage.getItem(SETTINGS_KEY)
    if (saved) {
      const settings = JSON.parse(saved)
      deleteMode.value = settings.deleteMode || 'dashed'
      autoLayoutAfterEdit.value = settings.autoLayoutAfterEdit !== undefined ? settings.autoLayoutAfterEdit : true
      newEdgeUseCustomColor.value = settings.newEdgeUseCustomColor || false
      newEdgeColor.value = settings.newEdgeColor || '#67c23a'
      disconnectedEdgeColor.value = settings.disconnectedEdgeColor || '#f56c6c'
      showUnsavedNoticeInSettings.value = settings.showUnsavedNoticeInSettings !== undefined ? settings.showUnsavedNoticeInSettings : true
    }
  } catch (error) {
    console.error('加载设置失败:', error)
  }
}

// 保存设置
function saveSettings() {
  try {
    const settings = {
      deleteMode: deleteMode.value,
      autoLayoutAfterEdit: autoLayoutAfterEdit.value,
      newEdgeUseCustomColor: newEdgeUseCustomColor.value,
      newEdgeColor: newEdgeColor.value,
      disconnectedEdgeColor: disconnectedEdgeColor.value,
      showUnsavedNoticeInSettings: showUnsavedNoticeInSettings.value
    }
    localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings))
  } catch (error) {
    console.error('保存设置失败:', error)
  }
}

const deleteMode = ref<'dashed' | 'hidden'>('dashed')
// 编辑节点关系后是否自动布局
const autoLayoutAfterEdit = ref(true)
// 新连接线颜色设置
const newEdgeUseCustomColor = ref(false) // 是否使用自定义颜色
const newEdgeColor = ref('#67c23a') // 新连接线颜色（默认绿色）
// 断开线颜色
const disconnectedEdgeColor = ref('#f56c6c') // 断开线颜色（默认红色）
// 未保存提示设置
const showUnsavedNoticeInSettings = ref(true) // 设置中是否显示未保存提示
// 已移除手动选择关联节点功能

// 操作历史记录（用于撤回功能）
interface HistoryState {
  nodes: GraphNode[]
  edges: GraphEdge[]
  tempEdges: GraphEdge[]
  disconnectedEdgesSet: Set<string>
  disconnectedNodes: Set<string>
}

const historyStack = ref<HistoryState[]>([])
const historyIndex = ref(-1) // 当前历史索引
const MAX_HISTORY_STEPS = 10 // 最大历史记录步数（用户要求10个操作）

// 虚拟ID计数器（用于生成新节点的虚拟ID）
let virtualIdCounter = 1
function generateVirtualId(): string {
  return `v_${virtualIdCounter++}`
}

// 原始数据快照（用于检测变更）
const originalNodesSnapshot = ref<GraphNode[]>([])
const originalEdgesSnapshot = ref<GraphEdge[]>([])

// 保留 showUnsavedNotice 用于关闭按钮（但主要用 isChange 控制显示）
const showUnsavedNotice = ref(true) // 是否显示未保存提示（可通过关闭按钮隐藏）

// 拖拽悬停相关状态
const hoveredNodeId = ref<string | null>(null) // 当前悬停的节点ID
const hoverTimer = ref<number | null>(null) // 悬停定时器
const disconnectTimer = ref<number | null>(null) // 断开连接定时器
const pendingEdge = ref<{ source: string, target: string } | null>(null) // 待创建的连接
const tempEdges = ref<GraphEdge[]>([]) // 临时边（用于显示新连接）
const MIN_DISTANCE_TO_NODE = nodeRadius * 2 // 节点接触距离（两个节点圆的距离，接触就算）
const DISCONNECT_DISTANCE = nodeRadius * 6 // 断开距离（三个圆直径）
const hasCreatedNewConnection = ref(false) // 是否创建了新连接
const pendingConnection = ref<{ source: string, target: string } | null>(null) // 待确认的连接（显示虚线）
const hoveredForConnection = ref<{ source: string, target: string } | null>(null) // 悬停准备连接的节点对

// 当前布局类型
type LayoutType = 'force-directed' | 'circle' | 'hierarchical' | 'grid'
const currentLayoutType = ref<LayoutType>('force-directed')
const isLayouting = ref(false) // 是否正在布局中
const edgeColorChangeTimer = ref<number | null>(null) // 边颜色变化定时器
// 已断开的节点和边（标记为删除）
const disconnectedNodes = ref<Set<string>>(new Set()) // 已断开的节点ID集合
const disconnectedEdgesSet = ref<Set<string>>(new Set()) // 已断开的边的key集合（格式：source-target）
const disconnectHoverStartTime = ref<number | null>(null) // 断开悬停开始时间
const disconnectHoverPosition = ref<{ x: number, y: number } | null>(null) // 断开悬停位置
const DISCONNECT_HOVER_TOLERANCE = 50 // 悬停容差（像素）
const historySaveTimer = ref<number | null>(null) // 历史记录保存防抖定时器

// 计算字体大小（根据缩放调整）
const fontSize = computed(() => {
  return Math.max(14, Math.min(18, 16 / zoomLevel.value))
})

// 计算viewBox
const viewBox = computed(() => {
  const centerX = svgWidth.value / 2
  const centerY = svgHeight.value / 2
  const scaledWidth = svgWidth.value / zoomLevel.value
  const scaledHeight = svgHeight.value / zoomLevel.value
  const x = centerX - scaledWidth / 2 + panX.value
  const y = centerY - scaledHeight / 2 + panY.value
  return `${x} ${y} ${scaledWidth} ${scaledHeight}`
})

// 可编辑的节点数据（用于拖拽时更新位置）
const editableNodes = ref<GraphNode[]>([])

// 转换节点位置
const transformedNodes = computed(() => {
  const nodesToUse = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  return nodesToUse.map(node => {
    const x = node.positionX ?? 0
    const y = node.positionY ?? 0
    return {
      ...node,
      x,
      y,
      selected: selectedNodeId.value === node.id
    }
  })
})

// 排序节点（选中的节点和拖动的节点放在最后，这样会渲染在最上层）
const sortedNodes = computed(() => {
  const nodes = [...transformedNodes.value]
  // 根据删除模式过滤节点，并确保节点有效
  const filteredNodes = nodes
    .filter(node => node && node.id) // 确保节点和id存在
    .filter(node => {
      if (disconnectedNodes.value.has(node.id)) {
        // 如果节点被断开，根据删除模式决定是否显示
        return deleteMode.value === 'dashed' // 虚线模式显示，隐藏模式不显示
      }
      return true
    })
  return filteredNodes.sort((a, b) => {
    // 拖动的节点在最上层
    const aIsDragging = isDraggingNode.value && draggingNode.value && a.id === draggingNode.value.id
    const bIsDragging = isDraggingNode.value && draggingNode.value && b.id === draggingNode.value.id
    
    if (aIsDragging && !bIsDragging) return 1
    if (!aIsDragging && bIsDragging) return -1
    
    // 选中的节点次之
    if (a.selected && !b.selected) return 1
    if (!a.selected && b.selected) return -1
    
    return 0
  })
})

// 所有边（包括临时边）
const allEdges = computed(() => {
  const edges = getAllEdges()
  // 根据删除模式过滤边，并确保边有效
  return edges
    .filter(edge => edge && edge.source && edge.target) // 确保边和source/target存在
    .filter(edge => {
      const edgeKey = `${edge.source}-${edge.target}`
      if (disconnectedEdgesSet.value.has(edgeKey)) {
        // 如果边被断开，根据删除模式决定是否显示
        return deleteMode.value === 'dashed' // 虚线模式显示，隐藏模式不显示
      }
      return true
    })
})

// 获取边的颜色（支持根据距离渐变，像弹力绳）
function getEdgeColor(edge: GraphEdge): string {
  const edgeKey = `${edge.source}-${edge.target}`
  
  // 如果边已经被断开（在 disconnectedEdgesSet 中），返回断开颜色
  if (disconnectedEdgesSet.value.has(edgeKey)) {
    return disconnectedEdgeColor.value
  }
  
  // 如果是绿色（新连接），根据设置返回颜色
  if (edge.color === 'green') {
    return newEdgeUseCustomColor.value ? newEdgeColor.value : '#67c23a'
  }
  
  // 如果是红色（要删除），返回自定义的断开线颜色
  if (edge.color === 'red') {
    return disconnectedEdgeColor.value
  }
  
  // 如果正在拖拽节点，计算距离并渐变颜色（弹力绳效果）
  if (isDraggingNode.value && draggingNode.value) {
    const draggingNodeId = draggingNode.value.id
    if (edge.source === draggingNodeId || edge.target === draggingNodeId) {
      // 获取两个节点的位置
      const sourceNode = editableNodes.value.find(n => n.id === edge.source) || 
                        props.nodes.find(n => n.id === edge.source)
      const targetNode = editableNodes.value.find(n => n.id === edge.target) || 
                        props.nodes.find(n => n.id === edge.target)
      
      if (sourceNode && targetNode) {
        const sourceX = sourceNode.positionX ?? 0
        const sourceY = sourceNode.positionY ?? 0
        const targetX = targetNode.positionX ?? 0
        const targetY = targetNode.positionY ?? 0
        
        // 计算距离
        const distance = Math.sqrt(
          Math.pow(targetX - sourceX, 2) + Math.pow(targetY - sourceY, 2)
        )
        
        // 如果距离超过断开距离，根据距离渐变颜色（弹力绳效果）
        if (distance > DISCONNECT_DISTANCE) {
          // 最大距离（超过这个距离显示为断开颜色）
          const maxDistance = DISCONNECT_DISTANCE * 1.5
          const ratio = Math.min(1, (distance - DISCONNECT_DISTANCE) / (maxDistance - DISCONNECT_DISTANCE))
          
          // 从灰色渐变到断开颜色（弹力绳效果）
          const disconnectColor = disconnectedEdgeColor.value
          // 解析颜色（支持 hex 和 rgb）
          let r = 153, g = 153, b = 153
          if (disconnectColor.startsWith('#')) {
            r = parseInt(disconnectColor.slice(1, 3), 16)
            g = parseInt(disconnectColor.slice(3, 5), 16)
            b = parseInt(disconnectColor.slice(5, 7), 16)
          }
          
          // 从灰色渐变到断开颜色
          const finalR = Math.floor(153 + ratio * (r - 153))
          const finalG = Math.floor(153 + ratio * (g - 153))
          const finalB = Math.floor(153 + ratio * (b - 153))
          
          return `rgb(${finalR}, ${finalG}, ${finalB})`
        }
      }
    }
  }
  
  return '#999'
}

// 获取边的虚线样式
function getEdgeDashArray(edge: GraphEdge): string {
  // 如果是待连接状态，显示绿色虚线
  if ((edge as any).isPending) {
    return '5,5' // 虚线
  }
  
  // 如果边被标记为断开（红色），根据删除模式决定是否显示虚线
  if (edge.color === 'red') {
    const edgeKey = `${edge.source}-${edge.target}`
    if (disconnectedEdgesSet.value.has(edgeKey)) {
      if (deleteMode.value === 'dashed') {
        return '5,5' // 虚线
      } else {
        return '0' // 不显示虚线（隐藏）
      }
    }
  }
  return '0' // 实线
}
// 计算节点的关联数量（连接的边数，包括双向）
function getNodeConnectionCount(nodeId: string): number {
  let count = 0
  const allEdgesData = getAllEdges()
  
  allEdgesData.forEach(edge => {
    // 排除断开的边
    const edgeKey = `${edge.source}-${edge.target}`
    if (disconnectedEdgesSet.value.has(edgeKey)) return
    
    // 如果节点作为source或target，计数加1
    if (edge.source === nodeId || edge.target === nodeId) {
      count++
    }
  })
  
  return count
}

// 计算所有节点的最大关联数量（用于归一化）
const maxConnectionCount = computed(() => {
  let max = 0
  const nodesToUse = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  
  nodesToUse.forEach(node => {
    // 跳过断开的节点
    if (disconnectedNodes.value.has(node.id)) return
    
    const count = getNodeConnectionCount(node.id)
    if (count > max) {
      max = count
    }
  })
  
  return max || 1 // 至少返回1，避免除零
})

// 根据关联数量生成蓝色渐变颜色（从白色到深蓝）
function getConnectionBasedColor(connectionCount: number): string {
  // 如果没有关联，返回白色
  if (connectionCount === 0) {
    return '#ffffff' // 白色
  }
  
  // 归一化到 0-1 范围
  const normalized = Math.min(connectionCount / maxConnectionCount.value, 1)
  
  // 颜色渐变：从白色 (#ffffff) 到深蓝色 (#1565c0)
  // 使用RGB分量进行插值
  const white = { r: 255, g: 255, b: 255 }     // #ffffff 白色
  const darkBlue = { r: 21, g: 101, b: 192 }   // #1565c0 深蓝
  
  // 线性插值
  const r = Math.round(white.r + (darkBlue.r - white.r) * normalized)
  const g = Math.round(white.g + (darkBlue.g - white.g) * normalized)
  const b = Math.round(white.b + (darkBlue.b - white.b) * normalized)
  
  return `rgb(${r}, ${g}, ${b})`
}

// 获取节点填充颜色
function getNodeFill(node: GraphNode): string {
  if (disconnectedNodes.value.has(node.id)) {
    if (deleteMode.value === 'dashed') {
      return '#e0e0e0' // 灰色填充
    } else {
      return 'transparent' // 透明（隐藏）
    }
  }
  
  // 如果是搜索匹配的节点，使用黄色填充（优先级最高）
  if (props.matchedNodeIds && props.matchedNodeIds.length > 0 && props.matchedNodeIds.includes(node.id)) {
    return '#fffbe6' // 浅黄色填充
  }
  
  // 根据关联数量返回蓝色渐变
  const connectionCount = getNodeConnectionCount(node.id)
  return getConnectionBasedColor(connectionCount)
}

// 获取节点边框颜色
function getNodeStrokeColor(node: GraphNode): string {
  // 如果节点在准备连接状态，边框变绿
  if (hoveredForConnection.value) {
    if (node.id === hoveredForConnection.value.source || node.id === hoveredForConnection.value.target) {
      return newEdgeUseCustomColor.value ? newEdgeColor.value : '#67c23a' // 绿色边框
    }
  }
  
  if (disconnectedNodes.value.has(node.id)) {
    if (deleteMode.value === 'dashed') {
      return '#999' // 灰色边框
    } else {
      return 'transparent' // 透明（隐藏）
    }
  }
  
  // 如果是搜索匹配的节点，使用橙色边框
  if (props.matchedNodeIds && props.matchedNodeIds.length > 0 && props.matchedNodeIds.includes(node.id)) {
    console.log("获取")
    return '#ff9800' // 橙色边框
  }
  
  return selectedNodeId.value === node.id ? '#ffc107' : '#409eff'
}

// 获取节点边框宽度
function getNodeStrokeWidth(node: GraphNode): number {
  // 如果节点在准备连接状态，边框加粗
  if (hoveredForConnection.value) {
    if (node.id === hoveredForConnection.value.source || node.id === hoveredForConnection.value.target) {
      return 4 // 加粗边框
    }
  }
  
  // 如果是搜索匹配的节点，边框加粗
  if (props.matchedNodeIds && props.matchedNodeIds.length > 0 && props.matchedNodeIds.includes(node.id)) {
    return 4 // 加粗边框
  }
  
  return (node as any).selected ? 4 : 2
}

// 获取节点虚线样式
function getNodeDashArray(node: GraphNode): string {
  if (disconnectedNodes.value.has(node.id)) {
    if (deleteMode.value === 'dashed') {
      return '5,5' // 虚线边框
    } else {
      return '0' // 不显示虚线（隐藏）
    }
  }
  return '0' // 实线
}

// 获取节点文字颜色
function getNodeTextColor(node: GraphNode): string {
  // 如果是搜索匹配的节点，使用更深的颜色
  if (props.matchedNodeIds && props.matchedNodeIds.length > 0 && props.matchedNodeIds.includes(node.id)) {
    return '#ff6b00' // 橙色文字
  }
  
  // 如果节点关联3个及以上知识点，使用白色文字（深色背景需要浅色文字）
  const connectionCount = getNodeConnectionCount(node.id)
  if (connectionCount >= 3) {
    return '#ffffff' // 白色文字
  }
  
  return '#303133' // 默认深灰色
}


// 获取节点圆心位置
function getNodeCenter(nodeId: string) {
  const nodesToUse = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  const node = nodesToUse.find(n => n.id === nodeId)
  if (!node) {
    return { x: 0, y: 0 }
  }
  return {
    x: node.positionX ?? 0,
    y: node.positionY ?? 0
  }
}

// 截断文本（超过5个字显示省略号）
function truncateText(text: string, maxLength: number): string {
  if (!text) return ''
  if (text.length <= maxLength) return text
  return text.substring(0, maxLength) + '...'
}

// 将文字分成两行，确保不超出圆形框
function getTextLines(text: string): string[] {
  if (!text) return ['']
  
  // 计算每行可以显示多少个字符
  // 圆的直径是 nodeRadius * 2 = 80px，留出边距约 12px，可用宽度约 68px
  // 中文字符宽度大约是字体大小的 1.0-1.2 倍（根据实际字体）
  const availableWidth = (nodeRadius * 2) - 12
  const charWidth = fontSize.value * 1.1
  const maxCharsPerLine = Math.max(2, Math.floor(availableWidth / charWidth))
  
  // 如果文字长度小于等于第一行最大字符数，直接返回
  if (text.length <= maxCharsPerLine) {
    return [text]
  }
  
  // 尝试在第一行末尾找到合适的分割点（优先在标点符号或空格处分割）
  let firstLineEnd = maxCharsPerLine
  const punctuation = /[，。、；：！？\s]/
  
  // 从第一行末尾向前查找，找到标点符号或空格
  for (let i = Math.min(maxCharsPerLine, text.length - 1); i >= Math.max(1, Math.floor(maxCharsPerLine * 0.6)); i--) {
    if (punctuation.test(text[i])) {
      firstLineEnd = i + 1
      break
    }
  }
  
  const firstLine = text.substring(0, firstLineEnd)
  const remainingText = text.substring(firstLineEnd)
  
  // 如果剩余文字长度超过第二行最大字符数，截断并加省略号
  if (remainingText.length > maxCharsPerLine) {
    const secondLine = remainingText.substring(0, maxCharsPerLine - 1) + '...'
    return [firstLine, secondLine]
  }
  
  return [firstLine, remainingText]
}

// 鼠标滚轮缩放
function handleWheel(event: WheelEvent) {
  event.preventDefault()
  const delta = event.deltaY > 0 ? -0.1 : 0.1
  const newZoom = Math.max(0.1, Math.min(3, zoomLevel.value + delta))
  zoomLevel.value = newZoom
}

// 滑动杆缩放
function handleZoomChange(value: number) {
  zoomLevel.value = value
}

// 格式化缩放提示
function formatZoomTooltip(value: number) {
  return `${Math.round(value * 100)}%`
}

// 重置缩放
function resetZoom() {
  zoomLevel.value = 1
  panX.value = 0
  panY.value = 0
}

// 鼠标按下（开始拖拽画布）
function handleMouseDown(event: MouseEvent) {
  // 如果点击的是节点，不拖拽画布（节点拖拽由handleNodeMouseDown处理）
  const target = event.target as SVGElement
  if (target.tagName === 'circle' || target.tagName === 'text' || target.closest('.node-group')) {
    return
  }
  
  isDraggingCanvas.value = true
  dragStartX.value = event.clientX
  dragStartY.value = event.clientY
  dragStartPanX.value = panX.value
  dragStartPanY.value = panY.value
}

// 鼠标移动（拖拽画布或节点）
function handleMouseMove(event: MouseEvent) {
  // 检查是否应该开始拖拽（鼠标按下但还没开始拖拽）
  if (!isDraggingNode.value && draggingNode.value) {
    const mouseDownX = (draggingNode.value as any).__mouseDownX
    const mouseDownY = (draggingNode.value as any).__mouseDownY
    
    if (mouseDownX !== undefined && mouseDownY !== undefined) {
      const moveDistance = Math.sqrt(
        Math.pow(event.clientX - mouseDownX, 2) + 
        Math.pow(event.clientY - mouseDownY, 2)
      )
      
      // 如果移动距离超过5px，开始拖拽
      if (moveDistance > 5) {
        // 清除拖拽定时器
        if (dragStartTimer) {
          clearTimeout(dragStartTimer)
          dragStartTimer = null
        }
        
        // 如果已经单击过，不开始拖拽
        if ((draggingNode.value as any).__doubleClicked) {
          return
        }
        
        isDraggingNode.value = true
        dragNodeStartX.value = event.clientX
        dragNodeStartY.value = event.clientY
        hasCreatedNewConnection.value = false // 重置连接标志
        
        const nodeInEditable = editableNodes.value.find(n => n.id === draggingNode.value!.id)
        if (nodeInEditable) {
          dragNodeStartPositionX.value = nodeInEditable.positionX ?? 0
          dragNodeStartPositionY.value = nodeInEditable.positionY ?? 0
        }
        
        // 保存拖拽前的历史状态
        saveHistory()
      }
    }
  }
  
  // 拖拽节点
  if (isDraggingNode.value && draggingNode.value) {
    const rect = graphSvg.value?.getBoundingClientRect()
    if (!rect || !graphSvg.value) return
    
    // 将鼠标坐标转换为SVG坐标（考虑viewBox）
    const svgPoint = graphSvg.value.createSVGPoint()
    svgPoint.x = event.clientX - rect.left
    svgPoint.y = event.clientY - rect.top
    
    // 获取SVG的变换矩阵
    const ctm = graphSvg.value.getScreenCTM()
    if (!ctm) return
    
    // 计算viewBox的变换
    const viewBoxValues = viewBox.value.split(' ').map(Number)
    const viewBoxX = viewBoxValues[0]
    const viewBoxY = viewBoxValues[1]
    const viewBoxWidth = viewBoxValues[2]
    const viewBoxHeight = viewBoxValues[3]
    
    // 将屏幕坐标转换为viewBox坐标
    const scaleX = viewBoxWidth / rect.width
    const scaleY = viewBoxHeight / rect.height
    const x = viewBoxX + svgPoint.x * scaleX
    const y = viewBoxY + svgPoint.y * scaleY
    
    // 更新节点位置
    const node = editableNodes.value.find(n => n.id === draggingNode.value!.id)
    if (node) {
      node.positionX = x
      node.positionY = y
    }
    
    // 检测悬停的节点
    checkHoveredNode(x, y)
    return
  }
  
  // 拖拽画布
  if (isDraggingCanvas.value) {
    const deltaX = event.clientX - dragStartX.value
    const deltaY = event.clientY - dragStartY.value
    
    // 根据缩放级别调整平移量
    panX.value = dragStartPanX.value + deltaX / zoomLevel.value
    panY.value = dragStartPanY.value + deltaY / zoomLevel.value
  }
}

// 检测悬停的节点
function checkHoveredNode(x: number, y: number) {
  if (!draggingNode.value) return
  
  const draggingNodeId = draggingNode.value.id
  let nearestNode: GraphNode | null = null
  let minDistance = Infinity
  
  // 获取拖动节点的位置
  const draggingNodeX = x
  const draggingNodeY = y
  
  // 查找最近的节点（排除自己），使用节点接触判断（两个节点圆的距离）
  editableNodes.value.forEach(node => {
    if (node.id === draggingNodeId) return
    
    const nodeX = node.positionX ?? 0
    const nodeY = node.positionY ?? 0
    // 计算两个节点圆心之间的距离
    const centerDistance = Math.sqrt(Math.pow(draggingNodeX - nodeX, 2) + Math.pow(draggingNodeY - nodeY, 2))
    // 节点接触判断：两个节点圆的距离小于等于两个半径之和（即 nodeRadius * 2）
    const contactDistance = nodeRadius * 2
    
    if (centerDistance <= contactDistance) {
      // 有接触
      if (centerDistance < minDistance) {
        minDistance = centerDistance
        nearestNode = node
      }
    }
  })
  
  // 清除之前的定时器
  if (hoverTimer.value) {
    clearTimeout(hoverTimer.value)
    hoverTimer.value = null
  }
  if (disconnectTimer.value) {
    clearTimeout(disconnectTimer.value)
    disconnectTimer.value = null
  }
  if (edgeColorChangeTimer.value) {
    clearTimeout(edgeColorChangeTimer.value)
    edgeColorChangeTimer.value = null
  }
  
  // 如果节点有接触（在接触范围内）
  if (nearestNode && minDistance <= nodeRadius * 2) {
    // 悬停在节点上，清除所有断开相关的定时器和红色标记
    hoveredNodeId.value = nearestNode.id
    
    // 清除断开定时器（悬停在节点上时不触发断开机制）
    if (disconnectTimer.value) {
      clearTimeout(disconnectTimer.value)
      disconnectTimer.value = null
    }
    if (edgeColorChangeTimer.value) {
      clearTimeout(edgeColorChangeTimer.value)
      edgeColorChangeTimer.value = null
    }
    
    // 如果已有待断开的连接，将其恢复为正常状态（移除红色标记）
    const connectedEdges = getAllEdges().filter(edge => 
      (edge.source === draggingNodeId || edge.target === draggingNodeId)
    )
    connectedEdges.forEach(edge => {
      const edgeKey = `${edge.source}-${edge.target}`
      const tempEdge = tempEdges.value.find(te => 
        `${te.source}-${te.target}` === edgeKey
      )
      if (tempEdge && tempEdge.color === 'red') {
        // 移除红色标记，恢复为默认颜色
        const index = tempEdges.value.indexOf(tempEdge)
        if (index > -1) {
          tempEdges.value.splice(index, 1)
        }
      }
    })
    
    // 0.8秒后标记为准备连接（节点边缘变绿），然后立即建立连接
    if (!hoverTimer.value) {
      hoverTimer.value = window.setTimeout(() => {
        // 标记为准备连接状态（节点边缘变绿）
        hoveredForConnection.value = {
          source: draggingNodeId,
          target: nearestNode!.id
        }
        
        // 立即建立连接
        createConnection(draggingNodeId, nearestNode!.id)
        
        hoverTimer.value = null
      }, 800)
    }
  } else {
    // 在空白区域
    hoveredNodeId.value = null
    
    // 如果已经有准备连接的状态，移开后显示绿色虚线
    if (hoveredForConnection.value) {
      pendingConnection.value = hoveredForConnection.value
      hoveredForConnection.value = null
    }
    
    // 清除创建连接的定时器
    if (hoverTimer.value) {
      clearTimeout(hoverTimer.value)
      hoverTimer.value = null
    }
    
    // 检查是否有连接需要断开
    const connectedEdges = getAllEdges().filter(edge => 
      (edge.source === draggingNodeId || edge.target === draggingNodeId)
    )
    
    if (connectedEdges.length > 0) {
      // 检查当前位置是否在容差范围内（允许稍微扰动）
      const currentPosition = { x, y }
      if (disconnectHoverPosition.value) {
        const distance = Math.sqrt(
          Math.pow(currentPosition.x - disconnectHoverPosition.value.x, 2) +
          Math.pow(currentPosition.y - disconnectHoverPosition.value.y, 2)
        )
        // 如果移动距离超过容差，重置悬停时间
        if (distance > DISCONNECT_HOVER_TOLERANCE) {
          disconnectHoverStartTime.value = null
          disconnectHoverPosition.value = currentPosition
        }
      } else {
        disconnectHoverPosition.value = currentPosition
      }
      
      // 检查是否已经有红色标记的边
      const hasRedEdges = connectedEdges.some(edge => {
        const edgeKey = `${edge.source}-${edge.target}`
        const tempEdge = tempEdges.value.find(te => 
          `${te.source}-${te.target}` === edgeKey
        )
        return tempEdge && tempEdge.color === 'red'
      })
      
      if (!hasRedEdges) {
        // 如果还没有红色标记，1秒后将边变为红色
        if (!edgeColorChangeTimer.value) {
          edgeColorChangeTimer.value = window.setTimeout(() => {
            // 将所有与该节点相关的连接线变为红色
            connectedEdges.forEach(edge => {
              // 确保这条边在临时边中，并设置为红色
              const edgeKey = `${edge.source}-${edge.target}`
              let tempEdge = tempEdges.value.find(te => 
                `${te.source}-${te.target}` === edgeKey
              )
              
              if (!tempEdge) {
                // 如果不在临时边中，添加并设置为红色
                tempEdge = { ...edge, color: 'red' }
                tempEdges.value.push(tempEdge)
              } else {
                // 如果在临时边中，更新颜色为红色
                tempEdge.color = 'red'
              }
            })
            
            edgeColorChangeTimer.value = null
            disconnectHoverStartTime.value = Date.now()
            
            // 边变红后，再等0.8秒后断开连接（需要持续悬停）
            if (!disconnectTimer.value) {
              disconnectTimer.value = window.setTimeout(() => {
                // 再次检查是否仍在容差范围内
                if (disconnectHoverPosition.value) {
                  const finalDistance = Math.sqrt(
                    Math.pow(x - disconnectHoverPosition.value.x, 2) +
                    Math.pow(y - disconnectHoverPosition.value.y, 2)
                  )
                  if (finalDistance <= DISCONNECT_HOVER_TOLERANCE) {
                    disconnectEdges(draggingNodeId)
                  }
                }
                disconnectTimer.value = null
                disconnectHoverStartTime.value = null
                disconnectHoverPosition.value = null
              }, 800)
            }
          }, 800)
        }
      } else {
        // 如果已经有红色标记，检查是否持续悬停
        if (!disconnectHoverStartTime.value) {
          disconnectHoverStartTime.value = Date.now()
        }
        
        // 如果已经悬停超过0.8秒，断开连接
        if (Date.now() - disconnectHoverStartTime.value >= 800) {
          if (!disconnectTimer.value) {
            disconnectTimer.value = window.setTimeout(() => {
              disconnectEdges(draggingNodeId)
              disconnectTimer.value = null
              disconnectHoverStartTime.value = null
              disconnectHoverPosition.value = null
            }, 0)
          }
        }
      }
    } else {
      // 如果没有连接，清除所有定时器和状态
      if (edgeColorChangeTimer.value) {
        clearTimeout(edgeColorChangeTimer.value)
        edgeColorChangeTimer.value = null
      }
      if (disconnectTimer.value) {
        clearTimeout(disconnectTimer.value)
        disconnectTimer.value = null
      }
      disconnectHoverStartTime.value = null
      disconnectHoverPosition.value = null
    }
  }
}

// 创建连接
function createConnection(sourceId: string, targetId: string) {
  // 检查连接是否已存在于原始边中（props.edges）
  const existingOriginalEdge = props.edges.find(edge => 
    (edge.source === sourceId && edge.target === targetId) ||
    (edge.source === targetId && edge.target === sourceId)
  )
  
  // 如果连接已存在于原始边中，说明不是新建立的，不处理
  if (existingOriginalEdge) {
    return
  }
  
  // 检查是否已经存在于临时边中（可能是之前创建的）
  const existingTempEdge = tempEdges.value.find(te => 
    (te.source === sourceId && te.target === targetId) ||
    (te.source === targetId && te.target === sourceId)
  )
  
  if (existingTempEdge) {
    // 如果已存在，确保颜色为绿色（新连接）
    existingTempEdge.color = 'green'
  } else {
    // 创建新连接（根据设置使用颜色）
    const newEdge: GraphEdge = {
      source: sourceId,
      target: targetId,
      relationship: 'subtopic',
      color: 'green'
    }
    tempEdges.value.push(newEdge)
  }
  
  // 如果这条边在断开集合中，移除它（因为重新连接了）
  const edgeKey = `${sourceId}-${targetId}`
  const reverseEdgeKey = `${targetId}-${sourceId}`
  if (disconnectedEdgesSet.value.has(edgeKey)) {
    disconnectedEdgesSet.value.delete(edgeKey)
  }
  if (disconnectedEdgesSet.value.has(reverseEdgeKey)) {
    disconnectedEdgesSet.value.delete(reverseEdgeKey)
  }
  
  pendingEdge.value = { source: sourceId, target: targetId }
  hasCreatedNewConnection.value = true // 标记已创建新连接
  
  // 清除待连接状态
  pendingConnection.value = null
  // 注意：不在这里清除hoveredForConnection，让边缘保持绿色直到拖拽结束
  // hoveredForConnection会在handleMouseUp中清除
  
  // 标记有更改
  isChange.value = true
  
  // 创建连接后自动布局
  if (autoLayoutAfterEdit.value) {
    // 如果开了自动布局，等待布局完成后再保存历史（只记录布局后的状态）
    nextTick(() => {
      autoLayout(undefined, () => {
        // 布局完成后保存历史
        saveHistory()
      })
    })
  } else {
    // 如果没有开自动布局，立即保存历史
    saveHistory()
  }
}

// 断开连接（只断开边，不删除节点）
function disconnectEdges(nodeId: string) {
  // 只标记与该节点相关的边为断开，不标记节点
  const allEdgesData = getAllEdges()
  allEdgesData.forEach(edge => {
    if (edge.source === nodeId || edge.target === nodeId) {
      const edgeKey = `${edge.source}-${edge.target}`
      disconnectedEdgesSet.value.add(edgeKey)
      
      // 确保在临时边中标记为红色
      const existingTempEdge = tempEdges.value.find(te => 
        `${te.source}-${te.target}` === edgeKey
      )
      if (!existingTempEdge) {
        // 如果不在临时边中，添加并设置为红色
        const disconnectedEdge: GraphEdge = {
          ...edge,
          color: 'red'
        }
        tempEdges.value.push(disconnectedEdge)
      } else {
        // 如果在临时边中，更新颜色为红色
        existingTempEdge.color = 'red'
      }
    }
  })
  
  // 标记有更改
  isChange.value = true
  
  // 标记为断开后，根据设置决定是否自动布局
  if (autoLayoutAfterEdit.value) {
    // 如果开了自动布局，等待布局完成后再保存历史（只记录布局后的状态）
    nextTick(() => {
      autoLayout(undefined, () => {
        // 布局完成后保存历史
        saveHistory()
      })
    })
  } else {
    // 如果没有开自动布局，立即保存历史
    saveHistory()
  }
}

// 更新边的颜色
function updateEdgeColor(nodeId: string, color: 'green' | 'red' | null) {
  // 更新临时边中与该节点相关的边
  tempEdges.value.forEach(edge => {
    if (edge.source === nodeId || edge.target === nodeId) {
      edge.color = color || 'default'
    }
  })
  
  // 检查props中的边，如果不在临时边中，添加到临时边并设置颜色
  props.edges.forEach(edge => {
    if (edge.source === nodeId || edge.target === nodeId) {
      const existingTempEdge = tempEdges.value.find(te => 
        te.source === edge.source && te.target === edge.target
      )
      if (!existingTempEdge) {
        const tempEdge: GraphEdge = { ...edge, color: color || 'default' }
        tempEdges.value.push(tempEdge)
      }
    }
  })
}

// 获取所有边（包括临时边和原始边）
function getAllEdges(): GraphEdge[] {
  const edgeMap = new Map<string, GraphEdge>()
  
  // 先添加原始边
  props.edges.forEach(edge => {
    const key = `${edge.source}-${edge.target}`
    edgeMap.set(key, { ...edge })
  })
  
  // 用临时边覆盖（临时边包含颜色信息）
  tempEdges.value.forEach(tempEdge => {
    const key = `${tempEdge.source}-${tempEdge.target}`
    edgeMap.set(key, { ...tempEdge })
  })
  
  return Array.from(edgeMap.values())
}

// 鼠标释放（结束拖拽）
function handleMouseUp(event?: MouseEvent) {
  // 清除所有定时器
  if (hoverTimer.value) {
    clearTimeout(hoverTimer.value)
    hoverTimer.value = null
  }
  if (disconnectTimer.value) {
    clearTimeout(disconnectTimer.value)
    disconnectTimer.value = null
  }
  if (edgeColorChangeTimer.value) {
    clearTimeout(edgeColorChangeTimer.value)
    edgeColorChangeTimer.value = null
  }
  
  hoveredNodeId.value = null
  
  // 清除准备连接状态（连接已经在接触时建立了）
  hoveredForConnection.value = null
  
  const wasDragging = isDraggingNode.value
  
  if (isDraggingNode.value && draggingNode.value) {
    const node = editableNodes.value.find(n => n.id === draggingNode.value!.id)
    
    // 如果有待连接状态（移开后显示的虚线），松手后建立连接
    if (pendingConnection.value) {
      createConnection(pendingConnection.value.source, pendingConnection.value.target)
      pendingConnection.value = null
      hasCreatedNewConnection.value = true
    }
    
    // 如果没有创建新连接且没有待连接，恢复节点位置（不允许随意布局）
    if (!hasCreatedNewConnection.value && !pendingConnection.value && node) {
      node.positionX = dragNodeStartPositionX.value
      node.positionY = dragNodeStartPositionY.value
      
      // 如果边已经被断开（标记为红色），保持断开状态，不清除
      // 只有未断开的边才需要清除红色标记
      const connectedEdges = getAllEdges().filter(edge => 
        (edge.source === draggingNode.value!.id || edge.target === draggingNode.value!.id)
      )
      connectedEdges.forEach(edge => {
        const edgeKey = `${edge.source}-${edge.target}`
        // 如果边不在断开集合中，才清除红色标记
        if (!disconnectedEdgesSet.value.has(edgeKey)) {
          const tempEdge = tempEdges.value.find(te => 
            `${te.source}-${te.target}` === edgeKey
          )
          if (tempEdge && tempEdge.color === 'red') {
            // 移除红色标记（但不断开）
            const index = tempEdges.value.indexOf(tempEdge)
            if (index > -1) {
              tempEdges.value.splice(index, 1)
            }
          }
        }
      })
    } else {
      // 如果创建了新连接或断开了边
      if (hasCreatedNewConnection.value || disconnectedEdgesSet.value.size > 0) {
        // 标记有更改
        isChange.value = true
        
        // 如果开了自动布局，等待布局完成后再保存历史（只记录布局后的状态）
        if (autoLayoutAfterEdit.value) {
          nextTick(() => {
            autoLayout(undefined, () => {
              // 布局完成后保存历史
              saveHistory()
            })
          })
        } else {
          // 如果没有开自动布局，立即保存历史
          saveHistory()
        }
      }
      
      // 如果创建了新连接，通知父组件节点位置已更新
      if (hasCreatedNewConnection.value && node) {
        emit('node-drag', node, {
          positionX: node.positionX!,
          positionY: node.positionY!
        })
      }
    }
    
    // 触发全局更改检测
    nextTick(() => {
      // 不再使用checkGlobalChanges，改用isChange标记
    })
  }
  
  isDraggingCanvas.value = false
  
  // 如果正在拖拽节点，清除拖拽状态和标记
  if (isDraggingNode.value && draggingNode.value) {
    // 清除双击标记
    delete (draggingNode.value as any).__doubleClicked
    delete (draggingNode.value as any).__mouseDownX
    delete (draggingNode.value as any).__mouseDownY
  }
  
  isDraggingNode.value = false
  draggingNode.value = null
  hasCreatedNewConnection.value = false
  
  // 清除拖拽定时器
  if (dragStartTimer) {
    clearTimeout(dragStartTimer)
    dragStartTimer = null
  }
}

// 节点鼠标按下（开始拖拽节点）
function handleNodeMouseDown(node: GraphNode, event: MouseEvent) {
  event.preventDefault() // 阻止默认行为，防止选中文字
  event.stopPropagation()
  
  // 初始化可编辑节点数组（如果还没有）
  if (editableNodes.value.length === 0) {
    editableNodes.value = props.nodes.map(n => ({ ...n }))
  }
  
  // 记录鼠标按下位置，用于判断是否真的拖动了
  ;(node as any).__mouseDownX = event.clientX
  ;(node as any).__mouseDownY = event.clientY
  
  // 清除之前的定时器和标记
  if (dragStartTimer) {
    clearTimeout(dragStartTimer)
    dragStartTimer = null
  }
  delete (node as any).__doubleClicked
  
  // 设置拖拽节点（但不立即设置 isDraggingNode，等 mousemove 时真正移动了再设置）
  draggingNode.value = node
  
  // 不立即设置拖拽状态，只有在 mousemove 时真正移动了才设置
  // 这样可以让单击事件正常触发
}

// 节点单击（显示编辑框）
function handleNodeClick(node: GraphNode, event?: MouseEvent) {
  if (event) {
    event.preventDefault()
    event.stopPropagation()
  }
  
  // 检查是否真的发生了拖拽（移动距离超过5px）
  const mouseDownX = (node as any).__mouseDownX
  const mouseDownY = (node as any).__mouseDownY
  let hasMoved = false
  
  if (mouseDownX !== undefined && mouseDownY !== undefined && event) {
    const moveDistance = Math.sqrt(
      Math.pow(event.clientX - mouseDownX, 2) + 
      Math.pow(event.clientY - mouseDownY, 2)
    )
    hasMoved = moveDistance > 5
  }
  
  // 如果正在拖拽或真的移动了，不处理单击事件
  if (isDraggingNode.value || hasMoved) {
    return
  }
  
  // 清除拖拽定时器，防止触发拖拽
  if (dragStartTimer) {
    clearTimeout(dragStartTimer)
    dragStartTimer = null
  }
  
  // 如果拖拽定时器已经设置了 isDraggingNode，需要重置
  if (isDraggingNode.value && draggingNode.value && draggingNode.value.id === node.id) {
    isDraggingNode.value = false
    draggingNode.value = null
  }
  
  // 标记已单击，防止 mousedown 触发拖拽
  ;(node as any).__doubleClicked = true
  
  // 显示编辑框
  selectedNodeId.value = node.id
  selectedNode.value = node
  
  // 初始化编辑数据
  const nodeInEditable = editableNodes.value.find(n => n.id === node.id) || node
  
  // 获取所有连接的节点ID（双向：既作为source也作为target），排除断开的边
  const connectedNodeIds = new Set<string>()
  
  // 从原始边中获取（作为target的边，source是连接的节点）
  props.edges.forEach(edge => {
    if (edge.target === node.id) {
      const edgeKey = `${edge.source}-${edge.target}`
      // 排除断开的边
      if (!disconnectedEdgesSet.value.has(edgeKey)) {
        connectedNodeIds.add(edge.source)
      }
    }
    // 作为source的边，target是连接的节点
    if (edge.source === node.id) {
      const edgeKey = `${edge.source}-${edge.target}`
      // 排除断开的边
      if (!disconnectedEdgesSet.value.has(edgeKey)) {
        connectedNodeIds.add(edge.target)
      }
    }
  })
  
  // 从临时边中获取（排除红色和断开的边）
  tempEdges.value.forEach(edge => {
    if (edge.color === 'red') return
    
    const edgeKey = `${edge.source}-${edge.target}`
    if (disconnectedEdgesSet.value.has(edgeKey)) return
    
    if (edge.target === node.id) {
      connectedNodeIds.add(edge.source)
    }
    if (edge.source === node.id) {
      connectedNodeIds.add(edge.target)
    }
  })
  
  const parentIds = Array.from(connectedNodeIds)
  
  editingNode.value = {
    id: nodeInEditable.id,
    title: nodeInEditable.title,
    description: nodeInEditable.description || '',
    parentIds: [...parentIds],
    resources: nodeInEditable.resources || [],
    tasks:nodeInEditable.tasks || []
  }
  
  // 保存原始数据快照
  originalNodeData.value = {
    title: nodeInEditable.title,
    description: nodeInEditable.description || '',
    parentIds: [...parentIds]
  }
  
  // 保存当前节点和边的快照
  saveSnapshot()
  
  hasChanges.value = false
  
  // 不再自动居中节点，保持原样
  
  emit('node-click', node)
}

// 保存快照
function saveSnapshot() {
  originalNodesSnapshot.value = JSON.parse(JSON.stringify(editableNodes.value.length > 0 ? editableNodes.value : props.nodes))
  originalEdgesSnapshot.value = JSON.parse(JSON.stringify(props.edges))
}

// 重置快照（保存成功后调用）
// 注意：不清除历史记录（撤回功能应该继续可用）
// 保存操作本身也会被记录到历史中（在handleSave中调用saveHistory）
// 历史记录会保留最近的10个操作（包括保存操作），不会因为保存而清空
function resetSnapshot() {
  // 更新快照为当前状态（保存后的状态）
  saveSnapshot()
  // 保存成功后，清除更改标记
  isChange.value = false
  showUnsavedNotice.value = true // 重置为true，下次有变化时再显示
  // 注意：历史记录（historyStack）不会被清空，用户可以继续撤回之前的操作
}

// 保存历史状态（带防抖，避免频繁保存）
function saveHistory(immediate: boolean = false) {
  // 清除之前的定时器
  if (historySaveTimer.value) {
    clearTimeout(historySaveTimer.value)
    historySaveTimer.value = null
  }
  
  const doSave = () => {
    const currentState: HistoryState = {
      nodes: JSON.parse(JSON.stringify(editableNodes.value.length > 0 ? editableNodes.value : props.nodes)),
      edges: JSON.parse(JSON.stringify(props.edges)),
      tempEdges: JSON.parse(JSON.stringify(tempEdges.value)),
      disconnectedEdgesSet: new Set(disconnectedEdgesSet.value),
      disconnectedNodes: new Set(disconnectedNodes.value)
    }
    
    // 如果当前不在历史栈的末尾，删除后面的历史
    if (historyIndex.value < historyStack.value.length - 1) {
      historyStack.value = historyStack.value.slice(0, historyIndex.value + 1)
    }
    
    // 添加新状态
    historyStack.value.push(currentState)
    historyIndex.value = historyStack.value.length - 1
    
    // 限制历史记录数量（保留最近的MAX_HISTORY_STEPS个，即10个操作）
    // 注意：保存操作也会被记录到历史中，所以即使保存了，历史记录也不会清空
    // 用户可以在保存后继续撤回之前的操作（最多10个操作）
    if (historyStack.value.length > MAX_HISTORY_STEPS) {
      // 删除最旧的历史记录（保持最多10个操作）
      historyStack.value.shift()
      historyIndex.value = historyStack.value.length - 1
    }
  }
  
  if (immediate) {
    doSave()
  } else {
    // 使用防抖，500ms后保存
    historySaveTimer.value = window.setTimeout(doSave, 500)
  }
}

// 撤回
const canUndo = computed(() => historyIndex.value > 0)
function undo() {
  if (!canUndo.value) return
  
  historyIndex.value--
  const state = historyStack.value[historyIndex.value]
  restoreHistoryState(state)
}

// 重做
const canRedo = computed(() => historyIndex.value < historyStack.value.length - 1)
function redo() {
  if (!canRedo.value) return
  
  historyIndex.value++
  const state = historyStack.value[historyIndex.value]
  restoreHistoryState(state)
}

// 恢复历史状态
function restoreHistoryState(state: HistoryState) {
  editableNodes.value = JSON.parse(JSON.stringify(state.nodes))
  tempEdges.value = JSON.parse(JSON.stringify(state.tempEdges))
  disconnectedEdgesSet.value = new Set(state.disconnectedEdgesSet)
  disconnectedNodes.value = new Set(state.disconnectedNodes)
  
  // 如果当前选中的节点被删除，清除选中状态
  if (selectedNodeId.value && disconnectedNodes.value.has(selectedNodeId.value)) {
    selectedNodeId.value = null
    selectedNode.value = null
    editingNode.value = null
    originalNodeData.value = null
    hasChanges.value = false
  }
  
  // 标记有更改
  isChange.value = true
}

// 检测全局更改（所有节点和边的变化）
function checkGlobalChanges(): boolean {
  // 检查节点变化
  const currentNodes = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  const originalNodes = originalNodesSnapshot.value
  
  // 节点数量变化
  if (currentNodes.length !== originalNodes.length) {
    return true
  }
  
  // 检查每个节点的变化（位置、标题、描述）
  for (const currentNode of currentNodes) {
    const originalNode = originalNodes.find(n => n.id === currentNode.id)
    if (!originalNode) {
      return true // 新节点
    }
    
    // 检查位置变化（允许小的误差）
    const posXChanged = Math.abs((currentNode.positionX ?? 0) - (originalNode.positionX ?? 0)) > 0.1
    const posYChanged = Math.abs((currentNode.positionY ?? 0) - (originalNode.positionY ?? 0)) > 0.1
    const titleChanged = currentNode.title !== originalNode.title
    const descChanged = (currentNode.description || '') !== (originalNode.description || '')
    
    if (posXChanged || posYChanged || titleChanged || descChanged) {
      return true
    }
  }
  
  // 检查边的变化
  const currentEdges = getAllEdges()
  const originalEdges = originalEdgesSnapshot.value
  
  // 边数量变化
  if (currentEdges.length !== originalEdges.length) {
    return true
  }
  
  // 检查每条边
  const currentEdgesSet = new Set(currentEdges.map(e => `${e.source}-${e.target}`))
  const originalEdgesSet = new Set(originalEdges.map(e => `${e.source}-${e.target}`))
  
  if (currentEdgesSet.size !== originalEdgesSet.size) {
    return true
  }
  
  for (const edgeKey of currentEdgesSet) {
    if (!originalEdgesSet.has(edgeKey)) {
      return true // 新边
    }
  }
  
  for (const edgeKey of originalEdgesSet) {
    if (!currentEdgesSet.has(edgeKey)) {
      return true // 删除的边
    }
  }
  
  return false
}

// 使节点居中
function centerNode(node: GraphNode) {
  const nodeX = node.positionX ?? 0
  const nodeY = node.positionY ?? 0
  
  // 获取SVG的中心点（在SVG坐标系中）
  const svgCenterX = svgWidth.value / 2
  const svgCenterY = svgHeight.value / 2
  
  // 计算需要平移的距离，使节点位于画布中心
  // viewBox的计算公式：x = centerX - scaledWidth/2 + panX
  // 要让节点在viewBox中心，需要：nodeX = centerX + panX
  // 所以：panX = nodeX - centerX
  panX.value = nodeX - svgCenterX
  panY.value = nodeY - svgCenterY
  
  console.log('节点居中:', {
    nodeX,
    nodeY,
    svgCenterX,
    svgCenterY,
    panX: panX.value,
    panY: panY.value,
    zoomLevel: zoomLevel.value
  })
}

// 关闭编辑面板
function closeEditPanel() {
  // 直接关闭编辑框，不管有没有保存（双击布局时也会调用）
  selectedNodeId.value = null
  selectedNode.value = null
  editingNode.value = null
  originalNodeData.value = null
  hasChanges.value = false
}

// 双击画布关闭编辑框
function handleCanvasDoubleClick(event: MouseEvent) {
  // 确保双击的是画布空白区域，而不是节点或其他元素
  const target = event.target as HTMLElement
  // 如果双击的是节点、文本或其他交互元素，不关闭编辑框
  if (target && (
    target.classList.contains('node-circle') ||
    target.classList.contains('node-text') ||
    target.classList.contains('node-group') ||
    target.tagName === 'circle' ||
    target.tagName === 'text' ||
    target.tagName === 'tspan'
  )) {
    return
  }
  
  // 双击画布空白区域时关闭编辑框
  closeEditPanel()
}

// 标记有变更（局部更改检测，用于编辑面板）
function markChanged() {
  if (!editingNode.value || !originalNodeData.value) return
  
  // 检查是否有变更
  const titleChanged = editingNode.value.title !== originalNodeData.value.title
  const descChanged = editingNode.value.description !== originalNodeData.value.description
  const parentsChanged = JSON.stringify(editingNode.value.parentIds.sort()) !== 
    JSON.stringify(originalNodeData.value.parentIds.sort())
  
  // 检查节点位置是否有变更
  const nodePositionChanged = checkNodePositionChanged()
  
  // 检查边是否有变更
  const edgesChanged = checkEdgesChanged()
  
  hasChanges.value = titleChanged || descChanged || parentsChanged || nodePositionChanged || edgesChanged
  
  // 如果有变更，更新本地数据
  if (hasChanges.value) {
    updateLocalData()
  }
  
  // 标记有更改
  isChange.value = true
}

// 检查节点位置是否有变更
function checkNodePositionChanged(): boolean {
  if (originalNodesSnapshot.value.length !== editableNodes.value.length) return true
  
  for (let i = 0; i < editableNodes.value.length; i++) {
    const current = editableNodes.value[i]
    const original = originalNodesSnapshot.value.find(n => n.id === current.id)
    
    if (!original) return true
    
    const posChanged = 
      Math.abs((current.positionX ?? 0) - (original.positionX ?? 0)) > 0.1 ||
      Math.abs((current.positionY ?? 0) - (original.positionY ?? 0)) > 0.1
    
    if (posChanged) return true
  }
  
  return false
}

// 检查边是否有变更
function checkEdgesChanged(): boolean {
  if (originalEdgesSnapshot.value.length !== props.edges.length) return true
  
  const originalEdgesSet = new Set(
    originalEdgesSnapshot.value.map(e => `${e.source}-${e.target}`)
  )
  const currentEdgesSet = new Set(
    props.edges.map(e => `${e.source}-${e.target}`)
  )
  
  if (originalEdgesSet.size !== currentEdgesSet.size) return true
  
  for (const edge of originalEdgesSet) {
    if (!currentEdgesSet.has(edge)) return true
  }
  
  return false
}

// 更新本地数据（同步到画布和节点、边数组）
function updateLocalData() {
  if (!editingNode.value) return
  
  // 更新节点信息（同步到画布）
  const node = editableNodes.value.find(n => n.id === editingNode.value!.id)
  if (node) {
    node.title = editingNode.value.title
    node.description = editingNode.value.description
  }
  
  // 更新边的数组（根据父节点关系变化）
  updateEdgesFromParentIds(editingNode.value.id, editingNode.value.parentIds)
}

// 根据关联节点ID更新边的数组（双向关联）
function updateEdgesFromParentIds(nodeId: string, connectedNodeIds: string[]) {
  // 获取当前该节点的所有连接节点（双向：既作为source也作为target，排除断开的边）
  const currentConnectedNodeIds = new Set<string>()
  
  // 从原始边中获取（排除断开的边）
  props.edges.forEach(edge => {
    const edgeKey = `${edge.source}-${edge.target}`
    if (disconnectedEdgesSet.value.has(edgeKey)) return
    
    if (edge.target === nodeId) {
      currentConnectedNodeIds.add(edge.source)
    }
    if (edge.source === nodeId) {
      currentConnectedNodeIds.add(edge.target)
    }
  })
  
  // 从临时边中获取（排除红色标记的和断开的边）
  tempEdges.value.forEach(edge => {
    if (edge.color === 'red') return
    
    const edgeKey = `${edge.source}-${edge.target}`
    if (disconnectedEdgesSet.value.has(edgeKey)) return
    
    if (edge.target === nodeId) {
      currentConnectedNodeIds.add(edge.source)
    }
    if (edge.source === nodeId) {
      currentConnectedNodeIds.add(edge.target)
    }
  })
  
  // 找出需要删除的边（在currentConnectedNodeIds中但不在connectedNodeIds中）
  currentConnectedNodeIds.forEach(connectedNodeId => {
    if (!connectedNodeIds.includes(connectedNodeId)) {
      // 标记这条边为红色（删除），需要检查两个方向
      const edgeKey1 = `${connectedNodeId}-${nodeId}`
      const edgeKey2 = `${nodeId}-${connectedNodeId}`
      
      // 检查第一个方向
      let tempEdge = tempEdges.value.find(te => 
        `${te.source}-${te.target}` === edgeKey1
      )
      
      if (!tempEdge) {
        // 检查第二个方向
        tempEdge = tempEdges.value.find(te => 
          `${te.source}-${te.target}` === edgeKey2
        )
      }
      
      if (!tempEdge) {
        // 如果不在临时边中，添加并设置为红色（使用标准方向：connectedNodeId -> nodeId）
        tempEdge = {
          source: connectedNodeId,
          target: nodeId,
          relationship: 'subtopic',
          color: 'red'
        }
        tempEdges.value.push(tempEdge)
      } else {
        // 如果在临时边中，更新颜色为红色
        tempEdge.color = 'red'
      }
    }
  })
  
  // 找出需要添加的边（在connectedNodeIds中但不在currentConnectedNodeIds中）
  connectedNodeIds.forEach(connectedNodeId => {
    if (!currentConnectedNodeIds.has(connectedNodeId)) {
      // 创建新边（绿色标记），使用标准方向：connectedNodeId -> nodeId
      const edgeKey = `${connectedNodeId}-${nodeId}`
      let tempEdge = tempEdges.value.find(te => 
        `${te.source}-${te.target}` === edgeKey
      )
      
      // 也检查反向
      if (!tempEdge) {
        tempEdge = tempEdges.value.find(te => 
          `${te.source}-${te.target}` === `${nodeId}-${connectedNodeId}`
        )
      }
      
      if (!tempEdge) {
        // 如果不在临时边中，添加并设置为绿色
        tempEdge = {
          source: connectedNodeId,
          target: nodeId,
          relationship: 'subtopic',
          color: 'green'
        }
        tempEdges.value.push(tempEdge)
      } else {
        // 如果在临时边中，更新颜色为绿色
        tempEdge.color = 'green'
      }
    }
  })
  
  // 关系改变后，根据设置决定是否自动布局
  if (autoLayoutAfterEdit.value) {
    nextTick(() => {
      autoLayout()
      // 布局后更新快照
      setTimeout(() => {
        nextTick(() => {
          saveSnapshot()
          // 不再使用checkGlobalChanges，改用isChange标记
          // 保存历史状态
          saveHistory()
        })
      }, 150)
    })
  } else {
    // 不自动布局，只更新快照和保存历史
    nextTick(() => {
      saveSnapshot()
      // 不再使用checkGlobalChanges，改用isChange标记
      saveHistory()
    })
  }
}

// 处理标题变化（实时同步到画布）
function handleTitleChange() {
  if (!editingNode.value) return
  
  // 立即更新画布上的节点标题
  const node = editableNodes.value.find(n => n.id === editingNode.value!.id)
  if (node) {
    node.title = editingNode.value.title
  }
  
  // 触发更改检测
  markChanged()
  // 标记有更改
  isChange.value = true
  // 保存历史状态（防抖）
  saveHistory()
}

// 处理描述变化（实时同步到节点数组）
function handleDescriptionChange() {
  if (!editingNode.value) return
  
  // 立即更新节点数组中的描述
  const node = editableNodes.value.find(n => n.id === editingNode.value!.id)
  if (node) {
    node.description = editingNode.value.description
  }
  
  // 触发更改检测
  markChanged()
  // 标记有更改
  isChange.value = true
  // 保存历史状态（防抖）
  saveHistory()
}

// 关联关系由 AI 自动分析，已移除手动添加/删除功能
// 如需修改关联关系，请使用"更新"功能重新触发 AI 分析

// 创建新节点
function handleCreateNode() {
  if (!newNodeTitle.value.trim()) {
    ElMessage.warning('请输入知识点名称')
    return
  }
  
  // 初始化可编辑节点数组（如果还没有）
  if (editableNodes.value.length === 0) {
    editableNodes.value = props.nodes.map(n => ({ ...n }))
  }
  
  // 生成新节点虚拟ID（格式：v_1, v_2, ...）
  const newNodeId = generateVirtualId()
  
  // 计算新节点的位置（画布中心）
  const centerX = svgWidth.value / 2
  const centerY = svgHeight.value / 2
  
  // 创建新节点
  const newNode: GraphNode = {
    id: newNodeId,
    title: newNodeTitle.value.trim(),
    description: newNodeDescription.value.trim() || '',
    type: 'knowledge',
    courseId: (props as any).courseId || 0,
    positionX: centerX,
    positionY: centerY,
    resources: []
  }
  
  // 确保原始快照已保存（在添加节点之前保存，这样新节点就不在快照中）
  // 这是关键：必须在添加新节点之前保存快照，这样checkGlobalChanges才能检测到新节点
  if (originalNodesSnapshot.value.length === 0) {
    saveSnapshot() // 保存当前状态作为原始快照（此时还没有新节点）
  }
  
  // 添加到可编辑节点数组（新节点使用虚拟ID：v_1, v_2等）
  // 这个新节点会被包含在handleSave时的nodesToSave中，发送到后端
  editableNodes.value.push(newNode)
  
  // 保存历史状态（允许撤回）- 在添加节点后立即保存
  saveHistory(true) // 立即保存历史，不防抖
  
  // 清空表单
  newNodeTitle.value = ''
  newNodeDescription.value = ''
  showCreateNodeDialog.value = false
  
  // 标记有更改
  isChange.value = true
  
  // 自动布局
  autoLayout()
  
  // 等待布局完成后，选中新创建的节点并显示编辑框
  // 使用 setTimeout 等待布局完成（cola.js 布局是异步的）
  setTimeout(() => {
    nextTick(() => {
      const createdNode = editableNodes.value.find(n => n.id === newNodeId)
      if (createdNode) {
        // 模拟单击节点，显示编辑框
        handleNodeClick(createdNode)
      }
    })
  }, 600) // 等待600ms让布局完成
  
  ElMessage.success('节点创建成功')
}

// 删除节点
function handleDeleteNode() {
  if (!editingNode.value) return
  
  ElMessageBox.confirm(
    '确定要删除这个节点吗？删除后该节点的所有关联关系也会被删除。',
    '确认删除',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    const nodeId = editingNode.value!.id
    
    // 将节点添加到断开集合（根据设置模式显示）
    disconnectedNodes.value.add(nodeId)
    
    // 删除与该节点相关的所有边
    const allEdgesData = getAllEdges()
    allEdgesData.forEach(edge => {
      if (edge.source === nodeId || edge.target === nodeId) {
        const edgeKey = `${edge.source}-${edge.target}`
        disconnectedEdgesSet.value.add(edgeKey)
        
        // 确保在临时边中标记为红色
        const existingTempEdge = tempEdges.value.find(te => 
          `${te.source}-${te.target}` === edgeKey
        )
        if (!existingTempEdge) {
          const disconnectedEdge: GraphEdge = {
            ...edge,
            color: 'red'
          }
          tempEdges.value.push(disconnectedEdge)
        } else {
          existingTempEdge.color = 'red'
        }
      }
    })
    
    // 关闭编辑面板
    selectedNodeId.value = null
    selectedNode.value = null
    editingNode.value = null
    originalNodeData.value = null
    hasChanges.value = false
    
    // 标记有更改
    isChange.value = true
    // 保存历史状态
    saveHistory()
    
    ElMessage.success('节点已删除')
  }).catch(() => {
    // 用户取消删除
  })
}

// 已移除手动选择关联节点功能，关联关系由 AI 自动分析

// 获取节点标题
function getNodeTitle(nodeId: string): string {
  const node = props.nodes.find(n => n.id === nodeId)
  return node?.title || nodeId
}

// 保存
function handleSave() {
  // 保存按钮常亮，但如果没有变化，提示用户
  if (!isChange.value) {
    ElMessage.info('当前没有未保存的更改')
    return
  }
  
  // 获取当前所有节点（优先使用可编辑节点）
  const currentNodes = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  
  // 构建要保存的节点数据（符合API格式：只包含id, title, description, positionX, positionY）
  // 排除被删除的节点（在 disconnectedNodes 中的节点）
  // 新节点使用虚拟ID（v_1, v_2等），已存在的节点使用真实ID
  const nodesToSave = currentNodes
    .filter(node => !disconnectedNodes.value.has(node.id))
    .map(node => ({
      id: node.id, // 虚拟ID（v_1等）或真实ID（knowledge_xxx）
      title: node.title,
      description: node.description || null,
      positionX: node.positionX ?? 0,
      positionY: node.positionY ?? 0
    }))
  
  // 构建边数据（只包含未被删除的边）
  const edgesToSave: GraphEdge[] = []
  
  // 获取所有边（包括临时边）
  const allEdgesData = getAllEdges()
  
  // 获取所有存在的节点ID（用于过滤连接已删除节点的边）
  const existingNodeIds = new Set(nodesToSave.map(n => n.id))
  
  // 收集被断开的边（红色标记的或在 disconnectedEdgesSet 中的，表示要删除）
  const disconnectedEdges = new Set<string>()
  
  // 从 disconnectedEdgesSet 中获取断开的边
  disconnectedEdgesSet.value.forEach(edgeKey => {
    disconnectedEdges.add(edgeKey)
  })
  
  // 从临时边中获取红色标记的边
  tempEdges.value.forEach(tempEdge => {
    if (tempEdge.color === 'red') {
      // 红色表示要删除，记录边的key
      const key = `${tempEdge.source}-${tempEdge.target}`
      disconnectedEdges.add(key)
    }
  })
  
  // 处理所有边（排除被删除的边和连接已删除节点的边）
  allEdgesData.forEach(edge => {
    const edgeKey = `${edge.source}-${edge.target}`
    
    // 跳过被标记为删除的边（红色或在 disconnectedEdgesSet 中）
    if (disconnectedEdges.has(edgeKey) || edge.color === 'red' || disconnectedEdgesSet.value.has(edgeKey)) {
      return
    }
    
    // 只保存连接存在的节点的边（如果节点被删除了，相关的边也不应该保存）
    if (existingNodeIds.has(edge.source) && existingNodeIds.has(edge.target)) {
      edgesToSave.push({
        source: edge.source,
        target: edge.target,
        relationship: edge.relationship || 'subtopic'
      })
    }
  })
  
  // 去重边
  const uniqueEdges = Array.from(
    new Map(edgesToSave.map(e => [`${e.source}-${e.target}`, e])).values()
  )
  
  // 保存当前状态到历史记录（保存操作也要记录）
  saveHistory(true)
  
  // 通过emit发送给父组件
  emit('save', {
    nodes: nodesToSave,
    edges: uniqueEdges
  })
  
  // 注意：不在这里更新快照和isChange
  // 等待父组件保存成功后再调用resetSnapshot更新快照
  // resetSnapshot会设置isChange=false
}

// 更新SVG尺寸
function updateSvgSize() {
  if (canvasWrapper.value) {
    const rect = canvasWrapper.value.getBoundingClientRect()
    svgWidth.value = rect.width
    svgHeight.value = rect.height
  }
}

// 监听窗口大小变化
// 监听设置变化并保存
watch([deleteMode, autoLayoutAfterEdit, newEdgeUseCustomColor, newEdgeColor, disconnectedEdgeColor, showUnsavedNoticeInSettings], () => {
  saveSettings()
}, { deep: true })

onMounted(async () => {
  // 加载设置
  loadSettings()
  
  await nextTick()
  updateSvgSize()
  window.addEventListener('resize', updateSvgSize)
})

// 使用 cola.js 进行自动布局（支持多种布局类型）
function autoLayout(layoutType?: LayoutType, onComplete?: () => void) {
  // 使用可编辑节点数组（如果存在），否则使用 props.nodes
  const nodesToLayout = editableNodes.value.length > 0 ? editableNodes.value : props.nodes
  if (nodesToLayout.length === 0) {
    if (onComplete) onComplete()
    return
  }
  if (isLayouting.value) {
    if (onComplete) onComplete()
    return // 防止重复布局
  }
  
  isLayouting.value = true
  
  const nodes = nodesToLayout.map(n => ({ ...n }))
  const edges = props.edges
  const type = layoutType || currentLayoutType.value
  
  // 计算中心点
  const centerX = svgWidth.value / 2
  const centerY = svgHeight.value / 2
  
  // 节点直径
  const nodeDiameter = nodeRadius * 2
  const edgeSpacing = nodeDiameter * 1.2
  const minNodeDistance = nodeDiameter + edgeSpacing
  
  // 根据布局类型初始化节点位置
  switch (type) {
    case 'circle':
      applyCircleLayout(nodes, centerX, centerY)
      break
    case 'hierarchical':
      applyHierarchicalLayout(nodes, edges, centerX, centerY)
      break
    case 'grid':
      applyGridLayout(nodes, centerX, centerY)
      break
    case 'force-directed':
    default:
      // 力导向布局使用随机初始位置
      nodes.forEach((node) => {
        if (!node.positionX || !node.positionY) {
          const angle = Math.random() * 2 * Math.PI
          const radius = Math.random() * 200
          node.positionX = centerX + radius * Math.cos(angle)
          node.positionY = centerY + radius * Math.sin(angle)
        }
      })
      break
  }
  
  // 使用 cola.js 进行力导向优化（异步执行，避免卡顿）
  requestAnimationFrame(() => {
    try {
      // 创建 cola.js 布局对象
      const layout = new cola.Layout()
        .avoidOverlaps(true)
        .handleDisconnected(true)
        .size([svgWidth.value, svgHeight.value])
      
      const padding = (minNodeDistance - nodeDiameter) / 2
      const effectiveNodeSize = nodeDiameter + padding * 2
      
      const colaNodes = nodes.map((node) => ({
        id: node.id,
        x: node.positionX ?? centerX,
        y: node.positionY ?? centerY,
        width: effectiveNodeSize,
        height: effectiveNodeSize,
        bounds: new cola.Rectangle(
          (node.positionX ?? centerX) - effectiveNodeSize / 2,
          (node.positionY ?? centerY) - effectiveNodeSize / 2,
          (node.positionX ?? centerX) + effectiveNodeSize / 2,
          (node.positionY ?? centerY) + effectiveNodeSize / 2
        )
      }))
      
      const colaLinks = edges.map(edge => {
        const sourceIndex = nodes.findIndex(n => n.id === edge.source)
        const targetIndex = nodes.findIndex(n => n.id === edge.target)
        if (sourceIndex >= 0 && targetIndex >= 0) {
          return {
            source: sourceIndex,
            target: targetIndex,
            length: minNodeDistance
          }
        }
        return null
      }).filter(link => link !== null) as Array<{ source: number, target: number, length: number }>
      
      layout.nodes(colaNodes)
      layout.links(colaLinks)
      
      // 减少迭代次数，使用异步更新避免卡顿
      layout.start(30, 0, 10, undefined, false, true) // 减少到30次迭代
      
      // 使用更长的延迟，确保布局计算完成后再更新UI，避免卡顿
      setTimeout(() => {
        colaNodes.forEach((colaNode, index) => {
          if (nodes[index] && colaNode.x !== undefined && colaNode.y !== undefined) {
            nodes[index].positionX = colaNode.x
            nodes[index].positionY = colaNode.y
          }
        })
        editableNodes.value = nodes
        isLayouting.value = false
        
        // 布局完成后执行回调（在下一个tick执行，确保UI更新完成）
        nextTick(() => {
          if (onComplete) {
            onComplete()
          }
        })
      }, 100) // 增加延迟到100ms，确保布局计算完成
    } catch (error) {
      console.error('布局计算错误:', error)
      isLayouting.value = false
    }
  })
}

// 圆形布局
function applyCircleLayout(nodes: GraphNode[], centerX: number, centerY: number) {
  const totalNodes = nodes.length
  const radius = Math.max(150, Math.sqrt(totalNodes) * nodeRadius * 2.5)
  
  nodes.forEach((node, index) => {
    const angle = (2 * Math.PI * index) / totalNodes
    node.positionX = centerX + radius * Math.cos(angle)
    node.positionY = centerY + radius * Math.sin(angle)
  })
}

// 层次布局
function applyHierarchicalLayout(nodes: GraphNode[], edges: GraphEdge[], centerX: number, centerY: number) {
  const hasIncomingEdge = new Set<string>()
  edges.forEach(edge => hasIncomingEdge.add(edge.target))
  
  const rootNodes = nodes.filter(node => !hasIncomingEdge.has(node.id))
  if (rootNodes.length === 0 && nodes.length > 0) {
    rootNodes.push(nodes[0])
  }
  
  const levels = new Map<string, number>()
  const visited = new Set<string>()
  
  function calculateLevel(nodeId: string, currentLevel: number) {
    if (visited.has(nodeId)) return
    visited.add(nodeId)
    levels.set(nodeId, currentLevel)
    edges.forEach(edge => {
      if (edge.source === nodeId) {
        calculateLevel(edge.target, currentLevel + 1)
      }
    })
  }
  
  rootNodes.forEach(root => calculateLevel(root.id, 0))
  nodes.forEach(node => {
    if (!levels.has(node.id)) levels.set(node.id, 0)
  })
  
  const nodesByLevel = new Map<number, GraphNode[]>()
  nodes.forEach(node => {
    const level = levels.get(node.id) || 0
    if (!nodesByLevel.has(level)) nodesByLevel.set(level, [])
    nodesByLevel.get(level)!.push(node)
  })
  
  const maxLevel = Math.max(...Array.from(nodesByLevel.keys()))
  const levelHeight = nodeRadius * 4
  const startY = centerY - (maxLevel * levelHeight) / 2
  
  nodesByLevel.forEach((levelNodes, level) => {
    const spacing = nodeRadius * 3
    const totalWidth = (levelNodes.length - 1) * spacing
    const startX = centerX - totalWidth / 2
    
    levelNodes.forEach((node, index) => {
      node.positionX = startX + index * spacing
      node.positionY = startY + level * levelHeight
    })
  })
}

// 网格布局
function applyGridLayout(nodes: GraphNode[], centerX: number, centerY: number) {
  const totalNodes = nodes.length
  const cols = Math.ceil(Math.sqrt(totalNodes))
  const rows = Math.ceil(totalNodes / cols)
  const spacing = nodeRadius * 3
  const totalWidth = (cols - 1) * spacing
  const totalHeight = (rows - 1) * spacing
  const startX = centerX - totalWidth / 2
  const startY = centerY - totalHeight / 2
  
  nodes.forEach((node, index) => {
    const col = index % cols
    const row = Math.floor(index / cols)
    node.positionX = startX + col * spacing
    node.positionY = startY + row * spacing
  })
}


// 处理布局切换（优化性能，避免卡顿）
function handleLayoutChange() {
  // 使用 setTimeout 延迟执行，确保下拉框关闭动画完成，避免卡顿
  setTimeout(() => {
    resetLayout()
  }, 100)
}

// 重置布局
function resetLayout() {
  if (isLayouting.value) return // 防止重复布局
  
  // 关闭编辑框（不管有没有保存）
  closeEditPanel()
  
  // 标记有更改（布局改变节点位置）
  isChange.value = true
  
  // 执行布局（异步执行，避免卡顿）
  // 布局完成后保存历史记录
  autoLayout(undefined, () => {
    // 布局完成后保存历史（只记录布局后的状态）
    saveHistory()
    
    // 将布局后的节点位置通过emit传递给父组件
    nextTick(() => {
      emit('layout-reset', editableNodes.value)
    })
  })
}

// 监听节点变化，同步到可编辑数组
watch(() => props.nodes, (newNodes) => {
  if (newNodes.length === 0) {
    editableNodes.value = []
    // 保存原始快照
    saveSnapshot()
    isChange.value = false
    return
  }
  
  // 如果可编辑数组为空或长度不匹配，重新初始化
  if (editableNodes.value.length === 0 || editableNodes.value.length !== newNodes.length) {
    editableNodes.value = newNodes.map(n => ({ ...n }))
    // 保存原始快照
    saveSnapshot()
    isChange.value = false
    // 自动执行布局（用户要求整个知识图谱是自动布局的）
    // 使用 cola.js 布局（避免边交叉）
    nextTick(() => {
      autoLayout()
      // 布局后再次保存快照
      nextTick(() => {
        saveSnapshot()
        isChange.value = false
        // 初始化历史记录
        saveHistory()
      })
    })
  } else {
    // 同步更新（但不覆盖用户拖拽的位置）
    newNodes.forEach((newNode, index) => {
      const editableNode = editableNodes.value[index]
      if (editableNode && editableNode.id === newNode.id) {
        // 只有当新节点的位置不是null时才更新（说明是外部更新的）
        if (newNode.positionX !== null && newNode.positionY !== null) {
          editableNode.positionX = newNode.positionX
          editableNode.positionY = newNode.positionY
        }
        // 更新其他属性
        editableNode.title = newNode.title
        editableNode.description = newNode.description
      }
    })
  }
}, { immediate: true, deep: true })

// 监听所有变化，更新全局更改状态（使用防抖避免频繁更新）
let changeCheckTimer: number | null = null
watch([editableNodes, () => props.edges, tempEdges], () => {
  // 清除之前的定时器
  if (changeCheckTimer) {
    clearTimeout(changeCheckTimer)
  }
  
  // 不再需要复杂的检测逻辑，isChange 已经在各个操作函数中直接设置
}, { deep: true })

// 监听节点拖拽和编辑变化
// 注意：只有当editingNode已经存在且真正发生变化时才标记isChange
// 点击节点时设置editingNode不应该触发isChange
watch([() => editingNode.value?.title, () => editingNode.value?.description, () => editingNode.value?.parentIds], (newValues, oldValues) => {
  if (!editingNode.value || !originalNodeData.value) return
  
  // 只有当原始数据存在时，才说明是真正的编辑操作（而不是初始化）
  // 检查是否真的有变化
  const titleChanged = editingNode.value.title !== originalNodeData.value.title
  const descChanged = editingNode.value.description !== originalNodeData.value.description
  const parentsChanged = JSON.stringify(editingNode.value.parentIds.sort()) !== 
    JSON.stringify(originalNodeData.value.parentIds.sort())
  
  // 只有当真正有变化时才标记isChange
  if (titleChanged || descChanged || parentsChanged) {
    markChanged()
    isChange.value = true
  }
}, { deep: true })
</script>

<style scoped lang="scss">
.knowledge-graph-canvas-container {
  width: 100%;
  height: 100%;
//  max-height: 100%;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
  overflow: hidden;
}

.zoom-controls {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px 20px;
  background: white;
  border-bottom: 1px solid #e4e7ed;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  position: relative;
}

.zoom-value {
  min-width: 50px;
  font-size: 14px;
  color: #606266;
}

.layout-loading {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: 10px;
  color: #409eff;
  font-size: 13px;
  
  .el-icon {
    font-size: 16px;
    animation: rotating 2s linear infinite;
  }
}

@keyframes rotating {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.canvas-wrapper {
  flex: 1;
  position: relative;
  overflow: hidden;
  cursor: grab;
  transition: width 0.3s ease;
  min-width: 0; /* 允许flex子元素缩小 */
  height: 100%;
  
  &:active {
    cursor: grabbing;
  }
  
  &.canvas-shrinked {
    width: calc(100% - 320px);
  }
}

.graph-svg {
  width: 100%;
  height: 100%;
  display: block;
}

.edges-layer {
  pointer-events: none;
}

.nodes-layer {
  pointer-events: all;
}

.node-group {
  cursor: grab;
  
  &:active {
    cursor: grabbing;
  }
}

.node-circle {
  transition: stroke 0.2s, stroke-width 0.2s;
  filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.1));
  
  &:hover {
    stroke-width: 3;
  }
  
  &.node-selected {
    stroke: #ffc107;
    stroke-width: 4;
    filter: drop-shadow(0 0 6px rgba(255, 193, 7, 0.5)) drop-shadow(0 2px 4px rgba(0, 0, 0, 0.15));
  }
}

.node-text {
  pointer-events: none;
  user-select: none;
  font-weight: 500;
}

.unsaved-notice {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 20px;
  background: #fff3cd;
  color: #856404;
  font-size: 14px;
  border-bottom: 1px solid #ffeaa7;
  user-select: none; /* 防止选中文字 */
}

.main-content-wrapper {
  display: flex;
  flex: 1;
  position: relative;
  overflow: hidden;
  min-height: 0; /* 允许flex子元素缩小 */
}


.edit-panel {
  width: 320px;
  height: 100%;
  background: white;
  border-left: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  box-shadow: -2px 0 8px rgba(0, 0, 0, 0.1);
  z-index: 10;
  overflow: hidden;
  min-width: 0; /* 允许flex子元素缩小 */
}

.edit-panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #e4e7ed;
  
  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: #303133;
  }
}

.edit-panel-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 16px;
  min-height: 0; /* 允许flex子元素缩小 */
}

.info-card {
  margin-bottom: 16px;
  
  :deep(.el-card__header) {
    font-weight: 600;
    color: #303133;
    font-size: 14px;
    padding: 12px 16px;
  }
  
  :deep(.el-card__body) {
    padding: 12px 16px;
  }
}

.form-item {
  margin-bottom: 12px;
  
  label {
    display: block;
    margin-bottom: 6px;
    font-size: 13px;
    color: #606266;
    font-weight: 500;
  }
  
  :deep(.el-input__inner),
  :deep(.el-textarea__inner) {
    font-size: 13px;
  }
}

.related-nodes {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.resources-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.tasks-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.resource-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
  
  .el-icon {
    font-size: 18px;
    color: #409eff;
  }
  
  span {
    flex: 1;
    font-size: 13px;
    color: #303133;
  }
  
  .el-tag {
    font-size: 12px;
  }
}
</style>


