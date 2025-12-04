package com.example.smartlearn.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor; // 👈 新增这一行
/**
 *  评估专家-学习行为分析
 *  对接 API 文档接口 2：获取学生视频完成率
 */
@Data
@AllArgsConstructor
@NoArgsConstructor // 👈 添加无参构造器
public class CompletionDTO {
    private Long studentId;
    private String studentName;
    private Double completionRate; // 视频完成率 (0.0 - 1.0)
    private Double avgWatchTime;   // 平均观看时长 (秒)
}