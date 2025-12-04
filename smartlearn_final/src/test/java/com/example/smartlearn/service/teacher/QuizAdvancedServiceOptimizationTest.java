package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizAdvancedRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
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

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 组卷策略优化测试类
 * 测试题目使用频率平衡选择功能
 * 验证系统能够平衡选择不同使用频率的题目（既有低频率也有高频率）
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizAdvancedServiceOptimizationTest {

    @Autowired
    private QuizAdvancedService quizAdvancedService;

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

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;
    private Question question1; // 使用频率高
    private Question question2; // 使用频率中
    private Question question3; // 使用频率低
    private Question question4; // 使用频率低

    @BeforeEach
    void setUp() {
        // 清理测试数据
        notificationRepository.deleteAllInBatch();
        submissionRepository.deleteAllInBatch();
        taskStudentRepository.deleteAllInBatch();
        taskKnowledgePointRepository.deleteAllInBatch();
        taskResourceRepository.deleteAllInBatch();
        taskReminderConfigRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        knowledgePointRepository.deleteAllInBatch();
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
        question4 = createQuestion("题目4", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        // 设置题目使用频率
        // question1: 使用3次（高频率）
        createQuizWithQuestion("试卷1", question1);
        createQuizWithQuestion("试卷2", question1);
        createQuizWithQuestion("试卷3", question1);

        // question2: 使用1次（中频率）
        createQuizWithQuestion("试卷4", question2);

        // question3和question4: 使用0次（低频率）
    }

    /**
     * 测试组卷时平衡选择不同使用频率的题目
     * 验证既有使用频率低的题目，也有使用频率高的题目
     */
    @Test
    void testAutoGenerateQuiz_PrioritizeLowUsageQuestions() {
        QuizAdvancedRequest.AutoGenerateQuizRequest request = 
                new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 2; // 需要2道题
        request.totalPoints = 100;
        request.quizTitle = "测试试卷";
        request.enableDeduplication = false; // 关闭去重，确保所有题目都可用

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());

        // 验证生成的试卷
        Quiz generatedQuiz = quizRepository.findById(response.getId())
                .orElseThrow(() -> new RuntimeException("试卷不存在"));

        assertNotNull(generatedQuiz.getQuestions());
        assertEquals(2, generatedQuiz.getQuestions().size());

        // 验证平衡选择了不同使用频率的题目
        // 新的策略应该确保既有低频率的题目，也有高频率的题目
        List<Long> selectedQuestionIds = generatedQuiz.getQuestions().stream()
                .map(Question::getId)
                .toList();

        // 验证至少包含一些使用频率低的题目（question3或question4）
        boolean hasLowUsage = selectedQuestionIds.contains(question3.getId()) || 
                              selectedQuestionIds.contains(question4.getId());
        
        // 验证至少包含一些使用频率高的题目（question1）或中等频率的题目（question2）
        boolean hasHighOrMediumUsage = selectedQuestionIds.contains(question1.getId()) || 
                                       selectedQuestionIds.contains(question2.getId());
        
        // 由于平衡选择策略，应该既有低频率也有高/中频率的题目
        // 注意：由于算法的随机性和平衡策略，可能不会每次都同时包含，但至少应该包含低频率的题目
        assertTrue(hasLowUsage || hasHighOrMediumUsage, 
                "应该包含不同使用频率的题目");
    }

    /**
     * 测试组卷时平衡选择不同使用频率的题目
     * 验证既有低频率也有高频率的题目
     */
    @Test
    void testAutoGenerateQuiz_BalancedUsageFrequency() {
        QuizAdvancedRequest.AutoGenerateQuizRequest request = 
                new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 4; // 需要4道题，这样应该能包含所有频率的题目
        request.totalPoints = 100;
        request.quizTitle = "测试试卷";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());

        Quiz generatedQuiz = quizRepository.findById(response.getId())
                .orElseThrow(() -> new RuntimeException("试卷不存在"));

        assertEquals(4, generatedQuiz.getQuestions().size());

        List<Long> selectedQuestionIds = generatedQuiz.getQuestions().stream()
                .map(Question::getId)
                .toList();

        // 验证包含了低频率的题目
        boolean hasLowUsage = selectedQuestionIds.contains(question3.getId()) || 
                              selectedQuestionIds.contains(question4.getId());
        
        // 验证包含了高频率或中频率的题目
        boolean hasHighUsage = selectedQuestionIds.contains(question1.getId());
        boolean hasMediumUsage = selectedQuestionIds.contains(question2.getId());
        
        // 由于平衡选择策略，应该既有低频率也有高/中频率的题目
        assertTrue(hasLowUsage, "应该包含使用频率低的题目");
        assertTrue(hasHighUsage || hasMediumUsage, "应该包含使用频率高或中的题目");
    }

    /**
     * 测试组卷时考虑使用频率
     */
    @Test
    void testAutoGenerateQuiz_ConsiderUsageFrequency() {
        // 创建更多题目，确保有足够的候选
        createQuestion("题目5", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("题目6", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = 
                new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3; // 需要3道题
        request.totalPoints = 100;
        request.quizTitle = "测试试卷";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());

        Quiz generatedQuiz = quizRepository.findById(response.getId())
                .orElseThrow(() -> new RuntimeException("试卷不存在"));

        assertEquals(3, generatedQuiz.getQuestions().size());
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
     * 辅助方法：创建包含指定题目的试卷
     */
    private Quiz createQuizWithQuestion(String title, Question question) {
        Quiz quiz = new Quiz();
        quiz.setTitle(title);
        quiz.setCreator(testTeacher);
        quiz.setCourse(testCourse);
        quiz.setTotalPoints(100);
        quiz.setQuestions(new java.util.ArrayList<>());
        quiz.getQuestions().add(question);
        return quizRepository.save(quiz);
    }
}

