// 任务类型
export enum TaskType {
  HOMEWORK = 'HOMEWORK',
  QUIZ = 'QUIZ',
  REPORT = 'REPORT',
}

// 任务响应
export interface TaskResponse {
  id: number
  courseId: number
  courseName?: string
  title: string
  description?: string
  type: TaskType
  quizId?: number | null
  startDate?: string | null // ✅ 从文件3融合：添加开始时间字段
  dueDate?: string | null
  createdAt: string
  expired: boolean
  submitted: boolean
  knowledgePoints?: TaskKnowledgePointAssociation[] // ✅ 从文件1保留：关联的知识点
  quizDetail?: QuizDetailResponse // ✅ 从文件1保留：测验详情
}

// 任务详情响应
export interface TaskDetailResponse {
  id: number
  title: string
  coursename: string
  description: string
  type: string
  dueDate: string
  expired: boolean
  submitted: boolean
  resources: TaskResourceResponse[]
  grade?: number | null
  feedback?: string | null
}

// 任务资源响应
export interface TaskResourceResponse {
  id: number
  name: string
  fileType?: string | null
  filePath: string
  uploadDate: string
  uploaderId?: number | null
}

// 提交作业请求
export interface SubmitHomeworkRequest {
  taskId: number
  studentId: number
  content: string
}

// 提交报告请求
export interface SubmitReportRequest {
  taskId: number
  studentId: number
  files: File[]
}

// 任务知识点推荐
export interface TaskKnowledgePointRecommendation {
  id: number
  taskId: number
  courseId: number
  kpId: number
  name: string
  score?: number
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED'
  createdAt?: string
}

// 任务知识点关联
export interface TaskKnowledgePointAssociation {
  id: number
  taskId: number
  knowledgePointId: number
  knowledgePointName: string
  createdAt: string
}

// 任务知识点绑定请求
export interface TaskKnowledgePointBindRequest {
  taskId: number
  kpIds: number[]
}