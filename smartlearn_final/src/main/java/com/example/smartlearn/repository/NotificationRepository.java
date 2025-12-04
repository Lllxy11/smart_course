package com.example.smartlearn.repository;

import com.example.smartlearn.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 通知数据访问接口
 */
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * 根据学生ID查询通知（分页）
     */
    Page<Notification> findByStudentStudentIdOrderByCreatedAtDesc(Long studentId, Pageable pageable);

    /**
     * 根据教师ID查询通知（分页）
     */
    Page<Notification> findByTeacherTeacherIdOrderByCreatedAtDesc(Long teacherId, Pageable pageable);

    /**
     * 根据学生ID和状态查询通知
     */
    List<Notification> findByStudentStudentIdAndStatusOrderByCreatedAtDesc(Long studentId, Notification.NotificationStatus status);

    /**
     * 根据教师ID和状态查询通知
     */
    List<Notification> findByTeacherTeacherIdAndStatusOrderByCreatedAtDesc(Long teacherId, Notification.NotificationStatus status);

    /**
     * 统计未读通知数量（学生）
     */
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.student.studentId = :studentId AND n.status = 'UNREAD'")
    Long countUnreadByStudentId(@Param("studentId") Long studentId);

    /**
     * 统计未读通知数量（教师）
     */
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.teacher.teacherId = :teacherId AND n.status = 'UNREAD'")
    Long countUnreadByTeacherId(@Param("teacherId") Long teacherId);

    /**
     * 根据任务ID查询通知
     */
    List<Notification> findByTaskId(Long taskId);

    /**
     * 根据任务ID删除通知
     */
    void deleteByTaskId(Long taskId);
}

