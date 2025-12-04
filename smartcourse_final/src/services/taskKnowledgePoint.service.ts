import type { number } from 'echarts/core'
import api from './api.service'

const BASE_URL = '/tasks'

export const taskKnowledgePointService = {
  // 获取任务已关联的知识点ID列表
  async getLinkedKnowledgePoints(taskId: number): Promise<number[]> {
    const response = await api.get(`${BASE_URL}/${taskId}/knowledge-points/linked`)
    return response.data
  },

  // 获取课程下的所有知识点（用于手动选择）
  async getCourseKnowledgePoints(taskId: number) {
    const response = await api.get(`${BASE_URL}/${taskId}/knowledge-points/course-knowledge-points`)
    return response.data
  },

  // 新增：获取知识点的详细信息
//   async getKnowledgePointDetails(kpIds: number[]): Promise<{ data: any[] }> {
//     return api.post(`/teacher/task-knowledge-points/details`, { kpIds })
//   },
//Promise<{ data: KnowledgePointDetail[] }>
  // 新增：获取知识点的详细信息
  async getKnowledgePointDetails(kpIds: number[],taskId:number){
    const response = await api.post(`${BASE_URL}/${taskId}/knowledge-points/details`, { kpIds })
    return response.data
  },

  // 智能推荐知识点
  async recommendKnowledgePoints(taskId: number, preAcceptedKpIds?: number[]) {
    const response = await api.post(`${BASE_URL}/${taskId}/knowledge-points/recommend`, preAcceptedKpIds || [])
    return response.data
  },

  // 获取待处理的推荐列表
  async getPendingRecommendations(taskId: number) {
    const response = await api.get(`${BASE_URL}/${taskId}/knowledge-points/recommendations/pending`)
    return response.data
  },

  // 更新推荐状态
  async updateRecommendationStatus(recId: number, status: string) {
    const response = await api.put(`${BASE_URL}/recommendations/${recId}/status?status=${status}`)
    return response.data
  },

  // 批量确认推荐并关联
  async confirmRecommendations(taskId: number, acceptedRecIds: number[]) {
    const response = await api.post(`${BASE_URL}/${taskId}/knowledge-points/confirm-recommendations`, acceptedRecIds)
    return response.data
  },

  // 手动关联知识点
  async manualAssociateKnowledgePoints(taskId: number, kpIds: number[]) {
    const response = await api.post(`${BASE_URL}/${taskId}/knowledge-points/manual-associate`, kpIds)
    return response.data
  },

  // 清空推荐记录
  async clearRecommendations(taskId: number) {
    const response = await api.delete(`${BASE_URL}/${taskId}/knowledge-points/recommendations`)
    return response.data
  }
}


// 知识点详情接口
export interface KnowledgePointDetail {
  id: number
  name: string
  description: string
}
