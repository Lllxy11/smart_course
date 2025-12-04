package com.example.smartlearn.repository;

import com.example.smartlearn.model.TaskReminderConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * 任务提醒配置数据访问接口
 */
public interface TaskReminderConfigRepository extends JpaRepository<TaskReminderConfig, Long> {

    /**
     * 根据任务ID查询提醒配置
     */
    Optional<TaskReminderConfig> findByTaskId(Long taskId);

    /**
     * 查询所有启用了到期提醒的配置
     */
    @Query("SELECT trc FROM TaskReminderConfig trc WHERE trc.enableDueReminder = true")
    List<TaskReminderConfig> findAllEnabledDueReminders();

    /**
     * 查询所有启用了开始提醒的配置
     */
    @Query("SELECT trc FROM TaskReminderConfig trc WHERE trc.enableStartReminder = true")
    List<TaskReminderConfig> findAllEnabledStartReminders();

    /**
     * 根据任务ID列表查询提醒配置
     */
    List<TaskReminderConfig> findByTaskIdIn(List<Long> taskIds);

    /**
     * 根据任务ID删除提醒配置
     */
    void deleteByTaskId(Long taskId);
}

