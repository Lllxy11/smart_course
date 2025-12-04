package com.example.smartlearn.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "personalized_feedback")
public class PersonalizedFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    private Submission submission;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "tone")
    private String tone;

    @Column(name = "feedback_text", columnDefinition = "TEXT")
    private String feedbackText;

    @Column(name = "recommended_resources", columnDefinition = "TEXT")
    private String recommendedResourcesJson;

    @Column(name = "learning_plan", columnDefinition = "TEXT")
    private String learningPlan;

    @Column(name = "include_resources")
    private Boolean includeResources = Boolean.TRUE;

    @Column(name = "include_plan")
    private Boolean includePlan = Boolean.TRUE;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt = LocalDateTime.now();

    @Column(name = "status")
    private String status = "GENERATED";

    public Long getId() {
        return id;
    }

    public Submission getSubmission() {
        return submission;
    }

    public void setSubmission(Submission submission) {
        this.submission = submission;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }

    public String getFeedbackText() {
        return feedbackText;
    }

    public void setFeedbackText(String feedbackText) {
        this.feedbackText = feedbackText;
    }

    public String getRecommendedResourcesJson() {
        return recommendedResourcesJson;
    }

    public void setRecommendedResourcesJson(String recommendedResourcesJson) {
        this.recommendedResourcesJson = recommendedResourcesJson;
    }

    public String getLearningPlan() {
        return learningPlan;
    }

    public void setLearningPlan(String learningPlan) {
        this.learningPlan = learningPlan;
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

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

