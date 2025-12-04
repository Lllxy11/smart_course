package com.example.smartlearn.repository;

import com.example.smartlearn.model.Task_Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface Task_ResourceRepository extends JpaRepository<Task_Resource, Long> {
    @Modifying
    @Transactional
    @Query("DELETE FROM Task_Resource tr WHERE tr.course.courseId=:courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);
    List<Task_Resource> findByTaskId(Long taskId);

    List<Task_Resource> findByCourseCourseId(Long courseId);
}
