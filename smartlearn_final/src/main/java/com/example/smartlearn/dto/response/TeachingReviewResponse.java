package com.example.smartlearn.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class TeachingReviewResponse {
    
    private Long courseId;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    private LocalDateTime generatedAt;
    
    // 班级整体表现
    private ClassPerformance classPerformance;
    
    // 班级薄弱知识点
    private List<WeakKnowledgePoint> weakKnowledgePoints;
    
    // 学生分层情况
    private List<StudentLayer> studentLayers;
    
    // 教学建议
    private List<TeachingSuggestion> teachingSuggestions;
    
    @Data
    public static class ClassPerformance {
        private BigDecimal classAverage; // 班级平均分
        private BigDecimal highestScore; // 班级最高分
        private BigDecimal lowestScore; // 班级最低分
        private Integer totalStudents; // 班级总人数
        private Integer completedStudents; // 完成任务人数
        private Double completionRate; // 完成率
    }
    
    @Data
    public static class WeakKnowledgePoint {
        private Long knowledgePointId;
        private String knowledgePointName;
        private Double averageMasteryLevel; // 平均掌握程度
        private Double errorRate; // 错误率
        private Integer errorCount; // 错误人数
        private String typicalQuestionTypes; // 典型题型
    }
    
    @Data
    public static class StudentLayer {
        private String layerName; // 层级名称（优秀层、良好层、需关注层等）
        private Integer studentCount; // 学生人数
        private Double percentage; // 占比
        private BigDecimal averageScore; // 平均分
        private List<String> characteristics; // 该层学生特点
    }
    
    @Data
    public static class TeachingSuggestion {
        private String category; // 建议类别（知识点教学、分层教学、作业布置等）
        private String suggestion; // 具体建议内容
        private String priority; // 优先级（high, medium, low）
    }
}