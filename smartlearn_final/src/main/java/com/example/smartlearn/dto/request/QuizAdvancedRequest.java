package com.example.smartlearn.dto.request;

import java.util.List;
import java.util.Map;

/**
 * 该类用于组卷管理的高级功能请求体
 */
public class QuizAdvancedRequest {
    /**
     * 替换题目请求体
     */
    public static class ReplaceQuestionRequest {
        public Long quizId;
        public Long oldQuestionId;
        public Long newQuestionId;
        public Integer score;
        public Integer orderIndex;
    }

    /**
     * 批量排序请求体
     */
    public static class ReorderQuestionsRequest {
        public Long quizId;
        public List<QuestionOrder> questionOrderList;
        public static class QuestionOrder {
            public Long questionId;
            public Integer orderIndex;
        }
    }

    /**
     * 智能组卷请求体
     */
    public static class AutoGenerateQuizRequest {
        public Long courseId;
        public List<Long> knowledgePointIds;
        public List<String> typeList;
        public Integer minDifficulty;
        public Integer maxDifficulty;
        // 新增：难度分布 Map<难度等级, 题目数量>，例如 {1: 3, 2: 5, 3: 2} 表示易题3道、中档题5道、难题2道
        public Map<Integer, Integer> difficultyDistribution;
        public Integer totalQuestions;
        public Integer totalPoints;
        public String quizTitle;
        public Boolean enableDeduplication; // 是否启用去重，默认true
        public Double similarityThreshold; // 相似度阈值（0-1），默认0.7
        // 新增：指定每种题型的数量（Map<题型名称, 数量>）
        public Map<String, Integer> typeCountMap;
        // 新增：是否随机组卷（不指定知识点）
        public Boolean randomGenerate;
    }
} 