package com.example.smartlearn.repository;

import com.example.smartlearn.model.QuizGenerationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 组卷历史记录Repository
 */
@Repository
public interface QuizGenerationHistoryRepository extends JpaRepository<QuizGenerationHistory, Long> {

    /**
     * 根据教师ID查找组卷历史，按时间降序
     */
    Page<QuizGenerationHistory> findByTeacherTeacherIdOrderByGeneratedAtDesc(
            Long teacherId, Pageable pageable);

    /**
     * 根据教师ID和课程ID查找组卷历史
     */
    Page<QuizGenerationHistory> findByTeacherTeacherIdAndCourseCourseIdOrderByGeneratedAtDesc(
            Long teacherId, Long courseId, Pageable pageable);

    /**
     * 根据模板ID查找使用该模板的组卷历史
     */
    List<QuizGenerationHistory> findByTemplateIdOrderByGeneratedAtDesc(Long templateId);

    /**
     * 根据时间范围查找组卷历史
     */
    @Query("SELECT qgh FROM QuizGenerationHistory qgh WHERE qgh.teacher.teacherId = :teacherId " +
           "AND qgh.generatedAt BETWEEN :startDate AND :endDate " +
           "ORDER BY qgh.generatedAt DESC")
    List<QuizGenerationHistory> findByTeacherIdAndDateRange(
            @Param("teacherId") Long teacherId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}

