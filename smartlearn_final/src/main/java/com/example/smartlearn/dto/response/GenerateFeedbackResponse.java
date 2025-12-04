package com.example.smartlearn.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public class GenerateFeedbackResponse {

    private Long feedbackId;
    private Long studentId;
    private Long taskId;
    private String feedbackText;
    private List<ResourceItem> recommendedResources;
    private String learningPlan;
    private LocalDateTime generatedAt;

    public Long getFeedbackId() {
        return feedbackId;
    }

    public void setFeedbackId(Long feedbackId) {
        this.feedbackId = feedbackId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getFeedbackText() {
        return feedbackText;
    }

    public void setFeedbackText(String feedbackText) {
        this.feedbackText = feedbackText;
    }

    public List<ResourceItem> getRecommendedResources() {
        return recommendedResources;
    }

    public void setRecommendedResources(List<ResourceItem> recommendedResources) {
        this.recommendedResources = recommendedResources;
    }

    public String getLearningPlan() {
        return learningPlan;
    }

    public void setLearningPlan(String learningPlan) {
        this.learningPlan = learningPlan;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public static class ResourceItem {
        private Long resourceId;
        private String title;
        private String type;

        public Long getResourceId() {
            return resourceId;
        }

        public void setResourceId(Long resourceId) {
            this.resourceId = resourceId;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }
    }
}




















