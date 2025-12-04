package com.example.smartlearn.dto.response;

import java.util.List;

public class QuizAiResultResponse {

    private Long quizId;
    private List<StudentQuizResult> students;

    public Long getQuizId() {
        return quizId;
    }

    public void setQuizId(Long quizId) {
        this.quizId = quizId;
    }

    public List<StudentQuizResult> getStudents() {
        return students;
    }

    public void setStudents(List<StudentQuizResult> students) {
        this.students = students;
    }

    public static class StudentQuizResult {
        private Long studentId;
        private String studentName;
        private List<QuestionAiResult> questions;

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

        public List<QuestionAiResult> getQuestions() {
            return questions;
        }

        public void setQuestions(List<QuestionAiResult> questions) {
            this.questions = questions;
        }
    }

    public static class QuestionAiResult {
        private Long studentAnswerId;
        private Long questionId;
        private String questionTitle;
        private Double score;
        private Boolean correct;
        private String feedback;
        private Boolean pendingReview;
        /**
         * 主观题复核信息（仅当题目类型为主观题时才有值）
         */
        private SubjectiveReviewInfo reviewInfo;

        public Long getStudentAnswerId() {
            return studentAnswerId;
        }

        public void setStudentAnswerId(Long studentAnswerId) {
            this.studentAnswerId = studentAnswerId;
        }

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public String getQuestionTitle() {
            return questionTitle;
        }

        public void setQuestionTitle(String questionTitle) {
            this.questionTitle = questionTitle;
        }

        public Double getScore() {
            return score;
        }

        public void setScore(Double score) {
            this.score = score;
        }

        public Boolean getCorrect() {
            return correct;
        }

        public void setCorrect(Boolean correct) {
            this.correct = correct;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }

        public Boolean getPendingReview() {
            return pendingReview;
        }

        public void setPendingReview(Boolean pendingReview) {
            this.pendingReview = pendingReview;
        }

        public SubjectiveReviewInfo getReviewInfo() {
            return reviewInfo;
        }

        public void setReviewInfo(SubjectiveReviewInfo reviewInfo) {
            this.reviewInfo = reviewInfo;
        }
    }

    /**
     * 主观题复核信息
     */
    public static class SubjectiveReviewInfo {
        /**
         * 是否需要教师复核
         */
        private Boolean requiresReview;
        /**
         * 复核人ID
         */
        private Long reviewerId;
        /**
         * 复核意见
         */
        private String reviewComment;
        /**
         * 调整后的分数（如果有）
         */
        private Double adjustedScore;
        /**
         * 复核时间
         */
        private java.time.LocalDateTime reviewedAt;
        /**
         * AI评分结果ID（用于后续复核操作）
         */
        private Long aiGradingResultId;

        public Boolean getRequiresReview() {
            return requiresReview;
        }

        public void setRequiresReview(Boolean requiresReview) {
            this.requiresReview = requiresReview;
        }

        public Long getReviewerId() {
            return reviewerId;
        }

        public void setReviewerId(Long reviewerId) {
            this.reviewerId = reviewerId;
        }

        public String getReviewComment() {
            return reviewComment;
        }

        public void setReviewComment(String reviewComment) {
            this.reviewComment = reviewComment;
        }

        public Double getAdjustedScore() {
            return adjustedScore;
        }

        public void setAdjustedScore(Double adjustedScore) {
            this.adjustedScore = adjustedScore;
        }

        public java.time.LocalDateTime getReviewedAt() {
            return reviewedAt;
        }

        public void setReviewedAt(java.time.LocalDateTime reviewedAt) {
            this.reviewedAt = reviewedAt;
        }

        public Long getAiGradingResultId() {
            return aiGradingResultId;
        }

        public void setAiGradingResultId(Long aiGradingResultId) {
            this.aiGradingResultId = aiGradingResultId;
        }
    }
}















