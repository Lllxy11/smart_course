package com.example.smartlearn.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class SubmissionAiResultResponse {

    private Long submissionId;
    /**
     * 最近一次 AI 评分结果记录的 ID（ai_grading_results.id），用于教师复核。
     */
    private Long resultId;
    private Map<String, Double> objectiveScores;
    private Map<String, Double> subjectiveScores;
    private Double totalScore;
    private String aiSummary;
    private Boolean requiresTeacherReview;
    private List<SubjectiveReviewItem> subjectiveReviews;
    private String rawAiScores;
    /**
     * 题目级别的详细信息（从 resultJson 中的 questions 字段解析）
     */
    private List<QuestionDetail> questionDetails;

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Map<String, Double> getObjectiveScores() {
        return objectiveScores;
    }

    public void setObjectiveScores(Map<String, Double> objectiveScores) {
        this.objectiveScores = objectiveScores;
    }

    public Map<String, Double> getSubjectiveScores() {
        return subjectiveScores;
    }

    public void setSubjectiveScores(Map<String, Double> subjectiveScores) {
        this.subjectiveScores = subjectiveScores;
    }

    public Double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(Double totalScore) {
        this.totalScore = totalScore;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(String aiSummary) {
        this.aiSummary = aiSummary;
    }

    public Boolean getRequiresTeacherReview() {
        return requiresTeacherReview;
    }

    public void setRequiresTeacherReview(Boolean requiresTeacherReview) {
        this.requiresTeacherReview = requiresTeacherReview;
    }

    public List<SubjectiveReviewItem> getSubjectiveReviews() {
        return subjectiveReviews;
    }

    public void setSubjectiveReviews(List<SubjectiveReviewItem> subjectiveReviews) {
        this.subjectiveReviews = subjectiveReviews;
    }

    public String getRawAiScores() {
        return rawAiScores;
    }

    public void setRawAiScores(String rawAiScores) {
        this.rawAiScores = rawAiScores;
    }

    public static class SubjectiveReviewItem {
        private Long reviewerId;
        private String comment;
        private Double adjustedScore;
        private LocalDateTime reviewedAt;

        public Long getReviewerId() {
            return reviewerId;
        }

        public void setReviewerId(Long reviewerId) {
            this.reviewerId = reviewerId;
        }

        public String getComment() {
            return comment;
        }

        public void setComment(String comment) {
            this.comment = comment;
        }

        public Double getAdjustedScore() {
            return adjustedScore;
        }

        public void setAdjustedScore(Double adjustedScore) {
            this.adjustedScore = adjustedScore;
        }

        public LocalDateTime getReviewedAt() {
            return reviewedAt;
        }

        public void setReviewedAt(LocalDateTime reviewedAt) {
            this.reviewedAt = reviewedAt;
        }
    }

    public List<QuestionDetail> getQuestionDetails() {
        return questionDetails;
    }

    public void setQuestionDetails(List<QuestionDetail> questionDetails) {
        this.questionDetails = questionDetails;
    }

    public static class QuestionDetail {
        private Long questionId;
        private Double score;
        private Boolean isCorrect;
        private String feedback;
        private String questionType;
        private Double maxScore;
        private String studentAnswer;
        private List<PointScore> pointScores;

        public Long getQuestionId() {
            return questionId;
        }

        public void setQuestionId(Long questionId) {
            this.questionId = questionId;
        }

        public Double getScore() {
            return score;
        }

        public void setScore(Double score) {
            this.score = score;
        }

        public Boolean getIsCorrect() {
            return isCorrect;
        }

        public void setIsCorrect(Boolean isCorrect) {
            this.isCorrect = isCorrect;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }

        public String getQuestionType() {
            return questionType;
        }

        public void setQuestionType(String questionType) {
            this.questionType = questionType;
        }

        public Double getMaxScore() {
            return maxScore;
        }

        public void setMaxScore(Double maxScore) {
            this.maxScore = maxScore;
        }

        public String getStudentAnswer() {
            return studentAnswer;
        }

        public void setStudentAnswer(String studentAnswer) {
            this.studentAnswer = studentAnswer;
        }

        public List<PointScore> getPointScores() {
            return pointScores;
        }

        public void setPointScores(List<PointScore> pointScores) {
            this.pointScores = pointScores;
        }
    }

    public static class PointScore {
        private String point;
        private Double score;
        private Double maxScore;
        private String comment;

        public String getPoint() {
            return point;
        }

        public void setPoint(String point) {
            this.point = point;
        }

        public Double getScore() {
            return score;
        }

        public void setScore(Double score) {
            this.score = score;
        }

        public Double getMaxScore() {
            return maxScore;
        }

        public void setMaxScore(Double maxScore) {
            this.maxScore = maxScore;
        }

        public String getComment() {
            return comment;
        }

        public void setComment(String comment) {
            this.comment = comment;
        }
    }
}
















