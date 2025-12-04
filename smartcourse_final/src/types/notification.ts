// 通知类型
export enum NotificationType {
  TASK_REMINDER = 'TASK_REMINDER',
  TASK_DUE_SOON = 'TASK_DUE_SOON',
  TASK_STARTED = 'TASK_STARTED',
  GRADE_PUBLISHED = 'GRADE_PUBLISHED',
  SYSTEM_MESSAGE = 'SYSTEM_MESSAGE'
}

// 通知状态
export enum NotificationStatus {
  UNREAD = 'UNREAD',
  READ = 'READ',
  DELETED = 'DELETED'
}

// 通知响应
export interface NotificationResponse {
  id: number
  studentId?: number | null
  teacherId?: number | null
  taskId?: number | null
  taskTitle?: string | null
  title: string
  content: string
  type: string
  status: string
  createdAt: string
  readAt?: string | null
}

// 通知列表响应
export interface NotificationListResponse {
  success: boolean
  notifications: NotificationResponse[]
  totalElements: number
  totalPages: number
  currentPage: number
}

// 未读通知响应
export interface UnreadNotificationResponse {
  success: boolean
  notifications: NotificationResponse[]
  count: number
}

// 未读数量响应
export interface UnreadCountResponse {
  success: boolean
  count: number
}

