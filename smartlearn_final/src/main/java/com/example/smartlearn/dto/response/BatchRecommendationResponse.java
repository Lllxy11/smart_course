package com.example.smartlearn.dto.response;

import java.util.List;

public class BatchRecommendationResponse {

    private Long taskId;
    private List<StudentRecommendation> recommendations;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public List<StudentRecommendation> getRecommendations() {
        return recommendations;
    }

    public void setRecommendations(List<StudentRecommendation> recommendations) {
        this.recommendations = recommendations;
    }

    public static class StudentRecommendation {
        private Long studentId;
        private List<ResourceSummary> resources;

        public Long getStudentId() {
            return studentId;
        }

        public void setStudentId(Long studentId) {
            this.studentId = studentId;
        }

        public List<ResourceSummary> getResources() {
            return resources;
        }

        public void setResources(List<ResourceSummary> resources) {
            this.resources = resources;
        }
    }

    public static class ResourceSummary {
        private Long resourceId;
        private String title;
        private String type;
        /**
         * 推荐权重/分数（可选）
         */
        private Double weight;
        /**
         * 推荐原因（可选）
         */
        private String reason;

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

        public Double getWeight() {
            return weight;
        }

        public void setWeight(Double weight) {
            this.weight = weight;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}




















