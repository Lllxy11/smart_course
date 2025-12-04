package com.example.smartlearn.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class TeacherReviewResponse {

    private Boolean success = Boolean.TRUE;
    private String message;
    private Long resultId;
    private Long reviewerId;
    private String reviewerComment;
    private Map<String, Double> adjustedScores;
    private Boolean requiresTeacherReview;
    private LocalDateTime reviewedAt;
    /**
     * 复核历史记录（包含所有历史复核）
     */
    private List<ReviewHistoryItem> reviewHistory;
    /**
     * 复核次数
     */
    private Integer reviewCount;

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getReviewerComment() {
        return reviewerComment;
    }

    public void setReviewerComment(String reviewerComment) {
        this.reviewerComment = reviewerComment;
    }

    public Map<String, Double> getAdjustedScores() {
        return adjustedScores;
    }

    public void setAdjustedScores(Map<String, Double> adjustedScores) {
        this.adjustedScores = adjustedScores;
    }

    public Boolean getRequiresTeacherReview() {
        return requiresTeacherReview;
    }

    public void setRequiresTeacherReview(Boolean requiresTeacherReview) {
        this.requiresTeacherReview = requiresTeacherReview;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public List<ReviewHistoryItem> getReviewHistory() {
        return reviewHistory;
    }

    public void setReviewHistory(List<ReviewHistoryItem> reviewHistory) {
        this.reviewHistory = reviewHistory;
    }

    public Integer getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }

    /**
     * 复核历史记录项
     */
    public static class ReviewHistoryItem {
        private Long reviewId;
        private Long reviewerId;
        private String reviewerName;
        private String comment;
        private Map<String, Double> adjustedScores;
        private List<QuestionAdjustment> questionAdjustments;
        private LocalDateTime reviewedAt;
        private Integer reviewRound; // 第几次复核

        public Long getReviewId() {
            return reviewId;
        }

        public void setReviewId(Long reviewId) {
            this.reviewId = reviewId;
        }

        public Long getReviewerId() {
            return reviewerId;
        }

        public void setReviewerId(Long reviewerId) {
            this.reviewerId = reviewerId;
        }

        public String getReviewerName() {
            return reviewerName;
        }

        public void setReviewerName(String reviewerName) {
            this.reviewerName = reviewerName;
        }

        public String getComment() {
            return comment;
        }

        public void setComment(String comment) {
            this.comment = comment;
        }

        public Map<String, Double> getAdjustedScores() {
            return adjustedScores;
        }

        public void setAdjustedScores(Map<String, Double> adjustedScores) {
            this.adjustedScores = adjustedScores;
        }

        public List<QuestionAdjustment> getQuestionAdjustments() {
            return questionAdjustments;
        }

        public void setQuestionAdjustments(List<QuestionAdjustment> questionAdjustments) {
            this.questionAdjustments = questionAdjustments;
        }

        public LocalDateTime getReviewedAt() {
            return reviewedAt;
        }

        public void setReviewedAt(LocalDateTime reviewedAt) {
            this.reviewedAt = reviewedAt;
        }

        public Integer getReviewRound() {
            return reviewRound;
        }

        public void setReviewRound(Integer reviewRound) {
            this.reviewRound = reviewRound;
        }
    }

    /**
     * 题目调整信息
     */
    public static class QuestionAdjustment {
        private Long questionId;
        private Double adjustedScore;
        private String comment;

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public Double getAdjustedScore() {
            return adjustedScore;
        }

        public void setAdjustedScore(Double adjustedScore) {
            this.adjustedScore = adjustedScore;
        }

        public String getComment() {
            return comment;
        }

        public void setComment(String comment) {
            this.comment = comment;
        }
    }
}
















