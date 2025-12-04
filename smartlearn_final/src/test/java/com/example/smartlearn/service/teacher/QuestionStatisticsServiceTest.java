package com.example.smartlearn.service.teacher;

import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 题目使用统计服务测试类
 * 测试题目的使用次数、答题正确率等统计功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestionStatisticsServiceTest {

    @Autowired
    private QuestionStatisticsService questionStatisticsService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;
    private Question testQuestion;
    private Quiz testQuiz1;
    private Quiz testQuiz2;
    private Student testStudent1;
    private Student testStudent2;
    private Task testTask;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        studentAnswerRepository.deleteAllInBatch();
        submissionRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        knowledgePointRepository.deleteAllInBatch();
        studentCourseRepository.deleteAllInBatch();
        courseRepository.deleteAllInBatch();
        studentRepository.deleteAllInBatch();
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

        // 创建测试题目
        testQuestion = new Question();
        testQuestion.setBody("{\"stem\":\"测试题目\",\"options\":[\"A. 选项1\",\"B. 选项2\"],\"answer\":\"A\"}");
        testQuestion.setCourse(testCourse);
        testQuestion.setKnowledgePoint(testKnowledgePoint);
        testQuestion.setType(Question.QuestionType.SINGLE_CHOICE);
        testQuestion.setDifficulty(1);
        testQuestion = questionRepository.save(testQuestion);

        // 创建测试试卷
        testQuiz1 = new Quiz();
        testQuiz1.setTitle("测试试卷1");
        testQuiz1.setCreator(testTeacher);
        testQuiz1.setCourse(testCourse);
        testQuiz1.setTotalPoints(100);
        testQuiz1.setQuestions(new java.util.ArrayList<>());
        testQuiz1.getQuestions().add(testQuestion);
        testQuiz1 = quizRepository.save(testQuiz1);

        testQuiz2 = new Quiz();
        testQuiz2.setTitle("测试试卷2");
        testQuiz2.setCreator(testTeacher);
        testQuiz2.setCourse(testCourse);
        testQuiz2.setTotalPoints(100);
        testQuiz2.setQuestions(new java.util.ArrayList<>());
        testQuiz2.getQuestions().add(testQuestion);
        testQuiz2 = quizRepository.save(testQuiz2);

        // 创建测试学生
        testStudent1 = new Student();
        testStudent1.setStudentId(1L);
        testStudent1.setStudentName("学生1");
        testStudent1 = studentRepository.save(testStudent1);

        testStudent2 = new Student();
        testStudent2.setStudentId(2L);
        testStudent2.setStudentName("学生2");
        testStudent2 = studentRepository.save(testStudent2);

        // 创建测试任务
        testTask = new Task();
        testTask.setType(Task.TaskType.QUIZ);
        testTask.setQuiz(testQuiz1);
        testTask.setCourse(testCourse);
        testTask.setTitle("测试任务");
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);
    }

    /**
     * 测试获取题目统计信息 - 基本统计
     */
    @Test
    void testGetQuestionStatistics_Basic() {
        QuestionStatisticsService.QuestionStatisticsResponse response = 
                questionStatisticsService.getQuestionStatistics(testQuestion.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(testQuestion.getId(), response.getQuestionId());
        assertEquals(2, response.getUsedInQuizzes()); // 被2张试卷使用
        assertEquals(2, response.getQuizIds().size()); // 2个试卷ID
        assertTrue(response.getQuizIds().contains(testQuiz1.getId()));
        assertTrue(response.getQuizIds().contains(testQuiz2.getId()));
        assertEquals(0, response.getTotalAttempts()); // 还没有答题记录
        assertEquals(0, response.getCorrectAttempts());
        assertEquals(0, response.getWrongAttempts());
        assertEquals(BigDecimal.ZERO, response.getCorrectRate());
    }

    /**
     * 测试获取题目统计信息 - 包含答题记录
     */
    @Test
    void testGetQuestionStatistics_WithAnswers() {
        // 创建提交记录
        Submission submission1 = new Submission();
        submission1.setTask(testTask);
        submission1.setStudent(testStudent1);
        submission1.setGrade(BigDecimal.ZERO);
        submission1 = submissionRepository.save(submission1);

        Submission submission2 = new Submission();
        submission2.setTask(testTask);
        submission2.setStudent(testStudent2);
        submission2.setGrade(BigDecimal.ZERO);
        submission2 = submissionRepository.save(submission2);

        // 创建答题记录 - 1个正确，1个错误
        StudentAnswer answer1 = new StudentAnswer();
        answer1.setSubmission(submission1);
        answer1.setQuestion(testQuestion);
        answer1.setAnswerContent("A");
        answer1.setCorrect(true);
        answer1.setScore(new BigDecimal(10));
        studentAnswerRepository.save(answer1);

        StudentAnswer answer2 = new StudentAnswer();
        answer2.setSubmission(submission2);
        answer2.setQuestion(testQuestion);
        answer2.setAnswerContent("B");
        answer2.setCorrect(false);
        answer2.setScore(BigDecimal.ZERO);
        studentAnswerRepository.save(answer2);

        QuestionStatisticsService.QuestionStatisticsResponse response = 
                questionStatisticsService.getQuestionStatistics(testQuestion.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(2, response.getTotalAttempts());
        assertEquals(1, response.getCorrectAttempts());
        assertEquals(1, response.getWrongAttempts());
        assertEquals(new BigDecimal("50.00"), response.getCorrectRate()); // 50%正确率
    }

    /**
     * 测试获取题目统计信息 - 选项分布（选择题）
     */
    @Test
    void testGetQuestionStatistics_OptionDistribution() {
        // 创建提交记录
        Submission submission1 = new Submission();
        submission1.setTask(testTask);
        submission1.setStudent(testStudent1);
        submission1.setGrade(BigDecimal.ZERO);
        submission1 = submissionRepository.save(submission1);

        Submission submission2 = new Submission();
        submission2.setTask(testTask);
        submission2.setStudent(testStudent2);
        submission2.setGrade(BigDecimal.ZERO);
        submission2 = submissionRepository.save(submission2);

        // 创建答题记录 - 选择不同选项
        StudentAnswer answer1 = new StudentAnswer();
        answer1.setSubmission(submission1);
        answer1.setQuestion(testQuestion);
        answer1.setAnswerContent("A");
        answer1.setCorrect(true);
        studentAnswerRepository.save(answer1);

        StudentAnswer answer2 = new StudentAnswer();
        answer2.setSubmission(submission2);
        answer2.setQuestion(testQuestion);
        answer2.setAnswerContent("B");
        answer2.setCorrect(false);
        studentAnswerRepository.save(answer2);

        QuestionStatisticsService.QuestionStatisticsResponse response = 
                questionStatisticsService.getQuestionStatistics(testQuestion.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getOptionDistribution());
        assertEquals(2, response.getOptionDistribution().size());
        assertEquals(1, response.getOptionDistribution().get("A"));
        assertEquals(1, response.getOptionDistribution().get("B"));
    }

    /**
     * 测试权限验证 - 其他教师无法查看
     */
    @Test
    void testGetQuestionStatistics_PermissionDenied() {
        // 创建其他教师
        final Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        teacherRepository.save(otherTeacher);

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            questionStatisticsService.getQuestionStatistics(testQuestion.getId(), otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试题目不存在的情况
     */
    @Test
    void testGetQuestionStatistics_QuestionNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            questionStatisticsService.getQuestionStatistics(99999L, testTeacher.getTeacherId());
        });
    }
}

