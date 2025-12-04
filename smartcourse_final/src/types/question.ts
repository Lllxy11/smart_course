// 该文件用于试卷与题库功能--曹雨荷

// 题目类型枚举
export type QuestionType = 'SINGLE_CHOICE' | 'MULTI_CHOICE' | 'FILL_IN_BLANK' | 'SHORT_ANSWER'

// 难度枚举
export type Difficulty = 1 | 2 | 3 | 4 | 5

// 题目body结构
export interface QuestionBodyOption {
  label: string // 选项标识，如A、B、C
  text: string // 选项内容
}
export interface QuestionBody {
  stem: string // 题干（问题）
  options?: QuestionBodyOption[] // 选择题选项
  answer: string // 答案
  analysis?: string // 解析
}

// 题目响应结构
export interface QuestionResponse {
  id: number
  courseId: number
  type: QuestionType
  body: string // JSON字符串，前端需解析为QuestionBody
  difficulty: Difficulty
  knowledgePointId: number
  courseName: string
  knowledgePointName: string
}

// 创建题目请求
export interface CreateQuestionRequest {
  data: {
    courseId: number
    knowledgePointId: number
    type: QuestionType
    body: string // JSON字符串
    difficulty: Difficulty
  }
  teacherId: number
}

// 筛选题目请求
export interface SearchQuestionRequest {
  data: {
    courseId?: number | null
    type?: QuestionType | null
    page: number
    size: number
  }
  teacherId: number
}

// 题目详情请求
export interface QuestionDetailRequest {
  id: number
  teacherId: number
}

// 编辑题目请求
export interface UpdateQuestionRequest {
  id: number
  data: Partial<CreateQuestionRequest['data']>
  teacherId: number
}

// 删除题目请求
export interface DeleteQuestionRequest {
  id: number
  teacherId: number
}

// 批量删除请求
export interface BatchDeleteQuestionRequest {
  ids: number[]
  teacherId: number
}

// 按课程获取
export interface ByCourseQuestionRequest {
  courseId: number
  teacherId: number
}

// 关键词搜索
export interface SearchByKeywordRequest {
  keyword: string
  teacherId: number
}

// 前端API调用类型定义（不包含teacherId，由API服务内部处理）--曹雨荷
export interface CreateQuestionRequestInput {
  data: {
    courseId: number
    knowledgePointId: number
    type: QuestionType
    body: string // JSON字符串
    difficulty: Difficulty
  }
}

export interface SearchQuestionRequestInput {
  data: {
    courseId?: number | null
    type?: QuestionType | null
    page: number
    size: number
  }
}

export interface QuestionDetailRequestInput {
  id: number
}

export interface UpdateQuestionRequestInput {
  id: number
  data: Partial<CreateQuestionRequest['data']>
}

export interface DeleteQuestionRequestInput {
  id: number
}

export interface BatchDeleteQuestionRequestInput {
  ids: number[]
}

export interface ByCourseQuestionRequestInput {
  courseId: number
}

export interface SearchByKeywordRequestInput {
  keyword: string
}

// ==================== 新增类型定义：智能题库与组卷 ====================

// 新接口的题目类型（小写，与API文档一致）
export type QuestionTypeNew = 'single_choice' | 'multiple_choice' | 'fill_blank' | 'essay'

// 题目选项（新接口格式）
export interface QuestionOption {
  option: string // 选项内容
}

// 创建题目请求（新接口）
export interface CreateQuestionNewRequest {
  courseId: number
  knowledgePointId: number
  type: QuestionTypeNew
  content: string // 题目内容
  options?: QuestionOption[] // 选择题选项
  correctAnswer: string // 正确答案
  difficultyLevel: number // 难度等级 1-5
}

// 创建题目响应（新接口）
export interface CreateQuestionNewResponse {
  questionId: number
  courseId: number
  type: QuestionTypeNew
  content: string
  message: string
  createdAt: string
}

// 更新题目请求（新接口）
export interface UpdateQuestionNewRequest {
  content?: string
  options?: QuestionOption[]
  correctAnswer?: string
  difficultyLevel?: number
}

// 题目详情响应（新接口）
export interface QuestionDetailNewResponse {
  questionId: number
  courseId: number
  knowledgePointId: number
  type: QuestionTypeNew
  content: string
  options?: QuestionOption[]
  correctAnswer: string
  difficultyLevel: number
  createdAt: string
  updatedAt: string
  knowledgePointName?: string
  courseName?: string
}

// 题目列表查询请求
export interface QuestionListRequest {
  courseId?: number
  knowledgePointIds?: number[]
  types?: QuestionTypeNew[]
  difficultyLevels?: number[]
  page: number
  size: number
}

// 题目列表响应
export interface QuestionListResponse {
  content: QuestionDetailNewResponse[]
  totalPages: number
  total: number
  current: number
}

// 智能组卷配置
export interface IntelligentQuizConfig {
  knowledgePointIds?: number[] // 知识点ID列表
  typeRatio?: {
    // 题型比例（和为1）
    single_choice?: number
    multiple_choice?: number
    fill_blank?: number
    essay?: number
  }
  difficultyDistribution?: {
    // 难度分布（和为1）
    level1?: number
    level2?: number
    level3?: number
    level4?: number
    level5?: number
  }
  totalQuestions?: number // 总题目数量
  totalScore?: number // 总分
  scoreDistribution?: {
    // 各题型分值分布
    single_choice?: number
    multiple_choice?: number
    fill_blank?: number
    essay?: number
  }
}

// 智能组卷预览响应
export interface IntelligentQuizPreview {
  totalQuestions: number
  totalScore: number
  questionDistribution: Array<{
    type: QuestionTypeNew
    count: number
    score: number
  }>
  difficultyDistribution: Array<{
    level: number
    count: number
  }>
  knowledgePointsCovered: number[]
  estimatedDuration: number // 预估时长（分钟）
  questions?: Array<{
    questionId: number
    type: QuestionTypeNew
    content: string
    difficultyLevel: number
    score?: number
  }>
}

// 推荐题目请求
export interface RecommendQuestionsRequest {
  courseId: number
  existingQuestionIds?: number[] // 已有题目ID（避免重复）
  targetDifficulty?: number // 目标难度
  knowledgePointIds?: number[] // 指定知识点
  types?: QuestionTypeNew[] // 题型限制
  count?: number // 推荐数量
}

// 推荐题目响应
export interface RecommendedQuestion {
  questionId: number
  type: QuestionTypeNew
  content: string
  difficultyLevel: number
  knowledgePointId: number
  knowledgePointName?: string
  recommendScore: number // 推荐分数（0-1，越高越推荐）
  reason?: string // 推荐理由
}

// 题目统计信息
export interface QuestionStatistics {
  questionId: number
  totalUsed: number // 被使用次数
  avgScore: number // 平均得分
  correctRate: number // 正确率
  difficulty: number // 实际难度（基于统计）
  lastUsedAt?: string // 最后使用时间
}

// 批量操作响应
export interface BatchOperationResponse {
  success: number // 成功数量
  failed: number // 失败数量
  total: number // 总数量
  errors?: Array<{
    // 失败详情
    id: number
    reason: string
  }>
}

// 题目导入请求
export interface ImportQuestionsRequest {
  courseId: number
  knowledgePointId: number
  file: File // 导入文件
  format?: 'excel' | 'json' | 'csv' // 文件格式
}

// 题目导入响应
export interface ImportQuestionsResponse {
  total: number // 总题目数
  success: number // 成功导入数
  failed: number // 失败数
  errors?: Array<{
    row: number
    content: string
    reason: string
  }>
  questionIds: number[] // 成功导入的题目ID列表
}

// 题目导出请求
export interface ExportQuestionsRequest {
  courseId?: number
  questionIds?: number[]
  knowledgePointIds?: number[]
  types?: QuestionTypeNew[]
  format: 'excel' | 'json' | 'pdf' | 'word'
}

// 题库统计信息
export interface QuestionBankStatistics {
  totalQuestions: number
  byType: Record<QuestionTypeNew, number>
  byDifficulty: Record<number, number>
  byCourse: Array<{
    courseId: number
    courseName: string
    count: number
  }>
  byKnowledgePoint: Array<{
    knowledgePointId: number
    knowledgePointName: string
    count: number
  }>
}

// 题目关联信息
export interface QuestionRelations {
  questionId: number
  usedInQuizzes: Array<{
    // 被哪些试卷使用
    quizId: number
    quizTitle: string
    score: number
  }>
  usedInTasks: Array<{
    // 被哪些任务使用
    taskId: number
    taskTitle: string
  }>
  relatedQuestions: Array<{
    // 相关题目（同知识点）
    questionId: number
    content: string
    similarity: number // 相似度
  }>
}

// 题目筛选条件（前端用）
export interface QuestionFilterOptions {
  courses?: Array<{ id: number; name: string }>
  knowledgePoints?: Array<{ id: number; name: string }>
  types: QuestionTypeNew[]
  difficulties: number[]
  tags?: string[] // 可选：题目标签
}

// AI生成题目请求
export interface AIGenerateQuestionRequest {
  courseId: number
  knowledgePointId: number
  type: QuestionTypeNew
  difficultyLevel: number
  count: number // 生成数量
  context?: string // 额外上下文（如教材内容）
  requirements?: string // 特殊要求
}

// AI生成题目响应
export interface AIGenerateQuestionResponse {
  questions: Array<{
    type: QuestionTypeNew
    content: string
    options?: QuestionOption[]
    correctAnswer: string
    analysis?: string // AI生成的解析
    difficultyLevel: number
  }>
  metadata: {
    generatedAt: string
    tokensUsed?: number
    qualityScore?: number // AI评估的质量分数
  }
}

// 题目质量评估
export interface QuestionQualityAssessment {
  questionId: number
  overallScore: number // 总体质量分数 0-100
  aspects: {
    clarity: number // 清晰度
    difficulty: number // 难度准确性
    discrimination: number // 区分度
    objectivity: number // 客观性
  }
  suggestions: string[] // 改进建议
  aiGenerated?: boolean // 是否AI生成
}

// 类型转换辅助函数类型
export type QuestionTypeMapper = {
  toNew: (oldType: QuestionType) => QuestionTypeNew
  toOld: (newType: QuestionTypeNew) => QuestionType
}

// 题目验证结果
export interface QuestionValidationResult {
  valid: boolean
  errors: Array<{
    field: string
    message: string
  }>
  warnings?: Array<{
    field: string
    message: string
  }>
}
