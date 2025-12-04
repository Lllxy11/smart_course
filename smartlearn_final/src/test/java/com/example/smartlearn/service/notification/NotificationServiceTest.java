package com.example.smartlearn.service.notification;

import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 通知服务测试类
 * 测试通知的查询、标记已读等功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationServiceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Student testStudent;
    private Teacher testTeacher;
    private Task testTask;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        notificationRepository.deleteAll();
        taskRepository.deleteAll();
        questionRepository.deleteAll();
        studentRepository.deleteAll();
        teacherRepository.deleteAll();
        courseRepository.deleteAll();

        // 创建测试学生
        testStudent = new Student();
        testStudent.setStudentId(1L);
        testStudent.setStudentName("测试学生");
        testStudent = studentRepository.save(testStudent);

        // 创建测试教师
        testTeacher = new Teacher();
        testTeacher.setName("测试教师");
        testTeacher = teacherRepository.save(testTeacher);

        // 创建测试课程
        Course testCourse = new Course();
        testCourse.setName("测试课程");
        testCourse.setTeacherId(testTeacher.getTeacherId());
        testCourse = courseRepository.save(testCourse);

        // 创建测试任务
        testTask = new Task();
        testTask.setCourse(testCourse);
        testTask.setTitle("测试任务");
        testTask.setType(Task.TaskType.HOMEWORK);
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);
    }

    /**
     * 创建测试通知的辅助方法
     */
    private Notification createNotification(Student student, Teacher teacher, Task task, 
                                           Notification.NotificationType type, 
                                           Notification.NotificationStatus status) {
        Notification notification = new Notification();
        notification.setStudent(student);
        notification.setTeacher(teacher);
        notification.setTask(task);
        notification.setTitle("测试通知标题");
        notification.setContent("测试通知内容");
        notification.setType(type);
        notification.setStatus(status);
        return notificationRepository.save(notification);
    }

    /**
     * 测试1: 获取学生的通知列表（分页）
     */
    @Test
    void testGetStudentNotifications() {
        // 创建3条通知
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_DUE_SOON, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_STARTED, 
                Notification.NotificationStatus.READ);

        Page<Notification> notifications = notificationService.getStudentNotifications(
                testStudent.getStudentId(), PageRequest.of(0, 10));

        assertNotNull(notifications);
        assertEquals(3, notifications.getTotalElements());
        assertEquals(3, notifications.getContent().size());
    }

    /**
     * 测试2: 获取教师的通知列表（分页）
     */
    @Test
    void testGetTeacherNotifications() {
        // 创建2条通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.READ);

        Page<Notification> notifications = notificationService.getTeacherNotifications(
                testTeacher.getTeacherId(), PageRequest.of(0, 10));

        assertNotNull(notifications);
        assertEquals(2, notifications.getTotalElements());
    }

    /**
     * 测试3: 获取学生的未读通知
     */
    @Test
    void testGetUnreadStudentNotifications() {
        // 创建2条未读通知和1条已读通知
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_DUE_SOON, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_STARTED, 
                Notification.NotificationStatus.READ);

        List<Notification> unreadNotifications = notificationService.getUnreadStudentNotifications(
                testStudent.getStudentId());

        assertEquals(2, unreadNotifications.size());
        unreadNotifications.forEach(n -> 
                assertEquals(Notification.NotificationStatus.UNREAD, n.getStatus()));
    }

    /**
     * 测试4: 获取教师的未读通知
     */
    @Test
    void testGetUnreadTeacherNotifications() {
        // 创建1条未读通知和1条已读通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.READ);

        List<Notification> unreadNotifications = notificationService.getUnreadTeacherNotifications(
                testTeacher.getTeacherId());

        assertEquals(1, unreadNotifications.size());
        assertEquals(Notification.NotificationStatus.UNREAD, unreadNotifications.get(0).getStatus());
    }

    /**
     * 测试5: 统计未读通知数量（学生）
     */
    @Test
    void testCountUnreadByStudentId() {
        // 创建3条未读通知和2条已读通知
        for (int i = 0; i < 3; i++) {
            createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                    Notification.NotificationStatus.UNREAD);
        }
        for (int i = 0; i < 2; i++) {
            createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                    Notification.NotificationStatus.READ);
        }

        Long count = notificationService.countUnreadByStudentId(testStudent.getStudentId());

        assertEquals(3L, count);
    }

    /**
     * 测试6: 统计未读通知数量（教师）
     */
    @Test
    void testCountUnreadByTeacherId() {
        // 创建2条未读通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);

        Long count = notificationService.countUnreadByTeacherId(testTeacher.getTeacherId());

        assertEquals(2L, count);
    }

    /**
     * 测试7: 标记通知为已读
     */
    @Test
    void testMarkAsRead() {
        Notification notification = createNotification(testStudent, null, testTask, 
                Notification.NotificationType.TASK_REMINDER, Notification.NotificationStatus.UNREAD);

        notificationService.markAsRead(notification.getId());

        Notification updated = notificationRepository.findById(notification.getId()).orElse(null);
        assertNotNull(updated);
        assertEquals(Notification.NotificationStatus.READ, updated.getStatus());
        assertNotNull(updated.getReadAt());
    }

    /**
     * 测试8: 批量标记为已读（学生）
     */
    @Test
    void testMarkAllAsRead_Student() {
        // 创建3条未读通知
        for (int i = 0; i < 3; i++) {
            createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                    Notification.NotificationStatus.UNREAD);
        }

        notificationService.markAllAsRead(testStudent.getStudentId(), null);

        Long count = notificationService.countUnreadByStudentId(testStudent.getStudentId());
        assertEquals(0L, count);
    }

    /**
     * 测试9: 批量标记为已读（教师）
     */
    @Test
    void testMarkAllAsRead_Teacher() {
        // 创建2条未读通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);

        notificationService.markAllAsRead(null, testTeacher.getTeacherId());

        Long count = notificationService.countUnreadByTeacherId(testTeacher.getTeacherId());
        assertEquals(0L, count);
    }

    /**
     * 测试10: 删除通知
     */
    @Test
    void testDeleteNotification() {
        Notification notification = createNotification(testStudent, null, testTask, 
                Notification.NotificationType.TASK_REMINDER, Notification.NotificationStatus.UNREAD);

        notificationService.deleteNotification(notification.getId());

        Notification deleted = notificationRepository.findById(notification.getId()).orElse(null);
        assertNotNull(deleted);
        assertEquals(Notification.NotificationStatus.DELETED, deleted.getStatus());
    }

    /**
     * 测试11: 空通知列表
     */
    @Test
    void testGetStudentNotifications_Empty() {
        Page<Notification> notifications = notificationService.getStudentNotifications(
                testStudent.getStudentId(), PageRequest.of(0, 10));

        assertNotNull(notifications);
        assertEquals(0, notifications.getTotalElements());
        assertTrue(notifications.getContent().isEmpty());
    }

    /**
     * 测试12: 分页功能
     */
    @Test
    void testGetStudentNotifications_Pagination() {
        // 创建10条通知
        for (int i = 0; i < 10; i++) {
            createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                    Notification.NotificationStatus.UNREAD);
        }

        // 第一页，每页5条
        Page<Notification> page1 = notificationService.getStudentNotifications(
                testStudent.getStudentId(), PageRequest.of(0, 5));
        assertEquals(5, page1.getContent().size());
        assertEquals(10, page1.getTotalElements());
        assertEquals(2, page1.getTotalPages());

        // 第二页
        Page<Notification> page2 = notificationService.getStudentNotifications(
                testStudent.getStudentId(), PageRequest.of(1, 5));
        assertEquals(5, page2.getContent().size());
    }
}

