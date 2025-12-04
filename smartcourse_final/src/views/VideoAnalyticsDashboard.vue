<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { useVideoAnalyticsStore } from '@/stores/videoAnalytics'
import VideoHeatmapChart from '@/components/video/VideoHeatmapChart.vue'
import StudentCompletionTable from '@/components/video/StudentCompletionTable.vue'
import BehaviorAnalysisReport from '@/components/video/BehaviorAnalysisReport.vue'
import { ElMessage } from 'element-plus'
import {
  DataAnalysis,
  Refresh,
  MagicStick,
  Download,
  VideoPlay,
  User,
  TrendCharts,
  DataBoard
} from '@element-plus/icons-vue'

const route = useRoute()
const analyticsStore = useVideoAnalyticsStore()

const courseId = computed(() => {
  const id = route.params.courseId || route.query.courseId
  return id ? Number(id) : null
})

const activeTab = ref('overview')
const showAiAnalysisDialog = ref(false)

// ✅ 删除 AI分析参数配置
// 不再需要 aiAnalysisParams

// 加载所有分析数据
const loadAllData = async () => {
  if (!courseId.value) {
    ElMessage.error('缺少课程ID参数')
    return
  }
  
  try {
    await analyticsStore.loadAllCourseAnalytics(courseId.value)
    ElMessage.success('数据加载成功')
  } catch (error) {
    ElMessage.error('数据加载失败')
  }
}

// ✅ 简化 AI分析触发方法
const handleAiAnalysis = async () => {
  if (!courseId.value) return
  
  try {
    // 只传递 courseId
    await analyticsStore.analyzeBehaviorCorrelation({
      courseId: courseId.value
    })
    ElMessage.success('AI分析完成')
    showAiAnalysisDialog.value = false
    activeTab.value = 'aiReport'
  } catch (error) {
    ElMessage.error('AI分析失败')
  }
}

// 刷新数据
const handleRefresh = async () => {
  await loadAllData()
}

// 导出数据
const handleExport = () => {
  ElMessage.info('导出功能开发中...')
}

// 页面统计信息
const pageStatistics = computed(() => {
  const heatmapCount = analyticsStore.heatmapData?.videos.length || 0
  const studentCount = analyticsStore.completionData.length
  const avgCompletion = analyticsStore.averageCompletionRate
  const hasReport = analyticsStore.behaviorReport !== null
  
  return {
    heatmapCount,
    studentCount,
    avgCompletion,
    hasReport
  }
})

onMounted(() => {
  loadAllData()
})
</script>

<template>
  <div class="video-analytics-dashboard">
    <!-- 页面头部 -->
    <div class="dashboard-header">
      <div class="header-left">
        <h1 class="page-title">
          <el-icon :size="24"><DataAnalysis /></el-icon>
          视频学习分析
        </h1>
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item :to="{ path: '/courses' }">课程管理</el-breadcrumb-item>
          <el-breadcrumb-item>视频学习分析</el-breadcrumb-item>
        </el-breadcrumb>
      </div>
      
      <div class="header-actions">
        <el-button
          type="primary"
          :icon="Refresh"
          :loading="analyticsStore.heatmapLoading || analyticsStore.completionLoading"
          @click="handleRefresh"
        >
          刷新数据
        </el-button>
        <el-button
          type="success"
          :icon="MagicStick"
          @click="showAiAnalysisDialog = true"
        >
          AI智能分析
        </el-button>
        <el-button
          :icon="Download"
          @click="handleExport"
        >
          导出报告
        </el-button>
      </div>
    </div>
    
    <!-- 概览卡片 -->
    <div v-if="activeTab === 'overview'" class="overview-cards">
      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="6">
          <el-card shadow="hover" class="stat-card">
            <el-statistic
              title="视频总数"
              :value="pageStatistics.heatmapCount"
            >
              <template #prefix>
                <el-icon color="#409EFF"><VideoPlay /></el-icon>
              </template>
              <template #suffix>个</template>
            </el-statistic>
          </el-card>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-card shadow="hover" class="stat-card">
            <el-statistic
              title="学生人数"
              :value="pageStatistics.studentCount"
            >
              <template #prefix>
                <el-icon color="#67C23A"><User /></el-icon>
              </template>
              <template #suffix>人</template>
            </el-statistic>
          </el-card>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-card shadow="hover" class="stat-card">
            <el-statistic
              title="平均完成率"
              :value="pageStatistics.avgCompletion * 100"
              :precision="1"
            >
              <template #prefix>
                <el-icon color="#E6A23C"><TrendCharts /></el-icon>
              </template>
              <template #suffix>%</template>
            </el-statistic>
          </el-card>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-card shadow="hover" class="stat-card">
            <div class="ai-report-status">
              <div class="status-label">AI分析报告</div>
              <el-tag
                :type="pageStatistics.hasReport ? 'success' : 'info'"
                size="large"
              >
                {{ pageStatistics.hasReport ? '已生成' : '未生成' }}
              </el-tag>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
    
    <!-- 错误提示 -->
    <el-alert
      v-if="analyticsStore.error"
      :title="analyticsStore.error"
      type="error"
      show-icon
      closable
      class="error-alert"
      @close="analyticsStore.error = null"
    />
    
    <!-- 缺少课程ID提示 -->
    <el-alert
      v-if="!courseId"
      title="缺少课程ID参数"
      type="warning"
      show-icon
      description="请从课程列表进入，或在URL中指定courseId参数"
      class="error-alert"
    />
    
    <!-- 主内容标签页 -->
    <el-tabs
      v-if="courseId"
      v-model="activeTab"
      type="card"
      class="analytics-tabs"
    >
      <!-- 数据概览 -->
      <el-tab-pane label="数据概览" name="overview">
        <el-empty
          description="选择其他标签页查看详细数据"
          :image-size="120"
        >
          <template #image>
            <el-icon :size="120" color="#909399"><DataBoard /></el-icon>
          </template>
        </el-empty>
      </el-tab-pane>
      
      <!-- 视频热力图 -->
      <el-tab-pane name="heatmap">
        <template #label>
          <span>
            <el-icon><TrendCharts /></el-icon>
            视频热力图
          </span>
        </template>
        <VideoHeatmapChart :course-id="courseId" />
      </el-tab-pane>
      
      <!-- 学生完成率 -->
      <el-tab-pane name="completion">
        <template #label>
          <span>
            <el-icon><User /></el-icon>
            学生完成率
          </span>
        </template>
        <StudentCompletionTable :course-id="courseId" />
      </el-tab-pane>
      
      <!-- AI分析报告 -->
      <el-tab-pane name="aiReport">
        <template #label>
          <span>
            <el-icon><MagicStick /></el-icon>
            AI分析报告
            <el-badge
              v-if="analyticsStore.behaviorReport"
              is-dot
              class="report-badge"
            />
          </span>
        </template>
        <BehaviorAnalysisReport
          v-if="analyticsStore.behaviorReport"
          :course-id="courseId"
          :report-data="analyticsStore.behaviorReport"
        />
        <el-empty
          v-else
          description="暂无AI分析报告，点击右上角“AI智能分析”按钮生成"
        >
          <el-button type="primary" @click="showAiAnalysisDialog = true">
            立即生成
          </el-button>
        </el-empty>
      </el-tab-pane>
    </el-tabs>
    
    <!-- ✅ 简化后的 AI分析确认对话框 -->
    <el-dialog
      v-model="showAiAnalysisDialog"
      title="AI智能分析"
      width="400px"
    >
      <el-alert
        title="提示"
        type="info"
        :closable="false"
        show-icon
      >
        <p>即将对课程的视频学习数据进行AI智能分析，分析学习行为与成绩的关联性。</p>
        <p style="margin-top: 10px;">分析可能需要几秒钟时间，请稍候。</p>
      </el-alert>
      
      <template #footer>
        <el-button @click="showAiAnalysisDialog = false">取消</el-button>
        <el-button
          type="primary"
          :loading="analyticsStore.aiAnalysisLoading"
          @click="handleAiAnalysis"
        >
          开始分析
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
// ... 保留所有样式定义
.video-analytics-dashboard {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
  
  .dashboard-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 24px;
    padding: 20px;
    background: white;
    border-radius: 8px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
    
    .header-left {
      .page-title {
        margin: 0 0 12px;
        font-size: 24px;
        font-weight: 600;
        color: #2c3e50;
        display: flex;
        align-items: center;
        gap: 12px;
      }
    }
    
    .header-actions {
      display: flex;
      gap: 12px;
    }
  }
  
  .overview-cards {
    margin-bottom: 24px;
    
    .stat-card {
      height: 100%;
      
      :deep(.el-card__body) {
        padding: 20px;
      }
    }
    
    .ai-report-status {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      padding: 10px 0;
      
      .status-label {
        font-size: 14px;
        color: #909399;
      }
    }
  }
  
  .error-alert {
    margin-bottom: 20px;
  }
  
  .analytics-tabs {
    background: white;
    border-radius: 8px;
    padding: 20px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
    
    :deep(.el-tabs__header) {
      margin-bottom: 20px;
    }
    
    .report-badge {
      margin-left: 6px;
    }
  }
}

@media (max-width: 768px) {
  .video-analytics-dashboard {
    padding: 12px;
    
    .dashboard-header {
      flex-direction: column;
      gap: 16px;
      
      .header-actions {
        width: 100%;
        flex-wrap: wrap;
      }
    }
  }
}
</style>