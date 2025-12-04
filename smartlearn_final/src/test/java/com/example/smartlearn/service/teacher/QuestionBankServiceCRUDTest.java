package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuestionFilterRequest;
import com.example.smartlearn.dto.request.QuestionRequest;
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
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 题目增删改查服务测试类
 * 测试题目的创建、查询、更新、删除功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestionBankServiceCRUDTest {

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
    private Course testCourse;
    private Course otherCourse;
    private KnowledgePoint testKnowledgePoint;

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
        testCourse = new Course();
        testCourse.setName("测试课程");
        testCourse.setTeacherId(testTeacher.getTeacherId());
        testCourse = courseRepository.save(testCourse);

        otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(otherTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        // 创建测试知识点
        testKnowledgePoint = new KnowledgePoint();
        testKnowledgePoint.setName("测试知识点");
        testKnowledgePoint.setCourse(testCourse);
        testKnowledgePoint = knowledgePointRepository.save(testKnowledgePoint);
    }

    /**
     * 测试1: 创建题目 - 成功
     */
    @Test
    void testCreateQuestion_Success() {
        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setKnowledgePointId(testKnowledgePoint.getId());
        request.setType("SINGLE_CHOICE");
        request.setBody("这是一道测试题目？");
        request.setDifficulty(2);

        QuestionResponse response = questionBankService.createQuestion(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("这是一道测试题目？", response.getBody());
        assertEquals(2, response.getDifficulty());
        assertEquals("SINGLE_CHOICE", response.getType());
        assertEquals(testCourse.getCourseId(), response.getCourseId());
        assertEquals(testKnowledgePoint.getId(), response.getKnowledgePointId());
    }

    /**
     * 测试2: 创建题目 - 无知识点
     */
    @Test
    void testCreateQuestion_WithoutKnowledgePoint() {
        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setKnowledgePointId(null);
        request.setType("MULTI_CHOICE");
        request.setBody("这是一道没有知识点的题目？");
        request.setDifficulty(3);

        QuestionResponse response = questionBankService.createQuestion(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
        assertNull(response.getKnowledgePointId());
    }

    /**
     * 测试3: 创建题目 - 权限验证失败
     */
    @Test
    void testCreateQuestion_Unauthorized() {
        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setType("SINGLE_CHOICE");
        request.setBody("测试题目");
        request.setDifficulty(1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.createQuestion(request, otherTeacher.getTeacherId());
        });

        assertEquals("您没有权限在此课程下创建题目", exception.getMessage());
    }

    /**
     * 测试4: 创建题目 - 课程不存在
     */
    @Test
    void testCreateQuestion_CourseNotFound() {
        QuestionRequest request = new QuestionRequest();
        request.setCourseId(99999L);
        request.setType("SINGLE_CHOICE");
        request.setBody("测试题目");
        request.setDifficulty(1);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.createQuestion(request, testTeacher.getTeacherId());
        });

        assertEquals("课程不存在", exception.getMessage());
    }

    /**
     * 测试5: 创建题目 - 知识点不属于课程
     */
    @Test
    void testCreateQuestion_KnowledgePointNotInCourse() {
        // 创建另一个课程的知识点
        KnowledgePoint otherKp = new KnowledgePoint();
        otherKp.setName("其他知识点");
        otherKp.setCourse(otherCourse);
        otherKp = knowledgePointRepository.save(otherKp);

        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setKnowledgePointId(otherKp.getId());
        request.setType("SINGLE_CHOICE");
        request.setBody("测试题目");
        request.setDifficulty(1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.createQuestion(request, testTeacher.getTeacherId());
        });

        assertEquals("知识点不属于指定课程", exception.getMessage());
    }

    /**
     * 测试6: 查询题目 - 按课程查询
     */
    @Test
    void testGetQuestions_ByCourse() {
        // 创建测试题目
        createTestQuestion("题目1", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createTestQuestion("题目2", testCourse, testKnowledgePoint, Question.QuestionType.MULTI_CHOICE, 2);
        createTestQuestion("题目3", otherCourse, null, Question.QuestionType.SINGLE_CHOICE, 1);

        QuestionFilterRequest filter = new QuestionFilterRequest();
        filter.setCourseId(testCourse.getCourseId());
        filter.setPage(0);
        filter.setSize(10);

        Page<QuestionResponse> result = questionBankService.getQuestions(filter, testTeacher.getTeacherId());

        assertNotNull(result);
        assertEquals(2, result.getTotalElements()); // 只返回当前教师课程下的题目
    }

    /**
     * 测试7: 查询题目 - 按知识点查询
     */
    @Test
    void testGetQuestions_ByKnowledgePoint() {
        // 创建测试题目
        createTestQuestion("题目1", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createTestQuestion("题目2", testCourse, testKnowledgePoint, Question.QuestionType.MULTI_CHOICE, 2);
        
        KnowledgePoint kp2 = new KnowledgePoint();
        kp2.setName("知识点2");
        kp2.setCourse(testCourse);
        kp2 = knowledgePointRepository.save(kp2);
        createTestQuestion("题目3", testCourse, kp2, Question.QuestionType.SINGLE_CHOICE, 1);

        QuestionFilterRequest filter = new QuestionFilterRequest();
        filter.setCourseId(testCourse.getCourseId());
        filter.setKnowledgePointId(testKnowledgePoint.getId());
        filter.setPage(0);
        filter.setSize(10);

        Page<QuestionResponse> result = questionBankService.getQuestions(filter, testTeacher.getTeacherId());

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
    }

    /**
     * 测试8: 查询题目 - 按题型查询
     */
    @Test
    void testGetQuestions_ByType() {
        // 创建测试题目
        createTestQuestion("题目1", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createTestQuestion("题目2", testCourse, testKnowledgePoint, Question.QuestionType.MULTI_CHOICE, 2);
        createTestQuestion("题目3", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 3);

        QuestionFilterRequest filter = new QuestionFilterRequest();
        filter.setCourseId(testCourse.getCourseId());
        filter.setType("SINGLE_CHOICE");
        filter.setPage(0);
        filter.setSize(10);

        Page<QuestionResponse> result = questionBankService.getQuestions(filter, testTeacher.getTeacherId());

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        result.getContent().forEach(q -> assertEquals("SINGLE_CHOICE", q.getType()));
    }

    /**
     * 测试9: 查询题目 - 按难度查询
     */
    @Test
    void testGetQuestions_ByDifficulty() {
        // 创建测试题目
        createTestQuestion("题目1", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createTestQuestion("题目2", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 2);
        createTestQuestion("题目3", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 2);

        QuestionFilterRequest filter = new QuestionFilterRequest();
        filter.setCourseId(testCourse.getCourseId());
        filter.setDifficulty(2);
        filter.setPage(0);
        filter.setSize(10);

        Page<QuestionResponse> result = questionBankService.getQuestions(filter, testTeacher.getTeacherId());

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        result.getContent().forEach(q -> assertEquals(2, q.getDifficulty()));
    }

    /**
     * 测试10: 查询题目 - 关键词搜索
     */
    @Test
    void testGetQuestions_ByKeyword() {
        // 创建测试题目
        createTestQuestion("什么是Java？", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createTestQuestion("什么是Python？", testCourse, testKnowledgePoint, Question.QuestionType.SINGLE_CHOICE, 1);
        createTestQuestion("Java的特点是什么？", testCourse, testKnowledgePoint, Question.QuestionType.MULTI_CHOICE, 2);

        QuestionFilterRequest filter = new QuestionFilterRequest();
        filter.setCourseId(testCourse.getCourseId());
        filter.setKeyword("Java");
        filter.setPage(0);
        filter.setSize(10);

        Page<QuestionResponse> result = questionBankService.getQuestions(filter, testTeacher.getTeacherId());

        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        result.getContent().forEach(q -> assertTrue(q.getBody().contains("Java")));
    }

    /**
     * 测试11: 获取题目详情 - 成功
     */
    @Test
    void testGetQuestionById_Success() {
        Question question = createTestQuestion("测试题目", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 2);

        QuestionResponse response = questionBankService.getQuestionById(question.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(question.getId(), response.getId());
        assertEquals("测试题目", response.getBody());
        assertEquals(2, response.getDifficulty());
    }

    /**
     * 测试12: 获取题目详情 - 权限验证失败
     */
    @Test
    void testGetQuestionById_Unauthorized() {
        Question question = createTestQuestion("测试题目", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionById(question.getId(), otherTeacher.getTeacherId());
        });

        assertEquals("您没有权限查看此题目", exception.getMessage());
    }

    /**
     * 测试13: 获取题目详情 - 题目不存在
     */
    @Test
    void testGetQuestionById_NotFound() {
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.getQuestionById(99999L, testTeacher.getTeacherId());
        });

        assertEquals("题目不存在", exception.getMessage());
    }

    /**
     * 测试14: 更新题目 - 成功
     */
    @Test
    void testUpdateQuestion_Success() {
        Question question = createTestQuestion("原始题目", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setKnowledgePointId(testKnowledgePoint.getId());
        request.setType("MULTI_CHOICE");
        request.setBody("更新后的题目");
        request.setDifficulty(3);

        QuestionResponse response = questionBankService.updateQuestion(question.getId(), request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(question.getId(), response.getId());
        assertEquals("更新后的题目", response.getBody());
        assertEquals(3, response.getDifficulty());
        assertEquals("MULTI_CHOICE", response.getType());
    }

    /**
     * 测试15: 更新题目 - 权限验证失败
     */
    @Test
    void testUpdateQuestion_Unauthorized() {
        Question question = createTestQuestion("测试题目", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setType("SINGLE_CHOICE");
        request.setBody("更新后的题目");
        request.setDifficulty(2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.updateQuestion(question.getId(), request, otherTeacher.getTeacherId());
        });

        assertEquals("您没有权限修改此题目", exception.getMessage());
    }

    /**
     * 测试16: 更新题目 - 题目不存在
     */
    @Test
    void testUpdateQuestion_NotFound() {
        QuestionRequest request = new QuestionRequest();
        request.setCourseId(testCourse.getCourseId());
        request.setType("SINGLE_CHOICE");
        request.setBody("更新后的题目");
        request.setDifficulty(2);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.updateQuestion(99999L, request, testTeacher.getTeacherId());
        });

        assertEquals("题目不存在", exception.getMessage());
    }

    /**
     * 测试17: 删除题目 - 成功
     */
    @Test
    void testDeleteQuestion_Success() {
        Question question = createTestQuestion("待删除题目", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        assertTrue(questionRepository.existsById(question.getId()));

        questionBankService.deleteQuestion(question.getId(), testTeacher.getTeacherId());

        assertFalse(questionRepository.existsById(question.getId()));
    }

    /**
     * 测试18: 删除题目 - 权限验证失败
     */
    @Test
    void testDeleteQuestion_Unauthorized() {
        Question question = createTestQuestion("测试题目", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.deleteQuestion(question.getId(), otherTeacher.getTeacherId());
        });

        assertEquals("您没有权限删除此题目", exception.getMessage());
    }

    /**
     * 测试19: 删除题目 - 题目不存在
     */
    @Test
    void testDeleteQuestion_NotFound() {
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.deleteQuestion(99999L, testTeacher.getTeacherId());
        });

        assertEquals("题目不存在", exception.getMessage());
    }

    /**
     * 测试20: 批量删除题目 - 成功
     */
    @Test
    void testBatchDeleteQuestions_Success() {
        Question q1 = createTestQuestion("题目1", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        Question q2 = createTestQuestion("题目2", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        Question q3 = createTestQuestion("题目3", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        List<Long> ids = Arrays.asList(q1.getId(), q2.getId(), q3.getId());

        questionBankService.deleteQuestions(ids, testTeacher.getTeacherId());

        assertFalse(questionRepository.existsById(q1.getId()));
        assertFalse(questionRepository.existsById(q2.getId()));
        assertFalse(questionRepository.existsById(q3.getId()));
    }

    /**
     * 测试21: 批量删除题目 - 部分权限验证失败
     */
    @Test
    void testBatchDeleteQuestions_PartialUnauthorized() {
        Question q1 = createTestQuestion("题目1", testCourse, testKnowledgePoint, 
                Question.QuestionType.SINGLE_CHOICE, 1);
        Question q2 = createTestQuestion("题目2", otherCourse, null, 
                Question.QuestionType.SINGLE_CHOICE, 1);

        List<Long> ids = Arrays.asList(q1.getId(), q2.getId());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.deleteQuestions(ids, testTeacher.getTeacherId());
        });

        assertTrue(exception.getMessage().contains("您没有权限删除题目ID"));
    }

    /**
     * 辅助方法：创建测试题目
     */
    private Question createTestQuestion(String body, Course course, KnowledgePoint knowledgePoint,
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

