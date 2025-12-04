package com.example.smartlearn.dto.response;

import lombok.Data;
import java.util.List;
import java.util.ArrayList;

/**
 * 扩展的知识点雷达图分析响应DTO（包含学生姓名）
 */
@Data
public class ExtendedKnowledgePointRadarResponse extends KnowledgePointRadarResponse {
    
    /**
     * 学生姓名
     */
    private String studentName;
}