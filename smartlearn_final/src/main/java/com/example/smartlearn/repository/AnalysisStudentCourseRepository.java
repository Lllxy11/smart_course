package com.example.smartlearn.repository;

import com.example.smartlearn.model.StudentCourse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 【增量接口】奶奶专用
 * 专门用于行为分析服务查询成绩，避免修改原有的 StudentCourseRepository
 */
@Repository("analysisStudentCourseRepository") // 起个别名，防止Spring注入混淆
public interface AnalysisStudentCourseRepository extends JpaRepository<StudentCourse, Long> {

    /**
     * 查询某门课程下所有学生的选课记录（包含成绩）
     * 不分页，一次性查出，供 AI 分析使用
     */
    @Query("SELECT sc FROM StudentCourse sc WHERE sc.course.courseId = :courseId")
    List<StudentCourse> findAllByCourseId(@Param("courseId") Long courseId);
}