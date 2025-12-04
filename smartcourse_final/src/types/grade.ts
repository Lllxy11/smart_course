// 成绩分析相关类型定义 - 与后端API匹配

export interface GradeAnalysisResponse {
  studentId: number
  studentName: string
  courseId: number
  courseName: string
  currentGrade: string
  maxGrade: string
  gradePercentage: number
  gradeLevel: string
  classRank: number
  totalStudents: number
  gradeTrend: GradeTrendData[]
  taskTypeGrades: Record<string, TaskTypeGrade>
  statistics: GradeStatistics
  learningSuggestions: string[]
}

export interface GradeTrendData {
  date: string
  taskTitle: string
  score: string
  maxScore: string
  taskType: string
  percentage: number
}

export interface TaskTypeGrade {
  taskType: string
  taskCount: number
  maxScore: string
  averageScore: string
  completionRate: number
}

export interface GradeStatistics {
  averageGrade: string
  highestGrade: string
  lowestGrade: string
  standardDeviation: string
  completedTasks: number
  totalTasks: number
  completionRate: number
  gradeDistribution: Record<string, number>
}

export interface CourseGradeReportResponse {
  courseId: number
  courseName: string
  courseCode: string
  teacherName: string
  generatedAt: string
  studentGrades: StudentGradeInfo[]
  courseStatistics: CourseStatistics
  taskStatistics: TaskStatistics[]
}

export interface StudentGradeInfo {
  studentId: number
  studentName: string
  studentNumber: string
  totalGrade: string
  maxGrade: string
  gradePercentage: number
  gradeLevel: string
  rank: number
  completedTasks: number
  totalTasks: number
  completionRate: number
  taskGrades: TaskGradeDetail[]
}

export interface TaskGradeDetail {
  taskId: number
  taskTitle: string
  taskType: string
  dueDate: string
  submittedAt: string | null
  score: string | null
  maxScore: string
  percentage: number | null
  status: 'completed' | 'submitted' | 'not_submitted'
}

export interface CourseStatistics {
  totalStudents: number
  enrolledStudents: number
  classAverage: string
  highestGrade: string
  lowestGrade: string
  standardDeviation: string
  gradeDistribution: Record<string, number>
  completionRateDistribution: any
}

export interface TaskStatistics {
  taskId: number
  taskTitle: string
  taskType: string
  dueDate: string
  totalStudents: number
  submittedStudents: number
  completedStudents: number
  averageScore: string | null
  maxScore: string
  completionRate: number
  averagePercentage: number | null
  scoreDistribution: any
}

// 前端使用的简化类型
export interface CourseGradeReport {
  courseId: number
  courseName: string
  totalStudents: number
  averageScore: number
  highestScore: number
  lowestScore: number
  gradeDistribution: GradeDistribution
  studentGrades: StudentGrade[]
}

export interface GradeDistribution {
  excellent: number
  good: number
  fair: number
  pass: number
  fail: number
}

export interface StudentGrade {
  studentId: number
  studentName: string
  totalScore: number
  maxScore: number
  percentage: number
  grade: string
  rank: number
  taskScores: TaskScore[]
}

export interface TaskScore {
  taskId: number
  taskName: string
  score: number
  maxScore: number
  percentage: number
  submittedAt: string
  status: 'completed' | 'pending' | 'overdue'
}

export interface PerformanceAnalysis {
  strengths: string[]
  weaknesses: string[]
  recommendations: string[]
  improvementAreas: string[]
}

export interface GradeExportRequest {
  courseId: number
  format: 'excel' | 'pdf'
}

// ==================== 新增：增强型成绩分析类型 ====================

/**
 * 学生成绩详细分析（基于知识点）
 */
export interface StudentGradeAnalysis {
  studentId: number
  studentName: string
  courseId: number
  courseName: string
  currentGrade: number
  totalScore: number
  maxGrade: number
  gradePercentage: number
  gradeLevel: string
  classRank: number
  totalStudents: number
  gradeTrend: GradeTrendItem[]
  taskTypeGrades: Record<string, TaskTypeGradeDetail>
  statistics: StudentStatistics
  learningSuggestions: string[]
  completionRate: number
}

export interface GradeTrendItem {
  date: string
  taskTitle: string
  score: number
  maxScore: number
  taskType: string
  percentage: number
}

export interface TaskTypeGradeDetail {
  taskType: string
  averageScore: number
  maxScore: number
  taskCount: number
  completionRate: number
}

export interface StudentStatistics {
  averageGrade: number
  highestGrade: number
  lowestGrade: number
  completedTasks: number
  totalTasks: number
  completionRate: number
  standardDeviation: number
  gradeDistribution: Record<string, number>
}

/**
 * 学生档案
 */
export interface StudentProfile {
  studentId: number
  studentName: string
  studentNumber: string
  averageScore: number
  highestScore: number
  lowestScore: number
  totalTasks: number
  completedTasks: number
  completionRate: number
  strengths: string[]
  weaknesses: string[]
  improvementTrends: string[]
  subjectPerformances: SubjectPerformance[]
  knowledgePointMasteries: KnowledgePointMastery[]
}

export interface SubjectPerformance {
  courseId: number
  courseName: string
  score: number
  level: string
  improvementRate: number
}

export interface KnowledgePointMastery {
  knowledgePointId: number
  knowledgePointName: string
  masteryLevel: number
  status: string
}

/**
 * 班级成绩分布
 */
export interface ClassGradeDistribution {
  courseId: number
  courseName: string
  teacherId: number
  teacherName: string
  averageGrade: number
  medianGrade: number
  highestGrade: number
  lowestGrade: number
  standardDeviation: number
  gradeRanges: GradeRange[]
  gradeDistribution: Record<string, number>
  totalStudents: number
}

export interface GradeRange {
  range: string
  count: number
  percentage: number
}

/**
 * 班级成绩趋势
 */
export interface ClassGradeTrend {
  courseId: number
  courseName: string
  teacherId: number
  teacherName: string
  trendData: TrendDataPoint[]
  totalStudents: number
}

export interface TrendDataPoint {
  date: string
  taskTitle: string
  taskType: string
  averageGrade: number
  highestGrade: number
  lowestGrade: number
  medianGrade: number
  completedStudents: number
  totalStudents: number
  completionRate: number
  taskCount: number
}

/**
 * 知识点掌握热图
 */
export interface KnowledgePointHeatmap {
  courseId: number
  courseName: string
  teacherId: number
  teacherName: string
  masteryData: KnowledgePointMasteryData[]
  totalStudents: number
}

export interface KnowledgePointMasteryData {
  knowledgePointId: number
  knowledgePointName: string
  averageMasteryLevel: number
  highestMasteryLevel: number
  lowestMasteryLevel: number
  masteredStudents: number
  totalStudents: number
  masteryRate: number
  errorRate: number
  errorCount: number
  typicalQuestionTypes: string
  positionX: number
  positionY: number
}

/**
 * 教学回顾
 */
export interface TeachingReview {
  courseId: number
  courseName: string
  teacherId: number
  teacherName: string
  generatedAt: string
  classPerformance: ClassPerformance
  weakKnowledgePoints: WeakKnowledgePoint[]
  studentLayers: StudentLayer[]
  teachingSuggestions: TeachingSuggestion[]
}

export interface ClassPerformance {
  classAverage: number
  highestScore: number
  lowestScore: number
  totalStudents: number
  completedStudents: number
  completionRate: number
}

export interface WeakKnowledgePoint {
  knowledgePointId: number
  knowledgePointName: string
  averageMasteryLevel: number
  errorRate: number
  errorCount: number
  typicalQuestionTypes: string
}

export interface StudentLayer {
  layerName: string
  studentCount: number
  percentage: number
  averageScore: number
  characteristics: string[]
}

export interface TeachingSuggestion {
  category: string
  suggestion: string
  priority: string
}

/**
 * 学生个人分析数据
 */
export interface PersonalAnalysis {
  studentId: number
  studentName: string
  subjectPerformances: SubjectPerformance[]
  analysisText: string[]
  aiSuggestions: string[]
  overallEvaluation: string
}

/**
 * 知识点雷达图数据（后端直接返回的格式）
 */
export interface KnowledgePointRadarBackend {
  studentId: number
  studentName: string
  courseId: number
  courseName: string
  knowledgePointMasteries: KnowledgePointMasteryBackend[]
}

export interface KnowledgePointMasteryBackend {
  knowledgePointId: number
  knowledgePointName: string
  masteryLevel: number
  accuracyRate: number
  attemptCount: number
  correctCount: number
}

/**
 * 知识点雷达图数据（前端组件使用的格式）
 */
export interface KnowledgePointRadar {
  studentId: number
  studentName: string
  knowledgePoints: KnowledgePointRadarItem[]
  weakKnowledgePoints: WeakKnowledgePointItem[]
}

export interface KnowledgePointRadarItem {
  knowledgePointId: number
  knowledgePointName: string
  masteryLevel: number
  courseId: number
  courseName: string
}

export interface WeakKnowledgePointItem {
  knowledgePointId: number
  knowledgePointName: string
  masteryLevel: number
  courseId: number
  courseName: string
  aiSuggestion: string
}

/**
 * 图表数据类型（用于前端图表组件）
 */
export interface ChartDataset {
  label: string
  data: number[]
  backgroundColor?: string | string[]
  borderColor?: string | string[]
  borderWidth?: number
}

export interface PieChartData {
  labels: string[]
  datasets: ChartDataset[]
}

export interface LineChartData {
  labels: string[]
  datasets: ChartDataset[]
}

export interface BarChartData {
  labels: string[]
  datasets: ChartDataset[]
}

export interface HeatmapDataPoint {
  x: number
  y: number
  value: number
  label: string
}

/**
 * 导出请求类型
 */
export interface TeachingReviewExportRequest {
  courseId: number
  format: 'excel'
}

/**
 * 1. 个人分析响应数据结构
 * 对应后端: PersonalAnalysisResponse
 */
export interface PersonalAnalysisResponse {
  studentId: number
  studentName: string
  overallEvaluation: string // 整体评价
  learningSuggestions: string[] // 学习建议 (对应 aiSuggestions)
  subjectPerformances: SubjectPerformance[] // 学科表现
  analysisText?: string[] // 详细分析文本 (可选)
}

/**
 * 2. 全课程雷达图响应数据结构
 * 对应后端: ExtendedKnowledgePointRadarResponse
 */
export interface ExtendedKnowledgePointRadarResponse {
  studentId: number
  studentName: string
  knowledgePointMasteries: ExtendedKnowledgePointMastery[] 
}

export interface ExtendedKnowledgePointMastery {
  knowledgePointId: number
  knowledgePointName: string
  masteryLevel: number
  courseId: number
  courseName: string
}