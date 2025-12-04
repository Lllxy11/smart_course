package com.example.smartlearn.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 *  评估专家-学习行为分析
 * 对接 API 文档中的 AnalysisResultDTO
 * 用于接口 3 (/api/analysis/behavior/correlation) 和 接口 4
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AnalysisResultDTO {
    private Long courseId;

    // 对应文档：summaryReport "学习完成率与成绩存在显著正相关..."
    private String summaryReport;

    // 对应文档：aiComment "建议强化该部分内容..."
    private String aiComment;

    // 对应文档：correlationValue (相关系数，例如 0.73)
    private Double correlationValue;

    // 对应文档：chartData (图表数据 JSON)
    private String chartData;

    // 对应文档：generatedAt
    private LocalDateTime generatedAt;

    // ✅ 新增构造函数
    public AnalysisResultDTO(String summaryReport, String chartData) {
        this.summaryReport = summaryReport;
        this.chartData = chartData;
        this.generatedAt = LocalDateTime.now();
    }
}