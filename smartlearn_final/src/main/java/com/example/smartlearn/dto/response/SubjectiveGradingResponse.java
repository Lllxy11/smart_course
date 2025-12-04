package com.example.smartlearn.dto.response;

import java.util.Map;

public class SubjectiveGradingResponse {

    private Long submissionId;
    private Long aiGradingResultId;
    private Map<String, Double> subjectiveScores;
    private String aiSummary;
    private Boolean requiresTeacherReview;
    private Boolean appliedToSubmission;

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public Long getAiGradingResultId() {
        return aiGradingResultId;
    }

    public void setAiGradingResultId(Long aiGradingResultId) {
        this.aiGradingResultId = aiGradingResultId;
    }

    public Map<String, Double> getSubjectiveScores() {
        return subjectiveScores;
    }

    public void setSubjectiveScores(Map<String, Double> subjectiveScores) {
        this.subjectiveScores = subjectiveScores;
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

    public Boolean getAppliedToSubmission() {
        return appliedToSubmission;
    }

    public void setAppliedToSubmission(Boolean appliedToSubmission) {
        this.appliedToSubmission = appliedToSubmission;
    }
}
















