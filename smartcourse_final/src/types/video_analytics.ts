// ============ 原有类型（保留） ============
export interface VideoAnalyticsDTO {
  totalViewers: number
  averageWatchTime: number
  completionRate: number
  hotSpots: HotSpot[]
  studentWatchCount: number
  studentLastWatchTime: number
  studentProgressRate: number
}

export interface HotSpot {
  startTime: number
  endTime: number
  replayCount: number
}

export interface VideoResourceAnalyticsDTO {
  totalViewers: number
  averageWatchTime: number
  completionRate: number
  hotSpots: HotSpot[]
}

// ============ 新增：视频学习分析模块类型 ============

/**
 * 视频热力图时间段数据点
 * 用于统计某个时间段的观看次数
 */
export interface HeatmapPoint {
  timeSegment: string  // 时间段，格式："00:00-00:30"
  viewCount: number    // 该时间段的观看次数
}

/**
 * 单个视频的热力图数据
 */
export interface VideoHeatmap {
  videoId: number
  videoName: string
  heatmap: HeatmapPoint[]  // 该视频的所有时间段热力数据
}

/**
 * 课程视频热力图响应数据
 * 对应接口：GET /api/analysis/video/heatmap/{courseId}
 */
export interface HeatmapResponse {
  courseId: number
  videos: VideoHeatmap[]  // 课程中所有视频的热力图
}

/**
 * 学生视频完成率统计
 * 对应接口：GET /api/analysis/video/completion/{courseId}
 */
export interface StudentCompletionDTO {
  studentId: number
  studentName: string
  completionRate: number  // 完成率，范围 0-1
  avgWatchTime: number    // 平均观看时长（秒）
}

/**
 * 学习行为与成绩关联分析请求参数
 * 对应接口：POST /api/analysis/behavior/correlation
 */
export interface BehaviorCorrelationRequest {
  courseId: number
  //后端修改API导致的前端修改
  // useAI?: boolean  // 是否启用AI分析，默认true
  // correlationMethod?: 'pearson' | 'spearman' | 'regression'  // 分析方法
}

/**
 * 相关性图表数据点
 */
export interface ChartDataPoint {
  x: string           // X轴变量名
  y: string           // Y轴变量名
  correlation: number // 相关系数
}

/**
 * AI行为分析结果
 * 对应接口：POST /api/analysis/behavior/correlation 响应
 */
export interface AnalysisResultDTO {
  courseId: number
  summaryReport: string      // 分析摘要报告
  aiComment: string          // AI评论和建议
  correlationValue: number   // 相关系数值
  chartData: string // 图表数据
  generatedAt: string        // 生成时间（ISO 8601格式）
}

/**
 * 单个指标的相关性详情
 */
export interface MetricCorrelation {
  metric: string         // 指标名称，如 "completionRate"
  correlation: number    // 相关系数
  interpretation: string // 解释说明
}

/**
 * AI行为分析报告
 * 对应接口：GET /api/analysis/behavior/report/{courseId}
 */
export interface BehaviorReportDTO {
  courseId: number
  generatedAt: string           // 报告生成时间
  summary: string               // 报告摘要
  details: MetricCorrelation[]  // 各指标详细相关性分析
}

/**
 * 统一错误响应格式
 */
export interface ErrorResponse {
  code: number
  message: string
  timestamp: string
}