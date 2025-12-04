package com.example.smartlearn.dto.response;

import lombok.Data;

import java.util.Map;

/**
 * 组卷分布统计响应DTO
 * 用于难度分布、知识点分布、题型分布的可视化
 */
@Data
public class QuizDistributionResponse {
    private Long quizId;
    private String quizTitle;
    
    // 难度分布：难度等级 -> 题目数量
    private Map<Integer, Integer> difficultyDistribution;
    
    // 知识点分布：知识点ID -> 题目数量
    private Map<Long, Integer> knowledgePointDistribution;
    
    // 题型分布：题型 -> 题目数量
    private Map<String, Integer> typeDistribution;
    
    // 统计信息
    private Integer totalQuestions;
    private Integer totalPoints;
    private Double averageDifficulty; // 平均难度
    private Integer minDifficulty; // 最低难度
    private Integer maxDifficulty; // 最高难度
}

