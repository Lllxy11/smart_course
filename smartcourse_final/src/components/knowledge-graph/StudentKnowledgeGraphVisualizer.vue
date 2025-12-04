<template>
  <div class="student-graph-container" ref="graphContainer">
    <!-- 图例说明 -->
    <div class="graph-legend">
      <div class="legend-item">
        <div class="legend-color mastered"></div>
        <span>已掌握</span>
      </div>
      <div class="legend-item">
        <div class="legend-color learning"></div>
        <span>学习中</span>
      </div>
      <div class="legend-item">
        <div class="legend-color weak"></div>
        <span>薄弱点</span>
      </div>
    </div>

    <div v-if="loading" class="graph-loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>知识图谱加载中...</span>
    </div>

    <div v-else>
      <!-- 空状态提示 -->
      <div v-if="nodes.length === 0" class="empty-graph">
        <el-empty description="暂无知识点数据" />
      </div>
      <!-- 画布区域 -->
      <div v-else class="graph-canvas" ref="graphCanvas">
        <!-- 连接线使用SVG渲染 -->
        <svg class="edges-layer" ref="edgesSvg">
          <line
            v-for="(edge, index) in edges"
            :key="`edge-${edge.source}-${edge.target}-${index}`"
            :x1="getNodePosition(edge.source).x"
            :y1="getNodePosition(edge.source).y"
            :x2="getNodePosition(edge.target).x"
            :y2="getNodePosition(edge.target).y"
            stroke="#d0d7de"
            stroke-width="2"
            marker-end="url(#arrowhead)"
          />
          <!-- 箭头标记 -->
          <defs>
            <marker
              id="arrowhead"
              markerWidth="10"
              markerHeight="10"
              refX="9"
              refY="3"
              orient="auto"
            >
              <polygon points="0 0, 10 3, 0 6" fill="#d0d7de" />
            </marker>
          </defs>
        </svg>

        <!-- 节点 -->
        <div
          v-for="node in nodes"
          :key="node.id"
          class="graph-node"
          :class="[
            `status-${node.learningStatus}`,
            { selected: selectedNode?.id === node.id }
          ]"
          :style="{
            left: `${node.positionX}px`,
            top: `${node.positionY}px`,
          }"
          @click="selectNode(node)"
        >
          <div class="node-header">
            <el-tag 
              size="small" 
              :type="getStatusTagType(node.learningStatus)"
            >
              {{ getStatusText(node.learningStatus) }}
            </el-tag>
          </div>
          <div class="node-title">{{ node.title }}</div>
          <div v-if="node.description" class="node-description">
            {{ node.description }}
          </div>
          <div v-if="node.courseIds && node.courseIds.length > 0" class="course-info">
            <el-icon><Document /></el-icon>
            <span>关联{{ node.courseIds.length }}门课程</span>
          </div>
          <div v-if="node.resources?.length" class="resources-count">
            <el-icon><FolderOpened /></el-icon>
            <span>{{ node.resources.length }}个资源</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, nextTick } from 'vue'
import { FolderOpened, Loading, Document } from '@element-plus/icons-vue'

// 学习状态类型
export type LearningStatus = 'mastered' | 'learning' | 'weak'

interface StudentGraphNode {
  id: string
  title: string
  description: string
  type: string
  courseId?: number // 可选，支持全局图谱
  courseIds?: number[] // 支持一个知识点属于多个课程
  positionX: number
  positionY: number
  learningStatus: LearningStatus // 学习状态：已掌握、学习中、薄弱点
  resources: any[] | null
}

interface GraphEdge {
  source: string
  target: string
  relationship: string
}

const props = defineProps({
  nodes: {
    type: Array as () => StudentGraphNode[],
    required: true,
  },
  edges: {
    type: Array as () => GraphEdge[],
    required: true,
  },
  loading: Boolean,
})

const emit = defineEmits(['node-click'])

const graphContainer = ref<HTMLElement | null>(null)
const graphCanvas = ref<HTMLElement | null>(null)
const edgesSvg = ref<SVGElement | null>(null)
const selectedNode = ref<StudentGraphNode | null>(null)

function selectNode(node: StudentGraphNode) {
  selectedNode.value = node
  emit('node-click', node)
}

// 根据学习状态获取标签类型
function getStatusTagType(status: LearningStatus) {
  switch (status) {
    case 'mastered':
      return 'success'
    case 'learning':
      return 'warning'
    case 'weak':
      return 'danger'
    default:
      return 'info'
  }
}

// 根据学习状态获取文本
function getStatusText(status: LearningStatus) {
  switch (status) {
    case 'mastered':
      return '已掌握'
    case 'learning':
      return '学习中'
    case 'weak':
      return '薄弱点'
    default:
      return '未学习'
  }
}

// 获取节点位置（节点中心点）
function getNodePosition(nodeId: string) {
  const node = props.nodes.find((n) => n.id === nodeId)
  if (!node) {
    return { x: 0, y: 0 }
  }
  
  const x = node.positionX ?? 0
  const y = node.positionY ?? 0
  
  return { x, y }
}

// 确保 SVG 尺寸正确
onMounted(async () => {
  await nextTick()
  updateSvgSize()
  
  // 监听窗口大小变化
  window.addEventListener('resize', updateSvgSize)
  
  // 监听节点变化，更新 SVG 尺寸
  watch(() => props.nodes, () => {
    nextTick(() => {
      updateSvgSize()
    })
  }, { deep: true })
})

function updateSvgSize() {
  if (edgesSvg.value && graphCanvas.value) {
    const rect = graphCanvas.value.getBoundingClientRect()
    edgesSvg.value.setAttribute('width', String(rect.width))
    edgesSvg.value.setAttribute('height', String(rect.height))
    edgesSvg.value.setAttribute('viewBox', `0 0 ${rect.width} ${rect.height}`)
  }
}
</script>

<style scoped>
.student-graph-container {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background-color: #f9fafc;
  border-radius: 8px;
}

.graph-legend {
  position: absolute;
  top: 20px;
  right: 20px;
  display: flex;
  gap: 20px;
  background: white;
  padding: 12px 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  z-index: 100;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #606266;
}

.legend-color {
  width: 20px;
  height: 20px;
  border-radius: 4px;
  border: 2px solid rgba(0, 0, 0, 0.1);
}

.legend-color.mastered {
  background-color: #67c23a;
}

.legend-color.learning {
  background-color: #e6a23c;
}

.legend-color.weak {
  background-color: #f56c6c;
}

.graph-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  gap: 10px;
  color: #909399;
}

.empty-graph {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  min-height: 500px;
}

.graph-canvas {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 500px;
}

.edges-layer {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 1;
  overflow: visible;
}

.graph-node {
  position: absolute;
  width: 200px;
  min-height: 120px;
  padding: 16px;
  border-radius: 8px;
  background: white;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transform: translate(-50%, -50%);
  cursor: pointer;
  transition: all 0.3s;
  z-index: 10;
  border: 3px solid transparent;
}

/* 已掌握 - 绿色边框 */
.graph-node.status-mastered {
  border-color: #67c23a;
  background: linear-gradient(135deg, #f0f9ff 0%, #ffffff 100%);
}

.graph-node.status-mastered:hover {
  box-shadow: 0 6px 20px rgba(103, 194, 58, 0.3);
  border-color: #67c23a;
  transform: translate(-50%, -50%) scale(1.05);
  z-index: 20;
}

/* 学习中 - 黄色边框 */
.graph-node.status-learning {
  border-color: #e6a23c;
  background: linear-gradient(135deg, #fef9e7 0%, #ffffff 100%);
}

.graph-node.status-learning:hover {
  box-shadow: 0 6px 20px rgba(230, 162, 60, 0.3);
  border-color: #e6a23c;
  transform: translate(-50%, -50%) scale(1.05);
  z-index: 20;
}

/* 薄弱点 - 红色边框 */
.graph-node.status-weak {
  border-color: #f56c6c;
  background: linear-gradient(135deg, #fef0f0 0%, #ffffff 100%);
}

.graph-node.status-weak:hover {
  box-shadow: 0 6px 20px rgba(245, 108, 108, 0.3);
  border-color: #f56c6c;
  transform: translate(-50%, -50%) scale(1.05);
  z-index: 20;
}

.graph-node.selected {
  box-shadow: 0 8px 24px rgba(64, 158, 255, 0.4);
  border-color: #409eff;
}

.node-header {
  display: flex;
  justify-content: flex-start;
  margin-bottom: 10px;
}

.node-title {
  font-weight: 600;
  font-size: 16px;
  margin-bottom: 8px;
  color: #303133;
  line-height: 1.4;
}

.node-description {
  font-size: 13px;
  color: #909399;
  margin-bottom: 10px;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.course-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #409eff;
  margin-top: 8px;
  font-weight: 500;
}

.resources-count {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}
</style>

