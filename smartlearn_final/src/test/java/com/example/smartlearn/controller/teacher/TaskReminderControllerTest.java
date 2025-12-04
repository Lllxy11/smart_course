package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.TaskReminderConfigRequest;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 任务提醒配置控制器测试类
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskReminderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private TaskReminderConfigRepository taskReminderConfigRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private Task testTask;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        taskReminderConfigRepository.deleteAll();
        taskRepository.deleteAll();
        studentCourseRepository.deleteAll();
        questionRepository.deleteAll();
        courseRepository.deleteAll();
        teacherRepository.deleteAll();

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
        testTask.setType(Task.TaskType.HOMEWORK);
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);
    }

    /**
     * 测试1: 创建任务提醒配置
     */
    @Test
    void testSaveReminderConfig() throws Exception {
        TaskReminderConfigRequest request = new TaskReminderConfigRequest();
        request.setTaskId(testTask.getId());
        request.setReminderDays(Arrays.asList(1, 3, 7));
        request.setEnableStartReminder(true);
        request.setEnableDueReminder(true);

        mockMvc.perform(post("/api/teacher/task-reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("提醒配置已保存"))
                .andExpect(jsonPath("$.configId").exists());
    }

    /**
     * 测试2: 获取任务提醒配置
     */
    @Test
    void testGetReminderConfig() throws Exception {
        // 先创建配置
        TaskReminderConfigRequest request = new TaskReminderConfigRequest();
        request.setTaskId(testTask.getId());
        request.setReminderDays(Arrays.asList(1, 3, 7));
        request.setEnableStartReminder(true);
        request.setEnableDueReminder(true);

        mockMvc.perform(post("/api/teacher/task-reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        // 获取配置
        mockMvc.perform(get("/api/teacher/task-reminders/task/{taskId}", testTask.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.config").exists())
                .andExpect(jsonPath("$.config.task.id").value(testTask.getId()));
    }

    /**
     * 测试3: 获取不存在的提醒配置
     */
    @Test
    void testGetReminderConfig_NotFound() throws Exception {
        mockMvc.perform(get("/api/teacher/task-reminders/task/{taskId}", 99999L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("未找到提醒配置"));
    }

    /**
     * 测试4: 更新任务提醒配置
     */
    @Test
    void testUpdateReminderConfig() throws Exception {
        // 先创建配置
        TaskReminderConfigRequest request1 = new TaskReminderConfigRequest();
        request1.setTaskId(testTask.getId());
        request1.setReminderDays(Arrays.asList(1, 3));
        request1.setEnableStartReminder(false);
        request1.setEnableDueReminder(true);

        mockMvc.perform(post("/api/teacher/task-reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isOk());

        // 更新配置
        TaskReminderConfigRequest request2 = new TaskReminderConfigRequest();
        request2.setTaskId(testTask.getId());
        request2.setReminderDays(Arrays.asList(1, 3, 7, 14));
        request2.setEnableStartReminder(true);
        request2.setEnableDueReminder(true);

        mockMvc.perform(post("/api/teacher/task-reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 验证更新
        mockMvc.perform(get("/api/teacher/task-reminders/task/{taskId}", testTask.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.config.enableStartReminder").value(true));
    }
}

