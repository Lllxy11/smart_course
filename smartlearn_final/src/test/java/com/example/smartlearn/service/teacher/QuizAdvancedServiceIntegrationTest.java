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
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 智能组卷集成测试
 * 测试完整的组卷流程和边界情况
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizAdvancedServiceIntegrationTest {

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
    private NotificationRepository notificationRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint[] knowledgePoints;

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
        deleteTasksSafely();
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

        // 创建5个知识点
        knowledgePoints = new KnowledgePoint[5];
        for (int i = 0; i < 5; i++) {
            KnowledgePoint kp = new KnowledgePoint();
            kp.setName("知识点" + (i + 1));
            kp.setCourse(testCourse);
            knowledgePoints[i] = knowledgePointRepository.save(kp);
        }
    }

    private void deleteTasksSafely() {
        try {
            taskRepository.deleteAllInBatch();
        } catch (CannotAcquireLockException ex) {
            // Fallback to non-batch delete to avoid deadlocks
            taskRepository.deleteAll();
        }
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

    /**
     * 集成测试1: 完整组卷流程
     * 测试从创建题目到生成试卷的完整流程
     */
    @Test
    void testCompleteAutoGenerateFlow() {
        // 1. 创建丰富的题目库
        int questionCount = 0;
        for (int kp = 0; kp < 5; kp++) {
            for (Question.QuestionType type : Arrays.asList(
                    Question.QuestionType.SINGLE_CHOICE,
                    Question.QuestionType.MULTI_CHOICE,
                    Question.QuestionType.FILL_IN_BLANK)) {
                for (int difficulty = 1; difficulty <= 5; difficulty++) {
                    createQuestion("题目" + (++questionCount), testCourse,
                            knowledgePoints[kp], type, difficulty);
                }
            }
        }

        // 2. 执行智能组卷
        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(
                knowledgePoints[0].getId(),
                knowledgePoints[1].getId(),
                knowledgePoints[2].getId()
        );
        request.typeList = Arrays.asList("SINGLE_CHOICE", "MULTI_CHOICE");
        request.minDifficulty = 2;
        request.maxDifficulty = 4;
        request.totalQuestions = 15;
        request.totalPoints = 150;
        request.quizTitle = "完整流程测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        // 3. 验证结果
        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("完整流程测试", response.getTitle());
        assertEquals(150, response.getTotalPoints());

        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(15, quiz.getQuestions().size());
        assertEquals(testTeacher.getTeacherId(), quiz.getCreator().getTeacherId());
        assertEquals(testCourse.getCourseId(), quiz.getCourse().getCourseId());

        // 4. 验证题目满足所有条件
        Set<Long> questionIds = new HashSet<>();
        for (Question question : quiz.getQuestions()) {
            // 验证不重复
            assertFalse(questionIds.contains(question.getId()), "题目不应该重复");
            questionIds.add(question.getId());

            // 验证知识点
            assertTrue(request.knowledgePointIds.contains(question.getKnowledgePoint().getId()));

            // 验证题型
            assertTrue(question.getType() == Question.QuestionType.SINGLE_CHOICE ||
                      question.getType() == Question.QuestionType.MULTI_CHOICE);

            // 验证难度
            assertNotNull(question.getDifficulty());
            assertTrue(question.getDifficulty() >= 2 && question.getDifficulty() <= 4);
        }

        // 刷新以确保所有更新都提交到数据库
        quizRepository.flush();

        // 5. 验证分数总和
        int totalScore = 0;
        System.out.println("[DEBUG] testCompleteAutoGenerateFlow: 开始验证分数, 期望总分数=" + request.totalPoints);
        for (Question question : quiz.getQuestions()) {
            Integer score = quizRepository.findScoreByQuizIdAndQuestionId(quiz.getId(), question.getId());
            System.out.println("[DEBUG] testCompleteAutoGenerateFlow: questionId=" + question.getId() + 
                    ", 查询到的分数=" + score);
            if (score != null) {
                totalScore += score;
            }
        }
        System.out.println("[DEBUG] testCompleteAutoGenerateFlow: 分数总和=" + totalScore + ", 期望=" + request.totalPoints);
        assertEquals(request.totalPoints, totalScore, "分数总和应该等于请求的总分数");
    }

    /**
     * 集成测试2: 测试知识点平衡分配
     * 验证多个知识点时题目能够平衡分配
     */
    @Test
    void testKnowledgePointBalancedDistribution() {
        // 为每个知识点创建10道题目
        for (int kp = 0; kp < 5; kp++) {
            for (int i = 1; i <= 10; i++) {
                createQuestion("KP" + (kp + 1) + "题目" + i, testCourse,
                        knowledgePoints[kp], Question.QuestionType.SINGLE_CHOICE, 1);
            }
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(
                knowledgePoints[0].getId(),
                knowledgePoints[1].getId(),
                knowledgePoints[2].getId(),
                knowledgePoints[3].getId(),
                knowledgePoints[4].getId()
        );
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 10; // 从5个知识点中选择10道题
        request.totalPoints = 100;
        request.quizTitle = "知识点平衡测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(10, quiz.getQuestions().size());

        // 验证至少从3个知识点中选择题目（平衡分配）
        long distinctKnowledgePoints = quiz.getQuestions().stream()
                .map(q -> q.getKnowledgePoint().getId())
                .distinct()
                .count();
        assertTrue(distinctKnowledgePoints >= 3, "应该从至少3个知识点中选择题目");
    }

    /**
     * 集成测试3: 测试题型平衡分配
     * 验证多种题型时题目能够平衡分配
     */
    @Test
    void testTypeBalancedDistribution() {
        // 创建每种题型各10道题目
        for (Question.QuestionType type : Arrays.asList(
                Question.QuestionType.SINGLE_CHOICE,
                Question.QuestionType.MULTI_CHOICE,
                Question.QuestionType.FILL_IN_BLANK,
                Question.QuestionType.SHORT_ANSWER)) {
            for (int i = 1; i <= 10; i++) {
                createQuestion(type.name() + "题目" + i, testCourse,
                        knowledgePoints[0], type, 1);
            }
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoints[0].getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE", "MULTI_CHOICE", "FILL_IN_BLANK", "SHORT_ANSWER");
        request.totalQuestions = 8; // 从4种题型中选择8道题
        request.totalPoints = 100;
        request.quizTitle = "题型平衡测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(8, quiz.getQuestions().size());

        // 验证至少包含3种题型（平衡分配）
        long distinctTypes = quiz.getQuestions().stream()
                .map(Question::getType)
                .distinct()
                .count();
        assertTrue(distinctTypes >= 3, "应该包含至少3种题型");
    }

    /**
     * 集成测试4: 测试极端情况 - 大量题目选择少量
     */
    @Test
    void testLargePoolSmallSelection() {
        // 创建100道题目
        for (int i = 1; i <= 100; i++) {
            createQuestion("题目" + i, testCourse, knowledgePoints[0],
                    Question.QuestionType.SINGLE_CHOICE, 1);
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoints[0].getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 5; // 从100道中选择5道
        request.totalPoints = 100;
        request.quizTitle = "大量选择少量测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(5, quiz.getQuestions().size());

        // 验证没有重复
        Set<Long> questionIds = new HashSet<>();
        for (Question question : quiz.getQuestions()) {
            assertFalse(questionIds.contains(question.getId()));
            questionIds.add(question.getId());
        }
    }

    /**
     * 集成测试5: 测试极端情况 - 少量题目选择全部
     */
    @Test
    void testSmallPoolSelectAll() {
        // 创建3道题目
        for (int i = 1; i <= 3; i++) {
            createQuestion("题目" + i, testCourse, knowledgePoints[0],
                    Question.QuestionType.SINGLE_CHOICE, 1);
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoints[0].getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 3; // 选择全部3道
        request.totalPoints = 100;
        request.quizTitle = "少量选择全部测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(3, quiz.getQuestions().size());
    }

    /**
     * 集成测试6: 测试复杂条件组合
     * 同时使用知识点、题型、难度筛选
     */
    @Test
    void testComplexFilterCombination() {
        // 创建复杂的题目库
        int count = 0;
        for (int kp = 0; kp < 3; kp++) {
            for (Question.QuestionType type : Arrays.asList(
                    Question.QuestionType.SINGLE_CHOICE,
                    Question.QuestionType.MULTI_CHOICE)) {
                for (int diff = 1; diff <= 5; diff++) {
                    createQuestion("Q" + (++count), testCourse,
                            knowledgePoints[kp], type, diff);
                }
            }
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(
                knowledgePoints[0].getId(),
                knowledgePoints[1].getId()
        );
        request.typeList = Arrays.asList("SINGLE_CHOICE", "MULTI_CHOICE");
        request.minDifficulty = 2;
        request.maxDifficulty = 4;
        request.totalQuestions = 12;
        request.totalPoints = 120;
        request.quizTitle = "复杂条件测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(12, quiz.getQuestions().size());

        // 验证所有题目都满足条件
        for (Question question : quiz.getQuestions()) {
            assertTrue(request.knowledgePointIds.contains(question.getKnowledgePoint().getId()));
            assertTrue(question.getType() == Question.QuestionType.SINGLE_CHOICE ||
                      question.getType() == Question.QuestionType.MULTI_CHOICE);
            assertTrue(question.getDifficulty() >= 2 && question.getDifficulty() <= 4);
        }
    }

    /**
     * 集成测试7: 测试分数分配的边界情况
     * 验证分数不能被整除时的处理
     */
    @Test
    void testScoreDistributionEdgeCases() {
        // 创建7道题目，总分100
        for (int i = 1; i <= 7; i++) {
            createQuestion("题目" + i, testCourse, knowledgePoints[0],
                    Question.QuestionType.SINGLE_CHOICE, 1);
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoints[0].getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 7;
        request.totalPoints = 100; // 100 / 7 = 14.28...
        request.quizTitle = "分数分配边界测试";

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        
        // 刷新以确保所有更新都提交到数据库
        quizRepository.flush();
        
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(7, quiz.getQuestions().size());

        // 验证分数总和等于请求的总分数
        int totalScore = 0;
        System.out.println("[DEBUG] testScoreDistributionEdgeCases: 开始验证分数, 期望总分数=" + request.totalPoints);
        for (Question question : quiz.getQuestions()) {
            Integer score = quizRepository.findScoreByQuizIdAndQuestionId(quiz.getId(), question.getId());
            System.out.println("[DEBUG] testScoreDistributionEdgeCases: questionId=" + question.getId() + 
                    ", 查询到的分数=" + score);
            if (score != null) {
                totalScore += score;
            }
        }
        System.out.println("[DEBUG] testScoreDistributionEdgeCases: 分数总和=" + totalScore + ", 期望=" + request.totalPoints);
        assertEquals(request.totalPoints, totalScore, "分数总和应该等于请求的总分数");
    }
}

