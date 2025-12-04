<script setup lang="ts">
import { ref, onMounted, computed, nextTick, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useLearnStore } from '@/stores/learn'
import { useAuthStore } from '@/stores/auth'
import { storeToRefs } from 'pinia'
import type { ResourceType, ClassResource } from '@/types/class_resource'
import axios from 'axios';
import { useVideoEventStore } from '@/stores/videoEvents'
import type { VideoEventType } from '@/types/videoEvents'
// 引入服务和图表库
import { gradeAnalysisService } from '@/services/gradeAnalysis.service'
import * as echarts from 'echarts'

const videoEventStore = useVideoEventStore()
const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const learnStore = useLearnStore()
const { user } = storeToRefs(authStore)
const { resources, loading, error } = storeToRefs(learnStore)

// 当前课程ID
const courseId = computed(() => Number(route.params.courseId))
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

// ==================== 成绩分析逻辑开始 ====================

// 1. 主视图状态
const activeMainTab = ref('study')

// 2. 成绩分析数据结构
interface AnalysisData {
  knowledgePoints: any[]
  weakKnowledgePoints: any[]
  averageMastery: number
  totalPoints: number
}

const gradeLoading = ref(false)
const analysisData = ref<AnalysisData>({
  knowledgePoints: [],
  weakKnowledgePoints: [],
  averageMastery: 0,
  totalPoints: 0
})

// ECharts 实例引用
const radarChartRef = ref<HTMLElement | null>(null)
let radarChartInstance: echarts.ECharts | null = null

// 3. 获取成绩分析数据 (知识点雷达图)
const fetchGradeData = async () => {
  if (!user.value?.studentId) return
  
  gradeLoading.value = true
  try {
    // 调用 Service 获取数据
    const res = await gradeAnalysisService.getKnowledgePointRadar(
      user.value.studentId, 
      courseId.value
    )
    
    // 处理数据
    const points = res.knowledgePoints || []
    const weakPoints = res.weakKnowledgePoints || []
    
    // 计算平均掌握度
    let avg = 0
    if (points.length > 0) {
      const sum = points.reduce((acc: number, cur: any) => acc + cur.masteryLevel, 0)
      avg = Math.round(sum / points.length)
    }

    analysisData.value = {
      knowledgePoints: points,
      weakKnowledgePoints: weakPoints,
      averageMastery: avg,
      totalPoints: points.length
    }

    // 数据加载完成后渲染图表
    nextTick(() => {
      initRadarChart()
    })

  } catch (e) {
    console.error('获取成绩分析失败', e)
  } finally {
    gradeLoading.value = false
  }
}

// 4. 初始化雷达图
const initRadarChart = () => {
  if (!radarChartRef.value) return
  
  // 避免重复初始化
  if (radarChartInstance) {
    radarChartInstance.dispose()
  }
  radarChartInstance = echarts.init(radarChartRef.value)

  const points = analysisData.value.knowledgePoints
  
  // 构造 ECharts 数据
  const indicator = points.map((p: any) => ({
    name: p.knowledgePointName,
    max: 100
  }))
  
  const dataValues = points.map((p: any) => p.masteryLevel)

  const option = {
    title: {
      text: '知识点掌握度分布',
      left: 'center',
      top: 10,
      textStyle: { fontSize: 16, color: '#606266' }
    },
    tooltip: {},
    radar: {
      indicator: indicator.length > 0 ? indicator : [{ name: '暂无数据', max: 100 }],
      radius: '65%',
      center: ['50%', '55%'],
      splitArea: {
        areaStyle: {
          color: ['#f8f9fa', '#fff']
        }
      }
    },
    series: [
      {
        name: '掌握度',
        type: 'radar',
        areaStyle: {
          color: 'rgba(64, 158, 255, 0.3)'
        },
        itemStyle: {
          color: '#409EFF'
        },
        lineStyle: {
          width: 2
        },
        data: [
          {
            value: indicator.length > 0 ? dataValues : [0],
            name: '当前掌握度'
          }
        ]
      }
    ]
  }

  radarChartInstance.setOption(option)
}

// 5. 监听 Tab 切换
const handleMainTabChange = (tab: any) => {
  if (tab.paneName === 'analysis') {
    // 给一点延迟确保容器渲染
    setTimeout(() => {
      fetchGradeData()
    }, 100)
  }
}

// 监听窗口大小变化
const handleResize = () => {
  radarChartInstance?.resize()
}

// ==================== 成绩分析逻辑结束 ====================

// ==================== 原有课程逻辑保持不变 ====================

const resourceTypes = ref<ResourceType[]>(['video','doc','pdf','ppt'])
const activeType = ref<ResourceType>('video')
const videoErrors = ref<Record<number, string>>({})

const handleVideoError = (resource: ClassResource, event: Event) => {
  videoErrors.value[resource.resourceId] = "无法加载视频资源"
  console.error("视频加载错误:", resource.url, event)
}

const generateSessionId = () => {
  return Math.random().toString(36).substring(2) + Date.now().toString(36)
}

const sessionId = ref(generateSessionId())
const eventQueue = ref<Promise<any>[]>([]) 
const DEBOUNCE_DELAY = 2000 

const sendVideoEvent = async (
  resource: ClassResource,
  eventType: VideoEventType,
  currentTime: number
) => {
  try {
    if (!user.value?.studentId) {
      throw new Error('用户未登录或未关联学生ID')
    }
    const eventPromise = videoEventStore.recordEvent({
      studentId:user.value.studentId,
      resourceId: resource.resourceId,
      eventType,
      videoTimestamp: Math.floor(currentTime),
      sessionId: sessionId.value,
      duration: resource.duration || 0
    })

    eventQueue.value.push(eventPromise)
    await Promise.allSettled(eventQueue.value)
    eventQueue.value = []
  } catch (error) {
    console.error('发送视频事件失败:', error)
  }
}

const debounce = <T extends (...args: any[]) => void>(fn: T, delay: number) => {
  let timer: ReturnType<typeof setTimeout>
  return (...args: Parameters<T>) => {
    clearTimeout(timer)
    timer = setTimeout(() => fn(...args), delay)
  }
}

const debouncedSendEvent = debounce(sendVideoEvent, DEBOUNCE_DELAY)

const handleVideoPlay = (resource: ClassResource, event: Event) => {
  const video = event.target as HTMLVideoElement
  debouncedSendEvent(resource, 'PLAY', video.currentTime)
}

const handleVideoPause = (resource: ClassResource, event: Event) => {
  const video = event.target as HTMLVideoElement
  debouncedSendEvent(resource, 'PAUSE', video.currentTime)
}

const handleVideoSeeked = (resource: ClassResource, event: Event) => {
  const video = event.target as HTMLVideoElement
  debouncedSendEvent(resource, 'SEEK', video.currentTime)
}

const handleVideoEnded = (resource: ClassResource, event: Event) => {
  const video = event.target as HTMLVideoElement
  debouncedSendEvent(resource, 'ENDED', video.currentTime)
}

const currentResources = ref<ClassResource[]>([])

const loadResources = async () => {
  if (!user.value?.studentId) return
  await learnStore.fetchResourceByTypeAndCourse(
    user.value.studentId,
    courseId.value,
    activeType.value
  )
  currentResources.value = processResources(learnStore.getResourceByType(activeType.value))
}

const switchType = (type: ResourceType) => {
  activeType.value = type
  loadResources()
}

onMounted(() => {
  loadResources()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  radarChartInstance?.dispose()
  
  document.querySelectorAll('video').forEach(video => {
    if (!video.paused) {
      const resourceId = video.dataset.resourceId
      const resource = currentResources.value.find(r => r.resourceId.toString() === resourceId)
      if (resource) {
        sendVideoEvent(resource, 'PAUSE', video.currentTime)
      }
    }
  })
})

const processResources = (resources: ClassResource[] | undefined) => {
  return (resources || []).map(resource => {
    let resourceUrl = resource.url
    if(resource.type === 'video') {
      resourceUrl = resourceUrl
        .replace(/\/+/g, '/')
        .replace(/^\/?/, '/')
      try {
        resourceUrl = resourceUrl.split('/')
          .map(part => part === '' ? '' : encodeURIComponent(part))
          .join('/')
      } catch (e) {
        console.error('URL编码失败:', e)
      }
      if (!resourceUrl.startsWith('http')) {
        resourceUrl = `${API_BASE_URL}${resourceUrl}`
      }
    }
    return { ...resource, url: resourceUrl }
  })
}

const retryLoad = (resource: ClassResource) => {
  delete videoErrors.value[resource.resourceId]
  currentResources.value = processResources([...currentResources.value])
}

const handleDownloadResource = async (resource: ClassResource) => {
  if (resource.type === 'video') return;
  const fileUrl = resource.url.startsWith('http')
    ? resource.url
    : `${API_BASE_URL}${resource.url.startsWith('/') ? '' : '/'}${resource.url}`;
  const fileName = `${resource.name}${getFileExtension(resource.type)}`;
  try {
    const response = await axios.get(fileUrl, {
      responseType: 'blob',
      headers: { 'Cache-Control': 'no-cache' }
    });
    const contentType = response.headers['content-type'] ||
                       response.headers['Content-Type'] ||
                       getMimeType(resource.type);
    const blob = new Blob([response.data], { type: contentType });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', fileName);
    link.style.display = 'none';
    document.body.appendChild(link);
    link.click();
    setTimeout(() => {
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
    }, 100);
  } catch (error) {
    console.error('下载失败:', error);
  }
}

const getFileExtension = (type: ResourceType) => {
  switch(type) {
    case 'pdf': return '.pdf';
    case 'doc': return '.docx';
    case 'ppt': return '.ppt';
    default: return '';
  }
}

const getMimeType = (type: ResourceType) => {
  switch(type) {
    case 'pdf': return 'application/pdf';
    case 'doc': return 'application/vnd.openxmlformats-officedocument.wordprocessingml.document';
    case 'ppt': return 'application/vnd.ms-powerpoint';
    default: return 'application/octet-stream';
  }
}

const goBack = () => {
  router.go(-1)
}

const getTabIcon = (type: ResourceType) => {
  switch(type) {
    case 'video': return 'el-icon-video-camera';
    case 'doc': return 'el-icon-document';
    case 'ppt': return 'el-icon-data-board';
    case 'pdf': return 'el-icon-tickets';
    default: return 'el-icon-folder';
  }
}

const getTabName = (type: ResourceType) => {
  switch(type) {
    case 'video': return '视频';
    case 'doc': return '文档';
    case 'ppt': return '课件PPT';
    case 'pdf': return '课件PDF';
    default: return '其他';
  }
}

const getDocIcon = (type: ResourceType) => {
  switch(type) {
    case 'doc': return 'el-icon-document';
    case 'ppt': return 'el-icon-data-board';
    case 'pdf': return 'el-icon-tickets';
    default: return 'el-icon-folder';
  }
}
</script>

<template>
  <div class="course-container">
    <!-- 顶部导航 -->
    <div class="course-header">
      <el-button class="back-btn" @click="goBack" plain>
        <i class="el-icon-arrow-left"></i>
        返回课程列表
      </el-button>
      <h1 class="course-title">智能学习平台</h1>
    </div>

    <!-- === 一级导航 Tabs === -->
    <div class="main-tabs-wrapper">
      <el-tabs v-model="activeMainTab" @tab-click="handleMainTabChange" class="main-tabs">
        
        <!-- Tab 1: 课程学习 -->
        <el-tab-pane label="课程学习" name="study">
          
          <!-- 资源类型标签 -->
          <div class="resource-tabs">
            <el-radio-group v-model="activeType" @change="switchType">
              <!-- 修改点：将 :label="type" 改为 :value="type" -->
              <el-radio-button 
                v-for="type in resourceTypes" 
                :key="type" 
                :value="type"
              >
                <i :class="getTabIcon(type)" class="tab-icon"></i>
                {{ getTabName(type) }}
              </el-radio-button>
            </el-radio-group>
          </div>

          <!-- 主要内容区 -->
          <div class="main-content">
            <!-- 加载/错误状态 -->
            <div v-if="loading" class="loading-state">
              <el-skeleton :rows="3" animated />
            </div>
            <div v-else-if="error" class="error-state">
              <el-alert :title="error" type="error" show-icon />
            </div>

            <!-- 资源展示区 -->
            <div v-else class="resource-content">
              <!-- 视频资源 -->
              <template v-if="activeType === 'video'">
                <div v-if="currentResources.length > 0" class="video-grid">
                  <div v-for="resource in currentResources" :key="resource.resourceId" class="video-card">
                    <div class="video-header">
                      <h3 class="video-title">{{ resource.name }}</h3>
                    </div>
                    <div class="video-wrapper">
                      <video
                        controls
                        :src="resource.url"
                        @error="handleVideoError(resource, $event)"
                        @play="handleVideoPlay(resource, $event)"
                        @pause="handleVideoPause(resource, $event)"
                        @seeked="handleVideoSeeked(resource, $event)"
                        @ended="handleVideoEnded(resource, $event)"
                        :data-resource-id="resource.resourceId"
                        class="course-video"
                        crossorigin="anonymous"
                      />
                    </div>
                    <div v-if="videoErrors[resource.resourceId]" class="video-error">
                      <el-alert :title="videoErrors[resource.resourceId]" type="error" show-icon />
                      <el-button @click="retryLoad(resource)" size="small">重试加载</el-button>
                    </div>
                  </div>
                </div>
                <div v-else class="empty-state">
                  <el-empty description="暂无视频资源" />
                </div>
              </template>

              <!-- 其他资源 -->
              <template v-else>
                <div v-if="currentResources.length > 0" class="document-grid">
                  <div v-for="resource in currentResources" :key="resource.resourceId" class="document-card">
                    <div class="document-icon">
                      <i :class="getDocIcon(resource.type)"></i>
                    </div>
                    <div class="document-info">
                      <div class="document-name">{{ resource.name }}</div>
                      <el-button
                        @click="handleDownloadResource(resource)"
                        type="primary"
                        size="small"
                        icon="el-icon-download"
                      >
                        下载
                      </el-button>
                    </div>
                  </div>
                </div>
                <div v-else class="empty-state">
                  <el-empty :description="`暂无${getTabName(activeType)}资源`" />
                </div>
              </template>
            </div>
          </div>
        </el-tab-pane>

        <!-- Tab 2: 成绩分析 (修改后的新界面) -->
        <el-tab-pane label="成绩分析" name="analysis">
          <div class="analysis-container" v-loading="gradeLoading">
            
            <!-- 顶部概览卡片 -->
            <div class="score-overview">
              <div class="score-card total">
                <div class="label">知识点平均掌握度</div>
                <div class="value">{{ analysisData.averageMastery }}%</div>
              </div>
              <div class="score-card">
                <div class="label">知识点总数</div>
                <div class="value sub">{{ analysisData.totalPoints }}</div>
              </div>
              <div class="score-card">
                <div class="label">待加强知识点</div>
                <div class="value sub" style="color: #F56C6C">
                  {{ analysisData.weakKnowledgePoints.length }}
                </div>
              </div>
            </div>

            <!-- 核心分析区域：雷达图 + 薄弱点 -->
            <div class="analysis-content-grid">
              
              <!-- 左侧：雷达图 -->
              <div class="card-box chart-section">
                <div v-if="analysisData.knowledgePoints.length > 0" ref="radarChartRef" class="radar-chart"></div>
                <div v-else class="chart-empty">
                   <el-empty description="暂无知识点数据" />
                </div>
              </div>

              <!-- 右侧：薄弱环节建议 -->
              <div class="card-box suggestion-section">
                <h3 class="section-title">
                  <i class="el-icon-warning-outline" style="color: #E6A23C; margin-right: 8px;"></i> 
                  薄弱环节与建议
                </h3>
                
                <div v-if="analysisData.weakKnowledgePoints.length > 0" class="weak-points-list">
                  <div 
                    v-for="point in analysisData.weakKnowledgePoints" 
                    :key="point.knowledgePointId" 
                    class="weak-point-item"
                  >
                    <div class="point-header">
                      <span class="point-name">{{ point.knowledgePointName }}</span>
                      <el-tag type="danger" size="small" effect="plain">掌握度: {{ point.masteryLevel }}%</el-tag>
                    </div>
                    <div class="point-suggestion">
                      {{ point.aiSuggestion || '建议加强该知识点的复习，完成更多相关练习。' }}
                    </div>
                    <el-progress 
                      :percentage="point.masteryLevel" 
                      status="exception" 
                      :stroke-width="6"
                      :show-text="false" 
                    />
                  </div>
                </div>
                
                <div v-else class="all-good-state">
                  <i class="el-icon-circle-check" style="font-size: 48px; color: #67C23A; margin-bottom: 10px;"></i>
                  <p>太棒了！当前没有发现明显的薄弱知识点。</p>
                </div>
              </div>

            </div>

          </div>
        </el-tab-pane>

      </el-tabs>
    </div>
  </div>
</template>

<style scoped>
/* 基础样式 */
.course-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB', Arial, sans-serif;
  color: #333;
}

/* 顶部导航 */
.course-header {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e8e8e8;
}

.back-btn {
  margin-right: 24px;
  padding: 8px 16px;
  border-radius: 4px;
  color: #409EFF;
  border-color: #409EFF;
}

.back-btn:hover {
  background-color: #ecf5ff;
}

.course-title {
  margin: 0;
  font-size: 24px;
  font-weight: 500;
  color: #303133;
}

/* Tabs 容器 */
.main-tabs-wrapper {
  background: #fff;
  padding: 10px 24px;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  min-height: 600px;
}

.resource-tabs {
  margin-bottom: 24px;
}

.tab-icon {
  margin-right: 6px;
}

.main-content {
  box-shadow: none;
  padding: 20px 0;
}

/* 视频卡片 */
.video-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(400px, 1fr));
  gap: 24px;
}

.video-card {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.08);
  transition: transform 0.3s, box-shadow 0.3s;
}

.video-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 4px 16px 0 rgba(0, 0, 0, 0.12);
}

.video-header {
  padding: 16px 20px;
  background: #f8f9fa;
  border-bottom: 1px solid #e8e8e8;
}

.video-title {
  margin: 0;
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}

.video-wrapper {
  position: relative;
  padding-bottom: 56.25%;
  height: 0;
  background: #000;
}

.course-video {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  outline: none;
}

/* 文档卡片 */
.document-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.document-card {
  display: flex;
  align-items: center;
  padding: 16px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px 0 rgba(0, 0, 0, 0.08);
  transition: all 0.3s;
  border: 1px solid #ebeef5;
}

.document-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 12px 0 rgba(0, 0, 0, 0.12);
}

.document-icon {
  margin-right: 16px;
  font-size: 32px;
  color: #409EFF;
}

.document-info {
  flex: 1;
}

.document-name {
  font-size: 14px;
  margin-bottom: 8px;
  color: #303133;
  font-weight: 500;
}

/* 状态样式 */
.empty-state {
  padding: 60px 0;
  text-align: center;
}

.video-error {
  padding: 16px;
  background: #fef0f0;
  border-top: 1px solid #fde2e2;
}

/* ================== 成绩分析页面样式 ================== */
.analysis-container {
  padding: 20px;
}

/* 概览卡片 */
.score-overview {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 24px;
  margin-bottom: 24px;
}

.score-card {
  background: #fcfcfc;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
}

.score-card:hover {
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
  transform: translateY(-2px);
}

.score-card.total {
  background: linear-gradient(135deg, #409EFF 0%, #79bbff 100%);
}

.score-card.total .label, 
.score-card.total .value {
  color: #fff;
}

.label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 12px;
}

.value {
  font-size: 36px;
  font-weight: bold;
  color: #303133;
}

.value.sub {
  font-size: 28px;
  color: #409EFF;
}

/* 分析内容网格 (雷达图 + 列表) */
.analysis-content-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
}

.card-box {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  border: 1px solid #ebeef5;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.03);
  height: 450px; /* 固定高度确保对齐 */
  display: flex;
  flex-direction: column;
}

.radar-chart {
  width: 100%;
  height: 100%;
  min-height: 380px;
}

.chart-empty {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.section-title {
  margin: 0 0 16px 0;
  font-size: 18px;
  color: #303133;
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

/* 薄弱点列表 */
.weak-points-list {
  overflow-y: auto;
  flex: 1;
  padding-right: 8px;
}

.weak-point-item {
  background: #fef0f0;
  border: 1px solid #ffe6e6;
  border-radius: 6px;
  padding: 12px 16px;
  margin-bottom: 12px;
}

.point-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.point-name {
  font-weight: bold;
  color: #303133;
  font-size: 14px;
}

.point-suggestion {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  margin-bottom: 8px;
}

.all-good-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #67C23A;
}

/* 滚动条美化 */
.weak-points-list::-webkit-scrollbar {
  width: 6px;
}
.weak-points-list::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}

/* 响应式设计 */
@media (max-width: 900px) {
  .course-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .back-btn {
    margin-right: 0;
    margin-bottom: 12px;
  }

  .video-grid,
  .document-grid {
    grid-template-columns: 1fr;
  }

  .analysis-content-grid {
    grid-template-columns: 1fr;
  }
  
  .card-box {
    height: auto;
    min-height: 400px;
  }
}
</style>