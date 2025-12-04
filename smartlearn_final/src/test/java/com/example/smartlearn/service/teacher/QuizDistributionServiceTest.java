package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.QuizDistributionResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 组卷分布统计服务测试类
 * 测试难度分布、知识点分布、题型分布的可视化数据
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizDistributionServiceTest {

    @Autowired
    private QuizDistributionService quizDistributionService;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint knowledgePoint1;
    private KnowledgePoint knowledgePoint2;
    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        quizRepository.deleteAll();
        questionRepository.deleteAll();
        knowledgePointRepository.deleteAll();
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

        // 创建测试知识点
        knowledgePoint1 = new KnowledgePoint();
        knowledgePoint1.setName("知识点1");
        knowledgePoint1.setCourse(testCourse);
        knowledgePoint1 = knowledgePointRepository.save(knowledgePoint1);

        knowledgePoint2 = new KnowledgePoint();
        knowledgePoint2.setName("知识点2");
        knowledgePoint2.setCourse(testCourse);
        knowledgePoint2 = knowledgePointRepository.save(knowledgePoint2);

        // 创建测试试卷
        testQuiz = new Quiz();
        testQuiz.setTitle("测试试卷");
        testQuiz.setCreator(testTeacher);
        testQuiz.setCourse(testCourse);
        testQuiz.setTotalPoints(100);
        testQuiz.setQuestions(new java.util.ArrayList<>());
        testQuiz = quizRepository.save(testQuiz);

        // 创建测试题目并添加到试卷
        // 难度1的题目
        Question q1 = createQuestion("题目1", testCourse, knowledgePoint1, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        Question q2 = createQuestion("题目2", testCourse, knowledgePoint1, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        
        // 难度2的题目
        Question q3 = createQuestion("题目3", testCourse, knowledgePoint2, 
                Question.QuestionType.MULTI_CHOICE, 2);
        Question q4 = createQuestion("题目4", testCourse, knowledgePoint2, 
                Question.QuestionType.MULTI_CHOICE, 2);
        
        // 难度3的题目
        Question q5 = createQuestion("题目5", testCourse, knowledgePoint1, 
                Question.QuestionType.FILL_IN_BLANK, 3);

        testQuiz.getQuestions().add(q1);
        testQuiz.getQuestions().add(q2);
        testQuiz.getQuestions().add(q3);
        testQuiz.getQuestions().add(q4);
        testQuiz.getQuestions().add(q5);
        quizRepository.save(testQuiz);
    }

    /**
     * 测试获取试卷分布统计
     */
    @Test
    void testGetQuizDistribution() {
        QuizDistributionResponse response = 
                quizDistributionService.getQuizDistribution(testQuiz.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(testQuiz.getId(), response.getQuizId());
        assertEquals("测试试卷", response.getQuizTitle());
        assertEquals(5, response.getTotalQuestions());
        assertEquals(100, response.getTotalPoints());

        // 验证难度分布
        Map<Integer, Integer> difficultyDist = response.getDifficultyDistribution();
        assertNotNull(difficultyDist);
        assertEquals(2, difficultyDist.get(1)); // 难度1有2道题
        assertEquals(2, difficultyDist.get(2)); // 难度2有2道题
        assertEquals(1, difficultyDist.get(3)); // 难度3有1道题

        // 验证知识点分布
        Map<Long, Integer> knowledgePointDist = response.getKnowledgePointDistribution();
        assertNotNull(knowledgePointDist);
        assertEquals(3, knowledgePointDist.get(knowledgePoint1.getId())); // 知识点1有3道题
        assertEquals(2, knowledgePointDist.get(knowledgePoint2.getId())); // 知识点2有2道题

        // 验证题型分布
        Map<String, Integer> typeDist = response.getTypeDistribution();
        assertNotNull(typeDist);
        assertEquals(2, typeDist.get("SINGLE_CHOICE")); // 单选题2道
        assertEquals(2, typeDist.get("MULTI_CHOICE")); // 多选题2道
        assertEquals(1, typeDist.get("FILL_IN_BLANK")); // 填空题1道

        // 验证平均难度
        assertEquals(1.8, response.getAverageDifficulty(), 0.1); // (1+1+2+2+3)/5 = 1.8
        assertEquals(1, response.getMinDifficulty());
        assertEquals(3, response.getMaxDifficulty());
    }

    /**
     * 测试权限验证
     */
    @Test
    void testGetQuizDistribution_PermissionDenied() {
        // 创建其他教师
        final Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        teacherRepository.save(otherTeacher);

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            quizDistributionService.getQuizDistribution(testQuiz.getId(), otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试试卷不存在的情况
     */
    @Test
    void testGetQuizDistribution_QuizNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            quizDistributionService.getQuizDistribution(99999L, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试空试卷的分布统计
     */
    @Test
    void testGetQuizDistribution_EmptyQuiz() {
        // 创建空试卷
        Quiz emptyQuiz = new Quiz();
        emptyQuiz.setTitle("空试卷");
        emptyQuiz.setCreator(testTeacher);
        emptyQuiz.setCourse(testCourse);
        emptyQuiz.setTotalPoints(100);
        emptyQuiz.setQuestions(new java.util.ArrayList<>());
        emptyQuiz = quizRepository.save(emptyQuiz);

        QuizDistributionResponse response = 
                quizDistributionService.getQuizDistribution(emptyQuiz.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(0, response.getTotalQuestions());
        // 空试卷时，分布可能为null或空Map
        // averageDifficulty应该为0.0
        assertNotNull(response.getAverageDifficulty());
        assertEquals(0.0, response.getAverageDifficulty());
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

