// 该文件用于试卷与题库功能--曹雨荷

import api from './api.service'
import { getTeacherId } from '@/config/teacher' // 动态获取teacherId--曹雨荷
import type {
  QuizDetailRequest,
  UpdateQuizRequest,
  DeleteQuizRequest,
  ListByTeacherRequest,
  AddQuestionToQuizRequest,
  RemoveQuestionFromQuizRequest,
  SetQuestionSettingsRequest,
  CopyQuizRequest,
  ByCourseQuizRequest,
  QuizResponse,
  QuizDetailResponse,
  QuizDetailRequestInput,
  UpdateQuizRequestInput,
  DeleteQuizRequestInput,
  AddQuestionToQuizRequestInput,
  RemoveQuestionFromQuizRequestInput,
  SetQuestionSettingsRequestInput,
  CopyQuizRequestInput,
  ReplaceQuestionRequest,
  BatchSetQuestionSettingsRequest,
  CreateFullQuizRequest,
  CreateFullQuizRequestInput,
} from '@/types/quiz'

const BASE_URL = '/teacher/quiz-v2'
const COURSE_TASK_URL = '/course-task' // ✅ 修复：去掉/api前缀，因为api.service.ts的baseURL已包含/api

// ==================== 新增类型定义 ====================

// 创建试卷请求（新接口）
export interface CreateQuizNewRequest {
  courseId: number
  title: string
  duration: number // 测验时长（分钟）
  totalScore: number
  questionIds?: number[] // 手动选题ID列表
  intelligentConfig?: {
    // 智能组卷配置
    knowledgePointIds?: number[]
    typeRatio?: {
      single_choice?: number
      multiple_choice?: number
      fill_blank?: number
      essay?: number
    }
    difficultyDistribution?: {
      level1?: number // 难度1的题目比例
      level2?: number
      level3?: number
      level4?: number
      level5?: number
    }
    totalQuestions?: number // 总题目数量
  }
}

// 试卷响应（新接口）
export interface QuizNewResponse {
  quizId: number
  title: string
  courseId: number
  questionCount: number
  message: string
  createdAt: string
}

// 智能组卷预览请求
export interface IntelligentQuizPreviewRequest {
  courseId: number
  intelligentConfig: CreateQuizNewRequest['intelligentConfig']
}

// 智能组卷预览响应
export interface IntelligentQuizPreviewResponse {
  totalQuestions: number
  totalScore: number
  questionDistribution: {
    type: string
    count: number
    score: number
  }[]
  difficultyDistribution: {
    level: number
    count: number
  }[]
  knowledgePointsCovered: number[]
  estimatedDuration: number // 预估时长（分钟）
  questions?: Array<{
    // 可选：预览的题目列表
    questionId: number
    type: string
    content: string
    difficultyLevel: number
    score?: number
  }>
}

// 试卷详情（新接口）
export interface QuizDetailNewResponse {
  quizId: number
  title: string
  courseId: number
  duration: number
  totalScore: number
  questionCount: number
  createdAt: string
  updatedAt: string
  questions: Array<{
    questionId: number
    type: string
    content: string
    options?: any[]
    correctAnswer: string
    difficultyLevel: number
    score: number
    order: number
  }>
}

export const quizService = {
  // 创建试卷 - 该接口用于试卷与题库功能--曹雨荷
  async createQuiz(payload: {
    title: string
    creatorId: number
    courseId: number
    totalPoints: number
  }) {
    return api.post('/teacher/quiz/quizzes', payload)
  },

  // 创建完整试卷 - 该接口用于试卷与题库功能--曹雨荷
  async createFullQuiz(request: CreateFullQuizRequestInput): Promise<QuizResponse> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: CreateFullQuizRequest = {
      ...request,
      data: {
        ...request.data,
        creatorId: teacherId, // 动态获取teacherId--曹雨荷
        courseId: request.data.courseId, // ✅ 确保包含 courseId
      },
    }
    // ✅ 修复：后端端点是 /create，不是 /create-full
    return api.post(`${BASE_URL}/create`, payload)
  },

  // 试卷详情 - 该接口用于试卷与题库功能--曹雨荷
  async getQuizDetail(request: QuizDetailRequestInput): Promise<{ data: QuizDetailResponse }> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: QuizDetailRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/detail`, payload)
  },

  // 编辑试卷 - 该接口用于试卷与题库功能--曹雨荷
  async updateQuiz(request: UpdateQuizRequestInput): Promise<QuizResponse> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: UpdateQuizRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/update`, payload)
  },

  // 删除试卷 - 该接口用于试卷与题库功能--曹雨荷
  async deleteQuiz(request: DeleteQuizRequestInput): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: DeleteQuizRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/delete`, payload)
  },

  // 教师试卷列表 - 该接口用于试卷与题库功能--曹雨荷
  async getQuizListByTeacher(): Promise<{ data: QuizResponse[] }> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: ListByTeacherRequest = {
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/list-by-teacher`, payload)
  },

  // 添加题目到试卷 - 该接口用于试卷与题库功能--曹雨荷
  async addQuestionToQuiz(request: AddQuestionToQuizRequestInput): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: AddQuestionToQuizRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/add-question`, payload)
  },

  // 移除题目 - 该接口用于试卷与题库功能--曹雨荷
  async removeQuestionFromQuiz(request: RemoveQuestionFromQuizRequestInput): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: RemoveQuestionFromQuizRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/remove-question`, payload)
  },

  // 设置分数顺序 - 该接口用于试卷与题库功能--曹雨荷
  async setQuestionSettings(request: SetQuestionSettingsRequestInput): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: SetQuestionSettingsRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/set-question-settings`, payload)
  },

  // 复制试卷 - 该接口用于试卷与题库功能--曹雨荷
  async copyQuiz(request: CopyQuizRequestInput): Promise<QuizResponse> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: CopyQuizRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/copy`, payload)
  },

  // 按课程查试卷 - 该接口用于试卷与题库功能--曹雨荷
  async getQuizByCourse(request: ByCourseQuizRequest): Promise<{ data: QuizResponse[] }> {
    return api.post(`${BASE_URL}/by-course`, request)
  },

  // 替换题目--该接口用于试卷与题库功能--曹雨荷
  async replaceQuestion(request: ReplaceQuestionRequest): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload = { ...request, teacherId: teacherId }
    return api.post(`${BASE_URL}/replace-question`, payload)
  },

  // 批量设置分数顺序--该接口用于试卷与题库功能--曹雨荷
  async batchSetQuestionSettings(request: BatchSetQuestionSettingsRequest): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload = { ...request, teacherId: teacherId }
    return api.post(`${BASE_URL}/batch-set-question-settings`, payload)
  },

  // ==================== 新增接口：智能题库与组卷 ====================

  /**
   * 创建试卷（新接口）
   * POST /api/course-task/quiz
   * 支持手动选题或智能组卷
   */
  async createQuizNew(request: CreateQuizNewRequest): Promise<QuizNewResponse> {
    return api.post(`${COURSE_TASK_URL}/quiz`, request)
  },

  /**
   * 获取试卷详情（新接口）
   * GET /api/course-task/quiz/{quizId}
   */
  async getQuizDetailNew(quizId: number): Promise<QuizDetailNewResponse> {
    return api.get(`${COURSE_TASK_URL}/quiz/${quizId}`)
  },

  /**
   * 更新试卷（新接口）
   * PUT /api/course-task/quiz/{id}
   */
  async updateQuizNew(
    quizId: number,
    data: {
      title?: string
      duration?: number
      totalScore?: number
    },
  ): Promise<any> {
    return api.put(`${COURSE_TASK_URL}/quiz/${quizId}`, data)
  },

  /**
   * 删除试卷（新接口）
   * DELETE /api/course-task/quiz/{id}
   */
  async deleteQuizNew(quizId: number): Promise<any> {
    return api.delete(`${COURSE_TASK_URL}/quiz/${quizId}`)
  },

  /**
   * 智能组卷预览
   * POST /api/course-task/quiz/intelligent-preview
   * 根据配置预览生成的试卷结构（不真正创建）
   * 注意：后端期望 QuizAdvancedRequest.AutoGenerateQuizRequest 格式
   */
  async previewIntelligentQuiz(
    request: any, // 临时使用 any，因为格式需要转换
  ): Promise<IntelligentQuizPreviewResponse> {
    // ✅ 后端需要 teacherId 作为请求参数
    const teacherId = getTeacherId()
    const response = await api.post(`${COURSE_TASK_URL}/quiz/intelligent-preview?teacherId=${teacherId}`, request)
    // ✅ 转换后端返回的简单Map格式为前端期望的格式
    const data = response.data
    if (data.preview) {
      // 后端返回的是简单预览数据，需要转换为前端期望的格式
      const typeCountMap = request.typeCountMap || {}
      const difficultyDistribution = request.difficultyDistribution || {}
      
      // 构建题型分布
      const questionDistribution: Array<{
        type: any // QuestionTypeNew
        count: number
        totalScore: number
        avgScore: number
        score: number
      }> = []
      
      Object.entries(typeCountMap).forEach(([type, count]) => {
        const typeCount = count as number
        // 假设每种题型的默认分数（可以根据实际需求调整）
        const defaultScore = type === 'SINGLE_CHOICE' ? 2 : type === 'MULTI_CHOICE' ? 3 : type === 'FILL_IN_BLANK' ? 2 : 5
        const totalScore = typeCount * defaultScore
        questionDistribution.push({
          type: type as any, // ✅ 类型转换：后端返回的是字符串，前端期望QuestionTypeNew
          count: typeCount,
          totalScore,
          avgScore: defaultScore,
          score: defaultScore
        })
      })
      
      // 构建难度分布
      const difficultyDistArray: Array<{
        level: number
        count: number
        percentage: number
      }> = []
      
      const totalQuestions = data.totalQuestions || 0
      Object.entries(difficultyDistribution).forEach(([level, count]) => {
        const levelNum = parseInt(level)
        const countNum = count as number
        const percentage = totalQuestions > 0 ? Math.round((countNum / totalQuestions) * 100) : 0
        difficultyDistArray.push({
          level: levelNum,
          count: countNum,
          percentage
        })
      })
      
      // 返回转换后的格式
      const result: IntelligentQuizPreviewResponse = {
        totalQuestions: data.totalQuestions || 0,
        totalScore: data.totalPoints || 0,
        estimatedDuration: Math.ceil((data.totalQuestions || 0) * 1.5), // 估算：每题1.5分钟
        questionDistribution,
        difficultyDistribution: difficultyDistArray,
        knowledgePointsCovered: (data.knowledgePointIds || []).map((id: number) => ({
          knowledgePointId: id,
          knowledgePointName: `知识点${id}`, // 后端没有返回名称，使用占位符
          questionCount: 0
        }))
      }
      // ✅ 可选字段
      if (data.message) {
        (result as any).warnings = [data.message]
      }
      return result
    }
    return data
  },

  /**
   * 智能组卷（一键生成）
   * POST /api/course-task/quiz/intelligent-generate
   * 根据配置直接生成完整试卷
   * 注意：后端期望 QuizAdvancedRequest.AutoGenerateQuizRequest 格式
   */
  async generateIntelligentQuiz(request: any): Promise<QuizNewResponse> {
    // ✅ 后端需要 teacherId 作为请求参数
    const teacherId = getTeacherId()
    // ✅ 确保请求体格式正确，处理空数组和null值
    const cleanRequest: any = {
      courseId: request.courseId,
      totalQuestions: request.totalQuestions,
      totalPoints: request.totalPoints,
      quizTitle: request.quizTitle,
      enableDeduplication: request.enableDeduplication !== undefined ? request.enableDeduplication : true,
      similarityThreshold: request.similarityThreshold !== undefined ? request.similarityThreshold : 0.7,
      randomGenerate: request.randomGenerate !== undefined ? request.randomGenerate : false,
    }
    
    // ✅ 处理数组字段：空数组转为null，非空数组保留
    if (request.knowledgePointIds && Array.isArray(request.knowledgePointIds) && request.knowledgePointIds.length > 0) {
      cleanRequest.knowledgePointIds = request.knowledgePointIds
    }
    
    if (request.typeList && Array.isArray(request.typeList) && request.typeList.length > 0) {
      cleanRequest.typeList = request.typeList
    }
    
    // ✅ 处理Map字段：空对象转为null，非空对象保留
    if (request.difficultyDistribution && Object.keys(request.difficultyDistribution).length > 0) {
      cleanRequest.difficultyDistribution = request.difficultyDistribution
    }
    
    if (request.typeCountMap && Object.keys(request.typeCountMap).length > 0) {
      cleanRequest.typeCountMap = request.typeCountMap
    }
    
    // ✅ 处理可选字段
    if (request.minDifficulty !== undefined && request.minDifficulty !== null) {
      cleanRequest.minDifficulty = request.minDifficulty
    }
    
    if (request.maxDifficulty !== undefined && request.maxDifficulty !== null) {
      cleanRequest.maxDifficulty = request.maxDifficulty
    }
    console.log('[智能组卷请求-清理后]', cleanRequest)
    const response = await api.post(`${COURSE_TASK_URL}/quiz/intelligent-generate?teacherId=${teacherId}`, cleanRequest)
    return response.data
  },

  /**
   * 获取试卷统计信息
   * GET /api/course-task/quiz/{quizId}/statistics
   */
  async getQuizStatistics(quizId: number): Promise<{
    quizId: number
    totalSubmissions: number
    avgScore: number
    maxScore: number
    minScore: number
    passRate: number
    questionAnalysis: Array<{
      questionId: number
      correctRate: number
      avgScore: number
    }>
  }> {
    return api.get(`${COURSE_TASK_URL}/quiz/${quizId}/statistics`)
  },

  /**
   * 批量添加题目到试卷
   * POST /api/course-task/quiz/{quizId}/questions/batch
   */
  async batchAddQuestions(
    quizId: number,
    questionIds: number[],
    scores?: number[], // 可选：每题分数
  ): Promise<void> {
    return api.post(`${COURSE_TASK_URL}/quiz/${quizId}/questions/batch`, {
      questionIds,
      scores,
    })
  },

  /**
   * 调整试卷题目顺序
   * PUT /api/course-task/quiz/{quizId}/questions/reorder
   */
  async reorderQuestions(
    quizId: number,
    questionOrders: Array<{ questionId: number; order: number }>,
  ): Promise<void> {
    return api.put(`${COURSE_TASK_URL}/quiz/${quizId}/questions/reorder`, { questionOrders })
  },

  /**
   * 获取推荐题目（用于智能组卷）
   * POST /api/course-task/quiz/recommend-questions
   * 根据当前试卷情况推荐适合的题目
   */
  async getRecommendedQuestions(params: {
    courseId: number
    existingQuestionIds?: number[]
    targetDifficulty?: number
    knowledgePointIds?: number[]
    count?: number
  }): Promise<
    Array<{
      questionId: number
      type: string
      content: string
      difficultyLevel: number
      recommendScore: number // 推荐分数（AI评估的适合度）
      reason?: string // 推荐理由
    }>
  > {
    return api.post(`${COURSE_TASK_URL}/quiz/recommend-questions`, params)
  },

  /**
   * 导出试卷
   * GET /api/course-task/quiz/{quizId}/export
   * @param format - pdf | word | json
   */
  async exportQuiz(
    quizId: number,
    format: 'pdf' | 'word' | 'json' = 'pdf',
  ): Promise<Blob | any> {
    return api.get(`${COURSE_TASK_URL}/quiz/${quizId}/export`, {
      params: { format },
      responseType: format !== 'json' ? 'blob' : 'json',
    })
  },

  /**
   * 导入试卷
   * POST /api/course-task/quiz/import
   * 从文件导入试卷
   */
  async importQuiz(file: File, courseId: number): Promise<QuizNewResponse> {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('courseId', courseId.toString())
    return api.post(`${COURSE_TASK_URL}/quiz/import`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },

  /**
   * 复制试卷（新接口）
   * POST /api/course-task/quiz/{quizId}/duplicate
   */
  async duplicateQuiz(quizId: number, newTitle?: string): Promise<QuizNewResponse> {
    return api.post(`${COURSE_TASK_URL}/quiz/${quizId}/duplicate`, {
      newTitle: newTitle || `副本`,
    })
  },

  /**
   * 获取试卷模板列表
   * GET /api/course-task/quiz/templates
   * 获取系统预置的试卷模板
   */
  async getQuizTemplates(params?: {
    courseId?: number
    category?: string
  }): Promise<
    Array<{
      templateId: number
      title: string
      description: string
      questionCount: number
      estimatedDuration: number
    }>
  > {
    return api.get(`${COURSE_TASK_URL}/quiz/templates`, { params })
  },

  /**
   * 从模板创建试卷
   * POST /api/course-task/quiz/from-template
   */
  async createQuizFromTemplate(
    templateId: number,
    courseId: number,
    customTitle?: string,
  ): Promise<QuizNewResponse> {
    return api.post(`${COURSE_TASK_URL}/quiz/from-template`, {
      templateId,
      courseId,
      title: customTitle,
    })
  },
}
