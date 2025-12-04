package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题目版本管理实体
 * 记录题目的修改历史
 */
@Entity
@Data
@Table(name = "question_versions")
public class QuestionVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber; // 版本号，从1开始

    @Lob
    @Column(name = "body", columnDefinition = "TEXT")
    private String body; // 题目内容

    @Column(name = "difficulty")
    private Integer difficulty; // 难度

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "knowledge_point_id")
    private KnowledgePoint knowledgePoint; // 知识点

    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private Question.QuestionType type; // 题型

    @Column(name = "modified_by")
    private Long modifiedBy; // 修改人ID（教师ID）

    @Column(name = "modified_at", nullable = false)
    private LocalDateTime modifiedAt; // 修改时间

    @Column(name = "change_description", columnDefinition = "TEXT")
    private String changeDescription; // 修改说明

    @PrePersist
    protected void onCreate() {
        if (modifiedAt == null) {
            modifiedAt = LocalDateTime.now();
        }
    }
}

