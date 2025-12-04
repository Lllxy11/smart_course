// 该文件用于试卷与题库功能--曹雨荷

import api from './api.service'
import { getTeacherId } from '@/config/teacher' // 动态获取teacherId--曹雨荷
import type {
  CreateQuestionRequest,
  SearchQuestionRequest,
  QuestionDetailRequest,
  UpdateQuestionRequest,
  DeleteQuestionRequest,
  BatchDeleteQuestionRequest,
  ByCourseQuestionRequest,
  SearchByKeywordRequest,
  QuestionResponse,
  CreateQuestionRequestInput,
  SearchQuestionRequestInput,
  QuestionDetailRequestInput,
  UpdateQuestionRequestInput,
  DeleteQuestionRequestInput,
  BatchDeleteQuestionRequestInput,
  ByCourseQuestionRequestInput,
  SearchByKeywordRequestInput,
} from '@/types/question'

const BASE_URL = '/teacher/question-bank-v2'
const COURSE_TASK_URL = '/api/course-task' // 新增：课程任务模块接口

// ==================== 新增类型定义 ====================

// 创建题目请求（新接口）
export interface CreateQuestionNewRequest {
  courseId: number
  knowledgePointId: number
  type: 'single_choice' | 'multiple_choice' | 'fill_blank' | 'essay'
  content: string
  options?: Array<{ option: string }> // 选择题选项
  correctAnswer: string
  difficultyLevel: number // 1-5级
}

// 创建试卷请求
export interface CreateQuizRequest {
  courseId: number
  title: string
  duration: number // 测验时长（分钟）
  totalScore: number
  questionIds?: number[] // 手动选题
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
      easy?: number // 简单题比例
      medium?: number // 中等题比例
      hard?: number // 困难题比例
    }
  }
}

// 创建任务请求
export interface CreateTaskRequest {
  courseId: number
  title: string
  type: 'homework' | 'quiz' | 'resource'
  dueDate: string // ISO格式时间
  quizId?: number // 测验任务关联的试卷ID
  resourceIds?: number[] // 资源学习任务关联的资源ID
  submitRequire?: {
    fileType?: string // 如 "doc,docx,pdf"
    maxSize?: number // 文件大小限制（MB）
  }
}

// 更新题目/试卷/任务请求
export interface UpdateEntityRequest {
  title?: string
  content?: string
  dueDate?: string
  difficultyLevel?: number
}

// 任务提交统计响应
export interface TaskSubmissionStats {
  taskId: number
  totalStudentCount: number
  submittedCount: number
  submissionRate: number
  unsubmittedStudents: Array<{
    studentId: number
    studentName: string
  }>
  avgGrade?: number
}

// 任务列表响应
export interface TaskListResponse {
  total: number
  pages: number
  current: number
  records: Array<{
    taskId: number
    title: string
    type: string
    dueDate: string
    status: string
  }>
}

export const questionBankService = {
  // 创建题目 - 该接口用于试卷与题库功能--曹雨荷
  async createQuestion(request: CreateQuestionRequestInput): Promise<QuestionResponse> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: CreateQuestionRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/create`, payload)
  },

  // 筛选题目 - 该接口用于试卷与题库功能--曹雨荷
  async searchQuestions(
    request: SearchQuestionRequestInput,
  ): Promise<{ content: QuestionResponse[]; totalPages: number }> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: SearchQuestionRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    const res = await api.post(`${BASE_URL}/search`, payload)
    console.log('searchQuestions实际返回：', res)
    // 如果res.data才是后端数据，返回res.data
    return res.data
  },

  // 题目详情
  async getQuestionDetail(request: QuestionDetailRequestInput): Promise<QuestionResponse> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: QuestionDetailRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    
    // 1. 使用 const res = await ... 接收完整的 Axios 响应对象
    const res = await api.post(`${BASE_URL}/detail`, payload)
    
    // 2. 返回 res.data，即后端返回的纯净题目数据
    return res.data // 👈 关键修改
},

  // 编辑题目 - 该接口用于试卷与题库功能--曹雨荷
  async updateQuestion(request: UpdateQuestionRequestInput): Promise<QuestionResponse> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: UpdateQuestionRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/update`, payload)
  },

  // 删除题目 - 该接口用于试卷与题库功能--曹雨荷
  async deleteQuestion(request: DeleteQuestionRequestInput): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: DeleteQuestionRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/delete`, payload)
  },

  // 批量删除 - 该接口用于试卷与题库功能--曹雨荷
  async batchDeleteQuestions(request: BatchDeleteQuestionRequestInput): Promise<void> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: BatchDeleteQuestionRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    return api.post(`${BASE_URL}/batch-delete`, payload)
  },

  // 按课程获取题目 - 该接口用于试卷与题库功能--曹雨荷
  async getQuestionsByCourse(request: ByCourseQuestionRequestInput): Promise<QuestionResponse[]> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: ByCourseQuestionRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    const res = await api.post(`${BASE_URL}/by-course`, payload)
    return res.data
  },

  // 关键词搜索 - 该接口用于试卷与题库功能--曹雨荷
  async searchByKeyword(
    request: SearchByKeywordRequestInput,
  ): Promise<{ content: QuestionResponse[] }> {
    // 动态获取当前登录教师的ID
    const teacherId = getTeacherId()
    const payload: SearchByKeywordRequest = {
      ...request,
      teacherId: teacherId, // 动态获取teacherId--曹雨荷
    }
    const res = await api.post(`${BASE_URL}/search-by-keyword`, payload)
    return res.data // 只返回题目数组
  },

  async searchQuestionsV2(request: any) {
    // V2题目搜索接口
    const res = await api.post('/teacher/question-bank-v2/search', request)
    return res.data
  },

   // ==================== 新增接口：智能题库与组卷 ====================

  /**
   * 创建题目（新接口）
   * POST /api/course-task/question
   */
  async createQuestionNew(request: CreateQuestionNewRequest): Promise<any> {
    return api.post(`${COURSE_TASK_URL}/question`, request)
  },

  /**
   * 创建试卷
   * POST /api/course-task/quiz
   * 支持手动选题或智能组卷
   */
  async createQuiz(request: CreateQuizRequest): Promise<any> {
    return api.post(`${COURSE_TASK_URL}/quiz`, request)
  },

  /**
   * 创建任务
   * POST /api/course-task/task
   * 支持作业、测验、资源学习任务
   */
  async createTask(request: CreateTaskRequest): Promise<any> {
    return api.post(`${COURSE_TASK_URL}/task`, request)
  },

  /**
   * 获取课程任务列表
   * GET /api/course-task/course/{courseId}/tasks
   */
  async getCourseTaskList(params: {
    courseId: number
    type?: 'homework' | 'quiz' | 'resource'
    status?: 'pending' | 'ongoing' | 'expired'
    page: number
    size: number
  }): Promise<TaskListResponse> {
    const { courseId, ...queryParams } = params
    return api.get(`${COURSE_TASK_URL}/course/${courseId}/tasks`, { params: queryParams })
  },

  /**
   * 获取任务提交统计
   * GET /api/course-task/task/{taskId}/submission-stats
   */
  async getTaskSubmissionStats(taskId: number): Promise<TaskSubmissionStats> {
    return api.get(`${COURSE_TASK_URL}/task/${taskId}/submission-stats`)
  },

  /**
   * 更新题目/试卷/任务
   * PUT /api/course-task/{type}/{id}
   * @param type - question | quiz | task
   * @param id - 实体ID
   * @param data - 更新数据
   */
  async updateEntity(
    type: 'question' | 'quiz' | 'task',
    id: number,
    data: UpdateEntityRequest,
  ): Promise<any> {
    return api.put(`${COURSE_TASK_URL}/${type}/${id}`, data)
  },

  /**
   * 删除题目/试卷/任务
   * DELETE /api/course-task/{type}/{id}
   * @param type - question | quiz | task
   * @param id - 实体ID
   */
  async deleteEntity(type: 'question' | 'quiz' | 'task', id: number): Promise<any> {
    return api.delete(`${COURSE_TASK_URL}/${type}/${id}`)
  },

  /**
   * 按条件查询题目（用于智能组卷）
   * GET /api/course-task/question/page
   */
  async getQuestionsByCondition(params: {
    courseId?: number
    knowledgePointIds?: number[]
    types?: string[]
    difficultyLevels?: number[]
    page: number
    size: number
  }): Promise<{ content: QuestionResponse[]; totalPages: number; total: number }> {
    return api.get(`${COURSE_TASK_URL}/question/page`, { params })
  },

  /**
   * 智能组卷预览
   * POST /api/course-task/quiz/preview
   * 根据配置预览生成的试卷结构
   */
  async previewIntelligentQuiz(config: CreateQuizRequest['intelligentConfig']): Promise<any> {
    return api.post(`${COURSE_TASK_URL}/quiz/preview`, config)
  },
}
