// AI智能批改与反馈模块类型定义 - 与后端API匹配

// ==================== 1. 自动批改客观题 ====================

/**
 * 自动批改客观题请求参数
 */
export interface AutoGradeRequest {
  studentIds?: number[] // 指定学生 ID，默认全部
  questionIds?: number[] // 需要批改的客观题的ID列表
  questions?: AutoGradeQuestionConfig[] // 可选：临时覆盖题目答案
  criteria?: Record<string, number> // AI批改权重/评分维度，如 {"accuracy": 0.8, "speed": 0.2}
  dryRun?: boolean // 仅试算不写库
}

/**
 * 自动批改题目配置
 */
export interface AutoGradeQuestionConfig {
  questionId: number
  questionText?: string
  standardAnswer: string
  isSubjective?: boolean
  maxScore?: number
  scoringPoints?: ScoringPointConfig[]
}

/**
 * 自动批改响应
 */
export interface AutoGradeResponse {
  taskId: number
  analyzedSubmissions?: number // 已扫描的提交数
  gradedQuestions?: number // 已批改题目数量
  gradedCount?: number // 向后兼容
  totalSubmission?: number // 总提交数量
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
  startedAt?: string
  finishedAt?: string
  gradingFailures?: AutoGradeFailure[]
  parsingFailures?: ParsingFailure[]
  questionResults?: QuestionGradeSummary[]
}

export interface AutoGradeFailure {
  questionId?: number
  studentId?: number
  reason: string
  type?: string
}

export interface ParsingFailure {
  questionId?: number
  detail: string
  studentId?: number
}

export interface QuestionGradeSummary {
  submissionId?: number
  studentId?: number
  studentName?: string
  questionId: number
  score: number
  isCorrect?: boolean
  feedback?: string
  pointScores?: ScoringPointResult[]
}

export interface ScoringPointConfig {
  point: string
  score: number
}

export interface ScoringPointResult {
  point: string
  score: number
  comment?: string
}

// ==================== 2. 主观题 AI 辅助批改 ====================

/**
 * 主观题AI辅助批改请求参数
 */
export interface SubjectiveGradeRequest {
  criteria: Record<string, number> // 主观题评分维度及权重，如 {"logic": 0.3, "expression": 0.2, "content": 0.5}
  files?: number[] // 指定文件或题号索引
  requireReview?: boolean // 是否标记"需教师复核"
}

/**
 * 主观题AI辅助批改响应
 */
export interface SubjectiveGradeResponse {
  submissionId: number
  aiGradingResultId: number
  subjectiveScores: Record<string, number> // 各题得分，如 {"Q5": 18.5, "Q6": 20.0}
  aiSummary: string // AI评价总结
  requiresTeacherReview: boolean // 是否需要教师复核
}

// ==================== 3. 教师复核/二次批改 ====================

/**
 * 题目调整项
 */
export interface QuestionAdjustment {
  questionId: number // 题目ID
  adjustedScore: number // 调整后的分数
  comment?: string // 该题的复核评语
}

/**
 * 教师复核请求参数
 */
export interface ReviewGradeRequest {
  reviewerId: number | null // 教师ID（可以为null）
  adjustedScores?: Record<string, number> // 手动调整后的得分，如 {"TOTAL": 5.0} 或 {"Q5": 20.0, "Q6": 20.0}
  questionAdjustments?: QuestionAdjustment[] // 按题目调整分数（与 adjustedScores 二选一）
  comment?: string // 复核说明
  finalDecision?: 'ACCEPT' | 'ADJUST' | 'REJECT' // 处理结果
  applyToSubmission?: boolean // 是否应用到数据库（默认 true）
}

/**
 * 主观题复核请求参数（新API）
 */
export interface ReviewShortAnswerRequest {
  answerId: number // 答案ID
  newScore: number // 新的分数
  reviewComment?: string // 复核评语
  reviewReason?: string // 复核原因
}

/**
 * 单题批改请求
 */
export interface SingleQuestionGradeRequest {
  questionContext?: string // 题目上下文/questions_info
  studentAnswerText?: string // 学生答案
  scoringPoints?: ScoringPointConfig[] // 细化得分点
  forceRegrade?: boolean // 是否强制重新批改
}

/**
 * 单题批改响应
 */
export interface SingleQuestionGradeResponse {
  answerId: number
  questionId: number
  score: number
  isCorrect?: boolean
  feedback?: string
  pointScores?: ScoringPointResult[]
  rawResponse?: any
}

/**
 * 已批改的主观题信息
 */
export interface GradedShortAnswer {
  answerId: number
  studentId: number
  studentName: string
  questionId: number
  questionText: string
  studentAnswer: string
  originalScore: number // 原始分数（首次批改时的分数）
  currentScore: number // 当前分数（复核后的分数）
  maxScore: number
  isReviewed: boolean // 是否已复核
  reviewerId?: number // 复核人ID
  reviewerName?: string // 复核人姓名
  reviewedAt?: string // 复核时间
  reviewComment?: string // 复核评语
  reviewReason?: string // 复核原因
  reviewHistory?: ReviewHistoryItem[] // 复核历史记录
}

/**
 * 复核历史记录项
 */
export interface ReviewHistoryItem {
  reviewerId: number
  reviewerName?: string
  reviewedAt: string
  reviewComment?: string
  reviewReason?: string
  scoreBefore: number // 复核前的分数
  scoreAfter: number // 复核后的分数
}

/**
 * 教师复核响应
 */
export interface ReviewGradeResponse {
  resultId: number
  finalScores: Record<string, number> // 最终得分
  teacherComment: string // 教师评语
  reviewedAt: string // 复核时间
}

// ==================== 4. 查询提交 AI 评分 ====================

/**
 * 主观题复核记录
 */
export interface SubjectiveReview {
  reviewerId: number
  reviewerName?: string
  comment: string
  adjustedScore: number
  reviewedAt: string
}

/**
 * 提交的AI评分结果
 */
export interface SubmissionGradeResult {
  submissionId: number
  resultId?: number // AI评分结果ID（用于复核操作）
  objectiveScores: Record<string, number> // 客观题得分，如 {"singleChoice": 45, "multiChoice": 30}
  subjectiveScores: Record<string, number> // 主观题得分，如 {"Q5": 20, "Q6": 20}
  totalScore: number // 总分
  aiSummary: string // AI总结
  requiresTeacherReview: boolean // 是否需要教师复核
  subjectiveReviews?: SubjectiveReview[] // 教师复核记录列表
  rawAiResponse?: any // 原始AI JSON（如果 includeRaw=true）
}

/**
 * 题目批改结果详情
 */
export interface QuestionGradingResult {
  questionId: number
  studentAnswerId?: number
  questionTitle?: string // 题目标题/题干
  questionType?: string // 题目类型
  studentAnswer?: string // 学生答案内容
  maxScore: number // 题目总分（满分）
  score?: number | null // 该题得分
  feedback?: string | null // 批改反馈
  isCorrect?: boolean | null // 是否正确
  success?: boolean // 批改是否成功
}

/**
 * 提交批改详情响应
 */
export interface SubmissionGradingDetailResponse {
  submissionId: number
  totalGrade?: number // 总分
  overallFeedback?: string | null // 总体反馈
  questionResults: QuestionGradingResult[] // 题目批改结果列表
  gradedQuestionCount?: number // 已批改题目数量
}

/**
 * 单题手动批改项（与后端 QuestionGrading 对齐）
 */
export interface ManualGradeQuestionGrading {
  studentAnswerId?: number // 可选：答案ID（如果有）
  questionId?: number // 题目ID（至少需要一个 questionId）
  score: number // 得分
  feedback?: string // 批改评语
  isCorrect?: boolean // 是否正确
}

/**
 * 手动批改请求参数（与后端 ManualGradeSubmissionRequest 对齐）
 */
export interface ManualGradeRequest {
  teacherId: number | null // 教师ID
  questionGradings?: ManualGradeQuestionGrading[] // 逐题批改结果
  totalGrade?: number // 可选：总分（如果只调总分）
  overallFeedback?: string // 可选：整体评语
}

/**
 * 手动批改响应
 */
export interface ManualGradeResponse {
  submissionId: number
  questionId: number
  questionTitle?: string
  questionType?: string
  studentAnswer?: string
  maxScore: number
  score: number
  feedback?: string
  isCorrect?: boolean
  success: boolean
  message?: string
}

export interface SubmissionQuestionDetail {
  questionId: number
  questionText?: string
  score: number
  isCorrect?: boolean
  feedback?: string
  pointScores?: ScoringPointResult[]
}

// ==================== 5. 生成个性化反馈 ====================

/**
 * 个性化反馈生成请求参数
 */
export interface FeedbackRequest {
  tone?: 'ENCOURAGING' | 'NEUTRAL' | 'STRICT' // 反馈语气
  includeResources?: boolean // 是否附带推荐资源
  includePlan?: boolean // 是否生成学习计划
}

/**
 * 推荐的学习资源
 * 后端增强：在 BatchRecommendationResponse.ResourceSummary 中添加推荐权重和原因
 */
export interface RecommendedResource {
  resourceId: number
  title: string
  type: 'video' | 'pdf' | 'ppt' | 'article' | 'exercise' | 'document'
  url?: string
  description?: string
  duration?: string // 视频时长或阅读时长
  // 后端增强字段
  weight?: number // 推荐权重
  reason?: string // 推荐原因
}

/**
 * 个性化反馈响应
 */
export interface FeedbackResponse {
  feedbackId: number
  studentId: number
  taskId: number
  feedbackText: string // 反馈文本内容
  recommendedResources: RecommendedResource[] // 推荐的学习资源列表
  learningPlan: string // 学习计划
  generatedAt: string // 生成时间
}

// ==================== 6. 查看任务反馈列表 ====================

/**
 * 任务反馈列表查询请求参数
 */
export interface TaskFeedbackListRequest {
  page?: number // 页码，默认1
  size?: number // 每页数量，默认20
  studentId?: number // 按学生筛选
  status?: 'PENDING' | 'GENERATED' | 'FAILED' // 反馈状态
}

/**
 * 反馈摘要信息
 * 后端增强：在 FeedbackListResponse.FeedbackSummary 中添加学生姓名、是否有推荐资源、反馈状态等字段
 */
export interface FeedbackSummary {
  feedbackId: number
  studentId: number
  studentName?: string // 后端增强：学生姓名
  summary: string // 反馈摘要
  hasPlan: boolean // 是否有学习计划
  hasResources?: boolean // 后端增强：是否有推荐资源
  status: 'PENDING' | 'GENERATED' | 'FAILED'
  generatedAt: string
}

/**
 * 任务反馈列表响应
 */
export interface TaskFeedbackListResponse {
  taskId: number
  taskName?: string
  feedbackList: FeedbackSummary[]
  page: number
  size: number
  total: number // 总记录数
  totalPages?: number // 总页数
}

// ==================== 7. 批量推荐学习资料 ====================

/**
 * 批量推荐学习资料请求参数
 */
export interface BatchRecommendRequest {
  studentIds?: number[] // 指定学生列表，不填代表全部
  topN?: number // 每名学生返回的资源数量，默认3
  resourceTypes?: string[] // 资源类型过滤，如 ["video", "pdf"]
}

/**
 * 单个学生的资源推荐
 * 后端增强：在 BatchRecommendationResponse.ResourceSummary 中添加推荐权重和原因
 */
export interface StudentRecommendation {
  studentId: number
  studentName?: string
  resources: RecommendedResource[]
  recommendationReason?: string // 推荐理由（整体推荐原因）
}

/**
 * 批量推荐响应
 */
export interface BatchRecommendResponse {
  taskId: number
  taskName?: string
  recommendations: StudentRecommendation[]
  generatedAt?: string
}

// ==================== 8. 批量题目重跑 ====================

export interface QuestionRerunRequest {
  questionIds: number[]
  studentIds?: number[]
  forceRegrade?: boolean
}

export interface QuestionRerunResponse {
  taskId: number
  gradedQuestions: number
  questionIds: number[]
  studentIds?: number[]
  gradingFailures?: AutoGradeFailure[]
  startedAt?: string
  finishedAt?: string
}

// ==================== 8. 导出 AI 批改/反馈数据 ====================

/**
 * 导出请求参数
 */
export interface ExportRequest {
  format: 'PDF' | 'XLSX' | 'CSV' // 导出格式
  includeFeedback?: boolean // 是否合并个性化反馈
  notify?: boolean // 导出完成后是否通知教师
  exportType?: 'SUMMARY' | 'FEEDBACK' | 'COMBINED' // 导出类型
}

/**
 * 导出响应
 */
export interface ExportResponse {
  exportRecordId: number
  taskId: number
  exportType: 'SUMMARY' | 'FEEDBACK' | 'COMBINED'
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
  requestedAt: string
  estimatedTime?: number // 预计完成时间（秒）
}

// ==================== 9. 查询导出状态 ====================

/**
 * 导出状态响应
 */
export interface ExportStatusResponse {
  exportRecordId: number
  taskId: number
  taskName?: string
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
  progress?: number // 进度百分比 0-100
  downloadUrl?: string // 下载链接
  fileName?: string // 文件名
  fileSize?: number // 文件大小（字节）
  completedAt?: string // 完成时间
  errorMessage?: string // 错误信息
}

// ==================== 10. 学生考试成绩概览 ====================

/**
 * 成绩概览查询请求参数
 */
export interface ScoreOverviewRequest {
  quizId: string // 单个或多个考试 ID，逗号分隔，如 "1001,1002"
  courseId?: number // 课程 ID，缺省返回全部
  studentId: number // 学生 ID
}

/**
 * 课程成绩信息
 */
export interface CourseScore {
  courseId: number
  courseName: string
  score: number
  fullScore: number
  percentage?: number
}

/**
 * 考试成绩信息
 */
export interface QuizScore {
  quizId: number
  quizName: string
  quizTime: string
  totalScore: number
  fullScore?: number
  courseScores: CourseScore[]
  classRank: number // 班级排名
  gradeRank: number // 年级排名
  trend: '进步' | '退步' | '持平' // 成绩趋势
  improvementRate?: number // 进步率
}

// 供智能批改中心使用的测验结果条目
// 后端增强：在 QuizAiResultResponse.QuestionAiResult 中添加 SubjectiveReviewInfo
export interface QuizResultItem {
  submissionId?: number
  studentId: number
  studentName: string
  questionId: number
  questionText?: string
  score: number
  isCorrect?: boolean
  requiresTeacherReview?: boolean
  feedback?: string
  // 主观题复核信息（后端增强）
  subjectiveReview?: {
    reviewerId?: number
    reviewerName?: string
    reviewComment?: string
    adjustedScore?: number
    reviewedAt?: string
  }
}

/**
 * 成绩概览响应
 */
export interface ScoreOverviewResponse {
  studentId: number
  studentName?: string
  quizList: QuizScore[]
  overallStatistics?: OverallStatistics // 总体统计
}

/**
 * 总体统计信息
 */
export interface OverallStatistics {
  averageScore: number
  highestScore: number
  lowestScore: number
  totalQuizzes: number
  completedQuizzes: number
  improvementTrend: '上升' | '下降' | '稳定'
}

// ==================== 辅助类型 ====================

/**
 * 批改状态
 */
export type GradingStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'

/**
 * 反馈状态
 */
export type FeedbackStatus = 'PENDING' | 'GENERATED' | 'FAILED'

/**
 * 导出格式
 */
export type ExportFormat = 'PDF' | 'XLSX' | 'CSV'

/**
 * 资源类型
 */
export type ResourceType = 'video' | 'pdf' | 'ppt' | 'article' | 'exercise' | 'document'

/**
 * 反馈语气
 */
export type FeedbackTone = 'ENCOURAGING' | 'NEUTRAL' | 'STRICT'

/**
 * 复核决定
 */
export type ReviewDecision = 'ACCEPT' | 'ADJUST' | 'REJECT'

/**
 * 成绩趋势
 */
export type GradeTrend = '进步' | '退步' | '持平'

/**
 * 任务批改统计
 */
export interface TaskGradingStatistics {
  taskId: number
  taskName: string
  totalSubmissions: number
  gradedSubmissions: number
  pendingReviews: number
  averageScore: number
  highestScore: number
  lowestScore: number
}

/**
 * AI批改配置
 */
export interface AiGradingConfig {
  enableAutoGrade: boolean // 是否启用自动批改
  objectiveCriteria: Record<string, number> // 客观题评分标准
  subjectiveCriteria: Record<string, number> // 主观题评分标准
  autoReviewThreshold: number // 自动复核阈值（低于此分数自动标记需要复核）
  feedbackTone: FeedbackTone // 默认反馈语气
}

/**
 * 批改进度信息
 */
export interface GradingProgress {
  taskId: number
  totalSubmissions: number
  processedSubmissions: number
  progress: number // 0-100
  estimatedTimeRemaining: number // 预计剩余时间（秒）
  status: GradingStatus
}

/**
 * 错误响应
 */
export interface ErrorResponse {
  code: string
  message: string
  details?: any
  timestamp: string
}