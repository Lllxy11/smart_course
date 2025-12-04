package com.example.smartlearn.model;


import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 行为分析报告实体类
 * 用于保存 AI 对课程学习行为的分析结果
 */
@Entity
@Table(name = "behavior_analysis_report")
public class BehaviorAnalysisReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 课程ID，对应教师分析的班级或课程 */
    private Long courseId;

    /** AI 生成的报告内容 */
    @Column(columnDefinition = "TEXT")
    private String report;

    /** 可视化图表 JSON 数据 */
    @Column(columnDefinition = "TEXT")
    private String charts;

    /** 报告生成时间 */
    private LocalDateTime createdTime = LocalDateTime.now();

    // Getters & Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getReport() {
        return report;
    }

    public void setReport(String report) {
        this.report = report;
    }

    public String getCharts() {
        return charts;
    }

    public void setCharts(String charts) {
        this.charts = charts;
    }

    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }

    @Override
    public String toString() {
        return "BehaviorAnalysisReport{" +
                "id=" + id +
                ", courseId=" + courseId +
                ", createdTime=" + createdTime +
                '}';
    }
}