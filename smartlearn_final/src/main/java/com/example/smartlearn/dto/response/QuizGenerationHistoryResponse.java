package com.example.smartlearn.dto.response;

import com.example.smartlearn.model.QuizGenerationHistory;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 组卷历史记录响应DTO
 */
@Data
public class QuizGenerationHistoryResponse {
    private Long id;
    private Long teacherId;
    private String teacherName;
    private Long courseId;
    private String courseName;
    private Long quizId;
    private String quizTitle;
    private Long templateId;
    private String templateName;
    private String generationParams; // JSON格式的参数
    private String generationResult; // JSON格式的结果统计
    private LocalDateTime generatedAt;
    private Integer totalQuestions;
    private Integer totalPoints;

    public QuizGenerationHistoryResponse(QuizGenerationHistory history) {
        this.id = history.getId();
        this.teacherId = history.getTeacher() != null ? history.getTeacher().getTeacherId() : null;
        this.teacherName = history.getTeacher() != null ? history.getTeacher().getName() : null;
        this.courseId = history.getCourse() != null ? history.getCourse().getCourseId() : null;
        this.courseName = history.getCourse() != null ? history.getCourse().getName() : null;
        this.quizId = history.getQuiz() != null ? history.getQuiz().getId() : null;
        this.quizTitle = history.getQuizTitle();
        this.templateId = history.getTemplate() != null ? history.getTemplate().getId() : null;
        this.templateName = history.getTemplate() != null ? history.getTemplate().getName() : null;
        this.generationParams = history.getGenerationParams();
        this.generationResult = history.getGenerationResult();
        this.generatedAt = history.getGeneratedAt();
        this.totalQuestions = history.getTotalQuestions();
        this.totalPoints = history.getTotalPoints();
    }

    public QuizGenerationHistoryResponse() {
    }
}

