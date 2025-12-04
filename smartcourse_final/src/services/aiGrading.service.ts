import axios from 'axios'
import type {
  AutoGradeRequest,
  AutoGradeResponse,
  SubjectiveGradeRequest,
  SubjectiveGradeResponse,
  ReviewGradeRequest,
  ReviewGradeResponse,
  ReviewShortAnswerRequest,
  GradedShortAnswer,
  SingleQuestionGradeRequest,
  SingleQuestionGradeResponse,
  SubmissionGradeResult,
  FeedbackRequest,
  FeedbackResponse,
  TaskFeedbackListRequest,
  TaskFeedbackListResponse,
  BatchRecommendRequest,
  BatchRecommendResponse,
  QuestionRerunRequest,
  QuestionRerunResponse,
  QuizResultItem,
  ExportRequest,
  ExportResponse,
  ExportStatusResponse,
  ScoreOverviewRequest,
  ScoreOverviewResponse,
  SubmissionGradingDetailResponse,
  ManualGradeRequest,
  ManualGradeResponse,
} from '@/types/aiGrading'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

class AiGradingService {
  // ==================== 1. 自动批改客观题 ====================
  
  /**
   * 按任务批量调用 AI 对客观题提交进行自动批改
   * @param taskId 任务ID
   * @param params 批改参数
   */
  async autoGradeObjective(
    taskId: number,
    params?: AutoGradeRequest
  ): Promise<AutoGradeResponse> {
    try {
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-score/task`,
        {
          taskId,
          ...params,
        },
      )
      return response.data
    } catch (error: any) {
      console.error('自动批改客观题失败:', error)
      throw error
    }
  }

  // ==================== 2. 主观题 AI 辅助批改 ====================
  
  /**
   * 触发 AI 对单份提交的主观题进行评分、点评
   * @param submissionId 提交ID
   * @param params 批改参数（包含评分维度和权重）
   */
  async gradeSubjective(
    submissionId: number,
    params: SubjectiveGradeRequest
  ): Promise<SubjectiveGradeResponse> {
    try {
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-score/submission/${submissionId}/subjective`,
        params
      )
      return response.data
    } catch (error: any) {
      console.error('主观题AI批改失败:', error)
      throw error
    }
  }

  // ==================== 3. 教师复核/二次批改 ====================
  
  /**
   * 记录教师对 AI 评分结果的复核意见与得分调整
   * @param resultId AI评分结果ID
   * @param params 复核参数
   */
  async reviewGradeResult(
    resultId: number,
    params: ReviewGradeRequest
  ): Promise<ReviewGradeResponse> {
    try {
      const response = await axios.put(
        `${API_BASE_URL}/api/ai-score/result/${resultId}/review`,
        params
      )
      return response.data
    } catch (error: any) {
      console.error('教师复核失败:', error)
      throw error
    }
  }

  /**
   * 查询已批改的主观题列表
   * @param taskId 任务ID
   */
  async getGradedShortAnswers(taskId: number): Promise<GradedShortAnswer[]> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/correct/quiz/graded-short-answers/${taskId}`
      )
      return Array.isArray(response.data) ? response.data : []
    } catch (error: any) {
      console.error('查询已批改主观题失败:', error)
      throw error
    }
  }

  /**
   * 复核主观题答案（支持多次复核）
   * 后端端点：PUT /api/correct/quiz/review-short-answer
   * 后端控制器：QuizAiResultService.reviewShortAnswer
   */
  async reviewShortAnswer(params: ReviewShortAnswerRequest): Promise<any> {
    try {
      // 根据后端API，主观题复核接口
      // 后端端点：PUT /api/correct/quiz/review-short-answer
      const endpoint = `${API_BASE_URL}/api/correct/quiz/review-short-answer`
      console.log('主观题复核请求:', { endpoint, params })
      
      const response = await axios.put(
        endpoint,
        params,
        {
          headers: {
            'Content-Type': 'application/json',
          },
        }
      )
      console.log('主观题复核成功:', response.data)
      return response.data
    } catch (error: any) {
      console.error('复核主观题失败:', {
        endpoint: `${API_BASE_URL}/api/correct/quiz/review-short-answer`,
        params,
        status: error.response?.status,
        statusText: error.response?.statusText,
        data: error.response?.data,
        message: error.message,
      })
      
      // 如果是404，尝试POST方法（某些后端可能使用POST）
      if (error.response?.status === 404) {
        try {
          console.log('尝试使用POST方法...')
          const fallbackResponse = await axios.post(
            `${API_BASE_URL}/api/correct/quiz/review-short-answer`,
            params,
            {
              headers: {
                'Content-Type': 'application/json',
              },
            }
          )
          console.log('主观题复核成功（POST方法）:', fallbackResponse.data)
          return fallbackResponse.data
        } catch (fallbackError: any) {
          console.error('复核主观题备用端点也失败:', fallbackError)
          throw fallbackError
        }
      }
      throw error
    }
  }

  // ==================== 4. 查询提交 AI 评分 ====================
  
  /**
   * 查询指定提交的客观/主观得分、AI 总结以及教师复核记录
   * @param submissionId 提交ID
   * @param includeReviews 是否返回教师复核记录
   * @param includeRaw 是否返回原始 AI JSON
   */
  async getSubmissionGrade(
    submissionId: number,
    includeReviews: boolean = false,
    includeRaw: boolean = false
  ): Promise<SubmissionGradeResult> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/ai-score/submission/${submissionId}`,
        {
          params: {
            includeReviews,
            includeRaw,
          },
        }
      )
      return response.data
    } catch (error: any) {
      console.error('查询提交评分失败:', error)
      throw error
    }
  }

  // ==================== 5. 生成个性化反馈 ====================
  
  /**
   * 基于 AI 评分为单个学生生成个性化反馈、学习建议与学习计划
   * @param submissionId 提交ID
   * @param params 反馈生成参数
   */
  async generatePersonalizedFeedback(
    submissionId: number,
    params?: FeedbackRequest
  ): Promise<FeedbackResponse> {
    try {
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-feedback/submission/${submissionId}`,
        params || {}
      )
      return response.data
    } catch (error: any) {
      console.error('生成个性化反馈失败:', error)
      throw error
    }
  }

  // ==================== 6. 查看任务反馈列表 ====================
  
  /**
   * 按任务分页查看所有学生的个性化反馈生成状态与摘要
   * @param taskId 任务ID
   * @param params 分页和筛选参数
   */
  async getTaskFeedbackList(
    taskId: number,
    params?: TaskFeedbackListRequest
  ): Promise<TaskFeedbackListResponse> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/ai-feedback/task/${taskId}`,
        {
          params: params || { page: 1, size: 20 },
        }
      )
      return response.data
    } catch (error: any) {
      console.error('查询任务反馈列表失败:', error)
      throw error
    }
  }

  // ==================== 7. 批量推荐学习资料 ====================
  
  /**
   * 为任务下的学生批量生成资源推荐列表
   * @param taskId 任务ID
   * @param params 推荐参数
   */
  async batchRecommendResources(
    taskId: number,
    params?: BatchRecommendRequest
  ): Promise<BatchRecommendResponse> {
    try {
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-feedback/task/${taskId}/recommendations`,
        params || {}
      )
      return response.data
    } catch (error: any) {
      console.error('批量推荐学习资料失败:', error)
      throw error
    }
  }

  // ==================== 8. 导出 AI 批改/反馈数据 ====================
  
  /**
   * 生成任务层面的 AI 批改汇总或反馈包（PDF/XLSX/CSV）
   * @param taskId 任务ID
   * @param params 导出参数
   */
  async exportTaskSummary(
    taskId: number,
    params: ExportRequest
  ): Promise<ExportResponse> {
    try {
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-export/task/${taskId}/summary`,
        params
      )
      return response.data
    } catch (error: any) {
      console.error('导出任务汇总失败:', error)
      throw error
    }
  }

  // ==================== 9. 查询导出状态 ====================
  
  /**
   * 查询指定导出任务的状态、完成时间及下载链接
   * @param recordId 导出记录ID
   */
  async getExportStatus(recordId: number): Promise<ExportStatusResponse> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/ai-export/${recordId}`
      )
      return response.data
    } catch (error: any) {
      console.error('查询导出状态失败:', error)
      throw error
    }
  }

  // ==================== 10. 学生考试成绩概览 ====================
  
  /**
   * 获取学生在指定考试中的成绩概览
   * @param params 查询参数
   */
  async getScoreOverview(
    params: ScoreOverviewRequest
  ): Promise<ScoreOverviewResponse> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/score/overview`,
        { params }
      )
      return response.data
    } catch (error: any) {
      console.error('查询成绩概览失败:', error)
      throw error
    }
  }

  // ==================== 辅助方法 ====================
  
  /**
   * 下载导出文件
   * @param downloadUrl 下载链接
   * @param filename 文件名
   */
  async downloadExportFile(downloadUrl: string, filename: string): Promise<void> {
    try {
      const response = await axios.get(downloadUrl, {
        responseType: 'blob',
        timeout: 60000, // 60秒超时
      })
      
      // 创建下载链接
      const url = window.URL.createObjectURL(new Blob([response.data]))
      const link = document.createElement('a')
      link.href = url
      link.setAttribute('download', filename)
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
    } catch (error: any) {
      console.error('下载文件失败:', error)
      throw error
    }
  }

  /**
 * 获取任务的所有AI批改结果（用于结果页面）
   * 从任务提交列表获取数据，然后为每个提交获取AI评分详情
 */
async getTaskAiScoreResults(taskId: number): Promise<any> {
  try {
      // 首先获取任务提交列表
      const submissionsResponse = await axios.get(
        `${API_BASE_URL}/api/correct/tasks/${taskId}/list`
      )
      const submissions = Array.isArray(submissionsResponse.data) 
        ? submissionsResponse.data 
        : []

      // 获取任务基本信息（如果有单独的API）
      let taskInfo = {
        taskId,
        taskTitle: `任务 ${taskId}`,
        taskDescription: '',
      }

      // 尝试获取任务详情
      try {
        const taskResponse = await axios.get(`${API_BASE_URL}/api/tasks/${taskId}`)
        if (taskResponse.data) {
          taskInfo.taskTitle = taskResponse.data.title || taskInfo.taskTitle
          taskInfo.taskDescription = taskResponse.data.description || taskInfo.taskDescription
        }
      } catch (e) {
        console.warn('获取任务详情失败，使用默认值')
      }

      // 为每个提交获取AI评分详情
      const studentResults = await Promise.all(
        submissions.map(async (submission: any) => {
          let aiGradeDetail = null
          let hasAiScore = false

          if (submission.submissionId) {
            try {
              aiGradeDetail = await this.getSubmissionGrade(
                submission.submissionId,
                true,
                false
              )
              hasAiScore = true
            } catch (error) {
              // 如果获取失败，说明还没有AI评分
              hasAiScore = false
            }
          }

          // 构建文件分数列表
          const fileScores: any[] = []
          if (aiGradeDetail?.subjectiveScores) {
            Object.entries(aiGradeDetail.subjectiveScores).forEach(([key, value]) => {
              fileScores.push({
                index: parseInt(key.replace('Q', '')) || 0,
                fileName: `题目${key}`,
                fileExtension: 'txt',
                paperGrade: typeof value === 'number' ? value : 0,
                filePath: '',
              })
            })
          }

          return {
            studentId: submission.studentId || 0,
            studentName: submission.studentName || '未知学生',
            submissionId: submission.submissionId || 0,
            submittedAt: submission.submittedAt || '',
            totalGrade: submission.grade || aiGradeDetail?.totalScore || 0,
            feedback: submission.feedback || aiGradeDetail?.aiSummary || '',
            hasAiScore,
            fileScores: fileScores.length > 0 ? fileScores : [],
            aiGradeDetail,
          }
        })
      )

      return {
        data: {
          ...taskInfo,
          studentResults,
        },
      }
  } catch (error: any) {
    console.error('获取任务AI批改结果失败:', error)
      // 如果获取提交列表失败，返回空数据
      if (error.response?.status === 404) {
        return {
          data: {
            taskId,
            taskTitle: `任务 ${taskId}`,
            taskDescription: '暂无任务描述',
            studentResults: [],
          },
        }
      }
    throw error
  }
}

  /**
   * 轮询导出状态直到完成
   * @param recordId 导出记录ID
   * @param interval 轮询间隔（毫秒）
   * @param maxAttempts 最大尝试次数
   */
  async pollExportStatus(
    recordId: number,
    interval: number = 2000,
    maxAttempts: number = 30
  ): Promise<ExportStatusResponse> {
    let attempts = 0
    
    while (attempts < maxAttempts) {
      const status = await this.getExportStatus(recordId)
      
      if (status.status === 'COMPLETED') {
        return status
      }
      
      if (status.status === 'FAILED') {
        throw new Error('导出任务失败')
      }
      
      // 等待后继续轮询
      await new Promise(resolve => setTimeout(resolve, interval))
      attempts++
    }
    
    throw new Error('导出任务超时')
  }

  /**
   * 单题批改
   */
  async gradeSingleQuestion(
    answerId: number,
    payload: SingleQuestionGradeRequest,
    attachment?: File,
  ): Promise<SingleQuestionGradeResponse> {
    try {
      if (attachment) {
        const formData = new FormData()
        formData.append('payload', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
        formData.append('file', attachment)
        const response = await axios.post(
          `${API_BASE_URL}/api/ai-score/question/${answerId}`,
          formData,
          {
            headers: { 'Content-Type': 'multipart/form-data' },
          },
        )
        return response.data
      }
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-score/question/${answerId}`,
        payload,
      )
      return response.data
    } catch (error: any) {
      console.error('单题批改失败:', error)
      throw error
    }
  }

  /**
   * 批量指定题目重新批改
   * 后端端点：/api/ai-score/task/{taskId}/rerun
   * 后端控制器：IntelligentGradingService.batchRerunQuestions
   */
  async rerunTaskQuestions(
    taskId: number,
    params: QuestionRerunRequest,
  ): Promise<QuestionRerunResponse> {
    try {
      // 根据后端API文档，批量题目重跑接口
      // 后端端点：POST /api/ai-score/task/{taskId}/rerun
      const endpoint = `${API_BASE_URL}/api/ai-score/task/${taskId}/rerun`
      console.log('批量题目重跑请求:', { endpoint, params })
      
      const response = await axios.post(
        endpoint,
        params,
        {
          headers: {
            'Content-Type': 'application/json',
          },
        }
      )
      console.log('批量题目重跑成功:', response.data)
      return response.data
    } catch (error: any) {
      console.error('批量题目重跑失败:', {
        endpoint: `${API_BASE_URL}/api/ai-score/task/${taskId}/rerun`,
        params,
        status: error.response?.status,
        statusText: error.response?.statusText,
        data: error.response?.data,
        message: error.message,
      })
      throw error
    }
  }

  /**
   * 查询测验结果汇总（包含主观题复核信息）
   * 后端端点：/api/ai-score/quiz/{quizId}/results
   * 增强：在 QuizAiResultResponse.QuestionAiResult 中添加 SubjectiveReviewInfo
   */
  async getQuizResults(
    quizId: number,
    filters?: { studentId?: number; questionId?: number },
  ): Promise<{ quizId: number; results: QuizResultItem[] }> {
    // 构建查询参数，只包含有效的值（避免发送 null 或 undefined）
    const params: Record<string, number> = {}
    if (filters?.studentId !== null && filters?.studentId !== undefined) {
      params.studentId = filters.studentId
    }
    if (filters?.questionId !== null && filters?.questionId !== undefined) {
      params.questionId = filters.questionId
    }
    
    const endpoint = `${API_BASE_URL}/api/ai-score/quiz/${quizId}/results`
    
    try {
      // 根据后端API文档，测验结果查询接口
      // 后端端点：GET /api/ai-score/quiz/{quizId}/results
      console.log('测验结果查询请求:', { endpoint, params })
      
      const response = await axios.get(
        endpoint,
        {
          params,
        },
      )
      
      console.log('测验结果查询成功:', response.data)
      
      // 处理返回数据，确保格式正确
      // 后端返回格式可能包含 results 字段或直接是数组
      const data = response.data
      if (data && data.results) {
        return {
          quizId,
          results: data.results,
        }
      } else if (Array.isArray(data)) {
        return {
          quizId,
          results: data,
        }
      } else {
        // 如果数据格式不符合预期，返回空数组
        console.warn('测验结果数据格式不符合预期:', data)
        return {
          quizId,
          results: [],
        }
      }
    } catch (error: any) {
      console.error('获取测验结果失败:', {
        endpoint,
        params,
        status: error.response?.status,
        statusText: error.response?.statusText,
        data: error.response?.data,
        message: error.message,
      })
      throw error
    }
  }

  // ==================== 11. 获取提交批改详情 ====================
  
  /**
   * 获取提交的批改详情（包含题目信息、学生答案、总分等）
   * @param submissionId 提交ID
   */
  async getSubmissionGradingDetail(
    submissionId: number
  ): Promise<SubmissionGradingDetailResponse> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/ai-score/submission/${submissionId}/grading-detail`
      )
      return response.data
    } catch (error: any) {
      console.error('获取提交批改详情失败:', error)
      throw error
    }
  }

  // ==================== 12. 手动批改提交 ====================
  
  /**
   * 手动批改提交的题目
   * @param submissionId 提交ID
   * @param request 批改请求参数
   */
  async manualGradeSubmission(
    submissionId: number,
    request: ManualGradeRequest
  ): Promise<ManualGradeResponse> {
    try {
      const response = await axios.post(
        `${API_BASE_URL}/api/ai-score/submission/${submissionId}/manual-grade`,
        request
      )
      return response.data
    } catch (error: any) {
      console.error('手动批改失败:', error)
      throw error
    }
  }
}

export const aiGradingService = new AiGradingService()