<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import CourseManagement from '@/components/course/CourseManagementView.vue'
import StudentManagement from '@/components/student/StudentManagement.vue'
import { useRoute } from 'vue-router'
import LearnList from '@/components/learn/LearnList.vue'
import TaskList from '@/components/task/TaskList.vue'
import QuizTestView from '@/views/StudentQuizTestView.vue'
import Profile from './Profile.vue'
import StudentDashboardOverview from '@/components/student/StudentDashboardOverview.vue'
import StudentGlobalKnowledgeGraphView from '@/views/StudentGlobalKnowledgeGraphView.vue'
import NotificationBadge from '@/components/notification/NotificationBadge.vue'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

// 当前选中的菜单项
const activeMenu = ref('overview')
const router = useRouter()

// 🆕 计算属性：获取学生姓名首字符
const studentInitial = computed(() => {
  const name = authStore.user?.studentName || authStore.user?.name || '学生'
  return name.charAt(0) // 获取第一个字符
})

// 🆕 计算属性：获取学生完整姓名
const studentName = computed(() => {
  return authStore.user?.studentName || authStore.user?.name || '学生'
})

// 🆕 计算属性：获取学生账号
const studentAccount = computed(() => {
  return authStore.user?.account || ''
})

// 🆕 计算属性：获取头像URL
const avatarUrl = computed(() => {
  return authStore.user?.avatarUrl || ''
})

// ✅ 新增：跳转到通知页面
const goToNotifications = () => {
  router.push({ name: 'NotificationView' })
}

// const route = useRoute()

// onMounted(() => {
//   if (route.query.tab === 'tasks') {
//     activeMenu.value = 'tasks'
//   }
// })

// watch(
//   () => route.query.tab,
//   (newTab) => {
//     if (newTab === 'tasks') {
//       activeMenu.value = 'tasks'
//     }
//     if (newTab === 'learn') {
//       activeMenu.value = 'learn'
//     }
//   },
// )
</script>

<template>
  <div class="student-dashboard">
    <div class="dashboard-header">
      <h1>学生工作台</h1>
      <div class="user-info">
        <!-- ✅ 新增：通知徽章 -->
        <NotificationBadge @click="goToNotifications" style="margin-right: 16px; cursor: pointer;" />
        <el-avatar 
          v-if="avatarUrl" 
          :src="avatarUrl" 
          :size="40"
          class="avatar-img"
        />
        <div v-else class="avatar">{{ studentInitial }}</div>
        <div class="user-details">
          <div class="name">{{ studentName }}</div>
          <div class="account">{{ studentAccount }}</div>
        </div>
      </div>
    </div>

    <div class="dashboard-content">
      <!-- 侧边导航菜单 -->
      <div class="sidebar">
        <nav>
          <a :class="{ active: activeMenu === 'overview' }" @click="activeMenu = 'overview'">
            <i class="icon-dashboard"></i> 学习概览
          </a>
          <a :class="{ active: activeMenu === 'learn' }" @click="activeMenu = 'learn'">
            <i class="icon-book"></i> 课程学习
          </a>
          <a :class="{ active: activeMenu === 'tasks' }" @click="activeMenu = 'tasks'">
            <i class="icon-assignment"></i> 课程任务
          </a>
          <a :class="{ active: activeMenu === 'quizTest' }" @click="activeMenu = 'quizTest'">
            <i class="icon-quiz"></i> 课堂测试
          </a>
          <a :class="{ active: activeMenu === 'profile' }" @click="activeMenu = 'profile'">
            <i class="icon-assignment"></i> 个人中心
          </a>
          <a :class="{ active: activeMenu === 'knowledgeGraph' }" @click="activeMenu = 'knowledgeGraph'">
            <i class="icon-graph"></i> 知识图谱
          </a>
          <!-- ✅ 新增：通知入口 -->
          <a @click="goToNotifications">
            <i class="icon-bell"></i> 通知中心
          </a>
        </nav>
      </div>

      <!-- 主内容区 - 显示课程管理主界面 -->
      <div class="main-content">
        <StudentDashboardOverview v-if="activeMenu === 'overview'" />
        <LearnList v-if="activeMenu === 'learn'" />
        <TaskList v-else-if="activeMenu === 'tasks'" />
        <QuizTestView v-else-if="activeMenu === 'quizTest'" />
        <StudentGlobalKnowledgeGraphView v-else-if="activeMenu === 'knowledgeGraph'" />
        <Profile v-else-if="activeMenu === 'profile'"/>
        <!-- 成绩分析功能 -->
        <div v-else-if="activeMenu === 'grades'" class="grades-section">
          <div class="grades-header">
            <h3>我的成绩分析</h3>
            <p>查看个人成绩趋势和学习建议</p>
          </div>
          <div class="grades-actions">
            <router-link to="/student/grade-analysis" class="grades-btn">
              <i class="icon-chart"></i>
              查看成绩分析
            </router-link>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.student-dashboard {
  padding: 20px;
}

.dashboard-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #eee;
  margin-bottom: 20px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: #3498db;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  flex-shrink: 0;
}

.avatar-img {
  flex-shrink: 0;
}

.user-details {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  line-height: 1.2;
}

.account {
  font-size: 12px;
  color: #909399;
  line-height: 1.2;
}

.dashboard-content {
  display: flex;
}

.sidebar {
  width: 220px;
  margin-right: 20px;
}

.sidebar nav {
  display: flex;
  flex-direction: column;
  background-color: #f8f9fa;
  border-radius: 8px;
  padding: 10px 0;
}

.sidebar a {
  padding: 12px 20px;
  text-decoration: none;
  color: #333;
  border-radius: 4px;
  transition: all 0.3s;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 10px;
}

.sidebar a:hover {
  background-color: #e9ecef;
}

.sidebar a.active {
  background-color: #e3f2fd;
  color: #0d6efd;
  font-weight: 500;
}

.main-content {
  flex: 1;
  min-height: 80vh;
}

.placeholder {
  padding: 40px;
  background-color: white;
  border-radius: 8px;
  text-align: center;
}

.grades-section {
  background: white;
  border-radius: 8px;
  padding: 30px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.grades-header {
  text-align: center;
  margin-bottom: 30px;
}

.grades-header h3 {
  margin: 0 0 10px 0;
  color: #333;
  font-size: 20px;
}

.grades-header p {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.grades-actions {
  text-align: center;
}

.grades-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 12px 24px;
  border-radius: 6px;
  text-decoration: none;
  font-weight: 500;
  transition: all 0.3s;
}

.grades-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}
</style>