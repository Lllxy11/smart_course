package com.example.smartlearn.dto.request;

public class GenerateFeedbackRequest {

    private String tone;
    private Boolean includeResources = Boolean.TRUE;
    private Boolean includePlan = Boolean.TRUE;

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }

    public Boolean getIncludeResources() {
        return includeResources;
    }

    public void setIncludeResources(Boolean includeResources) {
        this.includeResources = includeResources;
    }

    public Boolean getIncludePlan() {
        return includePlan;
    }

    public void setIncludePlan(Boolean includePlan) {
        this.includePlan = includePlan;
    }
}




















