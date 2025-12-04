package com.example.smartlearn.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public class FeedbackListResponse {

    private Long taskId;
    private List<FeedbackSummary> feedbackList;
    private int page;
    private int size;
    private long total;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public List<FeedbackSummary> getFeedbackList() {
        return feedbackList;
    }

    public void setFeedbackList(List<FeedbackSummary> feedbackList) {
        this.feedbackList = feedbackList;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public static class FeedbackSummary {
        private Long feedbackId;
        private Long studentId;
        /**
         * 学生姓名（可选）
         */
        private String studentName;
        private String summary;
        private Boolean hasPlan;
        /**
         * 是否有推荐资源
         */
        private Boolean hasResources;
        /**
         * 反馈状态
         */
        private String status;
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

        public String getStudentName() {
            return studentName;
        }

        public void setStudentName(String studentName) {
            this.studentName = studentName;
        }

        public String getSummary() {
            return summary;
        }

        public void setSummary(String summary) {
            this.summary = summary;
        }

        public Boolean getHasPlan() {
            return hasPlan;
        }

        public void setHasPlan(Boolean hasPlan) {
            this.hasPlan = hasPlan;
        }

        public Boolean getHasResources() {
            return hasResources;
        }

        public void setHasResources(Boolean hasResources) {
            this.hasResources = hasResources;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public LocalDateTime getGeneratedAt() {
            return generatedAt;
        }

        public void setGeneratedAt(LocalDateTime generatedAt) {
            this.generatedAt = generatedAt;
        }
    }
}




















