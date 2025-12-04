package com.example.smartlearn.repository;

import com.example.smartlearn.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByCourseCourseId(Long courseId);
    List<Task> findByCourseCourseIdIn(List<Long> courseIds);
    List<Task> findByType(Task.TaskType type);
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.course.courseId=:courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);
    /**
     * 根据课程ID列表和任务类型查找任务列表
     */
    List<Task> findByCourseCourseIdInAndType(List<Long> courseIds, Task.TaskType type);

    /**
     * 根据课程ID和任务类型查找任务列表
     */
    List<Task> findByCourseCourseIdAndType(Long courseId, Task.TaskType type);

    /**
     * 根据试卷ID查找任务（用于判断试卷是否已发布）
     */
    List<Task> findByQuizId(Long quizId);

    /**
     * 根据试卷ID和发布状态查找任务
     */
    List<Task> findByQuizIdAndIsPublished(Long quizId, Boolean isPublished);

    /**
     * 查找已发布且有截止日期的任务
     */
    List<Task> findByIsPublishedTrueAndDueDateIsNotNull();

    /**
     * 查找已发布且有开始日期的任务
     */
    List<Task> findByIsPublishedTrueAndStartDateIsNotNull();
}
