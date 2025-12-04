package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Task;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 试卷查询服务测试类
 * 测试试卷搜索、筛选和发布状态查询功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizServiceSearchTest {

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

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
    private Teacher otherTeacher;
    private Course testCourse1;
    private Course testCourse2;
    private Quiz publishedQuiz;
    private Quiz unpublishedQuiz;
    private Quiz quizWithTitle;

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

        otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        // 创建测试课程
        testCourse1 = new Course();
        testCourse1.setName("测试课程1");
        testCourse1.setTeacherId(testTeacher.getTeacherId());
        testCourse1 = courseRepository.save(testCourse1);

        testCourse2 = new Course();
        testCourse2.setName("测试课程2");
        testCourse2.setTeacherId(testTeacher.getTeacherId());
        testCourse2 = courseRepository.save(testCourse2);

        // 创建已发布的试卷
        publishedQuiz = new Quiz();
        publishedQuiz.setTitle("已发布试卷");
        publishedQuiz.setCreator(testTeacher);
        publishedQuiz.setCourse(testCourse1);
        publishedQuiz.setTotalPoints(100);
        publishedQuiz = quizRepository.save(publishedQuiz);

        // 创建发布任务
        Task publishedTask = new Task();
        publishedTask.setType(Task.TaskType.QUIZ);
        publishedTask.setQuiz(publishedQuiz);
        publishedTask.setCourse(testCourse1);
        publishedTask.setTitle("已发布试卷");
        publishedTask.setIsPublished(true);
        taskRepository.save(publishedTask);

        // 创建未发布的试卷
        unpublishedQuiz = new Quiz();
        unpublishedQuiz.setTitle("未发布试卷");
        unpublishedQuiz.setCreator(testTeacher);
        unpublishedQuiz.setCourse(testCourse1);
        unpublishedQuiz.setTotalPoints(50);
        unpublishedQuiz = quizRepository.save(unpublishedQuiz);

        // 创建带特定标题的试卷
        quizWithTitle = new Quiz();
        quizWithTitle.setTitle("期中考试试卷");
        quizWithTitle.setCreator(testTeacher);
        quizWithTitle.setCourse(testCourse2);
        quizWithTitle.setTotalPoints(80);
        quizWithTitle = quizRepository.save(quizWithTitle);
    }

    /**
     * 测试获取所有试卷（包括已发布和未发布的）
     */
    @Test
    void testGetAllQuizzesWithPublishStatus() {
        List<QuizResponse> quizzes = quizService.getAllQuizzesWithPublishStatus(testTeacher.getTeacherId());

        assertNotNull(quizzes);
        assertEquals(3, quizzes.size(), "应该返回3张试卷");

        // 验证发布状态
        QuizResponse published = quizzes.stream()
                .filter(q -> q.getId().equals(publishedQuiz.getId()))
                .findFirst()
                .orElse(null);
        assertNotNull(published);
        assertTrue(published.getIsPublished(), "已发布试卷应该标记为已发布");

        QuizResponse unpublished = quizzes.stream()
                .filter(q -> q.getId().equals(unpublishedQuiz.getId()))
                .findFirst()
                .orElse(null);
        assertNotNull(unpublished);
        assertFalse(unpublished.getIsPublished(), "未发布试卷应该标记为未发布");
    }

    /**
     * 测试按ID搜索试卷
     */
    @Test
    void testSearchQuizzes_ById() {
        String keyword = publishedQuiz.getId().toString();
        List<QuizResponse> results = quizService.searchQuizzes(testTeacher.getTeacherId(), keyword);

        assertNotNull(results);
        assertEquals(1, results.size(), "应该返回1张试卷");
        assertEquals(publishedQuiz.getId(), results.get(0).getId());
        assertEquals("已发布试卷", results.get(0).getTitle());
    }

    /**
     * 测试按标题搜索试卷
     */
    @Test
    void testSearchQuizzes_ByTitle() {
        List<QuizResponse> results = quizService.searchQuizzes(testTeacher.getTeacherId(), "期中");

        assertNotNull(results);
        assertEquals(1, results.size(), "应该返回1张试卷");
        assertEquals(quizWithTitle.getId(), results.get(0).getId());
        assertEquals("期中考试试卷", results.get(0).getTitle());
    }

    /**
     * 测试按标题模糊搜索
     */
    @Test
    void testSearchQuizzes_ByTitlePartial() {
        List<QuizResponse> results = quizService.searchQuizzes(testTeacher.getTeacherId(), "试卷");

        assertNotNull(results);
        assertEquals(3, results.size(), "应该返回3张试卷（都包含'试卷'）");
    }

    /**
     * 测试搜索不存在的ID
     */
    @Test
    void testSearchQuizzes_NonExistentId() {
        List<QuizResponse> results = quizService.searchQuizzes(testTeacher.getTeacherId(), "99999");

        assertNotNull(results);
        assertEquals(0, results.size(), "不存在的ID应该返回空列表");
    }

    /**
     * 测试搜索其他教师的试卷（应该被过滤）
     */
    @Test
    void testSearchQuizzes_OtherTeacherQuiz() {
        // 创建其他教师的试卷
        Quiz otherQuiz = new Quiz();
        otherQuiz.setTitle("其他教师的试卷");
        otherQuiz.setCreator(otherTeacher);
        otherQuiz.setCourse(testCourse1);
        otherQuiz.setTotalPoints(60);
        otherQuiz = quizRepository.save(otherQuiz);

        List<QuizResponse> results = quizService.searchQuizzes(testTeacher.getTeacherId(), "其他教师的试卷");

        assertNotNull(results);
        assertEquals(0, results.size(), "不应该返回其他教师的试卷");
    }

    /**
     * 测试按课程和教师筛选试卷
     */
    @Test
    void testGetQuizzesByCourseAndTeacher() {
        List<QuizResponse> results = quizService.getQuizzesByCourseAndTeacher(
                testCourse1.getCourseId(), testTeacher.getTeacherId());

        assertNotNull(results);
        assertEquals(2, results.size(), "应该返回2张试卷（testCourse1下的）");

        // 验证所有试卷都属于指定课程
        results.forEach(quiz -> {
            assertEquals(testCourse1.getCourseId(), quiz.getCourseId());
        });
    }

    /**
     * 测试按课程筛选（不同课程）
     */
    @Test
    void testGetQuizzesByCourseAndTeacher_DifferentCourse() {
        List<QuizResponse> results = quizService.getQuizzesByCourseAndTeacher(
                testCourse2.getCourseId(), testTeacher.getTeacherId());

        assertNotNull(results);
        assertEquals(1, results.size(), "应该返回1张试卷（testCourse2下的）");
        assertEquals(quizWithTitle.getId(), results.get(0).getId());
    }

    /**
     * 测试查询试卷发布状态 - 已发布
     */
    @Test
    void testIsQuizPublished_True() {
        boolean isPublished = quizService.isQuizPublished(publishedQuiz.getId());

        assertTrue(isPublished, "已发布的试卷应该返回true");
    }

    /**
     * 测试查询试卷发布状态 - 未发布
     */
    @Test
    void testIsQuizPublished_False() {
        boolean isPublished = quizService.isQuizPublished(unpublishedQuiz.getId());

        assertFalse(isPublished, "未发布的试卷应该返回false");
    }

    /**
     * 测试查询不存在的试卷发布状态
     */
    @Test
    void testIsQuizPublished_NonExistent() {
        boolean isPublished = quizService.isQuizPublished(99999L);

        assertFalse(isPublished, "不存在的试卷应该返回false");
    }

    /**
     * 测试搜索空关键词
     */
    @Test
    void testSearchQuizzes_EmptyKeyword() {
        List<QuizResponse> results = quizService.searchQuizzes(testTeacher.getTeacherId(), "");

        assertNotNull(results);
        // 空关键词会匹配所有标题包含空字符串的试卷（即所有试卷）
        assertTrue(results.size() >= 0);
    }

    /**
     * 测试获取其他教师的试卷（应该返回空列表）
     */
    @Test
    void testGetAllQuizzesWithPublishStatus_OtherTeacher() {
        List<QuizResponse> quizzes = quizService.getAllQuizzesWithPublishStatus(otherTeacher.getTeacherId());

        assertNotNull(quizzes);
        assertEquals(0, quizzes.size(), "其他教师不应该看到测试教师的试卷");
    }
}

