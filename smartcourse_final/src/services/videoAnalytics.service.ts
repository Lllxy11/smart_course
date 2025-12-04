import axios from 'axios'
import type {
  HeatmapResponse,
  StudentCompletionDTO,
  AnalysisResultDTO,
  BehaviorCorrelationRequest,
  BehaviorReportDTO
} from '@/types/video_analytics'

// ✅ 修复：如果没有环境变量，默认指向 localhost:8080
const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

console.debug('[VideoAnalyticsService] API_BASE =', API_BASE)

const axiosInstance = axios.create({
  baseURL: API_BASE, // 这里变为空字符串后，axios 会请求当前域名(localhost:5173)
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
axiosInstance.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers = config.headers ?? {}
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

/**
 * 辅助函数：统一处理 response.data，并在数据格式异常时抛出包含原始 responseText 的错误，便于排查 HTML 返回的问题
 */
function extractData<T>(response: any, expectArray = false): T {
  const data = response?.data ?? response

  // 如果后端错误地返回了 HTML（如 index.html），把原始字符串包含到错误中
  if (typeof data === 'string' && data.trim().startsWith('<!DOCTYPE')) {
    throw new Error(`后端返回 HTML 而非 JSON，可能是接口未命中或被重定向，响应内容（前200字符）: ${data.trim().slice(0, 200)}`)
  }

  if (expectArray && !Array.isArray(data)) {
    // 如果是可读的字符串（例如返回了错误页面），也包含以便排查
    const preview = typeof data === 'string' ? data.slice(0, 200) : JSON.stringify(data).slice(0, 200)
    throw new Error(`完成率数据格式错误，应为数组，但收到：${preview}`)
  }

  return data as T
}

export const VideoAnalyticsService = {
  /**
   * 获取课程视频学习热力图
   * @param courseId
   */
  async getVideoHeatmap(courseId: number): Promise<HeatmapResponse> {
    try {
      // 使用相对路径（开发时走 Vite proxy），若已设置 API_BASE 则 axiosInstance 会加上 baseURL
      const resp = await axiosInstance.get<HeatmapResponse>(`/api/analysis/video/heatmap/${courseId}`)
      return extractData<HeatmapResponse>(resp, false)
    } catch (err: any) {
      console.error('[VideoAnalyticsService] getVideoHeatmap error:', err)
      throw err instanceof Error ? err : new Error(String(err))
    }
  },

  /**
   * 获取学生视频完成率统计（返回数组）
   * @param courseId
   */
  async getVideoCompletion(courseId: number): Promise<StudentCompletionDTO[]> {
    try {
      const resp = await axiosInstance.get<StudentCompletionDTO[]>(`/api/analysis/video/completion/${courseId}`)
      // 严格校验：必须是数组
      return extractData<StudentCompletionDTO[]>(resp, true)
    } catch (err: any) {
      console.error('[VideoAnalyticsService] getVideoCompletion error:', err)
      throw err instanceof Error ? err : new Error(String(err))
    }
  },

  /**
   * 分析学习行为与成绩关联（AI 分析）
   * @param request
   */
  async analyzeBehaviorCorrelation(request: BehaviorCorrelationRequest): Promise<AnalysisResultDTO> {
    try {
      const resp = await axiosInstance.post<AnalysisResultDTO>(`/api/analysis/behavior/correlation`, request)
      return extractData<AnalysisResultDTO>(resp, false)
    } catch (err: any) {
      console.error('[VideoAnalyticsService] analyzeBehaviorCorrelation error:', err)
      throw err instanceof Error ? err : new Error(String(err))
    }
  },

  /**
   * 获取 AI 行为分析报告
   * @param courseId
   */
  async getBehaviorReport(courseId: number): Promise<BehaviorReportDTO> {
    try {
      const resp = await axiosInstance.get<BehaviorReportDTO>(`/api/analysis/behavior/report/${courseId}`)
      return extractData<BehaviorReportDTO>(resp, false)
    } catch (err: any) {
      console.error('[VideoAnalyticsService] getBehaviorReport error:', err)
      throw err instanceof Error ? err : new Error(String(err))
    }
  }
}

export default VideoAnalyticsService
