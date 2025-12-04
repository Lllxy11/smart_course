package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.PublishExamRequest;
import com.example.smartlearn.dto.request.TaskRequest;
import com.example.smartlearn.dto.response.TaskResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.TaskRepository;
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

import static org.junit.jupiter.api.Assertions.*;

/**
 * 任务开始时间功能测试类
 * 测试任务开始时间的设置、验证和查询功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskServiceStartDateTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;
    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        // 清理测试数据（按外键依赖顺序）
        taskRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        knowledgePointRepository.deleteAllInBatch();
        studentCourseRepository.deleteAllInBatch(); // 必须在删除courses之前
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

        // 创建测试知识点
        testKnowledgePoint = new KnowledgePoint();
        testKnowledgePoint.setName("测试知识点");
        testKnowledgePoint.setCourse(testCourse);
        testKnowledgePoint = knowledgePointRepository.save(testKnowledgePoint);

        // 创建测试试卷
        testQuiz = new Quiz();
        testQuiz.setTitle("测试试卷");
        testQuiz.setCreator(testTeacher);
        testQuiz.setCourse(testCourse);
        testQuiz.setTotalPoints(100);
        testQuiz = quizRepository.save(testQuiz);

        // 创建测试题目并添加到试卷
        Question question1 = createQuestion("题目1", testCourse, testKnowledgePoint);
        Question question2 = createQuestion("题目2", testCourse, testKnowledgePoint);
        testQuiz.setQuestions(new ArrayList<>(Arrays.asList(question1, question2)));
        testQuiz = quizRepository.save(testQuiz);
    }

    private Question createQuestion(String body, Course course, KnowledgePoint knowledgePoint) {
        Question question = new Question();
        question.setBody(body);
        question.setCourse(course);
        question.setKnowledgePoint(knowledgePoint);
        question.setType(Question.QuestionType.SINGLE_CHOICE);
        question.setDifficulty(1);
        return questionRepository.save(question);
    }

    /**
     * 测试1: 创建任务时设置开始时间
     */
    @Test
    void testCreateTask_WithStartDate() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setDescription("测试描述");
        request.setType("HOMEWORK");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getStartDate(), "应该设置开始时间");
        assertEquals(startDate, response.getStartDate());
        assertEquals(dueDate, response.getDueDate());
    }

    /**
     * 测试2: 创建任务时不设置开始时间（允许为空）
     */
    @Test
    void testCreateTask_WithoutStartDate() {
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setDescription("测试描述");
        request.setType("HOMEWORK");
        request.setStartDate(null);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNull(response.getStartDate(), "开始时间可以为空");
        assertEquals(dueDate, response.getDueDate());
    }

    /**
     * 测试3: 开始时间不能晚于截止时间（创建任务时验证）
     */
    @Test
    void testCreateTask_StartDateAfterDueDate_ShouldThrowException() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(7);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(1); // 截止时间早于开始时间

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setDescription("测试描述");
        request.setType("HOMEWORK");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.createTask(request);
        });

        assertEquals("任务开始时间不能晚于截止时间", exception.getMessage());
    }

    /**
     * 测试4: 开始时间等于截止时间（边界情况，应该允许）
     */
    @Test
    void testCreateTask_StartDateEqualsDueDate_ShouldSucceed() {
        LocalDateTime date = LocalDateTime.now().plusDays(7);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setDescription("测试描述");
        request.setType("HOMEWORK");
        request.setStartDate(date);
        request.setDueDate(date);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertEquals(date, response.getStartDate());
        assertEquals(date, response.getDueDate());
    }

    /**
     * 测试5: 发布考试时设置开始时间
     */
    @Test
    void testPublishQuizAsExam_WithStartDate() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getStartDate(), "应该设置开始时间");
        assertEquals(startDate, response.getStartDate());
        assertEquals(dueDate, response.getDueDate());
    }

    /**
     * 测试6: 发布考试时必须设置开始时间
     */
    @Test
    void testPublishQuizAsExam_WithoutStartDate() {
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(null); // 不设置开始时间
        request.setDueDate(dueDate);

        // 考试必须设置开始时间和截止时间
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("考试必须设置开始时间和截止时间", exception.getMessage());
    }

    /**
     * 测试7: 发布考试时开始时间不能晚于截止时间
     */
    @Test
    void testPublishQuizAsExam_StartDateAfterDueDate_ShouldThrowException() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(7);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(1); // 截止时间早于开始时间

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("任务开始时间不能晚于截止时间", exception.getMessage());
    }

    /**
     * 测试8: 查询任务时包含开始时间
     */
    @Test
    void testGetTasksByCourse_IncludesStartDate() {
        // 创建带开始时间的任务
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试任务");
        request.setDescription("测试描述");
        request.setType("HOMEWORK");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse created = taskService.createTask(request);

        // 查询任务列表
        var tasks = taskService.getTasksByCourse(testCourse.getCourseId(), testTeacher.getTeacherId());

        assertNotNull(tasks);
        assertFalse(tasks.isEmpty());
        TaskResponse found = tasks.stream()
                .filter(t -> t.getId().equals(created.getId()))
                .findFirst()
                .orElse(null);

        assertNotNull(found);
        assertNotNull(found.getStartDate(), "查询结果应该包含开始时间");
        assertEquals(startDate, found.getStartDate());
    }

    /**
     * 测试9: 创建QUIZ类型任务时设置开始时间
     */
    @Test
    void testCreateTask_QuizType_WithStartDate() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试测验");
        request.setDescription("测试描述");
        request.setType("QUIZ");
        request.setQuizId(testQuiz.getId());
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getStartDate(), "应该设置开始时间");
        assertEquals(startDate, response.getStartDate());
        assertEquals(dueDate, response.getDueDate());
        assertEquals(testQuiz.getId(), response.getQuizId());
    }

    /**
     * 测试10: 创建REPORT类型任务时设置开始时间
     */
    @Test
    void testCreateTask_ReportType_WithStartDate() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(14);

        TaskRequest request = new TaskRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setTitle("测试报告");
        request.setDescription("测试描述");
        request.setType("REPORT");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        assertNotNull(response.getStartDate(), "应该设置开始时间");
        assertEquals(startDate, response.getStartDate());
        assertEquals(dueDate, response.getDueDate());
        assertEquals("REPORT", response.getType());
    }
}

