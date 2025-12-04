package com.example.smartlearn.service.ai;

import com.example.smartlearn.model.Submission;

import java.util.List;

public interface AiFeedbackStrategy {

    FeedbackResult generate(Submission submission, FeedbackOptions options) throws Exception;

    class FeedbackOptions {
        private String tone;
        private boolean includeResources;
        private boolean includePlan;

        public FeedbackOptions(String tone, boolean includeResources, boolean includePlan) {
            this.tone = tone;
            this.includeResources = includeResources;
            this.includePlan = includePlan;
        }

        public String getTone() {
            return tone;
        }

        public boolean isIncludeResources() {
            return includeResources;
        }

        public boolean isIncludePlan() {
            return includePlan;
        }
    }

    class FeedbackResource {
        private Long resourceId;
        private String title;
        private String type;

        public FeedbackResource() {
        }

        public FeedbackResource(Long resourceId, String title, String type) {
            this.resourceId = resourceId;
            this.title = title;
            this.type = type;
        }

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
    }

    class FeedbackResult {
        private String feedbackText;
        private List<FeedbackResource> resources;
        private String learningPlan;

        public String getFeedbackText() {
            return feedbackText;
        }

        public void setFeedbackText(String feedbackText) {
            this.feedbackText = feedbackText;
        }

        public List<FeedbackResource> getResources() {
            return resources;
        }

        public void setResources(List<FeedbackResource> resources) {
            this.resources = resources;
        }

        public String getLearningPlan() {
            return learningPlan;
        }

        public void setLearningPlan(String learningPlan) {
            this.learningPlan = learningPlan;
        }
    }
}

