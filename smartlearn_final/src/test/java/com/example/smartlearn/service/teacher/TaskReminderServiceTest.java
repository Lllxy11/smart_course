package com.example.smartlearn.service.teacher;

import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.NotificationRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.repository.TaskReminderConfigRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.Task_ResourceRepository;
import com.example.smartlearn.repository.TaskKnowledgePointRepository;
import com.example.smartlearn.repository.TaskReminderConfigRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 任务提醒服务测试类
 * 测试任务提醒配置和提醒发送功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskReminderServiceTest {

    @Autowired
    private TaskReminderService taskReminderService;

    @Autowired
    private TaskReminderConfigRepository taskReminderConfigRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private TaskStudentRepository taskStudentRepository;

    @Autowired
    private TaskKnowledgePointRepository taskKnowledgePointRepository;

    @Autowired
    private Task_ResourceRepository taskResourceRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private Task testTask;
    private Student testStudent1;
    private Student testStudent2;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        notificationRepository.deleteAllInBatch();
        taskReminderConfigRepository.deleteAllInBatch();
        taskStudentRepository.deleteAllInBatch();
        taskKnowledgePointRepository.deleteAllInBatch();
        taskResourceRepository.deleteAllInBatch();
        studentCourseRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        studentRepository.deleteAllInBatch();
        courseRepository.deleteAllInBatch();
        teacherRepository.deleteAllInBatch();

        // 创建测试教师
        testTeacher = new Teacher();
        testTeacher.setName("测试教师");
        testTeacher = teacherRepository.save(testTeacher);

        // 创建测试课程
        testCourse = new Course();
        testCourse.setName("测试课程");
        testCourse.setTeacherId(testTeacher.getTeacherId());
        testCourse = courseRepository.save(testCourse);

        // 创建测试任务
        testTask = new Task();
        testTask.setCourse(testCourse);
        testTask.setTitle("测试任务");
        testTask.setDescription("测试描述");
        testTask.setType(Task.TaskType.HOMEWORK);
        testTask.setStartDate(LocalDateTime.now().plusDays(1));
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);

        // 创建测试学生
        testStudent1 = new Student();
        testStudent1.setStudentId(1L);
        testStudent1.setStudentName("学生1");
        testStudent1 = studentRepository.save(testStudent1);

        testStudent2 = new Student();
        testStudent2.setStudentId(2L);
        testStudent2.setStudentName("学生2");
        testStudent2 = studentRepository.save(testStudent2);

        // 创建学生选课关系
        StudentCourse sc1 = new StudentCourse();
        sc1.setStudent(testStudent1);
        sc1.setCourse(testCourse);
        sc1.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc1);

        StudentCourse sc2 = new StudentCourse();
        sc2.setStudent(testStudent2);
        sc2.setCourse(testCourse);
        sc2.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc2);
    }

    /**
     * 测试1: 创建任务提醒配置
     */
    @Test
    void testSaveReminderConfig_Create() {
        List<Integer> reminderDays = Arrays.asList(1, 3, 7);

        TaskReminderConfig config = taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays,
                true,
                true
        );

        assertNotNull(config);
        assertNotNull(config.getId());
        assertEquals(testTask.getId(), config.getTask().getId());
        assertEquals(true, config.getEnableStartReminder());
        assertEquals(true, config.getEnableDueReminder());
    }

    /**
     * 测试2: 更新任务提醒配置
     */
    @Test
    void testSaveReminderConfig_Update() {
        // 先创建配置
        List<Integer> reminderDays1 = Arrays.asList(1, 3);
        TaskReminderConfig config1 = taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays1,
                false,
                true
        );

        // 更新配置
        List<Integer> reminderDays2 = Arrays.asList(1, 3, 7, 14);
        TaskReminderConfig config2 = taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays2,
                true,
                true
        );

        assertNotNull(config2);
        assertEquals(config1.getId(), config2.getId()); // 应该是同一个配置
        assertEquals(true, config2.getEnableStartReminder());
    }

    /**
     * 测试3: 获取任务提醒配置
     */
    @Test
    void testGetReminderConfig() {
        List<Integer> reminderDays = Arrays.asList(1, 3, 7);
        taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays,
                true,
                true
        );

        Optional<TaskReminderConfig> config = taskReminderService.getReminderConfig(testTask.getId());

        assertTrue(config.isPresent());
        assertEquals(testTask.getId(), config.get().getTask().getId());
    }

    /**
     * 测试4: 获取不存在的提醒配置
     */
    @Test
    void testGetReminderConfig_NotFound() {
        Optional<TaskReminderConfig> config = taskReminderService.getReminderConfig(99999L);

        assertFalse(config.isPresent());
    }

    /**
     * 测试5: 检查并发送到期提醒
     */
    @Test
    void testCheckAndSendDueReminders() {
        // 创建提醒配置
        List<Integer> reminderDays = Arrays.asList(7); // 提前7天提醒
        taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays,
                false,
                true
        );

        // 设置任务的截止日期为7天后
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        taskRepository.save(testTask);

        // 执行提醒检查
        taskReminderService.checkAndSendDueReminders();

        // 验证是否发送了通知
        List<Notification> notifications = notificationRepository.findByTaskId(testTask.getId());
        assertFalse(notifications.isEmpty(), "应该发送了提醒通知");
        
        // 验证通知内容
        Notification notification = notifications.get(0);
        assertEquals(Notification.NotificationType.TASK_DUE_SOON, notification.getType());
        assertEquals(Notification.NotificationStatus.UNREAD, notification.getStatus());
        assertTrue(notification.getContent().contains("7天后"));
    }

    /**
     * 测试6: 检查并发送开始提醒
     */
    @Test
    void testCheckAndSendStartReminders() {
        // 创建提醒配置
        taskReminderService.saveReminderConfig(
                testTask.getId(),
                new ArrayList<>(),
                true, // 启用开始提醒
                false
        );

        // 设置任务的开始日期为当前时间（已开始）
        testTask.setStartDate(LocalDateTime.now().minusMinutes(30));
        taskRepository.save(testTask);

        // 执行提醒检查
        taskReminderService.checkAndSendStartReminders();

        // 验证是否发送了通知
        List<Notification> notifications = notificationRepository.findByTaskId(testTask.getId());
        assertFalse(notifications.isEmpty(), "应该发送了开始提醒通知");
        
        // 验证通知内容
        Notification notification = notifications.get(0);
        assertEquals(Notification.NotificationType.TASK_STARTED, notification.getType());
        assertEquals(Notification.NotificationStatus.UNREAD, notification.getStatus());
        assertTrue(notification.getContent().contains("已开始"));
    }

    /**
     * 测试7: 未启用提醒时不发送通知
     */
    @Test
    void testCheckAndSendDueReminders_Disabled() {
        // 创建提醒配置但禁用到期提醒
        List<Integer> reminderDays = Arrays.asList(7);
        taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays,
                false,
                false // 禁用到期提醒
        );

        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        taskRepository.save(testTask);

        // 执行提醒检查
        taskReminderService.checkAndSendDueReminders();

        // 验证没有发送通知
        List<Notification> notifications = notificationRepository.findByTaskId(testTask.getId());
        assertTrue(notifications.isEmpty(), "禁用提醒时不应该发送通知");
    }

    /**
     * 测试8: 未发布的任务不发送提醒
     */
    @Test
    void testCheckAndSendDueReminders_UnpublishedTask() {
        // 创建未发布的任务
        Task unpublishedTask = new Task();
        unpublishedTask.setCourse(testCourse);
        unpublishedTask.setTitle("未发布任务");
        unpublishedTask.setType(Task.TaskType.HOMEWORK);
        unpublishedTask.setDueDate(LocalDateTime.now().plusDays(7));
        unpublishedTask.setIsPublished(false);
        unpublishedTask = taskRepository.save(unpublishedTask);

        // 创建提醒配置
        List<Integer> reminderDays = Arrays.asList(7);
        taskReminderService.saveReminderConfig(
                unpublishedTask.getId(),
                reminderDays,
                false,
                true
        );

        // 执行提醒检查
        taskReminderService.checkAndSendDueReminders();

        // 验证没有发送通知
        List<Notification> notifications = notificationRepository.findByTaskId(unpublishedTask.getId());
        assertTrue(notifications.isEmpty(), "未发布的任务不应该发送提醒");
    }

    /**
     * 测试9: 多个提醒天数配置
     */
    @Test
    void testCheckAndSendDueReminders_MultipleReminderDays() {
        // 创建提醒配置，设置多个提醒天数
        List<Integer> reminderDays = Arrays.asList(1, 3, 7);
        taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays,
                false,
                true
        );

        // 设置任务的截止日期为7天后
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        taskRepository.save(testTask);

        // 执行提醒检查
        taskReminderService.checkAndSendDueReminders();

        // 验证发送了通知（至少一个）
        List<Notification> notifications = notificationRepository.findByTaskId(testTask.getId());
        assertFalse(notifications.isEmpty(), "应该发送了提醒通知");
    }

    /**
     * 测试10: 提醒发送给所有选课学生
     */
    @Test
    void testCheckAndSendDueReminders_SendToAllStudents() {
        // 创建提醒配置
        List<Integer> reminderDays = Arrays.asList(7);
        taskReminderService.saveReminderConfig(
                testTask.getId(),
                reminderDays,
                false,
                true
        );

        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        taskRepository.save(testTask);

        // 执行提醒检查
        taskReminderService.checkAndSendDueReminders();

        // 验证通知发送给了所有学生
        List<Notification> notifications = notificationRepository.findByTaskId(testTask.getId());
        assertEquals(2, notifications.size(), "应该给每个学生发送一条通知");
        
        // 验证每个学生都收到了通知
        List<Long> studentIds = notifications.stream()
                .map(n -> n.getStudent().getStudentId())
                .toList();
        assertTrue(studentIds.contains(testStudent1.getStudentId()));
        assertTrue(studentIds.contains(testStudent2.getStudentId()));
    }
}

