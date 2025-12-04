import { defineStore } from "pinia";
import { VideoAnalyticsService } from "@/services/videoAnalytics.service";
import axios from 'axios'
import type { 
  VideoAnalyticsDTO, 
  VideoResourceAnalyticsDTO,
  HeatmapResponse,
  StudentCompletionDTO,
  AnalysisResultDTO,
  BehaviorCorrelationRequest,
  BehaviorReportDTO
} from "@/types/video_analytics";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081';

export const useVideoAnalyticsStore = defineStore('videoAnalytics', {
  state: () => ({
    // 原有状态（保留）
    analyticsData: null as VideoAnalyticsDTO | null,
    teacherAnalyticsData: null as VideoResourceAnalyticsDTO | null,
    loading: false,
    error: null as string | null,

    // 新增：学习分析模块状态
    heatmapData: null as HeatmapResponse | null,
    // ✅ 修复：确保初始值是空数组
    completionData: [] as StudentCompletionDTO[],
    aiAnalysisResult: null as AnalysisResultDTO | null,
    behaviorReport: null as BehaviorReportDTO | null,
    heatmapLoading: false,
    completionLoading: false,
    aiAnalysisLoading: false,
    reportLoading: false,
  }),

  getters: {
    // ✅ 1. 补回丢失的 getter，并添加 :boolean 类型注解
    hasHeatmapData: (state): boolean => {
      return state.heatmapData !== null && 
             state.heatmapData.videos !== undefined &&
             state.heatmapData.videos.length > 0
    },
    
    // ✅ 2. 补回丢失的 getter，并添加 :boolean 类型注解
    hasCompletionData: (state): boolean => {
      return Array.isArray(state.completionData) && state.completionData.length > 0
    },
    
    // ✅ 3. 补回丢失的 getter，并添加 :StudentCompletionDTO[] 类型注解
    sortedCompletionData: (state): StudentCompletionDTO[] => {
      if (!Array.isArray(state.completionData)) {
        return []
      }
      return [...state.completionData].sort((a, b) => b.completionRate - a.completionRate)
    },

    // ✅ 4. 关键修复：补回 averageCompletionRate 并显式添加 :number 返回类型
    // 这解决了 "VideoAnalyticsDTO | null" 上不存在属性的 TS 报错
    averageCompletionRate: (state): number => {
      if (!Array.isArray(state.completionData) || state.completionData.length === 0) {
        return 0
      }
      const sum = state.completionData.reduce((acc, student) => acc + student.completionRate, 0)
      return sum / state.completionData.length
    },

    // 5. 判断是否有报告
    hasAiReport: (state): boolean => {
      return state.behaviorReport !== null || state.aiAnalysisResult !== null
    },

    // 6. 统一获取展示数据（包含 JSON 解析逻辑）
    displayReportData: (state): any => {
      // 优先显示刚刚生成的实时分析结果
      if (state.aiAnalysisResult) {
        let parsedChartData = []
        try {
          const rawData = state.aiAnalysisResult.chartData
          // 解析后端传来的 JSON 字符串
          parsedChartData = typeof rawData === 'string' ? JSON.parse(rawData) : rawData
        } catch (e) {
          console.error('解析图表数据失败:', e)
        }

        return {
          summary: state.aiAnalysisResult.summaryReport,
          comment: state.aiAnalysisResult.aiComment,
          correlation: state.aiAnalysisResult.correlationValue,
          chartData: parsedChartData, 
          generatedAt: state.aiAnalysisResult.generatedAt,
          type: 'instant' 
        }
      }
      
      // 其次显示历史报告
      if (state.behaviorReport) {
        return {
          summary: state.behaviorReport.summary,
          comment: null, 
          correlation: null, 
          chartData: [], 
          details: state.behaviorReport.details,
          generatedAt: state.behaviorReport.generatedAt,
          type: 'history'
        }
      }
      return null
    }
  },

  actions: {
    // ============ 原有方法（保留） ============
    async fetchAnalytics(resourceId: number, studentId?: number) {
      this.loading = true
      this.error = null
      try {
        const url = studentId 
          ? `${API_BASE_URL}/api/video/resources/${resourceId}/students/${studentId}`
          : `${API_BASE_URL}/api/video/resources/${resourceId}`
        const response = await axios.get<VideoAnalyticsDTO>(url)
        this.analyticsData = response.data
      } catch (err) {
        this.error = err instanceof Error ? err.message : "获取分析数据失败"
        throw err
      } finally {
        this.loading = false
      }
    },

    async fetchTeacherAnalytics(resourceId: number) {
      this.loading = true
      this.error = null
      try {
        console.log('发送请求获取resourceId:', resourceId);
        const url = `${API_BASE_URL}/api/video/resources/${resourceId}/teacher`
        const response = await axios.get<VideoResourceAnalyticsDTO>(url, {
          headers: {
            'Accept': 'application/json',
            'Content-Type': 'application/json'
          }
        })
        this.teacherAnalyticsData = response.data
        console.log('收到响应:', response.data);
      } catch (err) {
        this.error = err instanceof Error ? err.message : "失败"
        throw err
      } finally {
        this.loading = false
      }
    },

    async fetchHotSpots(resourceId: number) {
      try {
        const response = await axios.get(
          `${API_BASE_URL}/api/video/resources/${resourceId}/hotspots`
        )
        return response.data
      } catch (err) {
        console.error(err)
        return []
      }
    },

    async generateVideoAnalytics() {
      try {
        await axios.post(`${API_BASE_URL}/api/generate`)
      } catch (err) {
        console.error(err)
        throw err
      }
    },

    // ============ 新增：学习分析模块方法 ============
    
    async fetchVideoHeatmap(courseId: number) {
      this.heatmapLoading = true
      this.error = null
      try {
        const result = await VideoAnalyticsService.getVideoHeatmap(courseId)
        if (result && result.videos) {
          this.heatmapData = result
        } else {
          this.heatmapData = { courseId, videos: [] }
        }
        return this.heatmapData
      } catch (err) {
        this.error = err instanceof Error ? err.message : "获取视频热力图失败"
        console.error('获取热力图失败:', err)
        this.heatmapData = { courseId, videos: [] }
        throw err
      } finally {
        this.heatmapLoading = false
      }
    },

    async fetchVideoCompletion(courseId: number) {
      this.completionLoading = true
      this.error = null
      try {
        const result = await VideoAnalyticsService.getVideoCompletion(courseId)
        if (Array.isArray(result)) {
          this.completionData = result
        } else {
          console.warn('完成率数据格式错误，应为数组:', result)
          this.completionData = []
        }
        return this.completionData
      } catch (err) {
        this.error = err instanceof Error ? err.message : "获取完成率数据失败"
        console.error('获取完成率失败:', err)
        this.completionData = []
        throw err
      } finally {
        this.completionLoading = false
      }
    },

    async analyzeBehaviorCorrelation(request: BehaviorCorrelationRequest) {
      this.aiAnalysisLoading = true
      this.error = null
      try {
        const result = await VideoAnalyticsService.analyzeBehaviorCorrelation(request)
        this.aiAnalysisResult = result
        return this.aiAnalysisResult
      } catch (err) {
        this.error = err instanceof Error ? err.message : "AI分析失败"
        console.error('AI分析失败:', err)
        throw err
      } finally {
        this.aiAnalysisLoading = false
      }
    },

    async fetchBehaviorReport(courseId: number) {
      this.reportLoading = true
      this.error = null
      try {
        this.behaviorReport = await VideoAnalyticsService.getBehaviorReport(courseId)
        return this.behaviorReport
      } catch (err) {
        this.error = err instanceof Error ? err.message : "获取分析报告失败"
        console.error('获取报告失败:', err)
        throw err
      } finally {
        this.reportLoading = false
      }
    },

    async loadAllCourseAnalytics(courseId: number) {
      try {
        const results = await Promise.allSettled([
          this.fetchVideoHeatmap(courseId),
          this.fetchVideoCompletion(courseId),
          this.fetchBehaviorReport(courseId)
        ])
        
        results.forEach((result, index) => {
          if (result.status === 'rejected') {
            const names = ['热力图', '完成率', 'AI报告']
            console.warn(`${names[index]}加载失败:`, result.reason)
          }
        })
      } catch (err) {
        console.error('加载课程分析数据失败:', err)
        throw err
      }
    },

    clearAnalysisData() {
      this.heatmapData = null
      this.completionData = [] 
      this.aiAnalysisResult = null
      this.behaviorReport = null
      this.error = null
    },

    clearAllData() {
      this.analyticsData = null
      this.teacherAnalyticsData = null
      this.clearAnalysisData()
    }
  }
})