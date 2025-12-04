package com.example.smartlearn.dto.response;

import lombok.Data;
import java.util.List;

@Data
public class KnowledgePointHeatmapResponse {
    
    private Long courseId;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    
    // 知识点掌握热力图数据
    private List<KnowledgePointMasteryData> masteryData;
    
    // 班级学生总数
    private Integer totalStudents;
    
    @Data
    public static class KnowledgePointMasteryData {
        private Long knowledgePointId;
        private String knowledgePointName;
        private Double averageMasteryLevel; // 平均掌握程度 0-100
        private Double highestMasteryLevel; // 最高掌握程度 0-100
        private Double lowestMasteryLevel; // 最低掌握程度 0-100
        private Integer masteredStudents; // 掌握该知识点的学生数（掌握程度>=60%）
        private Integer totalStudents; // 班级总学生数
        private Double masteryRate; // 掌握率
        private Double errorRate; // 错误率
        private Integer errorCount; // 错误人数
        private String typicalQuestionTypes; // 典型题型
        private Double positionX; // 知识点在知识图谱中的X坐标
        private Double positionY; // 知识点在知识图谱中的Y坐标
    }
}