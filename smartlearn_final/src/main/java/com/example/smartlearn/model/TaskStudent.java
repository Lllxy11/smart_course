package com.example.smartlearn.model;

import jakarta.persistence.*;
import lombok.Data;

/**
 * 任务-学生关联表
 * 用于指定哪些学生可以看到某个任务（用于指定学生发布考试）
 */
@Entity
@Data
@Table(name = "task_student", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"task_id", "student_id"})
})
public class TaskStudent {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
}

