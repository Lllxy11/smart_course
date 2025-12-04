<template>
  <div class="graph-container" ref="graphContainer">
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
            stroke="#999"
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
              <polygon points="0 0, 10 3, 0 6" fill="#999" />
            </marker>
          </defs>
        </svg>

        <!-- 节点 -->
        <div
          v-for="node in nodes"
          :key="node.id"
          class="graph-node"
          :class="{ selected: selectedNode?.id === node.id }"
          :style="{
            left: `${node.positionX}px`,
            top: `${node.positionY}px`,
          }"
          @click="selectNode(node)"
          @mousedown="startDrag(node, $event)"
        >
          <div class="node-header">
            <el-tag size="small" type="primary">知识点</el-tag>
          </div>
          <div class="node-title">{{ node.title }}</div>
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
import { FolderOpened, Loading } from '@element-plus/icons-vue'

interface GraphNode {
  id: string
  title: string
  description: string
  type: string
  courseId: number
  positionX: number
  positionY: number
  resources: any[] | null
}

interface GraphEdge {
  source: string
  target: string
  relationship: string
}

const props = defineProps({
  nodes: {
    type: Array as () => GraphNode[],
    required: true,
  },
  edges: {
    type: Array as () => GraphEdge[],
    required: true,
  },
  loading: Boolean,
})

const emit = defineEmits(['node-click', 'node-drag'])

const graphContainer = ref<HTMLElement | null>(null)
const graphCanvas = ref<HTMLElement | null>(null)
const edgesSvg = ref<SVGElement | null>(null)
const selectedNode = ref<GraphNode | null>(null)

// 拖拽功能
let isDragging = false
let dragNode: GraphNode | null = null

function startDrag(node: GraphNode, event: MouseEvent) {
  isDragging = true
  dragNode = node
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', stopDrag)
  event.preventDefault()
}

function onDrag(event: MouseEvent) {
  if (isDragging && dragNode && graphContainer.value) {
    const rect = graphContainer.value.getBoundingClientRect()
    dragNode.positionX = event.clientX - rect.left
    dragNode.positionY = event.clientY - rect.top
    emit('node-drag', dragNode, {
      positionX: dragNode.positionX,
      positionY: dragNode.positionY,
    })
  }
}

function stopDrag() {
  isDragging = false
  dragNode = null
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', stopDrag)
}

function selectNode(node: GraphNode) {
  selectedNode.value = node
  emit('node-click', node)
}

// 获取节点位置（节点中心点）
function getNodePosition(nodeId: string) {
  const node = props.nodes.find((n) => n.id === nodeId)
  if (!node) {
    console.warn('找不到节点:', nodeId)
    return { x: 0, y: 0 }
  }
  
  // 节点使用了 transform: translate(-50%, -50%)，所以 positionX 和 positionY 就是中心点
  // 节点宽度是 180px，高度至少 100px，中心点就是 positionX, positionY
  const x = node.positionX ?? 0
  const y = node.positionY ?? 0
  
  return { x, y }
}

// 监听 edges 变化，添加调试信息
watch(() => props.edges, (newEdges) => {
  console.log('边数据更新:', newEdges)
  console.log('边数量:', newEdges.length)
  if (newEdges.length > 0) {
    console.log('第一条边:', newEdges[0])
    const sourceNode = props.nodes.find(n => n.id === newEdges[0].source)
    const targetNode = props.nodes.find(n => n.id === newEdges[0].target)
    console.log('源节点:', sourceNode)
    console.log('目标节点:', targetNode)
    if (sourceNode && targetNode) {
      const sourcePos = getNodePosition(sourceNode.id)
      const targetPos = getNodePosition(targetNode.id)
      console.log('源节点位置:', sourcePos)
      console.log('目标节点位置:', targetPos)
    }
  }
}, { immediate: true, deep: true })

// 监听 nodes 变化
watch(() => props.nodes, (newNodes) => {
  console.log('节点数据更新:', newNodes)
  console.log('节点数量:', newNodes.length)
}, { immediate: true, deep: true })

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
.graph-container {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background-color: #f9fafc;
}

.graph-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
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
  width: 180px;
  min-height: 100px;
  padding: 15px;
  border-radius: 8px;
  background: white;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transform: translate(-50%, -50%);
  cursor: grab;
  transition: all 0.3s;
  z-index: 10;

  &:hover {
    box-shadow: 0 6px 16px rgba(0, 0, 0, 0.2);
    z-index: 20;
  }

  .node-header {
    display: flex;
    justify-content: space-between;
    margin-bottom: 10px;
  }

  .node-title {
    font-weight: 600;
    font-size: 16px;
    margin-bottom: 10px;
  }

  .resources-count {
    display: flex;
    align-items: center;
    font-size: 12px;
    color: #909399;
  }
}
</style>
