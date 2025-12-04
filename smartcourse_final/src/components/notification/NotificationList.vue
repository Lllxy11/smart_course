<template>
  <div class="notification-list">
    <div class="header">
      <h3>通知列表</h3>
      <div class="actions">
        <el-button size="small" @click="goBack">返回上一页</el-button>
        <el-button size="small" @click="markAllAsRead" :disabled="notifications.length === 0">
          全部标记为已读
        </el-button>
        <el-button size="small" @click="refresh">刷新</el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="未读" name="unread" />
      <el-tab-pane label="已读" name="read" />
    </el-tabs>

    <div class="list-container" v-loading="loading">
      <el-empty v-if="filteredNotifications.length === 0" description="暂无通知" />
      <div v-else class="notification-items">
        <div
          v-for="notification in filteredNotifications"
          :key="notification.id"
          :class="['notification-item', { unread: notification.status === 'UNREAD' }]"
          @click="handleNotificationClick(notification)"
        >
          <div class="notification-content">
            <div class="title-row">
              <span class="title">{{ notification.title }}</span>
              <el-tag
                :type="notification.status === 'UNREAD' ? 'danger' : 'info'"
                size="small"
              >
                {{ notification.status === 'UNREAD' ? '未读' : '已读' }}
              </el-tag>
            </div>
            <div class="content">{{ notification.content }}</div>
            <div class="meta">
              <span class="time">{{ formatTime(notification.createdAt) }}</span>
              <span v-if="notification.taskTitle" class="task">
                任务：{{ notification.taskTitle }}
              </span>
            </div>
          </div>
          <div class="actions">
            <el-button
              v-if="notification.status === 'UNREAD'"
              size="small"
              text
              @click.stop="markAsRead(notification.id)"
            >
              标记已读
            </el-button>
            <el-button
              size="small"
              text
              type="danger"
              @click.stop="deleteNotification(notification.id)"
            >
              删除
            </el-button>
          </div>
        </div>
      </div>

      <el-pagination
        v-if="totalPages > 1"
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="totalElements"
        layout="prev, pager, next"
        @current-change="handlePageChange"
        class="pagination"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import {
  getStudentNotifications,
  getTeacherNotifications,
  markAsRead as markAsReadApi,
  markAllAsRead as markAllAsReadApi,
  deleteNotification as deleteNotificationApi
} from '@/services/notification.service'
import type { NotificationResponse } from '@/types/notification'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const activeTab = ref('all')
const currentPage = ref(1)
const pageSize = ref(20)
const notifications = ref<NotificationResponse[]>([])
const totalElements = ref(0)
const totalPages = ref(0)

const filteredNotifications = computed(() => {
  if (activeTab.value === 'all') {
    return notifications.value
  } else if (activeTab.value === 'unread') {
    return notifications.value.filter(n => n.status === 'UNREAD')
  } else {
    return notifications.value.filter(n => n.status === 'READ')
  }
})

const loadNotifications = async () => {
  loading.value = true
  try {
    const user = authStore.user
    if (!user) {
      console.warn('[通知加载] 用户未登录')
      return
    }

    let response
    if (user.studentId) {
      console.log('[通知加载] 加载学生通知, studentId:', user.studentId)
      response = await getStudentNotifications(user.studentId, currentPage.value - 1, pageSize.value)
      console.log('[通知加载] 学生通知响应:', response)
    } else if (user.teacherId) {
      console.log('[通知加载] 加载教师通知, teacherId:', user.teacherId)
      response = await getTeacherNotifications(user.teacherId, currentPage.value - 1, pageSize.value)
      console.log('[通知加载] 教师通知响应:', response)
    } else {
      console.warn('[通知加载] 用户既不是学生也不是教师')
      return
    }

    notifications.value = response.notifications || []
    totalElements.value = response.totalElements || 0
    totalPages.value = response.totalPages || 0
    console.log('[通知加载] 加载完成, 通知数量:', notifications.value.length, '总数:', totalElements.value)
  } catch (error) {
    ElMessage.error('加载通知失败')
    console.error('[通知加载] 错误:', error)
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  // ✅ 修复：切换标签时重新加载数据，确保显示正确的通知
  loadNotifications()
}

const handlePageChange = (page: number) => {
  currentPage.value = page
  loadNotifications()
}

const markAsRead = async (notificationId: number) => {
  try {
    await markAsReadApi(notificationId)
    const notification = notifications.value.find(n => n.id === notificationId)
    if (notification) {
      notification.status = 'READ'
    }
    ElMessage.success('已标记为已读')
  } catch (error) {
    ElMessage.error('标记失败')
    console.error(error)
  }
}

const markAllAsRead = async () => {
  try {
    const user = authStore.user
    if (!user) return

    await markAllAsReadApi(
      user.studentId || undefined,
      user.teacherId || undefined
    )
    notifications.value.forEach(n => {
      if (n.status === 'UNREAD') {
        n.status = 'READ'
      }
    })
    ElMessage.success('已全部标记为已读')
  } catch (error) {
    ElMessage.error('标记失败')
    console.error(error)
  }
}

const deleteNotification = async (notificationId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这条通知吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await deleteNotificationApi(notificationId)
    notifications.value = notifications.value.filter(n => n.id !== notificationId)
    totalElements.value--
    ElMessage.success('删除成功')
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
      console.error(error)
    }
  }
}

const handleNotificationClick = (notification: NotificationResponse) => {
  if (notification.status === 'UNREAD') {
    markAsRead(notification.id)
  }
  if (notification.taskId) {
    // 根据任务类型跳转到不同的详情页面
    // 这里需要根据实际的路由名称调整
    if (notification.taskTitle?.includes('作业') || notification.taskTitle?.includes('HOMEWORK')) {
      router.push({ name: 'HomeworkTaskDetail', params: { taskId: notification.taskId } })
    } else if (notification.taskTitle?.includes('报告') || notification.taskTitle?.includes('REPORT')) {
      router.push({ name: 'ReportTaskDetail', params: { taskId: notification.taskId } })
    } else if (notification.taskTitle?.includes('测验') || notification.taskTitle?.includes('QUIZ')) {
      router.push({ name: 'StudentQuizTest' })
    } else {
      // 默认跳转到任务列表
      router.push({ name: 'StudentTasks' })
    }
  }
}

const formatTime = (timeStr: string) => {
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)

  if (days > 0) {
    return `${days}天前`
  } else if (hours > 0) {
    return `${hours}小时前`
  } else if (minutes > 0) {
    return `${minutes}分钟前`
  } else {
    return '刚刚'
  }
}

const refresh = () => {
  loadNotifications()
}

const goBack = () => {
  const user = authStore.user
  if (window.history.length > 1) {
    router.back()
    return
  }

  if (user?.teacherId) {
    router.push({ name: 'TeacherDashboard' })
  } else if (user?.studentId) {
    router.push({ name: 'StudentDashboard' })
  } else {
    router.push('/')
  }
}

onMounted(() => {
  loadNotifications()
})

defineExpose({
  refresh
})
</script>

<style scoped>
.notification-list {
  padding: 20px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header h3 {
  margin: 0;
}

.actions {
  display: flex;
  gap: 10px;
}

.list-container {
  margin-top: 20px;
}

.notification-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notification-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}

.notification-item:hover {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.notification-item.unread {
  border-left: 4px solid #409eff;
  background: #f0f9ff;
}

.notification-content {
  flex: 1;
}

.title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.title {
  font-weight: 500;
  font-size: 16px;
  color: #303133;
}

.content {
  color: #606266;
  margin-bottom: 8px;
  line-height: 1.5;
}

.meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
}

.task {
  color: #409eff;
}

.actions {
  display: flex;
  gap: 8px;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}
</style>

