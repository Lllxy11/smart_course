package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知实体
 * 用于存储系统通知消息
 */
@Entity
@Data
@Table(name = "notifications")
public class Notification {

    /**
     * 通知类型枚举
     */
    public enum NotificationType {
        TASK_REMINDER,      // 任务提醒
        TASK_DUE_SOON,      // 任务即将到期
        TASK_STARTED,       // 任务已开始
        GRADE_PUBLISHED,    // 成绩已发布
        SYSTEM_MESSAGE      // 系统消息
    }

    /**
     * 通知状态枚举
     */
    public enum NotificationStatus {
        UNREAD,     // 未读
        READ,       // 已读
        DELETED     // 已删除
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student; // 接收通知的学生（可为空，表示系统通知）

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id")
    private Teacher teacher; // 接收通知的教师（可为空）

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task; // 关联的任务（可为空）

    @Column(nullable = false)
    private String title; // 通知标题

    @Column(columnDefinition = "TEXT")
    private String content; // 通知内容

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private NotificationType type; // 通知类型

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private NotificationStatus status = NotificationStatus.UNREAD; // 通知状态

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt; // 创建时间

    @Column(name = "read_at")
    private LocalDateTime readAt; // 阅读时间

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = NotificationStatus.UNREAD;
        }
    }
}

