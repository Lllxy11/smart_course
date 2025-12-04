package com.example.smartlearn.dto.response;

import lombok.Data;
import java.util.List;
import java.util.ArrayList;

/**
 * 知识点雷达图分析响应DTO
 */
@Data
public class KnowledgePointRadarResponse {
    
    /**
     * 学生ID
     */
    private Long studentId;
    
    /**
     * 课程ID
     */
    private Long courseId;
    
    /**
     * 课程名称
     */
    private String courseName;
    
    /**
     * 知识点掌握情况列表
     */
    private List<KnowledgePointMastery> knowledgePointMasteries = new ArrayList<>();
    
    /**
     * 知识点掌握情况内部类
     */
    @Data
    public static class KnowledgePointMastery {
        /**
         * 知识点ID
         */
        private Long knowledgePointId;
        
        /**
         * 知识点名称
         */
        private String knowledgePointName;
        
        /**
         * 掌握程度 (0-100)
         */
        private Double masteryLevel;
        
        /**
         * 正确率 (0-100)
         */
        private Double accuracyRate;
        
        /**
         * 作答次数
         */
        private Integer attemptCount;
        
        /**
         * 正确次数
         */
        private Integer correctCount;
    }
    
    /**
     * 知识点数据内部类
     */
    @Data
    public static class KnowledgePointData {
        /**
         * 知识点ID
         */
        private Long knowledgePointId;
        
        /**
         * 知识点名称
         */
        private String knowledgePointName;
        
        /**
         * 课程ID
         */
        private Long courseId;
        
        /**
         * 课程名称
         */
        private String courseName;
        
        /**
         * 掌握程度 (0-100)
         */
        private Double masteryLevel;
    }
    
    /**
     * 薄弱知识点内部类
     */
    @Data
    public static class WeakKnowledgePoint {
        /**
         * 知识点ID
         */
        private Long knowledgePointId;
        
        /**
         * 知识点名称
         */
        private String knowledgePointName;
        
        /**
         * 掌握程度 (0-100)
         */
        private Double masteryLevel;
        
        /**
         * 课程ID
         */
        private Long courseId;
        
        /**
         * 课程名称
         */
        private String courseName;
        
        /**
         * AI建议
         */
        private String aiSuggestion;
    }
}