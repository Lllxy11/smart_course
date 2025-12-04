package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.QuestionResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 题目查询服务测试类
 * 测试题目按知识点、题型、难度等查询功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestionBankServiceSearchTest {

    @Autowired
    private QuestionBankService questionBankService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    private Teacher testTeacher;
    private Teacher otherTeacher;
    private Course testCourse1;
    private Course testCourse2;
    private KnowledgePoint knowledgePoint1;
    private KnowledgePoint knowledgePoint2;

    @BeforeEach
    void setUp() {
        // 清理测试数据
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
        testCourse2.setTeacherId(otherTeacher.getTeacherId());
        testCourse2 = courseRepository.save(testCourse2);

        // 创建测试知识点
        knowledgePoint1 = new KnowledgePoint();
        knowledgePoint1.setName("知识点1");
        knowledgePoint1.setCourse(testCourse1);
        knowledgePoint1 = knowledgePointRepository.save(knowledgePoint1);

        knowledgePoint2 = new KnowledgePoint();
        knowledgePoint2.setName("知识点2");
        knowledgePoint2.setCourse(testCourse1);
        knowledgePoint2 = knowledgePointRepository.save(knowledgePoint2);

        // 创建不同题型的题目
        createQuestion("单选题", testCourse1, knowledgePoint1,
                Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("多选题", testCourse1, knowledgePoint1,
                Question.QuestionType.MULTI_CHOICE, 2);
        createQuestion("填空题", testCourse1, knowledgePoint2,
                Question.QuestionType.FILL_IN_BLANK, 3);
        createQuestion("简答题", testCourse1, knowledgePoint2,
                Question.QuestionType.SHORT_ANSWER, 4);

        // 创建其他难度的题目
        createQuestion("简单题", testCourse1, knowledgePoint1,
                Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("中等题", testCourse1, knowledgePoint1,
                Question.QuestionType.SINGLE_CHOICE, 3);
        createQuestion("困难题", testCourse1, knowledgePoint2,
                Question.QuestionType.SHORT_ANSWER, 5);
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
     * 测试按知识点查询题目
     */
    @Test
    void testGetQuestionsByKnowledgePoint() {
        List<QuestionResponse> results = questionBankService.getQuestionsByKnowledgePoint(
                knowledgePoint1.getId(), testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 3, "知识点1下应该有至少3道题目");
        
        // 验证所有题目都属于指定知识点
        results.forEach(question -> {
            assertEquals(knowledgePoint1.getId(), question.getKnowledgePointId());
        });
    }

    /**
     * 测试按知识点查询题目 - 知识点2
     */
    @Test
    void testGetQuestionsByKnowledgePoint_KnowledgePoint2() {
        List<QuestionResponse> results = questionBankService.getQuestionsByKnowledgePoint(
                knowledgePoint2.getId(), testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 3, "知识点2下应该有至少3道题目");
    }

    /**
     * 测试按知识点查询题目 - 权限验证
     */
    @Test
    void testGetQuestionsByKnowledgePoint_PermissionDenied() {
        // 创建其他教师的知识点
        final KnowledgePoint otherKp = new KnowledgePoint();
        otherKp.setName("其他教师的知识点");
        otherKp.setCourse(testCourse2);
        final Long otherKpId = knowledgePointRepository.save(otherKp).getId();

        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionsByKnowledgePoint(otherKpId, testTeacher.getTeacherId());
        }, "应该抛出权限异常");
    }

    /**
     * 测试按知识点查询题目 - 知识点不存在
     */
    @Test
    void testGetQuestionsByKnowledgePoint_NotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.getQuestionsByKnowledgePoint(99999L, testTeacher.getTeacherId());
        }, "应该抛出资源不存在异常");
    }

    /**
     * 测试按题型查询题目 - 单选题
     */
    @Test
    void testGetQuestionsByType_SingleChoice() {
        List<QuestionResponse> results = questionBankService.getQuestionsByType(
                "SINGLE_CHOICE", testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 3, "应该有至少3道单选题");
        
        // 验证所有题目都是单选题
        results.forEach(question -> {
            assertEquals("SINGLE_CHOICE", question.getType());
        });
    }

    /**
     * 测试按题型查询题目 - 多选题
     */
    @Test
    void testGetQuestionsByType_MultiChoice() {
        List<QuestionResponse> results = questionBankService.getQuestionsByType(
                "MULTI_CHOICE", testTeacher.getTeacherId());

        assertNotNull(results);
        assertEquals(1, results.size(), "应该有1道多选题");
        assertEquals("MULTI_CHOICE", results.get(0).getType());
    }

    /**
     * 测试按题型查询题目 - 填空题
     */
    @Test
    void testGetQuestionsByType_FillInBlank() {
        List<QuestionResponse> results = questionBankService.getQuestionsByType(
                "FILL_IN_BLANK", testTeacher.getTeacherId());

        assertNotNull(results);
        assertEquals(1, results.size(), "应该有1道填空题");
        assertEquals("FILL_IN_BLANK", results.get(0).getType());
    }

    /**
     * 测试按题型查询题目 - 简答题
     */
    @Test
    void testGetQuestionsByType_ShortAnswer() {
        List<QuestionResponse> results = questionBankService.getQuestionsByType(
                "SHORT_ANSWER", testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 2, "应该有至少2道简答题");
    }

    /**
     * 测试按题型查询题目 - 无效题型
     */
    @Test
    void testGetQuestionsByType_InvalidType() {
        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionsByType("INVALID_TYPE", testTeacher.getTeacherId());
        }, "应该抛出无效题型异常");
    }

    /**
     * 测试按难度查询题目 - 难度1
     */
    @Test
    void testGetQuestionsByDifficulty_Level1() {
        List<QuestionResponse> results = questionBankService.getQuestionsByDifficulty(
                1, testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 2, "应该有至少2道难度1的题目");
        
        // 验证所有题目的难度都是1
        results.forEach(question -> {
            assertEquals(1, question.getDifficulty());
        });
    }

    /**
     * 测试按难度查询题目 - 难度3
     */
    @Test
    void testGetQuestionsByDifficulty_Level3() {
        List<QuestionResponse> results = questionBankService.getQuestionsByDifficulty(
                3, testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 2, "应该有至少2道难度3的题目");
    }

    /**
     * 测试按难度查询题目 - 难度5
     */
    @Test
    void testGetQuestionsByDifficulty_Level5() {
        List<QuestionResponse> results = questionBankService.getQuestionsByDifficulty(
                5, testTeacher.getTeacherId());

        assertNotNull(results);
        assertEquals(1, results.size(), "应该有1道难度5的题目");
        assertEquals(5, results.get(0).getDifficulty());
    }

    /**
     * 测试按难度查询题目 - 无效难度
     */
    @Test
    void testGetQuestionsByDifficulty_InvalidDifficulty() {
        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionsByDifficulty(0, testTeacher.getTeacherId());
        }, "难度0应该抛出异常");

        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionsByDifficulty(6, testTeacher.getTeacherId());
        }, "难度6应该抛出异常");
    }

    /**
     * 测试按课程和知识点组合查询 - 只指定课程
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_CourseOnly() {
        List<QuestionResponse> results = questionBankService.getQuestionsByCourseAndKnowledgePoint(
                testCourse1.getCourseId(), null, testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 7, "应该有至少7道题目");
        
        // 验证所有题目都属于指定课程
        results.forEach(question -> {
            assertEquals(testCourse1.getCourseId(), question.getCourseId());
        });
    }

    /**
     * 测试按课程和知识点组合查询 - 课程+知识点
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_CourseAndKnowledgePoint() {
        List<QuestionResponse> results = questionBankService.getQuestionsByCourseAndKnowledgePoint(
                testCourse1.getCourseId(), knowledgePoint1.getId(), testTeacher.getTeacherId());

        assertNotNull(results);
        assertTrue(results.size() >= 3, "应该有至少3道题目");
        
        // 验证所有题目都属于指定课程和知识点
        results.forEach(question -> {
            assertEquals(testCourse1.getCourseId(), question.getCourseId());
            assertEquals(knowledgePoint1.getId(), question.getKnowledgePointId());
        });
    }

    /**
     * 测试按课程和知识点组合查询 - 权限验证
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_PermissionDenied() {
        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionsByCourseAndKnowledgePoint(
                    testCourse2.getCourseId(), null, testTeacher.getTeacherId());
        }, "应该抛出权限异常");
    }

    /**
     * 测试按课程和知识点组合查询 - 知识点不属于课程
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_KnowledgePointNotInCourse() {
        // 创建其他课程的知识点
        final KnowledgePoint otherKp = new KnowledgePoint();
        otherKp.setName("其他课程的知识点");
        otherKp.setCourse(testCourse2);
        final Long otherKpId = knowledgePointRepository.save(otherKp).getId();

        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionsByCourseAndKnowledgePoint(
                    testCourse1.getCourseId(), otherKpId, testTeacher.getTeacherId());
        }, "应该抛出知识点不属于课程的异常");
    }

    /**
     * 测试按课程和知识点组合查询 - 课程不存在
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_CourseNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.getQuestionsByCourseAndKnowledgePoint(
                    99999L, null, testTeacher.getTeacherId());
        }, "应该抛出课程不存在异常");
    }

    /**
     * 测试过滤其他教师的题目
     */
    @Test
    void testGetQuestionsByType_FiltersOtherTeacherQuestions() {
        // 创建其他教师的题目
        Question otherQuestion = new Question();
        otherQuestion.setBody("其他教师的题目");
        otherQuestion.setCourse(testCourse2);
        otherQuestion.setType(Question.QuestionType.SINGLE_CHOICE);
        otherQuestion.setDifficulty(1);
        questionRepository.save(otherQuestion);

        List<QuestionResponse> results = questionBankService.getQuestionsByType(
                "SINGLE_CHOICE", testTeacher.getTeacherId());

        // 验证不包含其他教师的题目
        boolean containsOtherTeacherQuestion = results.stream()
                .anyMatch(q -> q.getBody().equals("其他教师的题目"));
        assertFalse(containsOtherTeacherQuestion, "不应该包含其他教师的题目");
    }
}

