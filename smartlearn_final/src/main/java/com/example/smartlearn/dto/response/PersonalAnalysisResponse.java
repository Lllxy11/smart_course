package com.example.smartlearn.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class PersonalAnalysisResponse {
    
    private Long studentId;
    private String studentName;
    
    // 雷达图数据 - 各学科表现
    private List<SubjectPerformance> subjectPerformances;
    
    // 文字说明
    private List<String> analysisText;
    
    // AI建议
    private List<String> aiSuggestions;
    
    // 综合评价
    private String overallEvaluation;
    
    @Data
    public static class SubjectPerformance {
        private Long courseId;
        private String courseName;
        private Double score; // 0-100分制
        private String level; // 优秀、良好、中等、及格、不及格
    }
}