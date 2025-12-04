package com.example.smartlearn.dto.request;

import java.time.LocalDateTime;
import java.util.List;

public class TaskRequest {

    private Long courseId;
    private String title;
    private String description;
    private String type; // HOMEWORK, QUIZ, REPORT
    private Long quizId;
    private LocalDateTime startDate; // 任务开始时间
    private LocalDateTime dueDate;
    
    // ✅ 新增：发布对象相关字段（支持所有任务类型）
    private String targetType; // "CLASS" 或 "STUDENT"
    private List<String> classNames; // 班级名称列表（当targetType为CLASS时使用）
    private List<Long> studentIds; // 学生ID列表（当targetType为STUDENT时使用）
    private Boolean isPublished; // 是否立即发布，默认不发布

    // getter/setter

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Long getQuizId() {
        return quizId;
    }

    public void setQuizId(Long quizId) {
        this.quizId = quizId;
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

    // ✅ 新增：发布对象相关字段的getter和setter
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

    public Boolean getIsPublished() {
        return isPublished;
    }

    public void setIsPublished(Boolean isPublished) {
        this.isPublished = isPublished;
    }
}
