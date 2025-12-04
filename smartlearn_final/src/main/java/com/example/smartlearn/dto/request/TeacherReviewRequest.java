package com.example.smartlearn.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TeacherReviewRequest {

    /**
     * 可选：当 resultId 对应记录不存在时，可以通过 submissionId 来定位提交
     */
    private Long submissionId;
    private Long reviewerId;
    private String comment;
    /**
     * 总体调整分数（可选，用于调整总分）
     */
    private Map<String, Double> adjustedScores;
    
    /**
     * 按题目调整分数（可选，用于按题目重新给分）
     * 格式：List<Map>，每个 Map 包含：
     *   - questionId: Long (题目ID)
     *   - adjustedScore: Double (调整后的分数)
     *   - comment: String (可选，针对该题的复核意见)
     */
    private List<Map<String, Object>> questionAdjustments;
    
    /**
     * 是否将调整后的分数应用到 submission 和 student_answer
     */
    private Boolean applyToSubmission = Boolean.FALSE;

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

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

    public Map<String, Double> getAdjustedScores() {
        return adjustedScores;
    }

    public void setAdjustedScores(Map<String, Double> adjustedScores) {
        this.adjustedScores = adjustedScores;
    }

    public List<Map<String, Object>> getQuestionAdjustments() {
        return questionAdjustments;
    }

    public void setQuestionAdjustments(List<Map<String, Object>> questionAdjustments) {
        this.questionAdjustments = questionAdjustments;
    }

    public Boolean getApplyToSubmission() {
        return applyToSubmission;
    }

    public void setApplyToSubmission(Boolean applyToSubmission) {
        this.applyToSubmission = applyToSubmission;
    }
}
















