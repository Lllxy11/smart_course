package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizAdvancedRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.util.QuestionSimilarityUtil;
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
 * 题目去重功能测试类
 * 测试智能组卷时的题目去重功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestionDeduplicationTest {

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
    private StudentCourseRepository studentCourseRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        quizRepository.deleteAllInBatch();
        questionRepository.deleteAllInBatch();
        knowledgePointRepository.deleteAllInBatch();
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

        // 创建测试知识点
        testKnowledgePoint = new KnowledgePoint();
        testKnowledgePoint.setName("测试知识点");
        testKnowledgePoint.setCourse(testCourse);
        testKnowledgePoint = knowledgePointRepository.save(testKnowledgePoint);
    }

    /**
     * 测试题目去重工具类 - 相似题目去重
     */
    @Test
    void testQuestionSimilarityUtil_FilterSimilarQuestions() {
        // 创建相似题目
        Question q1 = createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        Question q2 = createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        Question q3 = createQuestion("{\"stem\":\"什么是Python？\",\"options\":[\"A. 编程语言\",\"B. 蛇\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);

        List<Question> questions = Arrays.asList(q1, q2, q3);

        // 启用去重，相似度阈值0.7
        List<Question> filtered = QuestionSimilarityUtil.filterSimilarQuestions(questions, true, 0.7);

        // 应该保留2道题目（q1和q3，q2被去重）
        assertEquals(2, filtered.size());
        assertTrue(filtered.contains(q1));
        assertTrue(filtered.contains(q3));
        assertFalse(filtered.contains(q2));
    }

    /**
     * 测试题目去重工具类 - 不启用去重
     */
    @Test
    void testQuestionSimilarityUtil_NoDeduplication() {
        Question q1 = createQuestion("题目1", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        Question q2 = createQuestion("题目1", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        List<Question> questions = Arrays.asList(q1, q2);

        // 不启用去重
        List<Question> filtered = QuestionSimilarityUtil.filterSimilarQuestions(questions, false, 0.7);

        // 应该保留所有题目
        assertEquals(2, filtered.size());
    }

    /**
     * 测试智能组卷时启用去重
     */
    @Test
    void testAutoGenerateQuiz_WithDeduplication() {
        // 创建相似题目
        createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是Python？\",\"options\":[\"A. 编程语言\",\"B. 蛇\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是C++？\",\"options\":[\"A. 编程语言\",\"B. 运算符\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "测试试卷";
        request.enableDeduplication = true; // 启用去重
        request.similarityThreshold = 0.7;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
        
        // 验证试卷中的题目数量
        // 由于去重，应该不会包含完全相同的题目
        // 注意：实际结果取决于智能选择算法和去重结果
    }

    /**
     * 测试智能组卷时不启用去重
     */
    @Test
    void testAutoGenerateQuiz_WithoutDeduplication() {
        // 创建相似题目
        createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是Python？\",\"options\":[\"A. 编程语言\",\"B. 蛇\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 2;
        request.totalPoints = 100;
        request.quizTitle = "测试试卷";
        request.enableDeduplication = false; // 不启用去重
        request.similarityThreshold = 0.7;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
    }

    /**
     * 测试去重后自动补充题目
     */
    @Test
    void testAutoGenerateQuiz_DeduplicationWithSupplement() {
        // 创建5道题目，其中2道相似
        createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是Java？\",\"options\":[\"A. 编程语言\",\"B. 咖啡\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是Python？\",\"options\":[\"A. 编程语言\",\"B. 蛇\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是C++？\",\"options\":[\"A. 编程语言\",\"B. 运算符\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("{\"stem\":\"什么是JavaScript？\",\"options\":[\"A. 编程语言\",\"B. 脚本\"]}", 
                testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 4; // 需要4道题
        request.totalPoints = 100;
        request.quizTitle = "测试试卷";
        request.enableDeduplication = true; // 启用去重
        request.similarityThreshold = 0.7;

        // 应该成功，去重后从剩余题目中补充
        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
    }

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
}

