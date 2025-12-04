import api from './api.service'

// 学生 Dashboard 数据类型定义
export interface StudentDashboardData {
  // 学习进度
  learningProgress: LearningProgress
  // 成绩趋势
  gradeTrend: GradeTrendItem[]
  // 任务完成情况
  taskCompletion: TaskCompletion
  // 课程统计
  courseStats: CourseStat[]
}

// 学习进度
export interface LearningProgress {
  totalCourses: number
  enrolledCourses: number
  completedCourses: number
  inProgressCourses: number
  courseProgress: CourseProgressItem[]
}

export interface CourseProgressItem {
  courseId: number
  courseName: string
  progress: number // 0-100
  totalResources: number
  completedResources: number
  totalTasks: number
  completedTasks: number
}

// 成绩趋势
export interface GradeTrendItem {
  date: string
  courseName: string
  taskName: string
  score: number
  maxScore: number
  percentage: number
}

// 任务完成情况
export interface TaskCompletion {
  totalTasks: number
  completedTasks: number
  pendingTasks: number
  overdueTasks: number
  completionRate: number
  tasksByType: TaskTypeStat[]
  tasksByStatus: TaskStatusStat[]
}

export interface TaskTypeStat {
  type: string
  total: number
  completed: number
  pending: number
  overdue: number
}

export interface TaskStatusStat {
  status: 'completed' | 'pending' | 'overdue'
  count: number
  percentage: number
}

// 课程统计
export interface CourseStat {
  courseId: number
  courseName: string
  averageScore: number
  totalTasks: number
  completedTasks: number
  rank: number
  totalStudents: number
}

// AI 学习建议
export interface LearningSuggestion {
  id: string
  knowledgePoint: string
  suggestion: string
  priority: 'high' | 'medium' | 'low'
  relatedResources?: {
    type: 'video' | 'document' | 'task'
    name: string
    url?: string
    resourceId?: number
  }[]
}

export interface AILearningRecommendation {
  suggestions: LearningSuggestion[]
  generatedAt: string
  analysisSummary: string
}

// 能力图谱数据
export interface AbilityPoint {
  name: string
  value: number // 0-100
  knowledgePoints: string[] // 关联的知识点
}

export interface AbilityMap {
  abilities: AbilityPoint[]
  overallScore: number // 综合能力分数 0-100
  updatedAt: string
}

class StudentDashboardService {
  /**
   * 获取学生 Dashboard 概览数据
   * @param studentId 学生ID
   */
  async getDashboardData(studentId: number): Promise<StudentDashboardData> {
    try {
      const response = await api.get(`/student/${studentId}/dashboard`)
      return response.data
    } catch (error) {
      console.error('获取学生 Dashboard 数据失败:', error)
      throw error
    }
  }

  /**
   * 获取学生学习进度
   * @param studentId 学生ID
   */
  async getLearningProgress(studentId: number): Promise<LearningProgress> {
    try {
      const response = await api.get(`/student/${studentId}/dashboard/learning-progress`)
      return response.data
    } catch (error) {
      console.error('获取学习进度失败:', error)
      throw error
    }
  }

  /**
   * 获取学生成绩趋势
   * @param studentId 学生ID
   * @param days 最近多少天，默认30天
   */
  async getGradeTrend(studentId: number, days: number = 30): Promise<GradeTrendItem[]> {
    try {
      const response = await api.get(`/student/${studentId}/dashboard/grade-trend`, {
        params: { days }
      })
      return response.data
    } catch (error) {
      console.error('获取成绩趋势失败:', error)
      throw error
    }
  }

  /**
   * 获取学生任务完成情况
   * @param studentId 学生ID
   */
  async getTaskCompletion(studentId: number): Promise<TaskCompletion> {
    try {
      const response = await api.get(`/student/${studentId}/dashboard/task-completion`)
      return response.data
    } catch (error) {
      console.error('获取任务完成情况失败:', error)
      throw error
    }
  }

  /**
   * 获取 AI 个性化学习建议
   * @param studentId 学生ID
   */
  async getAILearningSuggestions(studentId: number): Promise<AILearningRecommendation> {
    try {
      const response = await api.get(`/student/${studentId}/dashboard/ai-recommendations`)
      return response.data
    } catch (error) {
      console.error('获取 AI 学习建议失败:', error)
      throw error
    }
  }

  /**
   * 获取学生能力图谱
   * @param studentId 学生ID
   * @param courseId 可选，课程ID，如果不提供则返回所有课程的综合能力
   */
  async getAbilityMap(studentId: number, courseId?: number): Promise<AbilityMap> {
    try {
      const params = courseId ? { courseId } : {}
      const response = await api.get(`/student/${studentId}/dashboard/ability-map`, { params })
      return response.data
    } catch (error) {
      console.error('获取能力图谱失败:', error)
      throw error
    }
  }
}

export const studentDashboardService = new StudentDashboardService()

