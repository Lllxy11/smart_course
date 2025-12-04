package com.example.smartlearn.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class StudentProfileResponse {
    
    private Long studentId;
    private String studentName;
    private String studentNumber;
    
    // 基本统计信息
    private BigDecimal averageScore; // 平均分
    private BigDecimal highestScore; // 最高分
    private BigDecimal lowestScore; // 最低分
    private Integer totalTasks; // 总任务数
    private Integer completedTasks; // 已完成任务数
    private Double completionRate; // 完成率
    
    // 核心画像标签
    private List<String> strengths; // 优势标签
    private List<String> weaknesses; // 薄弱点标签
    private List<String> improvementTrends; // 进步趋势标签
    
    // 学科表现
    private List<SubjectPerformance> subjectPerformances;
    
    // 知识点掌握情况
    private List<KnowledgePointMastery> knowledgePointMasteries;
    
    @Data
    public static class SubjectPerformance {
        private Long courseId;
        private String courseName;
        private BigDecimal score;
        private String level;
        private Double improvementRate; // 进步率
    }
    
    @Data
    public static class KnowledgePointMastery {
        private Long knowledgePointId;
        private String knowledgePointName;
        private Double masteryLevel; // 掌握程度 0-100
        private String status; // 掌握状态：excellent, good, average, weak
    }
}