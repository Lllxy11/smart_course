<template>
  <div class="course-video-analytics-panel">
    <!-- 页面头部 -->
    <div class="dashboard-header">
      <div class="header-left">
        <h1 class="page-title">
          <el-icon :size="24"><DataAnalysis /></el-icon>
          课程视频分析
        </h1>
        <p class="course-info">课程ID: {{ courseId }}</p>
        <!-- 调试信息 -->
        <div class="debug-info">
          <el-tag size="small" :type="hasRealData ? 'success' : 'warning'">
            视频数据: {{ hasRealData ? `${videoStats.totalVideos}个` : '无' }}
          </el-tag>
          <el-tag size="small" type="info">总观看: {{ videoStats.totalViews }}次</el-tag>
        </div>
      </div>
      
      <div class="header-actions">
        <el-button
          type="primary"
          :icon="Refresh"
          :loading="loading"
          @click="refreshData"
        >
          刷新数据
        </el-button>
        <el-button
          type="success"
          :icon="MagicStick"
          @click="showAiAnalysisDialog = true"
          :disabled="!hasRealData"
        >
          AI智能分析
        </el-button>
        <!-- <el-button
          :icon="Download"
          @click="handleExport"
          :disabled="!hasRealData"
        >
          导出报告
        </el-button> -->
      </div>
    </div>
    
    <!-- 数据加载状态 -->
    <el-alert
      v-if="loading"
      title="数据加载中..."
      type="info"
      :closable="false"
      show-icon
      class="loading-alert"
    />
    
    <!-- 概览卡片 -->
    <div class="overview-cards" v-if="!loading">
      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="6">
          <el-card shadow="hover" class="stat-card">
            <el-statistic
              title="视频总数"
              :value="videoStats.totalVideos"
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
              title="总观看次数"
              :value="videoStats.totalViews"
            >
              <template #prefix>
                <el-icon color="#67C23A"><User /></el-icon>
              </template>
              <template #suffix>次</template>
            </el-statistic>
          </el-card>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-card shadow="hover" class="stat-card">
            <el-statistic
              title="平均完成率"
              :value="videoStats.avgCompletionRate"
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
                :type="hasAiReport ? 'success' : 'info'"
                size="large"
              >
                {{ hasAiReport ? '已生成' : '未生成' }}
              </el-tag>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
    
    <!-- 主内容标签页 -->
    <el-tabs
      v-model="activeTab"
      type="card"
      class="analytics-tabs"
      v-if="!loading && hasRealData"
    >
      <!-- 数据概览 -->
      <el-tab-pane label="数据概览" name="overview">
        <div class="overview-content">
          <el-empty
            description="选择其他标签页查看详细数据"
            :image-size="120"
          >
            <template #image>
              <el-icon :size="120" color="#909399"><DataBoard /></el-icon>
            </template>
          </el-empty>
        </div>
      </el-tab-pane>
      
      <!-- 视频热力图 -->
      <el-tab-pane name="heatmap">
        <template #label>
          <span>
            <el-icon><TrendCharts /></el-icon>
            视频热力图
          </span>
        </template>
        <div class="tab-content">
          <VideoHeatmapChart 
            :course-id="courseId" 
            :key="heatmapKey"
          />
        </div>
      </el-tab-pane>
      
      <!-- 学生完成率 -->
      <el-tab-pane name="completion">
        <template #label>
          <span>
            <el-icon><User /></el-icon>
            学生完成率
          </span>
        </template>
        <div class="tab-content">
          <StudentCompletionTable 
            :course-id="courseId"
            v-if="activeTab === 'completion'"
          />
        </div>
      </el-tab-pane>
      
      <!-- AI分析报告 -->
      <el-tab-pane name="aiReport">
  <template #label>
    <span>
      <el-icon><MagicStick /></el-icon>
      AI分析报告
      <el-badge v-if="hasAiReport" is-dot class="report-badge" />
    </span>
  </template>
  <div class="tab-content">
    <!-- 
      🚩 关键修改：
      1. v-if 使用 store 的 getter (hasAiReport)
      2. 将 store 中计算好的 displayReportData 传递给子组件
      3. 即使子组件原本只接收 courseId，我们也建议传递 data 属性以避免重复请求
    -->
    <BehaviorAnalysisReport
      v-if="hasAiReport"
      :course-id="courseId"
      :report-data="analyticsStore.displayReportData"
    />
    
    <el-empty
      v-else
      description="暂无AI分析报告，点击右上角“AI智能分析”按钮生成"
    >
      <el-button 
        type="primary" 
        @click="showAiAnalysisDialog = true"
        :disabled="!hasRealData"
      >
        立即生成
      </el-button>
    </el-empty>
  </div>
</el-tab-pane>
    </el-tabs>
    
    <!-- 无数据提示 -->
    <el-empty
      v-if="!loading && !hasRealData"
      description="暂无视频分析数据"
      :image-size="200"
    >
      <p style="color: #909399; margin-bottom: 16px;">
        当前课程可能没有视频资源，或者视频分析数据尚未生成
      </p>
      <el-button type="primary" @click="refreshData">
        重新加载
      </el-button>
    </el-empty>
    
    <!-- AI分析确认对话框 -->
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
          :loading="aiAnalysisLoading"
          @click="handleAiAnalysis"
        >
          开始分析
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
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

interface Props {
  courseId: number
}

const props = defineProps<Props>()
const emit = defineEmits(['back'])

const analyticsStore = useVideoAnalyticsStore()

// 状态管理
const activeTab = ref('overview')
const loading = ref(false)
const aiAnalysisLoading = ref(false)
const showAiAnalysisDialog = ref(false)
const heatmapKey = ref(0)

// 视频统计数据
const videoStats = ref({
  totalVideos: 0,
  totalViews: 0,
  avgCompletionRate: 0,
  avgRating: 0
})

// 计算属性
const hasAiReport = computed(() => analyticsStore.behaviorReport !== null)

// 检查是否有真实数据
const hasRealData = computed(() => {
  const videos = analyticsStore.heatmapData?.videos
  return !!(videos && Array.isArray(videos) && videos.length > 0)
})

// 加载所有分析数据
const loadAllData = async () => {
  if (!props.courseId) {
    ElMessage.error('缺少课程ID参数')
    return
  }
  
  console.log('开始加载课程视频分析数据，课程ID:', props.courseId)
  loading.value = true
  
  try {
    // 调用 store 方法加载数据
    await analyticsStore.loadAllCourseAnalytics(props.courseId)
    
    console.log('Store 数据加载完成:', {
      heatmapData: analyticsStore.heatmapData,
      completionData: analyticsStore.completionData,
      averageCompletionRate: analyticsStore.averageCompletionRate
    })
    
    // 检查是否有真实数据
    const videos = analyticsStore.heatmapData?.videos
    const hasData = !!(videos && Array.isArray(videos) && videos.length > 0)
    console.log('是否有真实数据:', hasData)
    
    if (hasData) {
      // 使用真实数据
      updateVideoStats()
      ElMessage.success('数据加载成功')
    } else {
      // 没有真实数据
      ElMessage.warning('当前课程暂无视频分析数据')
    }
    
  } catch (error) {
    console.error('数据加载失败:', error)
    ElMessage.error('数据加载失败')
  } finally {
    loading.value = false
  }
}

// ✅ 修复：更新统计数据
const updateVideoStats = () => {
  const heatmapData = analyticsStore.heatmapData
  const videos = (heatmapData?.videos && Array.isArray(heatmapData.videos)) ? heatmapData.videos : []
  
  // 使用 Store getter 获取平均完成率，防止除以0
  const avgCompletion = analyticsStore.averageCompletionRate || 0
  
  videoStats.value = {
    totalVideos: videos.length,
    totalViews: calculateTotalViews(),
    avgCompletionRate: parseFloat((avgCompletion * 100).toFixed(1)), // 转换为百分比并保留1位小数
    avgRating: 0 
  }
}

// ✅ 修复：计算总观看次数的逻辑
// 接口文档中 video 对象没有 totalViews 属性，必须从 heatmap 累加
const calculateTotalViews = (): number => {
  const heatmapData = analyticsStore.heatmapData
  const videos = (heatmapData?.videos && Array.isArray(heatmapData.videos)) ? heatmapData.videos : []
  
  if (videos.length === 0) return 0
  
  const total = videos.reduce((allVideosTotal, video) => {
    // 确保 heatmap 存在且是数组
    if (video.heatmap && Array.isArray(video.heatmap)) {
      const singleVideoTotal = video.heatmap.reduce((segmentTotal, segment) => {
        return segmentTotal + (segment.viewCount || 0)
      }, 0)
      return allVideosTotal + singleVideoTotal
    }
    return allVideosTotal
  }, 0)
  
  return total
}

// AI分析
const handleAiAnalysis = async () => {
  if (!props.courseId) return
  
  aiAnalysisLoading.value = true
  try {
    await analyticsStore.analyzeBehaviorCorrelation({
      courseId: props.courseId
    })
    ElMessage.success('AI分析完成')
    showAiAnalysisDialog.value = false
    activeTab.value = 'aiReport'
  } catch (error) {
    ElMessage.error('AI分析失败')
  } finally {
    aiAnalysisLoading.value = false
  }
}

// 刷新数据
const refreshData = async () => {
  console.log('手动刷新数据')
  heatmapKey.value++ // 强制重新渲染热力图
  await loadAllData()
}

// 导出数据
const handleExport = () => {
  ElMessage.info('导出功能开发中...')
}

// 监听 store 数据变化
watch(
  () => analyticsStore.heatmapData,
  (newData) => {
    console.log('heatmapData 发生变化:', newData)
    // 安全地检查新数据
    if (newData?.videos && Array.isArray(newData.videos) && newData.videos.length > 0) {
      updateVideoStats()
    }
  },
  { deep: true }
)

// 组件挂载时加载数据
onMounted(() => {
  console.log('CourseVideoAnalyticsPanel 挂载，课程ID:', props.courseId)
  loadAllData()
})
</script>

<style scoped lang="scss">
.course-video-analytics-panel {
  padding: 0;
  background: #f5f7fa;
  min-height: 600px;
  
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
        margin: 0 0 8px;
        font-size: 20px;
        font-weight: 600;
        color: #2c3e50;
        display: flex;
        align-items: center;
        gap: 12px;
      }
      
      .course-info {
        margin: 0 0 8px 0;
        color: #606266;
        font-size: 14px;
      }
      
      .debug-info {
        display: flex;
        gap: 8px;
        flex-wrap: wrap;
        align-items: center;
      }
    }
    
    .header-actions {
      display: flex;
      gap: 12px;
    }
  }
  
  .loading-alert {
    margin-bottom: 20px;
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
    
    .overview-content {
      min-height: 300px;
      display: flex;
      align-items: center;
      justify-content: center;
    }
    
    .tab-content {
      min-height: 400px;
    }
  }
}

@media (max-width: 768px) {
  .course-video-analytics-panel {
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