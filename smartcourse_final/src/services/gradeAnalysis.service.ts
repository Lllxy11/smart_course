import axios from 'axios'
import type {
  GradeAnalysisResponse,
  CourseGradeReportResponse,
  CourseGradeReport,
  StudentGrade,
  GradeDistribution,
  PersonalAnalysisResponse,
  ExtendedKnowledgePointRadarResponse
} from '@/types/grade'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

class GradeAnalysisService {
  /**
   * 获取学生成绩分析
   */
  async getStudentGradeAnalysis(
    studentId: number,
    courseId: number,
  ): Promise<GradeAnalysisResponse> {
    const response = await axios.get(`${API_BASE_URL}/api/student/grade/analysis/${courseId}`, {
      params: { studentId },
    })
    return response.data
  }

  /**
   * 获取课程成绩报表（教师端）
   */
  async getCourseGradeReport(courseId: number): Promise<CourseGradeReport> {
    const response = await axios.get(`${API_BASE_URL}/api/grade-analysis/course/${courseId}/report`)
    const data: CourseGradeReportResponse = response.data

    // 转换为前端使用的格式
    return this.transformCourseGradeReport(data)
  }

  /**
   * 导出课程成绩报表
   */
  async exportCourseGradeReport(courseId: number): Promise<Blob> {
    try {
      console.log('开始导出课程成绩报表，课程ID:', courseId)
      const response = await axios.get(
        `${API_BASE_URL}/api/grade-analysis/course/${courseId}/export`,
        {
          responseType: 'blob',
          timeout: 30000, // 30秒超时
        },
      )
      console.log('导出成功，响应状态:', response.status)
      return response.data
    } catch (error: any) {
      console.error('导出失败详细信息:', {
        message: error.message,
        status: error.response?.status,
        statusText: error.response?.statusText,
        data: error.response?.data,
        url: error.config?.url,
        method: error.config?.method
      })

      // 如果是500错误，尝试读取错误详情
      if (error.response?.status === 500) {
        try {
          const errorText = await error.response.data.text()
          console.error('服务器错误详情:', errorText)
        } catch (e) {
          console.error('无法读取错误详情')
        }
      }

      throw error
    }
  }

  /**
   * 获取教师课程列表
   */
  async getTeacherCourses(teacherId: number): Promise<Array<{ id: number; name: string }>> {
    const response = await axios.get(`${API_BASE_URL}/api/courses/teacher/${teacherId}`)
    return response.data.map((course: any) => ({
      id: course.courseId,
      name: course.name,
    }))
  }

  /**
   * 测试API连接
   */
  async testApiConnection(): Promise<boolean> {
    try {
      const response = await axios.get(`${API_BASE_URL}/api/student/grade/analysis/overall?studentId=1`)
      console.log('API连接测试成功:', response.status)
      return true
    } catch (error) {
      console.error('API连接测试失败:', error)
      return false
    }
  }

// ==================== 新增：增强型成绩分析 API ====================

  /**
   * 获取单个学生成绩分析（基于知识点）
   */
  async getStudentGradeAnalysisByKnowledge(
    studentId: number,
    courseId: number
  ): Promise<any> {
    const response = await axios.get(
      `${API_BASE_URL}/api/grade-analysis/student/${studentId}/course/${courseId}`
    )
    return response.data
  }

  /**
   * 生成学生档案
   */
  async generateStudentProfile(studentId: number): Promise<any> {
    const response = await axios.get(
      `${API_BASE_URL}/api/grade-analysis/student/${studentId}/profile`
    )
    return response.data
  }

  /**
   * 获取班级成绩分布（用于直方图和饼图）
   */
  async getClassGradeDistribution(courseId: number): Promise<any> {
    const response = await axios.get(
      `${API_BASE_URL}/api/grade-analysis/course/${courseId}/class-distribution`
    )
    return response.data
  }

  /**
   * 获取班级成绩趋势（用于折线图）
   */
  async getClassGradeTrend(courseId: number): Promise<any> {
    const response = await axios.get(
      `${API_BASE_URL}/api/grade-analysis/course/${courseId}/class-trend`
    )
    return response.data
  }

  /**
   * 获取班级知识点掌握热图
   */
  async getKnowledgePointHeatmap(courseId: number): Promise<any> {
    const response = await axios.get(
      `${API_BASE_URL}/api/grade-analysis/course/${courseId}/knowledge-point-heatmap`
    )
    return response.data
  }

  /**
   * 生成教学回顾
   */
  async generateTeachingReview(courseId: number): Promise<any> {
    const response = await axios.get(
      `${API_BASE_URL}/api/grade-analysis/course/${courseId}/teaching-review`
    )
    return response.data
  }

  /**
   * 导出教学回顾（Excel）
   */
  async exportTeachingReview(courseId: number): Promise<Blob> {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/grade-analysis/course/${courseId}/teaching-review/export`,
        {
          responseType: 'blob',
          timeout: 30000,
        }
      )
      return response.data
    } catch (error: any) {
      console.error('导出教学回顾失败:', error)
      throw error
    }
  }

  // ==================== 学生端 API ====================

  /**
   * 获取个人综合分析数据 (模拟数据用于测试)
   */
  getPersonalOverallAnalysisMock(studentId: number): any {
    // 模拟数据用于测试
    return {
      overallEvaluation: "根据您的学习情况分析，您在各科目表现良好，建议继续努力保持。",
      subjectPerformances: [
        {
          courseId: 1,
          courseName: "数学",
          score: 85.5,
          level: "良好",
          improvementRate: 2.3
        },
        {
          courseId: 2,
          courseName: "英语",
          score: 92.0,
          level: "优秀",
          improvementRate: -1.2
        }
      ],
      aiSuggestions: [
        "建议加强数学几何部分的练习",
        "英语阅读理解能力较强，可尝试更高难度的文章"
      ],
      analysisText: [
        "您在本学期的学习中表现出色，特别是在英语方面进步明显。",
        "数学成绩稳定，但仍有提升空间。"
      ]
    };
  }

  /**
   * 1. 获取学生个人分析数据
   * 路径: /api/student/analysis/personal
   */
  async getPersonalOverallAnalysis(studentId: number): Promise<PersonalAnalysisResponse> {
    try {
      const response = await axios.get<PersonalAnalysisResponse>(
        `${API_BASE_URL}/api/student/analysis/personal`,
        { params: { studentId } }
      )
      return response.data
    } catch (error) {
      console.error('获取个人分析数据失败:', error)
      throw error
    }
  }

  /**
   * 3. 获取学生知识点雷达图数据（全课程）
   * 路径: /api/student/analysis/knowledge-point-radar/all-courses
   */
  async getAllCoursesKnowledgePointRadar(studentId: number): Promise<any> {
    try {
      const response = await axios.get<any>( // 这里暂时用 any，或者您需要更新 interface 定义
        `${API_BASE_URL}/api/student/analysis/knowledge-point-radar/all-courses`,
        { params: { studentId } }
      )
      
      console.log('全课程雷达图API响应:', response.data)
      const backendData = response.data;
      
      // ==================== 修复重点 ====================
      // 兼容处理：优先读取 knowledgePointMasteries (根据您的日志)，同时也保留 extended... 以防万一
      const rawList = backendData.knowledgePointMasteries || backendData.extendedKnowledgePointMasteries || [];
      // ================================================

      const knowledgePoints = rawList.map((item: any) => ({
        knowledgePointId: item.knowledgePointId,
        knowledgePointName: item.knowledgePointName,
        masteryLevel: item.masteryLevel || 0,
        // 如果是全课程接口，后端可能返回 item.courseId；如果没有，保持 null 或处理默认值
        courseId: item.courseId || backendData.courseId || 0,
        courseName: item.courseName || backendData.courseName || "综合"
      })) || [];
      
      // 自动生成薄弱点建议
      const weakKnowledgePoints = knowledgePoints
        .filter((point: any) => point.masteryLevel < 60)
        .map((point: any) => ({
          ...point,
          aiSuggestion: `在《${point.courseName}》中的${point.knowledgePointName}掌握度较低，建议重点复习。`
        }));
      
      return {
        studentId: backendData.studentId,
        studentName: backendData.studentName,
        knowledgePoints: knowledgePoints,
        weakKnowledgePoints: weakKnowledgePoints
      };

    } catch (error) {
      console.error('获取全课程雷达图失败:', error)
      throw error;
    }
  }
  /**
   * 修改：获取指定课程的学生知识点雷达图数据
   * 对应后端: /api/student/analysis/knowledge-point-radar
   */
  async getKnowledgePointRadar(studentId: number, courseId?: number): Promise<any> {
    try {
      const params: any = { studentId }
      if (courseId) {
        params.courseId = courseId
      }

      const response = await axios.get(
        `${API_BASE_URL}/api/student/analysis/knowledge-point-radar`,
        { params }
      )
      
      const backendData = response.data
      
      // 处理后端返回的数据结构
      // 假设后端返回结构为 ExtendedKnowledgePointRadarResponse
      // 取 knowledgePointMasteries 列表
      const rawList = backendData.knowledgePointMasteries || []

      const knowledgePoints = rawList.map((item: any) => ({
        knowledgePointId: item.knowledgePointId,
        knowledgePointName: item.knowledgePointName,
        masteryLevel: item.masteryLevel || 0,
        courseId: item.courseId || courseId,
        courseName: item.courseName
      }))
      
      // 筛选薄弱点 (掌握度 < 60)
      const weakKnowledgePoints = knowledgePoints
        .filter((point: any) => point.masteryLevel < 60)
        .map((point: any) => ({
          ...point,
          aiSuggestion: `建议重点复习知识点"${point.knowledgePointName}"，可以通过相关专项练习提升掌握度。`
        }))

      return {
        studentId: backendData.studentId,
        studentName: backendData.studentName,
        knowledgePoints,
        weakKnowledgePoints
      }
    } catch (error) {
      console.error('获取知识点雷达图数据失败:', error)
      throw error
    }
  }

  

  /**
   * 转换课程成绩报表数据格式
   */
  private transformCourseGradeReport(data: CourseGradeReportResponse): CourseGradeReport {
    // 转换成绩分布
    const gradeDistribution: GradeDistribution = {
      excellent: data.courseStatistics.gradeDistribution['优秀'] || 0,
      good: data.courseStatistics.gradeDistribution['良好'] || 0,
      fair: data.courseStatistics.gradeDistribution['中等'] || 0,
      pass: data.courseStatistics.gradeDistribution['及格'] || 0,
      fail: data.courseStatistics.gradeDistribution['不及格'] || 0,
    }

    // 转换学生成绩
    const studentGrades: StudentGrade[] = data.studentGrades.map((student) => ({
      studentId: student.studentId,
      studentName: student.studentName,
      totalScore: this.safeParseFloat(student.totalGrade) || 0,
      maxScore: this.safeParseFloat(student.maxGrade) || 100,
      percentage: this.safeParseFloat(student.gradePercentage) || 0,
      grade: this.convertGradeLevel(student.gradeLevel),
      rank: student.rank,
      taskScores: student.taskGrades.map((task) => ({
        taskId: task.taskId,
        taskName: task.taskTitle,
        score: this.safeParseFloat(task.score) || 0,
        maxScore: this.safeParseFloat(task.maxScore) || 100,
        percentage: this.safeParseFloat(task.percentage) || 0,
        submittedAt: task.submittedAt || '',
        status: this.convertTaskStatus(task.status),
      })),
    }))

    return {
      courseId: data.courseId,
      courseName: data.courseName,
      totalStudents: data.courseStatistics.totalStudents,
      averageScore: this.safeParseFloat(data.courseStatistics.classAverage),
      highestScore: this.safeParseFloat(data.courseStatistics.highestGrade),
      lowestScore: this.safeParseFloat(data.courseStatistics.lowestGrade),
      gradeDistribution,
      studentGrades,
    }
  }

  /**
   * 转换成绩等级
   */
  private convertGradeLevel(gradeLevel: string): string {
    const gradeMap: Record<string, string> = {
      优秀: 'A',
      良好: 'B',
      中等: 'C',
      及格: 'D',
      不及格: 'F',
    }
    return gradeMap[gradeLevel] || 'F'
  }

  /**
   * 转换任务状态
   */
  private convertTaskStatus(status: string): 'completed' | 'pending' | 'overdue' {
    switch (status) {
      case 'completed':
        return 'completed'
      case 'submitted':
        return 'pending'
      case 'not_submitted':
        return 'overdue'
      default:
        return 'pending'
    }
  }

  /**
   * 获取多课程成绩对比分析
   */
  async getMultiCourseAnalysis(courseIds: number[]): Promise<any> {
    const response = await axios.post(`${API_BASE_URL}/api/grade-analysis/multi-course/analysis`, courseIds)
    return response.data
  }

  /**
   * 获取成绩分析概览
   */
  async getGradeAnalysisOverview(): Promise<any> {
    const response = await axios.get(`${API_BASE_URL}/api/grade-analysis/overview`)
    return response.data
  }

  /**
   * 安全的数值解析方法
   */
  private safeParseFloat(value: any): number {
    if (value === null || value === undefined || value === '') {
      return 0
    }

    const num = parseFloat(String(value))
    return isNaN(num) ? 0 : num
  }
}

export const gradeAnalysisService = new GradeAnalysisService()
