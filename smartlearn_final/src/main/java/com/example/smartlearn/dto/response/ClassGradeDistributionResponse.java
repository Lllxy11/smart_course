package com.example.smartlearn.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class ClassGradeDistributionResponse {
    
    private Long courseId;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    
    // 基本统计数据
    private BigDecimal averageGrade;
    private BigDecimal medianGrade;
    private BigDecimal highestGrade;
    private BigDecimal lowestGrade;
    private BigDecimal standardDeviation;
    
    // 成绩分布数据（用于直方图）
    private List<GradeRange> gradeRanges;
    
    // 成绩区间分布（用于饼图）
    private Map<String, Integer> gradeDistribution;
    
    // 学生总数
    private Integer totalStudents;
    
    @Data
    public static class GradeRange {
        private String range; // 如 "0-10", "10-20", ...
        private Integer count; // 该区间的学生数量
        private Double percentage; // 占比
    }
}