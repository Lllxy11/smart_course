package com.example.smartlearn.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 通用提交记录响应DTO
 * 用于HOMEWORK和REPORT类型的提交记录查询
 */
@Data
public class GeneralSubmissionResponse {
    
    /**
     * 提交记录ID
     */
    private Long submissionId;
    
    /**
     * 任务ID
     */
    private Long taskId;
    
    /**
     * 任务标题
     */
    private String taskTitle;
    
    /**
     * 任务类型
     */
    private String taskType;
    
    /**
     * 课程ID
     */
    private Long courseId;
    
    /**
     * 课程名称
     */
    private String courseName;
    
    /**
     * 学生ID
     */
    private Long studentId;
    
    /**
     * 学生姓名
     */
    private String studentName;
    
    /**
     * 提交时间
     */
    private LocalDateTime submittedAt;
    
    /**
     * 提交内容（HOMEWORK类型）
     */
    private String content;
    
    /**
     * 文件列表（REPORT类型）
     */
    private List<FileInfo> files;
    
    /**
     * 得分
     */
    private BigDecimal grade;
    
    /**
     * 教师评语
     */
    private String feedback;
    
    /**
     * 文件信息内部类
     */
    @Data
    public static class FileInfo {
        /**
         * 文件索引
         */
        private Integer index;
        
        /**
         * 原始文件名
         */
        private String originalName;
        
        /**
         * 文件保存路径
         */
        private String savedPath;
    }
}

