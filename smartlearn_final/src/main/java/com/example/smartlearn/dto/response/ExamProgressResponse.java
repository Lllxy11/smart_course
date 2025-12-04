package com.example.smartlearn.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 考试进度监控响应DTO
 * 用于教师端实时监控学生答题进度
 */
@Data
public class ExamProgressResponse {
    
    /**
     * 任务ID
     */
    private Long taskId;
    
    /**
     * 任务标题
     */
    private String taskTitle;
    
    /**
     * 课程ID
     */
    private Long courseId;
    
    /**
     * 课程名称
     */
    private String courseName;
    
    /**
     * 开始时间
     */
    private LocalDateTime startDate;
    
    /**
     * 截止时间
     */
    private LocalDateTime dueDate;
    
    /**
     * 学生进度列表
     */
    private List<StudentProgress> studentProgressList;
    
    /**
     * 统计信息
     */
    private Statistics statistics;
    
    /**
     * 学生进度内部类
     */
    @Data
    public static class StudentProgress {
        /**
         * 学生ID
         */
        private Long studentId;
        
        /**
         * 学生姓名
         */
        private String studentName;
        
        /**
         * 学生班级
         */
        private String className;
        
        /**
         * 状态：NOT_STARTED（未开始）、IN_PROGRESS（进行中）、SUBMITTED（已提交）
         */
        private String status;
        
        /**
         * 提交记录ID（如果已提交）
         */
        private Long submissionId;
        
        /**
         * 开始答题时间
         */
        private LocalDateTime startTime;
        
        /**
         * 提交时间
         */
        private LocalDateTime submittedAt;
        
        /**
         * 得分
         */
        private java.math.BigDecimal grade;
        
        /**
         * 答题时长（分钟）
         */
        private Long durationMinutes;
    }
    
    /**
     * 统计信息内部类
     */
    @Data
    public static class Statistics {
        /**
         * 总学生数
         */
        private Integer totalStudents;
        
        /**
         * 未开始人数
         */
        private Integer notStartedCount;
        
        /**
         * 进行中人数
         */
        private Integer inProgressCount;
        
        /**
         * 已提交人数
         */
        private Integer submittedCount;
        
        /**
         * 提交率（百分比）
         */
        private Double submissionRate;
    }
}

