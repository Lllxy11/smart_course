package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 组卷模板实体
 * 保存常用的组卷策略配置
 */
@Entity
@Data
@Table(name = "quiz_templates")
public class QuizTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name; // 模板名称

    @Column(columnDefinition = "TEXT")
    private String description; // 模板描述

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher; // 创建者

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course; // 关联课程（可选）

    // 模板配置（JSON格式存储）
    @Lob
    @Column(name = "template_config", columnDefinition = "TEXT")
    private String templateConfig; // 存储组卷参数配置

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "usage_count", nullable = false)
    private Integer usageCount = 0; // 使用次数

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (usageCount == null) {
            usageCount = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

