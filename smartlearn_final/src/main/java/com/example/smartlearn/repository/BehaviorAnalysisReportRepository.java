package com.example.smartlearn.repository;

import com.example.smartlearn.model.BehaviorAnalysisReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 行为分析报告仓储层
 * 提供基本的CRUD操作和按课程ID查询最新报告
 */
public interface BehaviorAnalysisReportRepository extends JpaRepository<BehaviorAnalysisReport, Long> {
    Optional<BehaviorAnalysisReport> findTopByCourseIdOrderByCreatedTimeDesc(Long courseId);
}