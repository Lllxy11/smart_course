package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "student_answers")
public class StudentAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 属于哪一份提交物（答卷）
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    private Submission submission;

    // 回答的是哪道题
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "answer_content", columnDefinition = "TEXT")
    private String answerContent;

    @Column(name = "is_correct")
    private Boolean isCorrect; // 对错（用于客观题）

    @Column(precision = 5, scale = 2)
    private BigDecimal score; // 本题得分

    @Column(name = "ai_pending_review")
    private Boolean aiPendingReview = Boolean.FALSE;

    // 复核相关字段
    @Column(name = "original_score", precision = 5, scale = 2)
    private BigDecimal originalScore; // 原始分数（首次批改时的分数）

    @Column(name = "reviewer_id")
    private Long reviewerId; // 复核人ID（教师ID）

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt; // 复核时间

    @Column(name = "review_comment", columnDefinition = "TEXT")
    private String reviewComment; // 复核评语

    @Column(name = "review_reason", length = 500)
    private String reviewReason; // 复核原因

    @Column(name = "is_reviewed")
    private Boolean isReviewed = Boolean.FALSE; // 是否已复核

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Submission getSubmission() {
        return submission;
    }

    public void setSubmission(Submission submission) {
        this.submission = submission;
    }

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public String getAnswerContent() {
        return answerContent;
    }

    public void setAnswerContent(String answerContent) {
        this.answerContent = answerContent;
    }

    public Boolean getCorrect() {
        return isCorrect;
    }

    public void setCorrect(Boolean correct) {
        isCorrect = correct;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Boolean getAiPendingReview() {
        return aiPendingReview;
    }

    public void setAiPendingReview(Boolean aiPendingReview) {
        this.aiPendingReview = aiPendingReview;
    }

    public BigDecimal getOriginalScore() {
        return originalScore;
    }

    public void setOriginalScore(BigDecimal originalScore) {
        this.originalScore = originalScore;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getReviewComment() {
        return reviewComment;
    }

    public void setReviewComment(String reviewComment) {
        this.reviewComment = reviewComment;
    }

    public String getReviewReason() {
        return reviewReason;
    }

    public void setReviewReason(String reviewReason) {
        this.reviewReason = reviewReason;
    }

    public Boolean getIsReviewed() {
        return isReviewed;
    }

    public void setIsReviewed(Boolean isReviewed) {
        this.isReviewed = isReviewed;
    }
}
