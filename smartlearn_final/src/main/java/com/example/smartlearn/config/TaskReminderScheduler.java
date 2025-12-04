package com.example.smartlearn.config;

import com.example.smartlearn.service.teacher.TaskReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 任务提醒定时调度器
 * 定时检查任务并发送提醒通知
 */
@Component
public class TaskReminderScheduler {

    private static final Logger logger = LoggerFactory.getLogger(TaskReminderScheduler.class);

    @Autowired
    private TaskReminderService taskReminderService;

    /**
     * 每小时检查一次任务到期提醒
     * cron表达式: 秒 分 时 日 月 周
     * 0 0 * * * ? 表示每小时的第0分0秒执行
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void checkDueReminders() {
        try {
            logger.debug("执行定时任务：检查任务到期提醒");
            taskReminderService.checkAndSendDueReminders();
        } catch (Exception e) {
            logger.error("检查任务到期提醒时发生错误", e);
        }
    }

    /**
     * 每小时检查一次任务开始提醒
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void checkStartReminders() {
        try {
            logger.debug("执行定时任务：检查任务开始提醒");
            taskReminderService.checkAndSendStartReminders();
        } catch (Exception e) {
            logger.error("检查任务开始提醒时发生错误", e);
        }
    }
}

