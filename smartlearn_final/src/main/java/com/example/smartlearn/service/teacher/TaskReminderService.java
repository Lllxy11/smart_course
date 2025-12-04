package com.example.smartlearn.service.teacher;

import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 任务提醒服务
 * 负责管理任务提醒配置和发送提醒通知
 */
@Service
@Transactional
public class TaskReminderService {

    private static final Logger logger = LoggerFactory.getLogger(TaskReminderService.class);

    @Autowired
    private TaskReminderConfigRepository taskReminderConfigRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private TaskStudentRepository taskStudentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 创建或更新任务提醒配置
     */
    public TaskReminderConfig saveReminderConfig(Long taskId, List<Integer> reminderDays, 
                                                 Boolean enableStartReminder, Boolean enableDueReminder) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在: " + taskId));

        Optional<TaskReminderConfig> existing = taskReminderConfigRepository.findByTaskId(taskId);
        TaskReminderConfig config = existing.orElse(new TaskReminderConfig());
        
        config.setTask(task);
        try {
            config.setReminderDays(objectMapper.writeValueAsString(reminderDays));
        } catch (Exception e) {
            throw new RuntimeException("无法序列化提醒天数配置", e);
        }
        config.setEnableStartReminder(enableStartReminder != null ? enableStartReminder : false);
        config.setEnableDueReminder(enableDueReminder != null ? enableDueReminder : true);

        return taskReminderConfigRepository.save(config);
    }

    /**
     * 获取任务的提醒配置
     */
    @Transactional(readOnly = true)
    public Optional<TaskReminderConfig> getReminderConfig(Long taskId) {
        return taskReminderConfigRepository.findByTaskId(taskId);
    }

    /**
     * 检查并发送到期提醒
     */
    public void checkAndSendDueReminders() {
        logger.info("开始检查任务到期提醒");
        
        LocalDateTime now = LocalDateTime.now();
        List<TaskReminderConfig> configs = taskReminderConfigRepository.findAllEnabledDueReminders();
        
        int sentCount = 0;
        for (TaskReminderConfig config : configs) {
            Task task = config.getTask();
            if (task == null || !task.getIsPublished() || task.getDueDate() == null) {
                continue;
            }

            try {
                List<Integer> reminderDays = parseReminderDays(config.getReminderDays());
                for (Integer days : reminderDays) {
                    LocalDateTime reminderTime = task.getDueDate().minusDays(days);
                    // 检查是否到了提醒时间（允许1小时的时间窗口，包括等于现在或稍微未来的情况）
                    // 使用 plusMinutes(5) 允许5分钟的时间误差，避免因时间设置精度导致的遗漏
                    if (!reminderTime.isAfter(now.plusMinutes(5)) && reminderTime.isAfter(now.minusHours(1))) {
                        // 检查是否已经发送过这个提醒
                        if (!hasSentReminder(task.getId(), Notification.NotificationType.TASK_DUE_SOON, days)) {
                            sendDueReminder(task, days);
                            sentCount++;
                        }
                    }
                }
            } catch (Exception e) {
                logger.error("处理任务提醒配置失败: taskId={}", task.getId(), e);
            }
        }
        
        logger.info("任务到期提醒检查完成，发送了 {} 条提醒", sentCount);
    }

    /**
     * 检查并发送开始提醒
     */
    public void checkAndSendStartReminders() {
        logger.info("开始检查任务开始提醒");
        
        LocalDateTime now = LocalDateTime.now();
        List<TaskReminderConfig> configs = taskReminderConfigRepository.findAllEnabledStartReminders();
        
        int sentCount = 0;
        for (TaskReminderConfig config : configs) {
            Task task = config.getTask();
            if (task == null || !task.getIsPublished() || task.getStartDate() == null) {
                continue;
            }

            // 检查是否到了开始时间（允许1小时的时间窗口）
            if (task.getStartDate().isBefore(now) && task.getStartDate().isAfter(now.minusHours(1))) {
                // 检查是否已经发送过这个提醒
                if (!hasSentReminder(task.getId(), Notification.NotificationType.TASK_STARTED, 0)) {
                    sendStartReminder(task);
                    sentCount++;
                }
            }
        }
        
        logger.info("任务开始提醒检查完成，发送了 {} 条提醒", sentCount);
    }

    /**
     * 发送到期提醒
     * ✅ 优化：根据任务的 TaskStudent 关联精确控制通知接收者
     */
    private void sendDueReminder(Task task, Integer daysBefore) {
        // ✅ 获取目标学生（如果任务指定了班级/学生，只给这些学生发通知；否则给整个课程的所有学生发通知）
        List<Student> targetStudents = getTargetStudents(task);
        
        String title = String.format("任务即将到期提醒：%s", task.getTitle());
        String content = String.format("任务「%s」将在%d天后到期，请及时完成。", task.getTitle(), daysBefore);
        
        for (Student student : targetStudents) {
            Notification notification = new Notification();
            notification.setStudent(student);
            notification.setTask(task);
            notification.setTitle(title);
            notification.setContent(content);
            notification.setType(Notification.NotificationType.TASK_DUE_SOON);
            notification.setStatus(Notification.NotificationStatus.UNREAD);
            notificationRepository.save(notification);
        }
        
        logger.info("已发送任务到期提醒: taskId={}, daysBefore={}, targetStudents={}", 
                task.getId(), daysBefore, targetStudents.size());
    }

    /**
     * 发送开始提醒
     * ✅ 优化：根据任务的 TaskStudent 关联精确控制通知接收者
     * ✅ 改为 public，允许其他服务调用
     */
    public void sendStartReminder(Task task) {
        // ✅ 获取目标学生（如果任务指定了班级/学生，只给这些学生发通知；否则给整个课程的所有学生发通知）
        List<Student> targetStudents = getTargetStudents(task);
        logger.info("准备发送任务开始通知: taskId={}, 目标学生数量={}", task.getId(), targetStudents.size());
        
        if (targetStudents.isEmpty()) {
            logger.warn("⚠️ 没有目标学生，无法发送通知: taskId={}", task.getId());
            return;
        }
        
        String title = String.format("任务已开始：%s", task.getTitle());
        String content = String.format("任务「%s」已开始，请及时完成。", task.getTitle());
        
        int successCount = 0;
        for (Student student : targetStudents) {
            try {
                Notification notification = new Notification();
                notification.setStudent(student);
                notification.setTask(task);
                notification.setTitle(title);
                notification.setContent(content);
                notification.setType(Notification.NotificationType.TASK_STARTED);
                notification.setStatus(Notification.NotificationStatus.UNREAD);
                notificationRepository.save(notification);
                successCount++;
                logger.debug("已为学生创建通知: studentId={}, studentName={}, notificationId={}", 
                        student.getStudentId(), student.getStudentName(), notification.getId());
            } catch (Exception e) {
                logger.error("为学生创建通知失败: studentId={}, studentName={}", 
                        student.getStudentId(), student.getStudentName(), e);
            }
        }
        
        logger.info("✅ 已发送任务开始提醒: taskId={}, 目标学生数={}, 成功发送数={}", 
                task.getId(), targetStudents.size(), successCount);
    }

    /**
     * 检查是否已经发送过提醒
     */
    private boolean hasSentReminder(Long taskId, Notification.NotificationType type, Integer daysBefore) {
        List<Notification> notifications = notificationRepository.findByTaskId(taskId);
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        
        return notifications.stream()
                .anyMatch(n -> n.getType() == type 
                        && n.getCreatedAt().isAfter(oneHourAgo)
                        && (daysBefore == 0 || n.getContent().contains(daysBefore + "天后")));
    }

    /**
     * 获取目标学生列表
     * ✅ 优化：检查任务的 TaskStudent 关联，精确控制通知接收者
     * 与 ExamMonitoringService.getTargetStudents() 保持一致
     * 
     * @param task 任务对象
     * @return 目标学生列表
     */
    private List<Student> getTargetStudents(Task task) {
        Long courseId = task.getCourse().getCourseId();
        logger.debug("getTargetStudents - taskId: {}, courseId: {}", task.getId(), courseId);
        
        // 检查是否有指定的学生（通过 TaskStudent 关联）
        List<TaskStudent> taskStudents = taskStudentRepository.findByTaskId(task.getId());
        logger.debug("查询TaskStudent - taskId: {}, 数量: {}", task.getId(), 
                taskStudents != null ? taskStudents.size() : 0);
        
        if (taskStudents != null && !taskStudents.isEmpty()) {
            // ✅ 如果任务指定了班级/学生，只返回这些学生
            List<Student> students = taskStudents.stream()
                    .map(TaskStudent::getStudent)
                    .filter(student -> student != null)
                    .collect(Collectors.toList());
            logger.info("任务指定了目标学生 - taskId: {}, 数量: {}", task.getId(), students.size());
            return students;
        } else {
            // ✅ 如果任务没有指定学生，返回整个课程的所有选课学生
            logger.debug("任务未指定学生，返回课程所有学生 - courseId: {}", courseId);
            
            // 使用JOIN FETCH预加载Student，避免懒加载问题
            List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseIdWithStudent(courseId);
            logger.debug("查询到StudentCourse - courseId: {}, 数量: {}", courseId, studentCourses.size());
            
            List<Student> students = new ArrayList<>();
            for (StudentCourse sc : studentCourses) {
                try {
                    Student student = sc.getStudent();
                    if (student != null) {
                        students.add(student);
                    } else {
                        logger.warn("StudentCourse.id: {} 的Student为null", sc.getId());
                    }
                } catch (Exception e) {
                    logger.error("提取学生时出错 - StudentCourse.id: {}", sc.getId(), e);
                }
            }
            
            logger.info("返回课程所有学生 - courseId: {}, 数量: {}", courseId, students.size());
            return students;
        }
    }

    /**
     * 解析提醒天数配置
     */
    private List<Integer> parseReminderDays(String reminderDaysJson) {
        try {
            if (reminderDaysJson == null || reminderDaysJson.trim().isEmpty()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(reminderDaysJson, new TypeReference<List<Integer>>() {});
        } catch (Exception e) {
            logger.error("解析提醒天数配置失败: {}", reminderDaysJson, e);
            return new ArrayList<>();
        }
    }
}

