import api from './api.service'
import type { ExamProgressResponse } from '@/types/exam.ts'

/**
 * 获取考试进度监控信息
 */
export function getExamProgress(
  taskId: number,
  teacherId: number
): Promise<ExamProgressResponse> {
  return api.get(`/tasks/${taskId}/exam-progress`, {
    params: { teacherId }
  }).then(res => res.data)
}

