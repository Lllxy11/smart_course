package com.example.smartlearn.service.notification;

import com.example.smartlearn.model.Notification;
import com.example.smartlearn.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知服务
 * 负责管理通知的查询、标记已读等操作
 */
@Service
@Transactional(readOnly = true)
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    /**
     * 获取学生的通知列表（分页）
     */
    public Page<Notification> getStudentNotifications(Long studentId, Pageable pageable) {
        return notificationRepository.findByStudentStudentIdOrderByCreatedAtDesc(studentId, pageable);
    }

    /**
     * 获取教师的通知列表（分页）
     */
    public Page<Notification> getTeacherNotifications(Long teacherId, Pageable pageable) {
        return notificationRepository.findByTeacherTeacherIdOrderByCreatedAtDesc(teacherId, pageable);
    }

    /**
     * 获取学生的未读通知
     */
    public List<Notification> getUnreadStudentNotifications(Long studentId) {
        return notificationRepository.findByStudentStudentIdAndStatusOrderByCreatedAtDesc(
                studentId, Notification.NotificationStatus.UNREAD);
    }

    /**
     * 获取教师的未读通知
     */
    public List<Notification> getUnreadTeacherNotifications(Long teacherId) {
        return notificationRepository.findByTeacherTeacherIdAndStatusOrderByCreatedAtDesc(
                teacherId, Notification.NotificationStatus.UNREAD);
    }

    /**
     * 统计未读通知数量（学生）
     */
    public Long countUnreadByStudentId(Long studentId) {
        return notificationRepository.countUnreadByStudentId(studentId);
    }

    /**
     * 统计未读通知数量（教师）
     */
    public Long countUnreadByTeacherId(Long teacherId) {
        return notificationRepository.countUnreadByTeacherId(teacherId);
    }

    /**
     * 标记通知为已读
     */
    @Transactional
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("通知不存在: " + notificationId));
        
        notification.setStatus(Notification.NotificationStatus.READ);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    /**
     * 批量标记为已读
     */
    @Transactional
    public void markAllAsRead(Long studentId, Long teacherId) {
        List<Notification> notifications;
        if (studentId != null) {
            notifications = notificationRepository.findByStudentStudentIdAndStatusOrderByCreatedAtDesc(
                    studentId, Notification.NotificationStatus.UNREAD);
        } else if (teacherId != null) {
            notifications = notificationRepository.findByTeacherTeacherIdAndStatusOrderByCreatedAtDesc(
                    teacherId, Notification.NotificationStatus.UNREAD);
        } else {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        for (Notification notification : notifications) {
            notification.setStatus(Notification.NotificationStatus.READ);
            notification.setReadAt(now);
        }
        notificationRepository.saveAll(notifications);
    }

    /**
     * 删除通知
     */
    @Transactional
    public void deleteNotification(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("通知不存在: " + notificationId));
        
        notification.setStatus(Notification.NotificationStatus.DELETED);
        notificationRepository.save(notification);
    }
}

