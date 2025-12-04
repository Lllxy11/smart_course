package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuestionRequest;
import com.example.smartlearn.dto.response.QuestionResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.QuestionVersion;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuestionVersionRepository;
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
 * 题目版本管理测试类
 * 测试题目的版本历史记录功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuestionVersionManagementTest {

    @Autowired
    private QuestionBankService questionBankService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuestionVersionRepository questionVersionRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        questionVersionRepository.deleteAll();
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
        testKnowledgePoint = new KnowledgePoint();
        testKnowledgePoint.setName("测试知识点");
        testKnowledgePoint.setCourse(testCourse);
        testKnowledgePoint = knowledgePointRepository.save(testKnowledgePoint);
    }

    /**
     * 测试更新题目时自动创建版本记录
     */
    @Test
    void testUpdateQuestion_CreatesVersion() {
        // 创建初始题目
        QuestionRequest createRequest = new QuestionRequest();
        createRequest.setCourseId(testCourse.getCourseId());
        createRequest.setKnowledgePointId(testKnowledgePoint.getId());
        createRequest.setType("SINGLE_CHOICE");
        createRequest.setBody("初始题目内容");
        createRequest.setDifficulty(1);

        QuestionResponse created = questionBankService.createQuestion(createRequest, testTeacher.getTeacherId());
        Long questionId = created.getId();

        // 验证初始时没有版本记录
        List<QuestionVersion> versions = questionVersionRepository
                .findByQuestionIdOrderByVersionNumberDesc(questionId);
        assertEquals(0, versions.size());

        // 更新题目
        QuestionRequest updateRequest = new QuestionRequest();
        updateRequest.setCourseId(testCourse.getCourseId());
        updateRequest.setKnowledgePointId(testKnowledgePoint.getId());
        updateRequest.setType("SINGLE_CHOICE");
        updateRequest.setBody("更新后的题目内容");
        updateRequest.setDifficulty(2);

        questionBankService.updateQuestion(questionId, updateRequest, testTeacher.getTeacherId());

        // 验证创建了版本记录
        versions = questionVersionRepository.findByQuestionIdOrderByVersionNumberDesc(questionId);
        assertEquals(1, versions.size());

        QuestionVersion version = versions.get(0);
        assertEquals(1, version.getVersionNumber());
        assertEquals("初始题目内容", version.getBody()); // 保存的是更新前的内容
        assertEquals(1, version.getDifficulty().intValue());
        assertEquals(testTeacher.getTeacherId(), version.getModifiedBy());
        assertNotNull(version.getModifiedAt());
    }

    /**
     * 测试多次更新题目创建多个版本
     */
    @Test
    void testUpdateQuestion_MultipleVersions() {
        // 创建初始题目
        QuestionRequest createRequest = new QuestionRequest();
        createRequest.setCourseId(testCourse.getCourseId());
        createRequest.setKnowledgePointId(testKnowledgePoint.getId());
        createRequest.setType("SINGLE_CHOICE");
        createRequest.setBody("版本1");
        createRequest.setDifficulty(1);

        QuestionResponse created = questionBankService.createQuestion(createRequest, testTeacher.getTeacherId());
        Long questionId = created.getId();

        // 第一次更新
        QuestionRequest updateRequest1 = new QuestionRequest();
        updateRequest1.setCourseId(testCourse.getCourseId());
        updateRequest1.setKnowledgePointId(testKnowledgePoint.getId());
        updateRequest1.setType("SINGLE_CHOICE");
        updateRequest1.setBody("版本2");
        updateRequest1.setDifficulty(2);
        questionBankService.updateQuestion(questionId, updateRequest1, testTeacher.getTeacherId());

        // 第二次更新
        QuestionRequest updateRequest2 = new QuestionRequest();
        updateRequest2.setCourseId(testCourse.getCourseId());
        updateRequest2.setKnowledgePointId(testKnowledgePoint.getId());
        updateRequest2.setType("SINGLE_CHOICE");
        updateRequest2.setBody("版本3");
        updateRequest2.setDifficulty(3);
        questionBankService.updateQuestion(questionId, updateRequest2, testTeacher.getTeacherId());

        // 验证创建了2个版本记录
        List<QuestionVersion> versions = questionVersionRepository
                .findByQuestionIdOrderByVersionNumberDesc(questionId);
        assertEquals(2, versions.size());

        // 验证版本号递增
        assertEquals(2, versions.get(0).getVersionNumber()); // 最新版本
        assertEquals(1, versions.get(1).getVersionNumber()); // 旧版本

        // 验证版本内容
        assertEquals("版本2", versions.get(0).getBody()); // 第二次更新前的内容
        assertEquals("版本1", versions.get(1).getBody()); // 第一次更新前的内容
    }

    /**
     * 测试获取题目版本历史
     */
    @Test
    void testGetQuestionVersions() {
        // 创建并更新题目
        QuestionRequest createRequest = new QuestionRequest();
        createRequest.setCourseId(testCourse.getCourseId());
        createRequest.setKnowledgePointId(testKnowledgePoint.getId());
        createRequest.setType("SINGLE_CHOICE");
        createRequest.setBody("初始内容");
        createRequest.setDifficulty(1);

        QuestionResponse created = questionBankService.createQuestion(createRequest, testTeacher.getTeacherId());
        Long questionId = created.getId();

        // 更新题目
        QuestionRequest updateRequest = new QuestionRequest();
        updateRequest.setCourseId(testCourse.getCourseId());
        updateRequest.setKnowledgePointId(testKnowledgePoint.getId());
        updateRequest.setType("SINGLE_CHOICE");
        updateRequest.setBody("更新内容");
        updateRequest.setDifficulty(2);
        questionBankService.updateQuestion(questionId, updateRequest, testTeacher.getTeacherId());

        // 获取版本历史
        List<QuestionBankService.QuestionVersionResponse> versions = 
                questionBankService.getQuestionVersions(questionId, testTeacher.getTeacherId());

        assertNotNull(versions);
        assertEquals(1, versions.size());

        QuestionBankService.QuestionVersionResponse version = versions.get(0);
        assertEquals(1, version.getVersionNumber());
        assertEquals("初始内容", version.getBody());
        assertEquals(1, version.getDifficulty().intValue());
        assertEquals(testTeacher.getTeacherId(), version.getModifiedBy());
        assertNotNull(version.getModifiedAt());
    }

    /**
     * 测试权限验证 - 其他教师无法查看版本历史
     */
    @Test
    void testGetQuestionVersions_PermissionDenied() {
        // 创建题目
        QuestionRequest createRequest = new QuestionRequest();
        createRequest.setCourseId(testCourse.getCourseId());
        createRequest.setKnowledgePointId(testKnowledgePoint.getId());
        createRequest.setType("SINGLE_CHOICE");
        createRequest.setBody("测试题目");
        createRequest.setDifficulty(1);

        QuestionResponse created = questionBankService.createQuestion(createRequest, testTeacher.getTeacherId());
        Long questionId = created.getId();

        // 创建其他教师
        final Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        teacherRepository.save(otherTeacher);

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            questionBankService.getQuestionVersions(questionId, otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试题目不存在的情况
     */
    @Test
    void testGetQuestionVersions_QuestionNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            questionBankService.getQuestionVersions(99999L, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试版本记录包含完整信息
     */
    @Test
    void testVersionRecord_CompleteInformation() {
        // 创建题目
        QuestionRequest createRequest = new QuestionRequest();
        createRequest.setCourseId(testCourse.getCourseId());
        createRequest.setKnowledgePointId(testKnowledgePoint.getId());
        createRequest.setType("SINGLE_CHOICE");
        createRequest.setBody("初始内容");
        createRequest.setDifficulty(1);

        QuestionResponse created = questionBankService.createQuestion(createRequest, testTeacher.getTeacherId());
        Long questionId = created.getId();

        // 更新题目
        QuestionRequest updateRequest = new QuestionRequest();
        updateRequest.setCourseId(testCourse.getCourseId());
        updateRequest.setKnowledgePointId(testKnowledgePoint.getId());
        updateRequest.setType("MULTI_CHOICE"); // 改变题型
        updateRequest.setBody("更新内容");
        updateRequest.setDifficulty(3); // 改变难度
        questionBankService.updateQuestion(questionId, updateRequest, testTeacher.getTeacherId());

        // 验证版本记录
        List<QuestionVersion> versions = questionVersionRepository
                .findByQuestionIdOrderByVersionNumberDesc(questionId);
        assertEquals(1, versions.size());

        QuestionVersion version = versions.get(0);
        assertEquals("初始内容", version.getBody());
        assertEquals(1, version.getDifficulty().intValue());
        assertEquals(Question.QuestionType.SINGLE_CHOICE, version.getType());
        assertEquals(testKnowledgePoint.getId(), version.getKnowledgePoint().getId());
        assertEquals(testTeacher.getTeacherId(), version.getModifiedBy());
        assertNotNull(version.getModifiedAt());
    }
}

