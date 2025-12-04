<script setup lang="ts">
import { ref, computed, onMounted, nextTick, defineAsyncComponent } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useCourseStore } from '@/stores/course'
import { storeToRefs } from 'pinia'
import { 
  ArrowLeft, 
  Document, 
  DataAnalysis, 
  User, 
  Folder, 
  EditPen, 
  Connection,
  Collection,
  Monitor // 新增：监控相关图标
} from '@element-plus/icons-vue'

// 使用异步组件，按需加载
const TaskManagement = defineAsyncComponent(() => import('@/components/teacher/TaskManagement.vue'))
const GradeAnalysisView = defineAsyncComponent(() => import('@/views/GradeAnalysisView.vue'))
const CourseStudentManagement = defineAsyncComponent(() => import('@/components/student/CourseStudentManagement.vue'))
const ResourceManagementView = defineAsyncComponent(() => import('@/views/ResourceManagementView.vue'))
const QuizAndQuestionView = defineAsyncComponent(() => import('@/views/QuizAndQuestionView.vue'))
const TeacherCourseKnowledgeGraph = defineAsyncComponent(() => import('@/views/TeacherCourseKnowledgeGraph.vue'))
const TeacherCourseKnowledgeGraphNew = defineAsyncComponent(() => import('@/views/TeacherCourseKnowledgeGraphNew.vue'))
const KnowledgePointManageView = defineAsyncComponent(() => import('@/components/quiz/KnowledgePointManageView.vue'))

// 新增：引入考试监控组件
const ExamMonitoringView = defineAsyncComponent(() => import('@/components/exam/ExamMonitoringView.vue'))

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const courseStore = useCourseStore()
const { user } = storeToRefs(authStore)

// 从路由参数获取课程ID（这是固定的课程ID）
const courseId = computed(() => {
  const id = Number(route.params.courseId)
  console.log('TeacherCourseDetailView - 课程ID:', id, '路由参数:', route.params)
  return id
})
const teacherId = computed(() => user.value?.teacherId || 0)

// 当前选中的菜单项
const activeMenu = ref('tasks') // 默认显示任务管理

// 新增：存储当前正在监控的任务ID
const monitoringTaskId = ref<number | null>(null)

// 获取课程信息
const currentCourse = computed(() => {
  return courseStore.courses.find(c => c.courseId === courseId.value)
})

// 加载课程信息（如果 store 中已有数据则跳过，异步加载不阻塞渲染）
onMounted(async () => {
  // 立即显示页面，不等待任何异步操作
  // 异步加载课程数据，不阻塞页面显示
  if (user.value?.teacherId) {
    // 如果 store 中已有课程数据且包含当前课程，则不需要重新加载
    const hasCurrentCourse = courseStore.courses.some(c => c.courseId === courseId.value)
    if (!hasCurrentCourse || courseStore.courses.length === 0) {
      // 使用 setTimeout 延迟加载，让页面先渲染，延迟时间更短
      setTimeout(async () => {
        try {
          await courseStore.loadTeacherCourses(user.value!.teacherId!)
        } catch (error) {
          console.error('加载课程数据失败:', error)
        }
      }, 0) // 使用 0ms，让它在下一个事件循环中执行，不阻塞渲染
    }
  }
})

// 返回课程列表
const goBack = () => {
  router.push('/teacher/dashboard')
}

// 菜单切换（新增清理监控状态逻辑）
const handleMenuClick = (menu: string) => {
  activeMenu.value = menu
  // 如果切回其他菜单，清理掉监控状态
  if (menu !== 'examMonitor') {
    monitoringTaskId.value = null
  }
}

// 新增：处理"查看监控"的逻辑
const handleViewMonitoring = (taskId: number) => {
  monitoringTaskId.value = taskId
  activeMenu.value = 'examMonitor' // 切换到一个特殊的菜单状态，虽然侧边栏没有这个按钮
}
</script>

<template>
  <div class="teacher-course-detail">
    <!-- 顶部标题栏 -->
    <div class="course-header">
      <el-button class="back-btn" @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
        返回课程列表
      </el-button>
      <div class="course-info">
        <h1 class="course-title">{{ currentCourse?.name || '课程详情' }}</h1>
        <p class="course-meta">
          <span v-if="currentCourse?.code">课程编号：{{ currentCourse.code }}</span>
          <span v-if="currentCourse?.credit"> | 学分：{{ currentCourse.credit }}</span>
          <span v-if="currentCourse?.term"> | 学期：{{ currentCourse.term }}</span>
        </p>
      </div>
    </div>
    
    <div class="course-content">
      <!-- 侧边导航菜单 -->
      <div class="sidebar">
        <nav>
          <!-- 修改：监控状态时也高亮任务管理 -->
          <a 
            :class="{ active: activeMenu === 'tasks' || activeMenu === 'examMonitor' }"
            @click="handleMenuClick('tasks')"
          >
            <el-icon><Document /></el-icon>
            <span>任务管理</span>
          </a>
          <a 
            :class="{ active: activeMenu === 'analytics' }"
            @click="handleMenuClick('analytics')"
          >
            <el-icon><DataAnalysis /></el-icon>
            <span>成绩分析</span>
          </a>
          <a 
            :class="{ active: activeMenu === 'students' }"
            @click="handleMenuClick('students')"
          >
            <el-icon><User /></el-icon>
            <span>学生管理</span>
          </a>
          <a 
            :class="{ active: activeMenu === 'resources' }"
            @click="handleMenuClick('resources')"
          >
            <el-icon><Folder /></el-icon>
            <span>学习资料</span>
          </a>
          <a 
            :class="{ active: activeMenu === 'quizQuestion' }"
            @click="handleMenuClick('quizQuestion')"
          >
            <el-icon><EditPen /></el-icon>
            <span>试题组卷</span>
          </a>
          <a 
            :class="{ active: activeMenu === 'knowledgePoints' }"
            @click="handleMenuClick('knowledgePoints')"
          >
            <el-icon><Collection /></el-icon>
            <span>知识点管理</span>
          </a>
          <!-- <a 
            :class="{ active: activeMenu === 'knowledgeGraph' }"
            @click="handleMenuClick('knowledgeGraph')"
          >
            <el-icon><Connection /></el-icon>
            <span>知识图谱</span>
          </a> -->
          <a 
            :class="{ active: activeMenu === 'knowledgeGraphNew' }"
            @click="handleMenuClick('knowledgeGraphNew')"
          >
            <el-icon><Connection /></el-icon>
            <span>知识图谱</span>
          </a>
        </nav>
      </div>
      
      <!-- 主内容区 -->
      <div class="main-content">
        <!-- 任务管理（新增事件监听） -->
        <TaskManagement 
          v-if="activeMenu === 'tasks'"
          :course-id="courseId"
          :courses="courseStore.courses"
          @view-monitoring="handleViewMonitoring"
        />

        <!-- 新增：考试监控视图 -->
        <div v-else-if="activeMenu === 'examMonitor'" class="monitor-container">
          <!-- 添加一个小面包屑或返回按钮 -->
          <div class="monitor-header">
            <el-button link type="primary" @click="handleMenuClick('tasks')">
              <el-icon><ArrowLeft /></el-icon> 返回任务列表
            </el-button>
            <span class="divider">/</span>
            <span class="current-label">考试监控</span>
          </div>
          
          <!-- 渲染监控组件 -->
          <ExamMonitoringView 
            v-if="monitoringTaskId" 
            :task-id="monitoringTaskId" 
          />
        </div>
        
        <!-- 成绩分析 -->
        <GradeAnalysisView 
          v-else-if="activeMenu === 'analytics'"
          :course-id="courseId"
        />
        
        <!-- 学生管理 -->
        <CourseStudentManagement 
          v-else-if="activeMenu === 'students'"
          :course-id="courseId"
        />
        
        <!-- 学习资料 -->
        <ResourceManagementView 
          v-else-if="activeMenu === 'resources'"
          :course-id="courseId"
        />
        
        <!-- 试题组卷 -->
        <QuizAndQuestionView 
          v-else-if="activeMenu === 'quizQuestion'"
          :course-id="courseId"
        />
        
        <!-- 知识点管理 -->
        <KnowledgePointManageView 
          v-else-if="activeMenu === 'knowledgePoints'"
          :course-id="courseId"
        />
        
        <!-- 知识图谱 -->
        <TeacherCourseKnowledgeGraph 
          v-else-if="activeMenu === 'knowledgeGraph'"
          :teacher-id="teacherId"
          :course-id="courseId"
        />
        
        <!-- 新知识图谱 -->
        <TeacherCourseKnowledgeGraphNew 
          v-else-if="activeMenu === 'knowledgeGraphNew'"
          :teacher-id="teacherId"
          :course-id="courseId"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.teacher-course-detail {
  min-height: 100vh;
  background-color: #f5f7fa;
}

.course-header {
  background: white;
  padding: 20px 30px;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  gap: 20px;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 8px;
}

.course-info {
  flex: 1;
}

.course-title {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.course-meta {
  margin: 0;
  font-size: 14px;
  color: #909399;
}

.course-content {
  display: flex;
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
  gap: 20px;
}

.sidebar {
  width: 220px;
  flex-shrink: 0;
}

.sidebar nav {
  display: flex;
  flex-direction: column;
  background-color: white;
  border-radius: 8px;
  padding: 10px 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.sidebar a {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 20px;
  text-decoration: none;
  color: #606266;
  cursor: pointer;
  transition: all 0.3s;
  border-left: 3px solid transparent;
}

.sidebar a:hover {
  background-color: #f5f7fa;
  color: #409eff;
}

.sidebar a.active {
  background-color: #ecf5ff;
  color: #409eff;
  border-left-color: #409eff;
  font-weight: 500;
}

.sidebar a .el-icon {
  font-size: 18px;
}

.main-content {
  flex: 1;
  min-height: calc(100vh - 200px);
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  display: flex;
  flex-direction: column;
  /* 宽度限制 */
  max-width: 100%;
  overflow-x: hidden;
}

/* 新增：监控视图的头部样式 */
.monitor-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #f0f2f5;
}

.monitor-header .divider {
  margin: 0 10px;
  color: #909399;
}

.monitor-header .current-label {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.loading-container {
  padding: 40px;
}

@media (max-width: 768px) {
  .course-content {
    flex-direction: column;
  }
  
  .sidebar {
    width: 100%;
  }
  
  .sidebar nav {
    flex-direction: row;
    overflow-x: auto;
  }
}
</style>