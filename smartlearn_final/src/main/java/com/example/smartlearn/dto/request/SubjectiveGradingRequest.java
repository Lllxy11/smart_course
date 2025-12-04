package com.example.smartlearn.dto.request;

import java.util.List;
import java.util.Map;

public class SubjectiveGradingRequest {

    private Map<String, Double> criteria;
    private List<Long> answerIds;
    private Boolean requireReview;
    private Boolean applyResult;

    public Map<String, Double> getCriteria() {
        return criteria;
    }

    public void setCriteria(Map<String, Double> criteria) {
        this.criteria = criteria;
    }

    public List<Long> getAnswerIds() {
        return answerIds;
    }

    public void setAnswerIds(List<Long> answerIds) {
        this.answerIds = answerIds;
    }

    public Boolean getRequireReview() {
        return requireReview;
    }

    public void setRequireReview(Boolean requireReview) {
        this.requireReview = requireReview;
    }

    public Boolean getApplyResult() {
        return applyResult;
    }

    public void setApplyResult(Boolean applyResult) {
        this.applyResult = applyResult;
    }
}
















