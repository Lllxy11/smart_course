package com.example.smartlearn.dto.response;

import com.example.smartlearn.model.Notification;
import java.time.LocalDateTime;

/**
 * 通知响应DTO
 */
public class NotificationResponse {
    private Long id;
    private Long studentId;
    private Long teacherId;
    private Long taskId;
    private String taskTitle;
    private String title;
    private String content;
    private String type;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    public NotificationResponse(Notification notification) {
        this.id = notification.getId();
        this.studentId = notification.getStudent() != null ? notification.getStudent().getStudentId() : null;
        this.teacherId = notification.getTeacher() != null ? notification.getTeacher().getTeacherId() : null;
        this.taskId = notification.getTask() != null ? notification.getTask().getId() : null;
        this.taskTitle = notification.getTask() != null ? notification.getTask().getTitle() : null;
        this.title = notification.getTitle();
        this.content = notification.getContent();
        this.type = notification.getType() != null ? notification.getType().name() : null;
        this.status = notification.getStatus() != null ? notification.getStatus().name() : null;
        this.createdAt = notification.getCreatedAt();
        this.readAt = notification.getReadAt();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(Long teacherId) {
        this.teacherId = teacherId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getTaskTitle() {
        return taskTitle;
    }

    public void setTaskTitle(String taskTitle) {
        this.taskTitle = taskTitle;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }
}

