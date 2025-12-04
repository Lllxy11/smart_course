package com.example.smartlearn.controller.notification;

import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 通知控制器测试类
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
     * 测试1: 获取学生的通知列表
     */
    @Test
    void testGetStudentNotifications() throws Exception {
        // 创建3条通知
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_DUE_SOON, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_STARTED, 
                Notification.NotificationStatus.READ);

        mockMvc.perform(get("/api/notifications/student/{studentId}", testStudent.getStudentId())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.notifications").isArray())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.currentPage").value(0));
    }

    /**
     * 测试2: 获取教师的通知列表
     */
    @Test
    void testGetTeacherNotifications() throws Exception {
        // 创建2条通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.READ);

        mockMvc.perform(get("/api/notifications/teacher/{teacherId}", testTeacher.getTeacherId())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    /**
     * 测试3: 获取未读通知（学生）
     */
    @Test
    void testGetUnreadStudentNotifications() throws Exception {
        // 创建2条未读通知和1条已读通知
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_DUE_SOON, 
                Notification.NotificationStatus.UNREAD);
        createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_STARTED, 
                Notification.NotificationStatus.READ);

        mockMvc.perform(get("/api/notifications/student/{studentId}/unread", testStudent.getStudentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.notifications").isArray())
                .andExpect(jsonPath("$.count").value(2));
    }

    /**
     * 测试4: 获取未读通知（教师）
     */
    @Test
    void testGetUnreadTeacherNotifications() throws Exception {
        // 创建1条未读通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);

        mockMvc.perform(get("/api/notifications/teacher/{teacherId}/unread", testTeacher.getTeacherId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(1));
    }

    /**
     * 测试5: 统计未读通知数量（学生）
     */
    @Test
    void testGetUnreadCountByStudent() throws Exception {
        // 创建3条未读通知
        for (int i = 0; i < 3; i++) {
            createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                    Notification.NotificationStatus.UNREAD);
        }

        mockMvc.perform(get("/api/notifications/student/{studentId}/unread-count", testStudent.getStudentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(3));
    }

    /**
     * 测试6: 统计未读通知数量（教师）
     */
    @Test
    void testGetUnreadCountByTeacher() throws Exception {
        // 创建2条未读通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);

        mockMvc.perform(get("/api/notifications/teacher/{teacherId}/unread-count", testTeacher.getTeacherId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.count").value(2));
    }

    /**
     * 测试7: 标记通知为已读
     */
    @Test
    void testMarkAsRead() throws Exception {
        Notification notification = createNotification(testStudent, null, testTask, 
                Notification.NotificationType.TASK_REMINDER, Notification.NotificationStatus.UNREAD);

        mockMvc.perform(put("/api/notifications/{notificationId}/read", notification.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("通知已标记为已读"));

        // 验证通知状态已更新
        Notification updated = notificationRepository.findById(notification.getId()).orElse(null);
        assert updated != null;
        assertEquals(Notification.NotificationStatus.READ, updated.getStatus());
    }

    /**
     * 测试8: 批量标记为已读（学生）
     */
    @Test
    void testMarkAllAsRead_Student() throws Exception {
        // 创建3条未读通知
        for (int i = 0; i < 3; i++) {
            createNotification(testStudent, null, testTask, Notification.NotificationType.TASK_REMINDER, 
                    Notification.NotificationStatus.UNREAD);
        }

        mockMvc.perform(put("/api/notifications/mark-all-read")
                        .param("studentId", String.valueOf(testStudent.getStudentId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("所有通知已标记为已读"));

        // 验证所有通知都已标记为已读
        mockMvc.perform(get("/api/notifications/student/{studentId}/unread-count", testStudent.getStudentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));
    }

    /**
     * 测试9: 批量标记为已读（教师）
     */
    @Test
    void testMarkAllAsRead_Teacher() throws Exception {
        // 创建2条未读通知
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);
        createNotification(null, testTeacher, testTask, Notification.NotificationType.SYSTEM_MESSAGE, 
                Notification.NotificationStatus.UNREAD);

        mockMvc.perform(put("/api/notifications/mark-all-read")
                        .param("teacherId", String.valueOf(testTeacher.getTeacherId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 验证所有通知都已标记为已读
        mockMvc.perform(get("/api/notifications/teacher/{teacherId}/unread-count", testTeacher.getTeacherId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));
    }

    /**
     * 测试10: 删除通知
     */
    @Test
    void testDeleteNotification() throws Exception {
        Notification notification = createNotification(testStudent, null, testTask, 
                Notification.NotificationType.TASK_REMINDER, Notification.NotificationStatus.UNREAD);

        mockMvc.perform(delete("/api/notifications/{notificationId}", notification.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("通知已删除"));

        // 验证通知状态已更新为DELETED
        Notification deleted = notificationRepository.findById(notification.getId()).orElse(null);
        assert deleted != null;
        assertEquals(Notification.NotificationStatus.DELETED, deleted.getStatus());
    }

    /**
     * 测试11: 空通知列表
     */
    @Test
    void testGetStudentNotifications_Empty() throws Exception {
        mockMvc.perform(get("/api/notifications/student/{studentId}", testStudent.getStudentId())
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.notifications").isEmpty());
    }
}

