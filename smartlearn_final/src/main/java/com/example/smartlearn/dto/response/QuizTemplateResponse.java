package com.example.smartlearn.dto.response;

import com.example.smartlearn.model.QuizTemplate;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 组卷模板响应DTO
 */
@Data
public class QuizTemplateResponse {
    private Long id;
    private String name;
    private String description;
    private Long teacherId;
    private String teacherName;
    private Long courseId;
    private String courseName;
    private String templateConfig; // JSON格式的配置
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer usageCount;

    public QuizTemplateResponse(QuizTemplate template) {
        this.id = template.getId();
        this.name = template.getName();
        this.description = template.getDescription();
        this.teacherId = template.getTeacher() != null ? template.getTeacher().getTeacherId() : null;
        this.teacherName = template.getTeacher() != null ? template.getTeacher().getName() : null;
        this.courseId = template.getCourse() != null ? template.getCourse().getCourseId() : null;
        this.courseName = template.getCourse() != null ? template.getCourse().getName() : null;
        this.templateConfig = template.getTemplateConfig();
        this.createdAt = template.getCreatedAt();
        this.updatedAt = template.getUpdatedAt();
        this.usageCount = template.getUsageCount();
    }

    public QuizTemplateResponse() {
    }
}

