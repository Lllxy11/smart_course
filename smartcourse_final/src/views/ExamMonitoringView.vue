<template>
  <div class="exam-monitoring-view">
    <!-- 使用计算出的 effectiveTaskId -->
    <ExamMonitoringComponent 
      v-if="effectiveTaskId" 
      :task-id="effectiveTaskId" 
    />
    <el-empty v-else description="请选择要监控的考试任务" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
// 引用实际的业务组件
import ExamMonitoringComponent from '@/components/exam/ExamMonitoringView.vue'

// 1. 定义 Props，允许父组件直接传递 taskId
const props = defineProps<{
  taskId?: number
}>()

const route = useRoute()

// 2. 使用计算属性决定使用哪个 ID
// 优先级：Props (嵌入模式) > Route Params (路径参数) > Route Query (查询参数)
const effectiveTaskId = computed(() => {
  // 如果父组件传了 props，优先使用
  if (props.taskId) {
    return props.taskId
  }
  
  // 否则尝试从路由获取 (兼容旧的跳转方式或直接访问链接)
  if (route.params.taskId) {
    return Number(route.params.taskId)
  }
  
  if (route.query.taskId) {
    return Number(route.query.taskId)
  }
  
  return null
})
</script>

<style scoped>
.exam-monitoring-view {
  padding: 20px;
  background-color: #fff; /* 建议添加背景色 */
  min-height: 400px;      /* 建议添加最小高度 */
}
</style>