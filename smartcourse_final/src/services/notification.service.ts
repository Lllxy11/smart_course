import api from './api.service'
import type {
  NotificationListResponse,
  UnreadNotificationResponse,
  UnreadCountResponse
} from '@/types/notification.ts'

/**
 * 获取学生通知列表（分页）
 */
export function getStudentNotifications(
  studentId: number,
  page: number = 0,
  size: number = 20
): Promise<NotificationListResponse> {
  return api.get(`/notifications/student/${studentId}`, {
    params: { page, size }
  }).then(res => res.data)
}

/**
 * 获取教师通知列表（分页）
 */
export function getTeacherNotifications(
  teacherId: number,
  page: number = 0,
  size: number = 20
): Promise<NotificationListResponse> {
  return api.get(`/notifications/teacher/${teacherId}`, {
    params: { page, size }
  }).then(res => res.data)
}

/**
 * 获取未读通知（学生）
 */
export function getUnreadStudentNotifications(
  studentId: number
): Promise<UnreadNotificationResponse> {
  return api.get(`/notifications/student/${studentId}/unread`)
    .then(res => res.data)
}

/**
 * 获取未读通知（教师）
 */
export function getUnreadTeacherNotifications(
  teacherId: number
): Promise<UnreadNotificationResponse> {
  return api.get(`/notifications/teacher/${teacherId}/unread`)
    .then(res => res.data)
}

/**
 * 统计未读通知数量（学生）
 */
export function getUnreadCountByStudent(
  studentId: number
): Promise<UnreadCountResponse> {
  return api.get(`/notifications/student/${studentId}/unread-count`)
    .then(res => res.data)
}

/**
 * 统计未读通知数量（教师）
 */
export function getUnreadCountByTeacher(
  teacherId: number
): Promise<UnreadCountResponse> {
  return api.get(`/notifications/teacher/${teacherId}/unread-count`)
    .then(res => res.data)
}

/**
 * 标记通知为已读
 */
export function markAsRead(notificationId: number): Promise<void> {
  return api.put(`/notifications/${notificationId}/read`)
    .then(() => {})
}

/**
 * 批量标记为已读
 */
export function markAllAsRead(
  studentId?: number,
  teacherId?: number
): Promise<void> {
  return api.put('/notifications/mark-all-read', null, {
    params: { studentId, teacherId }
  }).then(() => {})
}

/**
 * 删除通知
 */
export function deleteNotification(notificationId: number): Promise<void> {
  return api.delete(`/notifications/${notificationId}`)
    .then(() => {})
}

