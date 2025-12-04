// 考试进度响应
export interface ExamProgressResponse {
  taskId: number
  taskTitle: string
  courseId: number
  courseName: string
  startDate: string
  dueDate: string
  studentProgressList: StudentProgress[]
  statistics: Statistics
}

// 学生进度
export interface StudentProgress {
  studentId: number
  studentName: string
  className?: string | null
  status: 'NOT_STARTED' | 'IN_PROGRESS' | 'SUBMITTED'
  submissionId?: number | null
  startTime?: string | null
  submittedAt?: string | null
  grade?: number | null
  durationMinutes?: number | null
}

// 统计信息
export interface Statistics {
  totalStudents: number
  notStartedCount: number
  inProgressCount: number
  submittedCount: number
  submissionRate: number
}

