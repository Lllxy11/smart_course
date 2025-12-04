package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.TaskRequest;
import com.example.smartlearn.dto.response.TaskResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.NotificationRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskKnowledgePointRepository;
import com.example.smartlearn.repository.TaskReminderConfigRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import com.example.smartlearn.repository.Task_ResourceRepository;
import com.example.smartlearn.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 任务创建服务测试类
 * 测试创建作业、测验、报告等不同类型的任务
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskServiceCreateTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private TaskStudentRepository taskStudentRepository;

    @Autowired
    private TaskKnowledgePointRepository taskKnowledgePointRepository;

    @Autowired
    private Task_ResourceRepository taskResourceRepository;

    @Autowired
    private TaskReminderConfigRepository taskReminderConfigRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        notificationRepository.deleteAllInBatch();
        submissionRepository.deleteAllInBatch();
        taskStudentRepository.deleteAllInBatch();
        taskKnowledgePointRepository.deleteAllInBatch();
        taskResourceRepository.deleteAllInBatch();
        taskReminderConfigRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        studentCourseRepository.deleteAllInBatch();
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

        // 创建测试试卷
        testQuiz = new Quiz();
        testQuiz.setTitle("测试试卷");
        testQuiz.setCreator(testTeacher);
        testQuiz.setCourse(testCourse);
        testQuiz.setTotalPoints(100);
        testQuiz = quizRepository.save(testQuiz);
    }

    /**
     * 测试1: 创建作业任务 - 成功
     */
    @Test
    void testCreateTask_Homework_Success() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("作业任务");
        request.setDescription("完成第一章作业");
        request.setType("HOMEWORK");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("作业任务", response.getTitle());
        assertEquals("完成第一章作业", response.getDescription());
        assertEquals("HOMEWORK", response.getType());
        assertEquals(testCourse.getCourseId(), response.getCourseId());
        assertFalse(response.getIsPublished()); // 默认未发布
    }

    /**
     * 测试2: 创建测验任务 - 成功（带试卷）
     */
    @Test
    void testCreateTask_Quiz_Success() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测验任务");
        request.setDescription("第一章测验");
        request.setType("QUIZ");
        request.setQuizId(testQuiz.getId());
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("测验任务", response.getTitle());
        assertEquals("QUIZ", response.getType());
        assertEquals(testQuiz.getId(), response.getQuizId());
        assertNotNull(response.getQuizDetail()); // 应该包含试卷详情
    }

    /**
     * 测试3: 创建报告任务 - 成功
     */
    @Test
    void testCreateTask_Report_Success() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("报告任务");
        request.setDescription("提交实验报告");
        request.setType("REPORT");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(14));

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("报告任务", response.getTitle());
        assertEquals("REPORT", response.getType());
        assertNull(response.getQuizId()); // 报告任务没有试卷
    }

    /**
     * 测试4: 创建任务 - 课程不存在
     */
    @Test
    void testCreateTask_CourseNotFound() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(99999L);
        request.setTitle("测试任务");
        request.setType("HOMEWORK");

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            taskService.createTask(request);
        });

        assertTrue(exception.getMessage().contains("课程不存在"));
    }

    /**
     * 测试5: 创建任务 - 开始时间晚于截止时间
     */
    @Test
    void testCreateTask_InvalidTimeRange() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setType("HOMEWORK");
        request.setStartDate(LocalDateTime.now().plusDays(7));
        request.setDueDate(LocalDateTime.now().plusDays(1)); // 截止时间早于开始时间

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.createTask(request);
        });

        assertEquals("任务开始时间不能晚于截止时间", exception.getMessage());
    }

    /**
     * 测试6: 创建测验任务 - 试卷不存在
     */
    @Test
    void testCreateTask_Quiz_QuizNotFound() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测验任务");
        request.setType("QUIZ");
        request.setQuizId(99999L);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            taskService.createTask(request);
        });

        assertEquals("试卷不存在", exception.getMessage());
    }

    /**
     * 测试7: 创建测验任务 - 试卷不属于指定课程
     */
    @Test
    void testCreateTask_Quiz_QuizNotInCourse() {
        // 创建另一个课程
        Course otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(testTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        // 创建另一个课程的试卷
        Quiz otherQuiz = new Quiz();
        otherQuiz.setTitle("其他试卷");
        otherQuiz.setCreator(testTeacher);
        otherQuiz.setCourse(otherCourse);
        otherQuiz.setTotalPoints(100);
        otherQuiz = quizRepository.save(otherQuiz);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测验任务");
        request.setType("QUIZ");
        request.setQuizId(otherQuiz.getId());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.createTask(request);
        });

        assertEquals("试卷不属于指定课程", exception.getMessage());
    }

    /**
     * 测试8: 创建任务 - 无时间限制
     */
    @Test
    void testCreateTask_NoTimeLimit() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("无时间限制任务");
        request.setDescription("长期任务");
        request.setType("HOMEWORK");
        request.setStartDate(null);
        request.setDueDate(null);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getId());
        assertNull(response.getStartDate());
        assertNull(response.getDueDate());
    }

    /**
     * 测试9: 创建任务 - 只有开始时间
     */
    @Test
    void testCreateTask_OnlyStartDate() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("只有开始时间的任务");
        request.setType("HOMEWORK");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(null);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getStartDate());
        assertNull(response.getDueDate());
    }

    /**
     * 测试10: 创建任务 - 只有截止时间
     */
    @Test
    void testCreateTask_OnlyDueDate() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("只有截止时间的任务");
        request.setType("HOMEWORK");
        request.setStartDate(null);
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNull(response.getStartDate());
        assertNotNull(response.getDueDate());
    }

    /**
     * 测试11: 创建任务 - 开始时间等于截止时间（边界情况）
     */
    @Test
    void testCreateTask_StartDateEqualsDueDate() {
        LocalDateTime sameTime = LocalDateTime.now().plusDays(5);
        
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("边界时间任务");
        request.setType("HOMEWORK");
        request.setStartDate(sameTime);
        request.setDueDate(sameTime);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertEquals(sameTime, response.getStartDate());
        assertEquals(sameTime, response.getDueDate());
    }

    /**
     * 测试12: 创建任务 - 无效的任务类型
     */
    @Test
    void testCreateTask_InvalidType() {
        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setType("INVALID_TYPE");

        assertThrows(IllegalArgumentException.class, () -> {
            taskService.createTask(request);
        });
    }
}

