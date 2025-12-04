package com.example.smartlearn.dto.request;

import java.util.List;
import java.util.Map;

/**
 * 批量题目AI批改请求
 * 支持全局得分点配置和按题目ID配置得分点
 */
public class BatchQuestionAiRequest {
    private List<Long> studentIds;
    private List<Long> questionIds;
    private Double maxScore;
    /**
     * 全局得分点配置（适用于所有题目）
     * 格式: [{"point": "得分点名称", "weight": 权重值}, ...]
     */
    private List<Map<String, Object>> scoringPoints;
    
    /**
     * 按题目ID配置得分点（优先级高于全局配置）
     * 格式: {"questionId": [{"point": "得分点名称", "weight": 权重值}, ...], ...}
     * 如果某题目在此Map中有配置，则使用此配置；否则使用全局scoringPoints
     */
    private Map<Long, List<Map<String, Object>>> questionScoringPoints;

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

    /**
     * 获取按题目ID配置的得分点
     */
    public Map<Long, List<Map<String, Object>>> getQuestionScoringPoints() {
        return questionScoringPoints;
    }

    /**
     * 设置按题目ID配置的得分点
     */
    public void setQuestionScoringPoints(Map<Long, List<Map<String, Object>>> questionScoringPoints) {
        this.questionScoringPoints = questionScoringPoints;
    }

    /**
     * 获取指定题目的得分点配置
     * 优先返回题目专用配置，如果没有则返回全局配置
     * 
     * @param questionId 题目ID
     * @return 得分点配置列表，如果都没有配置则返回null
     */
    public List<Map<String, Object>> getScoringPointsForQuestion(Long questionId) {
        if (questionScoringPoints != null && questionId != null) {
            List<Map<String, Object>> questionSpecific = questionScoringPoints.get(questionId);
            if (questionSpecific != null && !questionSpecific.isEmpty()) {
                return questionSpecific;
            }
        }
        return scoringPoints;
    }
}















