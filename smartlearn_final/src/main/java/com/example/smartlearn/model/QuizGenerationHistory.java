package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 组卷历史记录实体
 * 记录每次组卷的参数和结果
 */
@Entity
@Data
@Table(name = "quiz_generation_history")
public class QuizGenerationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher; // 组卷教师

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course; // 所属课程

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz; // 生成的试卷（可为空，如果试卷被删除）

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private QuizTemplate template; // 使用的模板（如果使用模板）

    // 组卷参数（JSON格式存储）
    @Lob
    @Column(name = "generation_params", columnDefinition = "TEXT")
    private String generationParams; // 存储组卷参数

    // 组卷结果统计（JSON格式存储）
    @Lob
    @Column(name = "generation_result", columnDefinition = "TEXT")
    private String generationResult; // 存储组卷结果统计

    // 组卷时间（数据库字段名为 created_at，与其他实体类保持一致）
    @Column(name = "created_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(name = "quiz_title")
    private String quizTitle; // 试卷标题

    @Column(name = "total_questions")
    private Integer totalQuestions; // 题目数量

    @Column(name = "total_points")
    private Integer totalPoints; // 总分

    @PrePersist
    protected void onCreate() {
        // 确保总是设置时间（直接赋值，与其他实体类保持一致）
        generatedAt = LocalDateTime.now();
    }
}
