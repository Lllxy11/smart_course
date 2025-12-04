package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "questions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Question {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(name = "teacher_id", nullable = false)
    private Integer teacherId;
    
    @Column(name = "course_id", nullable = false)
    private Integer courseId;
    
    @Column(name = "knowledge_point_id")
    private Integer knowledgePointId;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private QuestionType type;
    
    @Column(name = "body", columnDefinition = "TEXT", nullable = false)
    private String body;
    
    @Column(name = "difficulty")
    private Integer difficulty;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum QuestionType {
        SINGLE_CHOICE,    // 单选题
        MULTI_CHOICE,     // 多选题
        FILL_IN_BLANK,    // 填空题
        SHORT_ANSWER      // 简答题
    }
} 