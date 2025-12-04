<template>
  <div class="student-global-knowledge-graph-view">
    <el-page-header v-if="!isEmbedded" @back="goBack" title="返回">
      <template #content>
        <div class="page-header-content">
          <el-tag type="success">学习导航图</el-tag>
          <span class="graph-title">全局知识图谱</span>
        </div>
      </template>
    </el-page-header>
    <div v-else class="embedded-header">
      <div class="page-header-content">
        <el-tag type="success">学习导航图</el-tag>
        <span class="graph-title">全局知识图谱</span>
        <span class="graph-desc">（跨课程知识点关联）</span>
      </div>
    </div>

    <div class="graph-wrapper">
      <StudentKnowledgeGraph
        :nodes="graphData.nodes"
        :edges="graphData.edges"
        :loading="loading"
        @node-click="handleNodeClick"
      />
    </div>

    <!-- 知识点详情对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="selectedNode?.title"
      width="600px"
    >
      <div v-if="selectedNode" class="node-detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="知识点名称">
            {{ selectedNode.title }}
          </el-descriptions-item>
          <el-descriptions-item label="学习状态">
            <el-tag :type="getStatusTagType(selectedNode.learningStatus)">
              {{ getStatusText(selectedNode.learningStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="描述">
            {{ selectedNode.description }}
          </el-descriptions-item>
          <el-descriptions-item v-if="selectedNode.courseIds && selectedNode.courseIds.length > 0" label="关联课程">
            <el-tag
              v-for="(courseId, index) in selectedNode.courseIds"
              :key="index"
              style="margin-right: 8px; margin-bottom: 8px;"
            >
              课程 {{ courseId }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="关联资源">
            <div v-if="selectedNode.resources && selectedNode.resources.length > 0">
              <el-tag
                v-for="resource in selectedNode.resources"
                :key="resource.id"
                style="margin-right: 8px; margin-bottom: 8px;"
              >
                {{ resource.name }}
              </el-tag>
            </div>
            <span v-else style="color: #909399;">暂无关联资源</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import StudentKnowledgeGraph from '@/components/knowledge-graph/StudentKnowledgeGraphVisualizer.vue'
import {
  studentKnowledgeGraphService,
  type StudentKnowledgeGraph as GraphData,
  type StudentKnowledgeNode,
  type LearningStatus,
} from '@/services/studentKnowledgeGraph.service'

const router = useRouter()
const authStore = useAuthStore()
const route = useRoute()

// 判断是否嵌入在 Dashboard 中
const isEmbedded = computed(() => {
  return route.matched.some(record => record.name === 'StudentDashboard')
})

// 数据状态
const loading = ref(false)
const graphData = ref<GraphData>({
  nodes: [],
  edges: [],
})
const selectedNode = ref<StudentKnowledgeNode | null>(null)
const dialogVisible = ref(false)

// 获取学生ID
const studentId = computed(() => {
  return authStore.user?.studentId || authStore.user?.id || 0
})

// 获取全局知识图谱数据
const fetchGlobalKnowledgeGraph = async () => {
  // 如果没有学生ID，尝试从localStorage获取
  if (!studentId.value) {
    const storedUser = localStorage.getItem('user')
    if (storedUser) {
      try {
        const user = JSON.parse(storedUser)
        if (user.studentId || user.id) {
          // 更新auth store
          authStore.user = {
            ...authStore.user,
            studentId: user.studentId || user.id,
            id: user.id || user.studentId,
          }
        }
      } catch (e) {
        console.error('解析用户信息失败:', e)
      }
    }
  }

  // 如果没有学生ID，使用默认值
  const currentStudentId = studentId.value || 1

  loading.value = true

  try {
    const data = await studentKnowledgeGraphService.getStudentGlobalKnowledgeGraph(currentStudentId)
    graphData.value = data
    ElMessage.success('知识图谱加载成功')
  } catch (error: any) {
    console.error('加载知识图谱失败:', error)
    const errorMsg = error.message || error.response?.data?.message || '加载知识图谱失败，请稍后重试'
    ElMessage.error(errorMsg)
    
    // 如果是网络错误，提示检查后端服务
    if (error.code === 'ECONNREFUSED' || error.message?.includes('Network')) {
      ElMessage.warning('无法连接到后端服务器，请确保后端服务已启动')
    }
  } finally {
    loading.value = false
  }
}

// 处理节点点击
const handleNodeClick = (node: StudentKnowledgeNode) => {
  selectedNode.value = node
  dialogVisible.value = true
}

// 根据学习状态获取标签类型
const getStatusTagType = (status: LearningStatus) => {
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
const getStatusText = (status: LearningStatus) => {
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

// 返回上一页
const goBack = () => {
  router.back()
}

onMounted(() => {
  fetchGlobalKnowledgeGraph()
})
</script>

<style scoped>
.student-global-knowledge-graph-view {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 60px);
}

.page-header-content {
  display: flex;
  align-items: center;
  gap: 12px;
}

.graph-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.graph-desc {
  font-size: 14px;
  color: #909399;
  margin-left: 12px;
}

.embedded-header {
  padding: 16px 0;
  margin-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
}

.graph-wrapper {
  margin-top: 20px;
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  min-height: 600px;
  height: calc(100vh - 200px);
}

/* 嵌入模式下的样式 */
.student-global-knowledge-graph-view:has(.embedded-header) {
  padding: 0;
}

.student-global-knowledge-graph-view:has(.embedded-header) .graph-wrapper {
  margin-top: 0;
  height: calc(100vh - 280px);
  min-height: 500px;
}

.node-detail {
  padding: 10px 0;
}
</style>

