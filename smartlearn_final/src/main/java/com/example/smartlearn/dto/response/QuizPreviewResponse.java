package com.example.smartlearn.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;

/**
 * 智能组卷预览响应DTO
 * 用于返回组卷预览结果，不实际创建试卷
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuizPreviewResponse {
    
    /**
     * 总题目数
     */
    private Integer totalQuestions;
    
    /**
     * 试卷总分
     */
    private Integer totalScore;
    
    /**
     * 预估时长（分钟）
     */
    private Integer estimatedDuration;
    
    /**
     * 题型分布
     */
    private List<QuestionDistribution> questionDistribution;
    
    /**
     * 难度分布
     */
    private List<DifficultyDistribution> difficultyDistribution;
    
    /**
     * 知识点覆盖情况
     */
    private List<KnowledgePointCoverage> knowledgePointsCovered;
    
    /**
     * 预览的题目列表（可选）
     */
    private List<PreviewQuestion> questions;
    
    /**
     * 警告信息
     */
    private List<String> warnings;
    
    /**
     * 题型分布内部类
     */
    @Data
    public static class QuestionDistribution {
        private String type;        // 题型名称
        private Integer count;      // 题目数量
        private Integer totalScore; // 该题型总分
        private Integer avgScore;    // 平均每题分数
        private Integer score;      // 每题分数（与avgScore相同）
    }
    
    /**
     * 难度分布内部类
     */
    @Data
    public static class DifficultyDistribution {
        private Integer level;      // 难度等级
        private Integer count;       // 题目数量
        private Double percentage;  // 占比（百分比）
    }
    
    /**
     * 知识点覆盖内部类
     */
    @Data
    public static class KnowledgePointCoverage {
        private Long knowledgePointId;   // 知识点ID
        private String knowledgePointName; // 知识点名称
        private Integer questionCount;   // 该知识点下的题目数量
    }
    
    /**
     * 预览题目内部类
     */
    @Data
    public static class PreviewQuestion {
        private Long questionId;    // 题目ID
        private String type;        // 题型
        private String content;     // 题目内容（body）
        private Integer difficultyLevel; // 难度等级
        private Integer score;      // 分数
        private Integer orderIndex; // 顺序
    }
}

