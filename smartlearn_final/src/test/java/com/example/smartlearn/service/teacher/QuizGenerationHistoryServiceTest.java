package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.QuizGenerationHistoryResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.QuizGenerationHistory;
import com.example.smartlearn.model.QuizTemplate;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.NotificationRepository;
import com.example.smartlearn.repository.QuizGenerationHistoryRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.QuizTemplateRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskKnowledgePointRepository;
import com.example.smartlearn.repository.TaskReminderConfigRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import com.example.smartlearn.repository.Task_ResourceRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 组卷历史记录服务测试类
 * 测试组卷历史的查询功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizGenerationHistoryServiceTest {

    @Autowired
    private QuizGenerationHistoryService quizGenerationHistoryService;

    @Autowired
    private QuizGenerationHistoryRepository quizGenerationHistoryRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizTemplateRepository quizTemplateRepository;

    @Autowired
    private TaskRepository taskRepository;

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
    private QuizTemplate testTemplate;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        notificationRepository.deleteAllInBatch();
        submissionRepository.deleteAllInBatch();
        taskStudentRepository.deleteAllInBatch();
        taskKnowledgePointRepository.deleteAllInBatch();
        taskResourceRepository.deleteAllInBatch();
        taskReminderConfigRepository.deleteAllInBatch();
        quizGenerationHistoryRepository.deleteAllInBatch();
        quizTemplateRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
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

        // 创建测试模板
        testTemplate = new QuizTemplate();
        testTemplate.setName("测试模板");
        testTemplate.setTeacher(testTeacher);
        testTemplate.setCourse(testCourse);
        testTemplate.setTemplateConfig("{}");
        testTemplate = quizTemplateRepository.save(testTemplate);
    }

    /**
     * 测试获取组卷历史
     */
    @Test
    void testGetGenerationHistory() {
        // 创建组卷历史记录
        createHistory("历史1", testQuiz, null);
        createHistory("历史2", testQuiz, null);
        createHistory("历史3", testQuiz, testTemplate);

        Page<QuizGenerationHistoryResponse> history = quizGenerationHistoryService.getGenerationHistory(
                testTeacher.getTeacherId(), null, PageRequest.of(0, 10));

        assertNotNull(history);
        assertEquals(3, history.getTotalElements());
        // 验证返回的数据不为空
        List<QuizGenerationHistoryResponse> content = history.getContent();
        assertFalse(content.isEmpty());
        assertNotNull(content.get(0).getGeneratedAt());
    }

    /**
     * 测试按课程筛选组卷历史
     */
    @Test
    void testGetGenerationHistory_ByCourse() {
        // 创建其他课程
        Course otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(testTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        Quiz otherQuiz = new Quiz();
        otherQuiz.setTitle("其他试卷");
        otherQuiz.setCreator(testTeacher);
        otherQuiz.setCourse(otherCourse);
        otherQuiz.setTotalPoints(100);
        otherQuiz = quizRepository.save(otherQuiz);

        // 创建历史记录
        createHistory("历史1", testQuiz, null);
        createHistory("历史2", otherQuiz, null);

        Page<QuizGenerationHistoryResponse> history = quizGenerationHistoryService.getGenerationHistory(
                testTeacher.getTeacherId(), testCourse.getCourseId(), PageRequest.of(0, 10));

        assertNotNull(history);
        assertEquals(1, history.getTotalElements());
        assertEquals("历史1", history.getContent().get(0).getQuizTitle());
    }

    /**
     * 测试根据模板ID获取历史
     */
    @Test
    void testGetHistoryByTemplate() {
        // 创建使用模板的历史记录
        createHistory("历史1", testQuiz, testTemplate);
        createHistory("历史2", testQuiz, testTemplate);
        createHistory("历史3", testQuiz, null); // 不使用模板

        List<QuizGenerationHistoryResponse> history = 
                quizGenerationHistoryService.getHistoryByTemplate(testTemplate.getId(), testTeacher.getTeacherId());

        assertNotNull(history);
        assertEquals(2, history.size());
        // 验证返回的历史记录都使用了模板
        for (QuizGenerationHistoryResponse h : history) {
            assertEquals(testTemplate.getId(), h.getTemplateId());
            assertEquals("测试模板", h.getTemplateName());
        }
    }

    /**
     * 测试权限验证 - 其他教师无法查看
     */
    @Test
    void testGetHistoryByTemplate_PermissionDenied() {
        // 创建其他教师
        Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        Course otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(otherTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        QuizTemplate otherTemplate = new QuizTemplate();
        otherTemplate.setName("其他模板");
        otherTemplate.setTeacher(otherTeacher);
        otherTemplate.setCourse(otherCourse);
        otherTemplate.setTemplateConfig("{}");
        final QuizTemplate savedOtherTemplate = quizTemplateRepository.save(otherTemplate);

        // 创建使用该模板的历史记录（由其他教师创建）
        Quiz otherQuiz = new Quiz();
        otherQuiz.setTitle("其他试卷");
        otherQuiz.setCreator(otherTeacher);
        otherQuiz.setCourse(otherCourse);
        otherQuiz.setTotalPoints(100);
        otherQuiz = quizRepository.save(otherQuiz);

        createHistoryForOtherTeacher("其他历史", otherQuiz, savedOtherTemplate, otherTeacher, otherCourse);

        // 应该抛出异常（testTeacher无法查看otherTeacher的模板历史）
        assertThrows(IllegalArgumentException.class, () -> {
            quizGenerationHistoryService.getHistoryByTemplate(savedOtherTemplate.getId(), testTeacher.getTeacherId());
        });
    }

    /**
     * 测试模板不存在的情况
     */
    @Test
    void testGetHistoryByTemplate_NotFound() {
        // 尝试获取不存在的模板历史
        assertThrows(com.example.smartlearn.exception.ResourceNotFoundException.class, () -> {
            quizGenerationHistoryService.getHistoryByTemplate(99999L, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试空历史记录
     */
    @Test
    void testGetGenerationHistory_Empty() {
        Page<QuizGenerationHistoryResponse> history = quizGenerationHistoryService.getGenerationHistory(
                testTeacher.getTeacherId(), null, PageRequest.of(0, 10));

        assertNotNull(history);
        assertEquals(0, history.getTotalElements());
        assertTrue(history.getContent().isEmpty());
    }

    /**
     * 辅助方法：创建组卷历史记录
     * 确保所有字段都被正确设置，特别是 generatedAt 字段
     */
    private void createHistory(String quizTitle, Quiz quiz, QuizTemplate template) {
        QuizGenerationHistory history = new QuizGenerationHistory();
        history.setTeacher(testTeacher);
        // 根据 quiz 的 course 设置历史记录的 course，而不是硬编码为 testCourse
        history.setCourse(quiz.getCourse() != null ? quiz.getCourse() : testCourse);
        history.setQuiz(quiz);
        history.setTemplate(template);
        history.setQuizTitle(quizTitle);
        history.setTotalQuestions(5);
        history.setTotalPoints(100);
        history.setGenerationParams("{}");
        history.setGenerationResult("{}");
        // 显式设置时间，确保字段有值
        // @PrePersist 也会设置，但显式设置更安全
        history.setGeneratedAt(LocalDateTime.now());
        // 使用 saveAndFlush 确保立即持久化
        quizGenerationHistoryRepository.saveAndFlush(history);
    }

    /**
     * 辅助方法：为其他教师创建组卷历史记录
     * 确保所有字段都被正确设置，特别是 generatedAt 字段
     */
    private void createHistoryForOtherTeacher(String quizTitle, Quiz quiz, QuizTemplate template, 
                                               Teacher teacher, Course course) {
        QuizGenerationHistory history = new QuizGenerationHistory();
        history.setTeacher(teacher);
        history.setCourse(course);
        history.setQuiz(quiz);
        history.setTemplate(template);
        history.setQuizTitle(quizTitle);
        history.setTotalQuestions(5);
        history.setTotalPoints(100);
        history.setGenerationParams("{}");
        history.setGenerationResult("{}");
        // 显式设置时间，确保字段有值
        // @PrePersist 也会设置，但显式设置更安全
        history.setGeneratedAt(LocalDateTime.now());
        // 使用 saveAndFlush 确保立即持久化
        quizGenerationHistoryRepository.saveAndFlush(history);
    }
}
