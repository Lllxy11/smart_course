package com.example.smartlearn.repository;

import com.example.smartlearn.model.QuizTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 组卷模板Repository
 */
@Repository
public interface QuizTemplateRepository extends JpaRepository<QuizTemplate, Long> {

    /**
     * 根据教师ID查找所有模板
     */
    List<QuizTemplate> findByTeacherTeacherIdOrderByUpdatedAtDesc(Long teacherId);

    /**
     * 根据教师ID和课程ID查找模板
     */
    List<QuizTemplate> findByTeacherTeacherIdAndCourseCourseIdOrderByUpdatedAtDesc(
            Long teacherId, Long courseId);

    /**
     * 根据教师ID和模板名称查找模板
     */
    List<QuizTemplate> findByTeacherTeacherIdAndNameContainingOrderByUpdatedAtDesc(
            Long teacherId, String name);

    /**
     * 根据使用次数排序查找热门模板
     */
    @Query("SELECT qt FROM QuizTemplate qt WHERE qt.teacher.teacherId = :teacherId " +
           "ORDER BY qt.usageCount DESC, qt.updatedAt DESC")
    List<QuizTemplate> findPopularTemplatesByTeacherId(@Param("teacherId") Long teacherId);
}

