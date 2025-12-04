package com.example.smartlearn.service.teacher;

import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentAnswerRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 题目推荐服务测试类
 * 测试智能推荐题目功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestionRecommendationServiceTest {

    @Autowired
    private QuestionRecommendationService questionRecommendationService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private StudentAnswerRepository studentAnswerRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;
    private Question question1;
    private Question question2;
    private Question question3;
    private Student testStudent;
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
        question1 = createQuestion("题目1", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        question2 = createQuestion("题目2", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        question3 = createQuestion("题目3", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        // 创建测试学生
        testStudent = new Student();
        testStudent.setStudentId(1L);
        testStudent.setStudentName("学生1");
        testStudent = studentRepository.save(testStudent);

        // 创建测试任务
        Quiz testQuiz = new Quiz();
        testQuiz.setTitle("测试试卷");
        testQuiz.setCreator(testTeacher);
        testQuiz.setCourse(testCourse);
        testQuiz.setTotalPoints(100);
        testQuiz.setQuestions(new java.util.ArrayList<>());
        testQuiz.getQuestions().add(question1);
        testQuiz.getQuestions().add(question2);
        testQuiz = quizRepository.save(testQuiz);

        testTask = new Task();
        testTask.setType(Task.TaskType.QUIZ);
        testTask.setQuiz(testQuiz);
        testTask.setCourse(testCourse);
        testTask.setTitle("测试任务");
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);
    }

    /**
     * 测试推荐高频考点题目
     */
    @Test
    void testRecommendQuestions_HighFrequency() {
        // 创建多个试卷，使用不同的题目
        Quiz quiz1 = createQuiz("试卷1");
        quiz1.getQuestions().add(question1);
        quiz1.getQuestions().add(question2);
        quizRepository.save(quiz1);

        Quiz quiz2 = createQuiz("试卷2");
        quiz2.getQuestions().add(question1);
        quizRepository.save(quiz2);

        Quiz quiz3 = createQuiz("试卷3");
        quiz3.getQuestions().add(question3);
        quizRepository.save(quiz3);

        // question1被使用2次，question2被使用1次，question3被使用1次
        // 应该推荐question1, question2, question3（按使用次数排序）

        List<Question> recommendations = questionRecommendationService.recommendQuestions(
                testCourse.getCourseId(), 
                testTeacher.getTeacherId(), 
                3, 
                "HIGH_FREQUENCY");

        assertNotNull(recommendations);
        assertEquals(3, recommendations.size());
        // question1应该在最前面（使用次数最多）
        assertEquals(question1.getId(), recommendations.get(0).getId());
    }

    /**
     * 测试推荐易错题目
     */
    @Test
    void testRecommendQuestions_ErrorProne() {
        // 创建提交记录和答题记录
        Submission submission1 = new Submission();
        submission1.setTask(testTask);
        submission1.setStudent(testStudent);
        submission1.setGrade(BigDecimal.ZERO);
        submission1 = submissionRepository.save(submission1);

        Submission submission2 = new Submission();
        submission2.setTask(testTask);
        submission2.setStudent(testStudent);
        submission2.setGrade(BigDecimal.ZERO);
        submission2 = submissionRepository.save(submission2);

        // question1: 2次错误，0次正确（错误率100%）
        createAnswer(submission1, question1, false);
        createAnswer(submission2, question1, false);

        // question2: 1次错误，1次正确（错误率50%）
        createAnswer(submission1, question2, false);
        createAnswer(submission2, question2, true);

        // question3: 0次错误，1次正确（错误率0%）
        createAnswer(submission1, question3, true);

        List<Question> recommendations = questionRecommendationService.recommendQuestions(
                testCourse.getCourseId(), 
                testTeacher.getTeacherId(), 
                3, 
                "ERROR_PRONE");

        assertNotNull(recommendations);
        assertEquals(3, recommendations.size());
        // question1应该在最前面（错误率最高）
        assertEquals(question1.getId(), recommendations.get(0).getId());
    }

    /**
     * 测试权限验证
     */
    @Test
    void testRecommendQuestions_PermissionDenied() {
        // 创建其他教师
        final Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        teacherRepository.save(otherTeacher);

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            questionRecommendationService.recommendQuestions(
                    testCourse.getCourseId(), 
                    otherTeacher.getTeacherId(), 
                    10, 
                    "HIGH_FREQUENCY");
        });
    }

    /**
     * 测试课程不存在的情况
     */
    @Test
    void testRecommendQuestions_CourseNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            questionRecommendationService.recommendQuestions(
                    99999L, 
                    testTeacher.getTeacherId(), 
                    10, 
                    "HIGH_FREQUENCY");
        });
    }

    /**
     * 测试默认推荐类型
     */
    @Test
    void testRecommendQuestions_DefaultType() {
        List<Question> recommendations = questionRecommendationService.recommendQuestions(
                testCourse.getCourseId(), 
                testTeacher.getTeacherId(), 
                10, 
                null);

        assertNotNull(recommendations);
        // 应该返回高频考点推荐（默认）
    }

    /**
     * 辅助方法：创建题目
     */
    private Question createQuestion(String body, Course course, KnowledgePoint knowledgePoint,
                                    Question.QuestionType type, Integer difficulty) {
        Question question = new Question();
        question.setBody(body);
        question.setCourse(course);
        question.setKnowledgePoint(knowledgePoint);
        question.setType(type);
        question.setDifficulty(difficulty);
        return questionRepository.save(question);
    }

    /**
     * 辅助方法：创建试卷
     */
    private Quiz createQuiz(String title) {
        Quiz quiz = new Quiz();
        quiz.setTitle(title);
        quiz.setCreator(testTeacher);
        quiz.setCourse(testCourse);
        quiz.setTotalPoints(100);
        quiz.setQuestions(new java.util.ArrayList<>());
        return quizRepository.save(quiz);
    }

    /**
     * 辅助方法：创建答题记录
     */
    private void createAnswer(Submission submission, Question question, boolean isCorrect) {
        StudentAnswer answer = new StudentAnswer();
        answer.setSubmission(submission);
        answer.setQuestion(question);
        answer.setAnswerContent("答案");
        answer.setCorrect(isCorrect);
        answer.setScore(isCorrect ? new BigDecimal(10) : BigDecimal.ZERO);
        studentAnswerRepository.save(answer);
    }
}

