package com.example.smartlearn.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "grading_export_record")
public class GradingExportRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "export_type", nullable = false)
    private String exportType;

    @Column(name = "format", nullable = false)
    private String format;

    @Column(name = "include_feedback")
    private Boolean includeFeedback = Boolean.TRUE;

    @Column(name = "notify")
    private Boolean notifyTeacher = Boolean.FALSE;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getExportType() {
        return exportType;
    }

    public void setExportType(String exportType) {
        this.exportType = exportType;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Boolean getIncludeFeedback() {
        return includeFeedback;
    }

    public void setIncludeFeedback(Boolean includeFeedback) {
        this.includeFeedback = includeFeedback;
    }

    public Boolean getNotifyTeacher() {
        return notifyTeacher;
    }

    public void setNotifyTeacher(Boolean notifyTeacher) {
        this.notifyTeacher = notifyTeacher;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}




















