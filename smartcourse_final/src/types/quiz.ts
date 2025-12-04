// 该文件用于试卷与题库功能--曹雨荷
// 扩展：智能题库与组卷功能类型定义

import type { QuestionType, Difficulty, QuestionTypeNew, QuestionOption } from './question'

// ==================== 原有类型定义 ====================

export interface QuizResponse {
  id: number
  title: string
  creatorId: number
  creatorName: string
  totalPoints: number
  questionCount: number
  courseId: number
  createdAt?: string;
}

export interface QuizQuestionDetail {
  questionId: number
  type: QuestionType
  body: string // JSON字符串
  difficulty: Difficulty
  score: number
  orderIndex: number
}

export interface QuizDetailResponse {
  id: number
  title: string
  creatorId: number
  creatorName: string
  totalPoints: number
  questions: QuizQuestionDetail[]
  courseId: number
}

// 创建试卷请求
export interface CreateQuizRequest {
  data: {
    title: string
    creatorId: number
    totalPoints: number
    courseId: number
  }
}

// 创建完整试卷请求（一次性创建试卷并添加所有题目）
export interface CreateFullQuizRequest {
  data: {
    title: string
    creatorId: number
    courseId: number // ✅ 新增：课程ID
    totalPoints: number
    questions: {
      questionId: number
      score: number
      orderIndex: number
    }[]
  }
}

// 试卷详情请求
export interface QuizDetailRequest {
  quizId: number
  teacherId: number
}

// 编辑试卷请求
export interface UpdateQuizRequest {
  quizId: number
  data: Partial<CreateQuizRequest['data']>
  teacherId: number
}

// 删除试卷请求
export interface DeleteQuizRequest {
  quizId: number
  teacherId: number
}

// 教师试卷列表
export interface ListByTeacherRequest {
  teacherId: number
}

// 添加题目到试卷
export interface AddQuestionToQuizRequest {
  quizId: number
  data: {
    questionId: number
    score: number
    orderIndex: number
  }
  teacherId: number
}

// 移除题目
export interface RemoveQuestionFromQuizRequest {
  quizId: number
  questionId: number
  teacherId: number
}

// 设置分数顺序
export interface SetQuestionSettingsRequest {
  quizId: number
  data: {
    questionId: number
    score: number
    orderIndex: number
  }
  teacherId: number
}

// 复制试卷
export interface CopyQuizRequest {
  quizId: number
  newTitle: string
  teacherId: number
}

// 按课程查试卷
export interface ByCourseQuizRequest {
  courseId: number
}

// 前端API调用类型定义（不包含teacherId，由API服务内部处理）--曹雨荷
export interface QuizDetailRequestInput {
  quizId: number
}

export interface UpdateQuizRequestInput {
  quizId: number
  data: Partial<CreateQuizRequest['data']>
}

export interface DeleteQuizRequestInput {
  quizId: number
}

export interface AddQuestionToQuizRequestInput {
  quizId: number
  data: {
    questionId: number
    score: number
    orderIndex: number
  }
}

export interface RemoveQuestionFromQuizRequestInput {
  quizId: number
  questionId: number
}

export interface SetQuestionSettingsRequestInput {
  quizId: number
  data: {
    questionId: number
    score: number
    orderIndex: number
  }
}

export interface CopyQuizRequestInput {
  quizId: number
  newTitle: string
}

// 创建完整试卷请求输入（前端API调用类型定义）
export interface CreateFullQuizRequestInput {
  data: {
    title: string
    courseId: number // ✅ 新增：课程ID
    totalPoints: number
    questions: {
      questionId: number
      score: number
      orderIndex: number
    }[]
  }
}

// 替换题目--该类型用于试卷与题库功能--曹雨荷
export interface ReplaceQuestionRequest {
  quizId: number
  data: {
    oldQuestionId: number
    newQuestionId: number
    score: number
    orderIndex: number
  }
  teacherId: number
}

// 批量设置分数顺序--该类型用于试卷与题库功能--曹雨荷
export interface BatchSetQuestionSettingsRequest {
  quizId: number
  data: {
    questionId: number
    score: number
    orderIndex: number
  }[]
  teacherId: number
}

// ==================== 新增类型定义：智能题库与组卷 ====================

// 智能组卷配置
export interface IntelligentQuizConfig {
  knowledgePointIds?: number[] // 知识点ID列表
  typeRatio?: {
    // 题型比例（总和应为1）
    single_choice?: number
    multiple_choice?: number
    fill_blank?: number
    essay?: number
  }
  difficultyDistribution?: {
    // 难度分布（总和应为1）
    level1?: number // 简单
    level2?: number
    level3?: number // 中等
    level4?: number
    level5?: number // 困难
  }
  totalQuestions?: number // 总题目数量
  totalScore?: number // 总分
  scoreDistribution?: {
    // 各题型分值分布
    single_choice?: number // 单选题每题分数
    multiple_choice?: number // 多选题每题分数
    fill_blank?: number // 填空题每题分数
    essay?: number // 简答题每题分数
  }
}

// 创建试卷请求（新接口）
export interface CreateQuizNewRequest {
  courseId: number
  title: string
  duration: number // 测验时长（分钟）
  totalScore: number
  questionIds?: number[] // 手动选题ID列表（与intelligentConfig二选一）
  intelligentConfig?: IntelligentQuizConfig // 智能组卷配置
}

// 创建试卷响应（新接口）
export interface CreateQuizNewResponse {
  quizId: number
  title: string
  courseId: number
  questionCount: number
  totalScore: number
  duration: number
  message: string
  createdAt: string
}

// 试卷详情（新接口）
export interface QuizDetailNew {
  quizId: number
  title: string
  courseId: number
  courseName?: string
  duration: number // 时长（分钟）
  totalScore: number
  questionCount: number
  createdAt: string
  updatedAt: string
  creatorId?: number
  creatorName?: string
  questions: QuizQuestionNew[]
}

// 试卷题目详情（新接口）
export interface QuizQuestionNew {
  questionId: number
  type: QuestionTypeNew
  content: string
  options?: QuestionOption[]
  correctAnswer: string
  difficultyLevel: number
  score: number // 该题在试卷中的分值
  order: number // 题目顺序
  knowledgePointId?: number
  knowledgePointName?: string
}

// 更新试卷请求（新接口）
export interface UpdateQuizNewRequest {
  title?: string
  duration?: number
  totalScore?: number
  description?: string
}

// 智能组卷预览请求
export interface IntelligentQuizPreviewRequest {
  courseId: number
  intelligentConfig: IntelligentQuizConfig
}

// 智能组卷预览响应
export interface IntelligentQuizPreviewResponse {
  totalQuestions: number
  totalScore: number
  estimatedDuration: number // 预估时长（分钟）
  questionDistribution: Array<{
    type: QuestionTypeNew
    count: number
    totalScore: number
    avgScore: number
    score:number;
  }>
  difficultyDistribution: Array<{
    level: number
    count: number
    percentage: number
  }>
  knowledgePointsCovered: Array<{
    knowledgePointId: number
    knowledgePointName: string
    questionCount: number
  }>
  questions?: QuizQuestionNew[] // 可选：预览的题目列表
  warnings?: string[] // 警告信息（如题目不足）
}

// 试卷列表项
export interface QuizListItem {
  quizId: number
  title: string
  courseId: number
  courseName: string
  questionCount: number
  totalScore: number
  duration: number
  createdAt: string
  updatedAt: string
  usageCount?: number // 使用次数
  avgScore?: number // 平均分
  status?: 'draft' | 'published' | 'archived' // 试卷状态
}

// 试卷列表查询请求
export interface QuizListRequest {
  courseId?: number
  keyword?: string // 标题关键词
  status?: 'draft' | 'published' | 'archived'
  sortBy?: 'createdAt' | 'updatedAt' | 'usageCount' | 'avgScore'
  sortOrder?: 'asc' | 'desc'
  page: number
  size: number
}

// 试卷列表响应
export interface QuizListResponse {
  content: QuizListItem[]
  total: number
  totalPages: number
  current: number
}

// 试卷统计信息
export interface QuizStatistics {
  quizId: number
  totalSubmissions: number // 总提交数
  completedSubmissions: number // 完成提交数
  avgScore: number // 平均分
  maxScore: number // 最高分
  minScore: number // 最低分
  medianScore: number // 中位数
  passRate: number // 通过率（假设60分及格）
  avgDuration: number // 平均用时（分钟）
  questionAnalysis: Array<{
    // 题目分析
    questionId: number
    questionContent: string
    correctRate: number // 正确率
    avgScore: number // 平均得分
    fullScore: number // 满分
    discrimination: number // 区分度
  }>
  scoreDistribution: Array<{
    // 分数分布
    range: string // 如 "0-10", "11-20"
    count: number
    percentage: number
  }>
  difficultyAnalysis: {
    // 难度分析
    expected: number // 预期难度
    actual: number // 实际难度
    match: boolean // 是否匹配
  }
}

// 批量添加题目到试卷
export interface BatchAddQuestionsRequest {
  quizId: number
  questions: Array<{
    questionId: number
    score?: number // 可选，不指定则自动分配
    order?: number // 可选，不指定则自动排序
  }>
}

// 调整题目顺序请求
export interface ReorderQuestionsRequest {
  quizId: number
  questionOrders: Array<{
    questionId: number
    order: number
  }>
}

// 推荐题目请求（用于智能组卷）
export interface RecommendQuestionsForQuizRequest {
  courseId: number
  quizId?: number // 可选：现有试卷ID
  existingQuestionIds?: number[] // 已有题目ID（避免重复）
  targetDifficulty?: number // 目标难度 1-5
  knowledgePointIds?: number[] // 指定知识点
  types?: QuestionTypeNew[] // 题型限制
  count?: number // 推荐数量
}

// 推荐题目响应
export interface RecommendedQuestionForQuiz {
  questionId: number
  type: QuestionTypeNew
  content: string
  difficultyLevel: number
  knowledgePointId: number
  knowledgePointName?: string
  suggestedScore: number // 建议分值
  recommendScore: number // 推荐分数（0-1）
  reason: string // 推荐理由
  fitScore: number // 与试卷的匹配度
}

// 试卷导出请求
export interface ExportQuizRequest {
  quizId: number
  format: 'pdf' | 'word' | 'json' | 'excel'
  includeAnswers?: boolean // 是否包含答案
  includeAnalysis?: boolean // 是否包含解析
  template?: 'standard' | 'compact' | 'detailed' // 导出模板
}

// 试卷导入请求
export interface ImportQuizRequest {
  courseId: number
  file: File
  format?: 'excel' | 'json' | 'word'
  title?: string // 可选：指定标题
}

// 试卷导入响应
export interface ImportQuizResponse {
  quizId: number
  title: string
  questionCount: number
  totalScore: number
  warnings?: string[] // 导入警告
  errors?: Array<{
    row?: number
    field?: string
    message: string
  }>
}

// 试卷复制请求（新接口）
export interface DuplicateQuizRequest {
  quizId: number
  newTitle?: string
  courseId?: number // 可选：复制到其他课程
  copySettings?: {
    includeQuestions: boolean // 是否复制题目
    includeScores: boolean // 是否保留分值设置
    resetStatistics: boolean // 是否重置统计数据
  }
}

// 试卷模板
export interface QuizTemplate {
  templateId: number
  title: string
  description: string
  category: string // 如 "期中考试", "单元测试"
  questionCount: number
  totalScore: number
  duration: number
  estimatedDuration: number
  structure: {
    // 试卷结构
    sections: Array<{
      sectionName: string
      questionTypes: QuestionTypeNew[]
      questionCount: number
      score: number
    }>
  }
  preview?: QuizQuestionNew[] // 预览题目
  usageCount?: number // 使用次数
  rating?: number // 评分
}

// 从模板创建试卷请求
export interface CreateQuizFromTemplateRequest {
  templateId: number
  courseId: number
  title?: string // 自定义标题
  customizations?: {
    // 可选的自定义配置
    duration?: number
    totalScore?: number
    knowledgePointIds?: number[] // 替换知识点
  }
}

// 试卷验证结果
export interface QuizValidationResult {
  valid: boolean
  errors: Array<{
    field: string
    message: string
    severity: 'error' | 'warning'
  }>
  suggestions?: string[] // 改进建议
  score?: number // 质量评分 0-100
}

// 试卷质量评估
export interface QuizQualityAssessment {
  quizId: number
  overallScore: number // 总体质量分数 0-100
  aspects: {
    difficultyBalance: number // 难度平衡性
    typeDistribution: number // 题型分布合理性
    knowledgePointCoverage: number // 知识点覆盖度
    questionQuality: number // 题目质量
    timeAllocation: number // 时间分配合理性
  }
  recommendations: string[] // 改进建议
  strengths: string[] // 优点
  weaknesses: string[] // 不足
}

// 试卷版本
export interface QuizVersion {
  versionId: number
  quizId: number
  version: string // 如 "v1.0", "v1.1"
  title: string
  questionCount: number
  totalScore: number
  createdAt: string
  createdBy: number
  changes?: string // 变更说明
  isActive: boolean // 是否为当前版本
}

// 试卷对比结果
export interface QuizComparisonResult {
  quiz1: QuizDetailNew
  quiz2: QuizDetailNew
  differences: {
    title: boolean
    duration: boolean
    totalScore: boolean
    questionCount: boolean
    questions: Array<{
      questionId: number
      status: 'added' | 'removed' | 'modified' | 'unchanged'
      changes?: string[]
    }>
  }
  similarity: number // 相似度 0-1
}

// 试卷发布设置
export interface QuizPublishSettings {
  quizId: number
  publishAt?: string // 发布时间（可选，不指定则立即发布）
  expireAt?: string // 过期时间
  accessControl: {
    type: 'public' | 'restricted' | 'private'
    allowedStudentIds?: number[] // 限制访问的学生ID
    allowedClassIds?: number[] // 限制访问的班级ID
  }
  settings: {
    shuffleQuestions: boolean // 是否打乱题目顺序
    shuffleOptions: boolean // 是否打乱选项顺序
    showAnswersAfterSubmit: boolean // 提交后是否显示答案
    allowMultipleAttempts: boolean // 是否允许多次作答
    maxAttempts?: number // 最多作答次数
    showScoreImmediately: boolean // 是否立即显示成绩
  }
}

// 试卷使用记录
export interface QuizUsageRecord {
  quizId: number
  usageId: number
  usedAt: string
  usedBy: number
  usedByName: string
  context: 'task' | 'exam' | 'practice' // 使用场景
  studentCount: number
  completionRate: number
  avgScore: number
}

// 智能组卷历史
export interface IntelligentQuizHistory {
  historyId: number
  courseId: number
  config: IntelligentQuizConfig
  result: {
    quizId: number
    success: boolean
    message: string
  }
  createdAt: string
  createdBy: number
}