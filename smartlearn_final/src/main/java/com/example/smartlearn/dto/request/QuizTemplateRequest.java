package com.example.smartlearn.dto.request;

import lombok.Data;

import java.util.List;

/**
 * 组卷模板请求DTO
 */
@Data
public class QuizTemplateRequest {
    private String name; // 模板名称
    private String description; // 模板描述
    private Long courseId; // 关联课程ID（可选）
    
    // 组卷参数（与AutoGenerateQuizRequest相同）
    private List<Long> knowledgePointIds;
    private List<String> typeList;
    private Integer minDifficulty;
    private Integer maxDifficulty;
    private Integer totalQuestions;
    private Integer totalPoints;
    private Boolean enableDeduplication;
    private Double similarityThreshold;
}

