<template>
  <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="notification-badge">
    <el-icon :size="20" @click="handleClick">
      <Bell />
    </el-icon>
  </el-badge>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { Bell } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { getUnreadCountByStudent, getUnreadCountByTeacher } from '@/services/notification.service'

const router = useRouter()
const authStore = useAuthStore()
const unreadCount = ref(0)
let refreshTimer: number | null = null

const loadUnreadCount = async () => {
  try {
    const user = authStore.user
    if (!user) return

    if (user.studentId) {
      const response = await getUnreadCountByStudent(user.studentId)
      unreadCount.value = response.count || 0
    } else if (user.teacherId) {
      const response = await getUnreadCountByTeacher(user.teacherId)
      unreadCount.value = response.count || 0
    }
  } catch (error) {
    console.error('获取未读通知数量失败:', error)
  }
}

const emit = defineEmits<{
  click: []
}>()

const handleClick = () => {
  emit('click')
  // 如果没有父组件处理，直接跳转
  router.push({ name: 'NotificationView' })
}

onMounted(() => {
  loadUnreadCount()
  // 每30秒刷新一次未读数量
  refreshTimer = window.setInterval(loadUnreadCount, 30000)
})

onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
  }
})

// 暴露方法供外部调用刷新
defineExpose({
  refresh: loadUnreadCount
})
</script>

<style scoped>
.notification-badge {
  cursor: pointer;
}
</style>

