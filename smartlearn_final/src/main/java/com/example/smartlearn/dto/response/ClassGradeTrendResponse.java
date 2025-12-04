package com.example.smartlearn.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ClassGradeTrendResponse {
    
    private Long courseId;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    
    // 班级成绩趋势数据
    private List<GradeTrendData> trendData;
    
    // 学生总数
    private Integer totalStudents;
    
    @Data
    public static class GradeTrendData {
        private LocalDateTime date; // 任务截止日期或提交日期
        private String taskTitle; // 任务标题
        private String taskType; // 任务类型
        private BigDecimal averageGrade; // 班级平均分
        private BigDecimal highestGrade; // 班级最高分
        private BigDecimal lowestGrade; // 班级最低分
        private BigDecimal medianGrade; // 班级中位数
        private Integer completedStudents; // 完成任务的学生数
        private Integer totalStudents; // 班级总学生数
        private Double completionRate; // 完成率
        private Integer taskCount; // 任务数量
    }
}