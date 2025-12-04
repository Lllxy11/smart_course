package com.example.smartlearn.dto.request;

import java.util.List;
import java.util.Map;

/**
 * 批量题目重跑请求
 * 用于重新批改已批改过的题目
 */
public class BatchRerunRequest {
    /**
     * 目标学生ID列表（可选，不传则重跑所有学生）
     */
    private List<Long> studentIds;
    
    /**
     * 目标题目ID列表（可选，不传则重跑所有题目）
     */
    private List<Long> questionIds;
    
    /**
     * 最大分数（可选，用于覆盖题目的默认分数）
     */
    private Double maxScore;
    
    /**
     * 全局得分点配置（适用于所有题目）
     * 格式: [{"point": "得分点名称", "weight": 权重值}, ...]
     */
    private List<Map<String, Object>> scoringPoints;
    
    /**
     * 按题目ID配置得分点（优先级高于全局配置）
     * 格式: {"questionId": [{"point": "得分点名称", "weight": 权重值}, ...], ...}
     */
    private Map<Long, List<Map<String, Object>>> questionScoringPoints;
    
    /**
     * 是否发送通知（默认true）
     */
    private Boolean sendNotification = Boolean.TRUE;
    
    /**
     * 重跑原因/备注（可选，会记录在历史中）
     */
    private String reason;

    public List<Long> getStudentIds() {
        return studentIds;
    }

    public void setStudentIds(List<Long> studentIds) {
        this.studentIds = studentIds;
    }

    public List<Long> getQuestionIds() {
        return questionIds;
    }

    public void setQuestionIds(List<Long> questionIds) {
        this.questionIds = questionIds;
    }

    public Double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(Double maxScore) {
        this.maxScore = maxScore;
    }

    public List<Map<String, Object>> getScoringPoints() {
        return scoringPoints;
    }

    public void setScoringPoints(List<Map<String, Object>> scoringPoints) {
        this.scoringPoints = scoringPoints;
    }

    public Map<Long, List<Map<String, Object>>> getQuestionScoringPoints() {
        return questionScoringPoints;
    }

    public void setQuestionScoringPoints(Map<Long, List<Map<String, Object>>> questionScoringPoints) {
        this.questionScoringPoints = questionScoringPoints;
    }

    public Boolean getSendNotification() {
        return sendNotification;
    }

    public void setSendNotification(Boolean sendNotification) {
        this.sendNotification = sendNotification;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}














