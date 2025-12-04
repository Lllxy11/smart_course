import api from './api.service'

// 学习状态类型
export type LearningStatus = 'mastered' | 'learning' | 'weak'

// 学生端知识图谱节点
export interface StudentKnowledgeNode {
  id: string
  title: string
  description: string
  type: string
  courseId?: number // 改为可选，因为全局图谱可能包含跨课程的知识点
  courseIds?: number[] // 支持一个知识点属于多个课程
  positionX: number
  positionY: number
  learningStatus: LearningStatus // 学习状态：已掌握、学习中、薄弱点
  resources: any[] | null
}

// 知识图谱边
export interface KnowledgeGraphEdge {
  source: string
  target: string
  relationship: string
}

// 学生端知识图谱数据
export interface StudentKnowledgeGraph {
  nodes: StudentKnowledgeNode[]
  edges: KnowledgeGraphEdge[]
}

class StudentKnowledgeGraphService {
  /**
   * 获取学生端全局知识图谱（带学习状态，不以课程为单位）
   * @param studentId 学生ID
   */
  async getStudentGlobalKnowledgeGraph(
    studentId: number,
  ): Promise<StudentKnowledgeGraph> {
    try {
      const response = await api.get(
        `/student/${studentId}/knowledge-graph`,
      )
      return response.data
    } catch (error) {
      console.error('获取学生全局知识图谱失败:', error)
      throw error
    }
  }

  /**
   * 获取学生端课程知识图谱（带学习状态，保留向后兼容）
   * @param studentId 学生ID
   * @param courseId 课程ID
   */
  async getStudentKnowledgeGraph(
    studentId: number,
    courseId: number,
  ): Promise<StudentKnowledgeGraph> {
    try {
      const response = await api.get(
        `/student/${studentId}/course/${courseId}/knowledge-graph`,
      )
      return response.data
    } catch (error) {
      console.error('获取学生知识图谱失败:', error)
      throw error
    }
  }
}

export const studentKnowledgeGraphService = new StudentKnowledgeGraphService()

