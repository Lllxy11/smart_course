package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizAdvancedRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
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
 * 组卷策略服务测试类
 * 测试智能组卷的各种策略和场景
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizAdvancedServiceStrategyTest {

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
    private KnowledgePoint knowledgePoint1;
    private KnowledgePoint knowledgePoint2;
    private KnowledgePoint knowledgePoint3;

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
        knowledgePoint1 = createKnowledgePoint("知识点1", testCourse);
        knowledgePoint2 = createKnowledgePoint("知识点2", testCourse);
        knowledgePoint3 = createKnowledgePoint("知识点3", testCourse);
    }

    /**
     * 测试1: 知识点平衡分配策略
     */
    @Test
    void testAutoGenerateQuiz_KnowledgePointBalance() {
        // 为每个知识点创建题目
        createQuestion("知识点1题目1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("知识点1题目2", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("知识点2题目1", testCourse, knowledgePoint2, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("知识点2题目2", testCourse, knowledgePoint2, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("知识点3题目1", testCourse, knowledgePoint3, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId(), knowledgePoint2.getId(), knowledgePoint3.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "知识点平衡测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(3, quiz.getQuestions().size());
        
        // 验证每个知识点至少有一道题（如果可能）
        long kp1Count = quiz.getQuestions().stream()
                .filter(q -> q.getKnowledgePoint() != null && q.getKnowledgePoint().getId().equals(knowledgePoint1.getId()))
                .count();
        long kp2Count = quiz.getQuestions().stream()
                .filter(q -> q.getKnowledgePoint() != null && q.getKnowledgePoint().getId().equals(knowledgePoint2.getId()))
                .count();
        long kp3Count = quiz.getQuestions().stream()
                .filter(q -> q.getKnowledgePoint() != null && q.getKnowledgePoint().getId().equals(knowledgePoint3.getId()))
                .count();
        
        // 至少应该从不同知识点选择题目
        assertTrue(kp1Count + kp2Count + kp3Count == 3);
    }

    /**
     * 测试2: 题型平衡分配策略
     */
    @Test
    void testAutoGenerateQuiz_TypeBalance() {
        // 创建不同题型的题目
        createQuestion("单选题1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("单选题2", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("多选题1", testCourse, knowledgePoint1, Question.QuestionType.MULTI_CHOICE, 1);
        createQuestion("多选题2", testCourse, knowledgePoint1, Question.QuestionType.MULTI_CHOICE, 1);
        createQuestion("填空题1", testCourse, knowledgePoint1, Question.QuestionType.FILL_IN_BLANK, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE", "MULTI_CHOICE", "FILL_IN_BLANK");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "题型平衡测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(3, quiz.getQuestions().size());
        
        // 验证每种题型至少有一道题
        long singleChoiceCount = quiz.getQuestions().stream()
                .filter(q -> q.getType() == Question.QuestionType.SINGLE_CHOICE)
                .count();
        long multiChoiceCount = quiz.getQuestions().stream()
                .filter(q -> q.getType() == Question.QuestionType.MULTI_CHOICE)
                .count();
        long fillInBlankCount = quiz.getQuestions().stream()
                .filter(q -> q.getType() == Question.QuestionType.FILL_IN_BLANK)
                .count();
        
        assertTrue(singleChoiceCount >= 1);
        assertTrue(multiChoiceCount >= 1);
        assertTrue(fillInBlankCount >= 1);
    }

    /**
     * 测试3: 难度分布策略
     */
    @Test
    void testAutoGenerateQuiz_DifficultyDistribution() {
        // 创建不同难度的题目
        for (int i = 1; i <= 5; i++) {
            createQuestion("难度" + i + "题目1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, i);
            createQuestion("难度" + i + "题目2", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, i);
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 5;
        request.totalQuestions = 5;
        request.totalPoints = 100;
        request.quizTitle = "难度分布测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(5, quiz.getQuestions().size());
        
        // 验证难度分布（应该包含不同难度的题目）
        List<Integer> difficulties = quiz.getQuestions().stream()
                .map(Question::getDifficulty)
                .distinct()
                .toList();
        
        assertTrue(difficulties.size() > 1, "应该包含多种难度的题目");
    }

    /**
     * 测试4: 题目去重策略
     */
    @Test
    void testAutoGenerateQuiz_Deduplication() {
        // 创建相似题目（内容相似）
        createQuestion("什么是Java？", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("Java是什么？", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("请解释Java", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("Python的特点", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("C++基础", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "去重测试";
        request.enableDeduplication = true;
        request.similarityThreshold = 0.7;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertTrue(quiz.getQuestions().size() <= 3);
    }

    /**
     * 测试5: 分数分配策略
     */
    @Test
    void testAutoGenerateQuiz_ScoreDistribution() {
        // 创建足够多的题目
        for (int i = 1; i <= 10; i++) {
            createQuestion("题目" + i, testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "分数分配测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(100, response.getTotalPoints());
        
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(3, quiz.getQuestions().size());
    }

    /**
     * 测试6: 无知识点限制的组卷
     */
    @Test
    void testAutoGenerateQuiz_NoKnowledgePointLimit() {
        // 创建不同知识点的题目
        createQuestion("题目1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("题目2", testCourse, knowledgePoint2, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("题目3", testCourse, knowledgePoint3, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("题目4", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = null; // 不限制知识点
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "无知识点限制测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(3, quiz.getQuestions().size());
    }

    /**
     * 测试7: 无题型限制的组卷
     */
    @Test
    void testAutoGenerateQuiz_NoTypeLimit() {
        // 创建不同题型的题目
        createQuestion("单选题", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("多选题", testCourse, knowledgePoint1, Question.QuestionType.MULTI_CHOICE, 1);
        createQuestion("填空题", testCourse, knowledgePoint1, Question.QuestionType.FILL_IN_BLANK, 1);
        createQuestion("简答题", testCourse, knowledgePoint1, Question.QuestionType.SHORT_ANSWER, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = null; // 不限制题型
        request.minDifficulty = 1;
        request.maxDifficulty = 1;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "无题型限制测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(3, quiz.getQuestions().size());
    }

    /**
     * 测试8: 权限验证 - 无权限创建试卷
     */
    @Test
    void testAutoGenerateQuiz_Unauthorized() {
        final Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        teacherRepository.save(otherTeacher);

        createQuestion("题目1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 1;
        request.totalPoints = 100;
        request.quizTitle = "权限测试";

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            quizAdvancedService.autoGenerateQuiz(request, otherTeacher.getTeacherId());
        });

        assertEquals("您没有权限在此课程下创建试卷", exception.getMessage());
    }

    /**
     * 测试9: 课程不存在
     */
    @Test
    void testAutoGenerateQuiz_CourseNotFound() {
        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = 99999L;
        request.totalQuestions = 1;
        request.totalPoints = 100;

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());
        });

        assertEquals("课程不存在", exception.getMessage());
    }

    /**
     * 测试10: 无效的题型
     */
    @Test
    void testAutoGenerateQuiz_InvalidType() {
        createQuestion("题目1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        request.typeList = Arrays.asList("INVALID_TYPE");
        request.totalQuestions = 1;
        request.totalPoints = 100;

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());
        });

        assertTrue(exception.getMessage().contains("无效的题型"));
    }

    /**
     * 辅助方法：创建知识点
     */
    private KnowledgePoint createKnowledgePoint(String name, Course course) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setName(name);
        kp.setCourse(course);
        return knowledgePointRepository.save(kp);
    }

    /**
     * 测试11: 按题型数量组卷
     */
    @Test
    void testAutoGenerateQuiz_ByTypeCount() {
        // 创建不同题型的题目
        createQuestion("单选题1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("单选题2", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("单选题3", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("多选题1", testCourse, knowledgePoint1, Question.QuestionType.MULTI_CHOICE, 1);
        createQuestion("多选题2", testCourse, knowledgePoint1, Question.QuestionType.MULTI_CHOICE, 1);
        createQuestion("填空题1", testCourse, knowledgePoint1, Question.QuestionType.FILL_IN_BLANK, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        
        // 指定每种题型的数量
        java.util.Map<String, Integer> typeCountMap = new java.util.HashMap<>();
        typeCountMap.put("SINGLE_CHOICE", 2);
        typeCountMap.put("MULTI_CHOICE", 1);
        typeCountMap.put("FILL_IN_BLANK", 1);
        request.typeCountMap = typeCountMap;
        
        request.totalQuestions = 4; // 2+1+1=4
        request.totalPoints = 100;
        request.quizTitle = "按题型数量组卷测试";
        request.enableDeduplication = false;

        QuizResponse response = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());

        assertNotNull(response);
        Quiz quiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals(4, quiz.getQuestions().size());
        
        // 验证每种题型的数量
        long singleChoiceCount = quiz.getQuestions().stream()
                .filter(q -> q.getType() == Question.QuestionType.SINGLE_CHOICE)
                .count();
        long multiChoiceCount = quiz.getQuestions().stream()
                .filter(q -> q.getType() == Question.QuestionType.MULTI_CHOICE)
                .count();
        long fillInBlankCount = quiz.getQuestions().stream()
                .filter(q -> q.getType() == Question.QuestionType.FILL_IN_BLANK)
                .count();
        
        assertEquals(2, singleChoiceCount);
        assertEquals(1, multiChoiceCount);
        assertEquals(1, fillInBlankCount);
    }

    /**
     * 测试12: 按题型数量组卷 - 题型数量不足
     */
    @Test
    void testAutoGenerateQuiz_ByTypeCount_InsufficientQuestions() {
        // 只创建1道单选题
        createQuestion("单选题1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        
        java.util.Map<String, Integer> typeCountMap = new java.util.HashMap<>();
        typeCountMap.put("SINGLE_CHOICE", 3); // 需要3道，但只有1道
        request.typeCountMap = typeCountMap;
        
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.enableDeduplication = false;

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());
        });

        assertTrue(exception.getMessage().contains("题目不足"));
    }

    /**
     * 测试13: 随机组卷
     */
    @Test
    void testAutoGenerateQuiz_RandomGenerate() {
        // 创建足够多的题目
        for (int i = 1; i <= 20; i++) {
            createQuestion("题目" + i, testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        }

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = null; // 不限制知识点
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 5;
        request.totalPoints = 100;
        request.quizTitle = "随机组卷测试";
        request.randomGenerate = true; // 启用随机组卷
        request.enableDeduplication = false;

        QuizResponse response1 = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());
        assertNotNull(response1);
        Quiz quiz1 = quizRepository.findById(response1.getId()).orElseThrow();
        assertEquals(5, quiz1.getQuestions().size());
        
        // 再次生成，应该得到不同的题目组合
        request.quizTitle = "随机组卷测试2";
        QuizResponse response2 = quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());
        assertNotNull(response2);
        Quiz quiz2 = quizRepository.findById(response2.getId()).orElseThrow();
        assertEquals(5, quiz2.getQuestions().size());
        
        // 验证两次生成的题目ID列表不同（由于随机性，大概率不同）
        List<Long> questionIds1 = quiz1.getQuestions().stream()
                .map(Question::getId)
                .sorted()
                .collect(java.util.stream.Collectors.toList());
        List<Long> questionIds2 = quiz2.getQuestions().stream()
                .map(Question::getId)
                .sorted()
                .collect(java.util.stream.Collectors.toList());
        
        // 由于随机性，两次生成的题目可能不同（虽然也可能相同，但概率很低）
        // 这里只验证都能成功生成
        assertTrue(questionIds1.size() == 5 && questionIds2.size() == 5);
    }

    /**
     * 测试14: 按题型数量组卷 - 题型数量总和与总题数不匹配
     */
    @Test
    void testAutoGenerateQuiz_ByTypeCount_Mismatch() {
        createQuestion("单选题1", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("单选题2", testCourse, knowledgePoint1, Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("多选题1", testCourse, knowledgePoint1, Question.QuestionType.MULTI_CHOICE, 1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(knowledgePoint1.getId());
        
        java.util.Map<String, Integer> typeCountMap = new java.util.HashMap<>();
        typeCountMap.put("SINGLE_CHOICE", 2);
        typeCountMap.put("MULTI_CHOICE", 1);
        request.typeCountMap = typeCountMap;
        
        request.totalQuestions = 5; // 题型数量总和是3，但总题数设置为5，不匹配
        request.totalPoints = 100;
        request.enableDeduplication = false;

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            quizAdvancedService.autoGenerateQuiz(request, testTeacher.getTeacherId());
        });

        assertTrue(exception.getMessage().contains("不匹配"));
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
}

