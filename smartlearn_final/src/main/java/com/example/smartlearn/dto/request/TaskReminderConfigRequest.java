package com.example.smartlearn.dto.request;

import java.util.List;

/**
 * 任务提醒配置请求DTO
 */
public class TaskReminderConfigRequest {
    private Long taskId;
    private List<Integer> reminderDays; // 提醒天数列表，如 [1, 3, 7] 表示提前1天、3天、7天提醒
    private Boolean enableStartReminder; // 是否启用开始提醒
    private Boolean enableDueReminder; // 是否启用到期提醒

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public List<Integer> getReminderDays() {
        return reminderDays;
    }

    public void setReminderDays(List<Integer> reminderDays) {
        this.reminderDays = reminderDays;
    }

    public Boolean getEnableStartReminder() {
        return enableStartReminder;
    }

    public void setEnableStartReminder(Boolean enableStartReminder) {
        this.enableStartReminder = enableStartReminder;
    }

    public Boolean getEnableDueReminder() {
        return enableDueReminder;
    }

    public void setEnableDueReminder(Boolean enableDueReminder) {
        this.enableDueReminder = enableDueReminder;
    }
}

