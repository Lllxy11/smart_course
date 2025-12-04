package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 任务提醒配置实体
 * 用于配置任务的提醒规则
 */
@Entity
@Data
@Table(name = "task_reminder_configs")
public class TaskReminderConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task; // 关联的任务

    /**
     * 提醒时间配置（JSON格式）
     * 例如: [1, 3, 7] 表示提前1天、3天、7天提醒
     * 或者: [0.5, 1, 2] 表示提前12小时、1天、2天提醒
     */
    @Lob
    @Column(name = "reminder_days", columnDefinition = "TEXT")
    private String reminderDays; // 提醒天数配置（JSON数组）

    @Column(name = "enable_start_reminder", nullable = false)
    private Boolean enableStartReminder = false; // 是否启用开始提醒

    @Column(name = "enable_due_reminder", nullable = false)
    private Boolean enableDueReminder = true; // 是否启用到期提醒

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt; // 创建时间

    @Column(name = "updated_at")
    private LocalDateTime updatedAt; // 更新时间

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
        if (enableStartReminder == null) {
            enableStartReminder = false;
        }
        if (enableDueReminder == null) {
            enableDueReminder = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

