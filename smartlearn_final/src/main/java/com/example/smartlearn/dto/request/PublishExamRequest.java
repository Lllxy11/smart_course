package com.example.smartlearn.dto.request;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 一键发布考试请求体
 */
public class PublishExamRequest {
    /**
     * 试卷ID
     */
    private Long quizId;

    /**
     * 任务标题
     */
    private String title;

    /**
     * 任务描述
     */
    private String description;

    /**
     * 开始时间
     */
    private LocalDateTime startDate;

    /**
     * 截止日期
     */
    private LocalDateTime dueDate;

    /**
     * 发布对象类型：CLASS（班级）或 STUDENT（指定学生）
     */
    private String targetType;

    /**
     * 目标班级名称列表（当targetType为CLASS时使用）
     */
    private List<String> classNames;

    /**
     * 目标学生ID列表（当targetType为STUDENT时使用）
     */
    private List<Long> studentIds;

    // Getters and Setters

    public Long getQuizId() {
        return quizId;
    }

    public void setQuizId(Long quizId) {
        this.quizId = quizId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public List<String> getClassNames() {
        return classNames;
    }

    public void setClassNames(List<String> classNames) {
        this.classNames = classNames;
    }

    public List<Long> getStudentIds() {
        return studentIds;
    }

    public void setStudentIds(List<Long> studentIds) {
        this.studentIds = studentIds;
    }
}

