<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useVideoAnalyticsStore } from '@/stores/videoAnalytics'
import type { StudentCompletionDTO } from '@/types/video_analytics'

const props = defineProps<{
  courseId: number
}>()

const analyticsStore = useVideoAnalyticsStore()

// 格式化时长（秒转为分:秒）
const formatDuration = (seconds: number) => {
  const mins = Math.floor(seconds / 60)
  const secs = seconds % 60
  return `${mins}:${secs.toString().padStart(2, '0')}`
}

// 格式化完成率百分比
const formatCompletionRate = (rate: number) => {
  return `${(rate * 100).toFixed(1)}%`
}

// 根据完成率返回标签类型
const getCompletionTag = (rate: number) => {
  if (rate >= 0.9) return 'success'
  if (rate >= 0.7) return 'warning'
  return 'danger'
}

// 加载完成率数据
const loadCompletion = async () => {
  try {
    await analyticsStore.fetchVideoCompletion(props.courseId)
  } catch (error) {
    console.error('加载完成率失败:', error)
  }
}

onMounted(() => {
  loadCompletion()
})

// 统计信息
const statistics = computed(() => {
  const data = analyticsStore.completionData
  if (data.length === 0) return null
  
  return {
    totalStudents: data.length,
    avgCompletion: analyticsStore.averageCompletionRate,
    highPerformers: data.filter(s => s.completionRate >= 0.9).length,
    lowPerformers: data.filter(s => s.completionRate < 0.6).length
  }
})
</script>

<template>
  <div class="student-completion-table">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="header-title">📈 学生视频完成率统计</span>
          <el-button
            type="primary"
            size="small"
            :loading="analyticsStore.completionLoading"
            @click="loadCompletion"
          >
            刷新数据
          </el-button>
        </div>
      </template>
      
      <!-- 统计卡片 -->
      <div v-if="statistics" class="statistics-cards">
        <el-row :gutter="16">
          <el-col :span="6">
            <el-statistic title="总学生数" :value="statistics.totalStudents">
              <template #suffix>人</template>
            </el-statistic>
          </el-col>
          <el-col :span="6">
            <el-statistic
              title="平均完成率"
              :value="statistics.avgCompletion * 100"
              :precision="1"
            >
              <template #suffix>%</template>
            </el-statistic>
          </el-col>
          <el-col :span="6">
            <el-statistic
              title="优秀学生"
              :value="statistics.highPerformers"
              value-style="color: #67C23A"
            >
              <template #suffix>人</template>
              <template #title>
                优秀学生 <el-tag size="small" type="success">≥90%</el-tag>
              </template>
            </el-statistic>
          </el-col>
          <el-col :span="6">
            <el-statistic
              title="需关注学生"
              :value="statistics.lowPerformers"
              value-style="color: #F56C6C"
            >
              <template #suffix>人</template>
              <template #title>
                需关注 <el-tag size="small" type="danger">&lt;60%</el-tag>
              </template>
            </el-statistic>
          </el-col>
        </el-row>
      </div>
      
      <!-- 加载状态 -->
      <div v-if="analyticsStore.completionLoading" class="loading-container">
        <el-skeleton :rows="6" animated />
      </div>
      
      <!-- 错误提示 -->
      <el-alert
        v-else-if="analyticsStore.error"
        :title="analyticsStore.error"
        type="error"
        show-icon
        class="error-alert"
      />
      
      <!-- 数据表格 -->
      <el-table
        v-else
        :data="analyticsStore.sortedCompletionData"
        stripe
        style="width: 100%; margin-top: 20px"
        :default-sort="{ prop: 'completionRate', order: 'descending' }"
      >
        <el-table-column type="index" label="排名" width="60" />
        
        <el-table-column prop="studentId" label="学号" width="100" />
        
        <el-table-column prop="studentName" label="姓名" width="120" />
        
        <el-table-column
          prop="completionRate"
          label="完成率"
          width="150"
          sortable
        >
          <template #default="{ row }">
            <el-tag :type="getCompletionTag(row.completionRate)" size="small">
              {{ formatCompletionRate(row.completionRate) }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="进度条" width="200">
          <template #default="{ row }">
            <el-progress
              :percentage="Math.round(row.completionRate * 100)"
              :color="row.completionRate >= 0.9 ? '#67C23A' : row.completionRate >= 0.7 ? '#E6A23C' : '#F56C6C'"
            />
          </template>
        </el-table-column>
        
        <el-table-column
          prop="avgWatchTime"
          label="平均观看时长"
          width="150"
        >
          <template #default="{ row }">
            {{ formatDuration(row.avgWatchTime) }}
          </template>
        </el-table-column>
        
        <el-table-column label="操作" fixed="right" width="120">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              link
              @click="$router.push(`/student/${row.studentId}/analytics`)"
            >
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 空数据提示 -->
      <el-empty
        v-if="!analyticsStore.completionLoading && analyticsStore.completionData.length === 0"
        description="暂无学生完成率数据"
      />
    </el-card>
  </div>
</template>

<style scoped lang="scss">
.student-completion-table {
  width: 100%;
  
  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    
    .header-title {
      font-size: 16px;
      font-weight: 600;
      color: #2c3e50;
    }
  }
  
  .statistics-cards {
    padding: 20px 0;
    border-bottom: 1px solid #ebeef5;
    margin-bottom: 20px;
  }
  
  .loading-container {
    padding: 20px;
  }
  
  .error-alert {
    margin: 20px 0;
  }
}
</style>