package com.example.smartlearn.repository;

import com.example.smartlearn.model.TaskStudent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskStudentRepository extends JpaRepository<TaskStudent, Long> {
    
    /**
     * 根据任务ID查找所有关联的学生
     */
    List<TaskStudent> findByTaskId(Long taskId);
    
    /**
     * 根据学生ID查找所有关联的任务
     */
    List<TaskStudent> findByStudentStudentId(Long studentId);
    
    /**
     * 检查任务和学生是否已关联
     */
    boolean existsByTaskIdAndStudentStudentId(Long taskId, Long studentId);
    
    /**
     * 删除任务的所有学生关联
     */
    void deleteByTaskId(Long taskId);
}

