package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizTemplateRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.dto.response.QuizTemplateResponse;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.QuizTemplate;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.NotificationRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.QuizTemplateRepository;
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
 * 组卷模板服务测试类
 * 测试组卷模板的保存、查询、应用等功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizTemplateServiceTest {

    @Autowired
    private QuizTemplateService quizTemplateService;

    @Autowired
    private QuizTemplateRepository quizTemplateRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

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

    @BeforeEach
    void setUp() {
        // 清理测试数据
        notificationRepository.deleteAllInBatch();
        submissionRepository.deleteAllInBatch();
        taskStudentRepository.deleteAllInBatch();
        taskKnowledgePointRepository.deleteAllInBatch();
        taskResourceRepository.deleteAllInBatch();
        taskReminderConfigRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        quizTemplateRepository.deleteAllInBatch();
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
        for (int i = 1; i <= 10; i++) {
            Question question = new Question();
            question.setBody("测试题目" + i);
            question.setCourse(testCourse);
            question.setKnowledgePoint(testKnowledgePoint);
            question.setType(Question.QuestionType.SINGLE_CHOICE);
            question.setDifficulty(1);
            questionRepository.save(question);
        }
    }

    /**
     * 测试保存组卷模板
     */
    @Test
    void testSaveTemplate() {
        QuizTemplateRequest request = new QuizTemplateRequest();
        request.setName("测试模板");
        request.setDescription("这是一个测试模板");
        request.setCourseId(testCourse.getCourseId());
        request.setKnowledgePointIds(Arrays.asList(testKnowledgePoint.getId()));
        request.setTypeList(Arrays.asList("SINGLE_CHOICE"));
        request.setMinDifficulty(1);
        request.setMaxDifficulty(1);
        request.setTotalQuestions(5);
        request.setTotalPoints(100);
        request.setEnableDeduplication(true);
        request.setSimilarityThreshold(0.7);

        QuizTemplateResponse response = quizTemplateService.saveTemplate(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("测试模板", response.getName());
        assertEquals("这是一个测试模板", response.getDescription());
        assertEquals(testCourse.getCourseId(), response.getCourseId());
        assertEquals(0, response.getUsageCount()); // 初始使用次数为0
    }

    /**
     * 测试保存模板 - 权限验证
     */
    @Test
    void testSaveTemplate_PermissionDenied() {
        // 创建其他教师
        final Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        teacherRepository.save(otherTeacher);

        QuizTemplateRequest request = new QuizTemplateRequest();
        request.setName("测试模板");
        request.setCourseId(testCourse.getCourseId());

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            quizTemplateService.saveTemplate(request, otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试获取模板列表
     */
    @Test
    void testGetTemplates() {
        // 创建多个模板
        createTemplate("模板1", testCourse);
        createTemplate("模板2", testCourse);
        createTemplate("模板3", null); // 不关联课程

        List<QuizTemplateResponse> templates = 
                quizTemplateService.getTemplates(testTeacher.getTeacherId(), null);

        assertNotNull(templates);
        assertEquals(3, templates.size());
    }

    /**
     * 测试按课程筛选模板
     */
    @Test
    void testGetTemplates_ByCourse() {
        // 创建模板
        createTemplate("模板1", testCourse);
        createTemplate("模板2", null);

        List<QuizTemplateResponse> templates = 
                quizTemplateService.getTemplates(testTeacher.getTeacherId(), testCourse.getCourseId());

        assertNotNull(templates);
        assertEquals(1, templates.size());
        assertEquals("模板1", templates.get(0).getName());
    }

    /**
     * 测试获取热门模板
     */
    @Test
    void testGetPopularTemplates() {
        // 创建模板并设置不同的使用次数
        QuizTemplate template1 = createTemplate("模板1", testCourse);
        template1.setUsageCount(5);
        quizTemplateRepository.save(template1);

        QuizTemplate template2 = createTemplate("模板2", testCourse);
        template2.setUsageCount(10);
        quizTemplateRepository.save(template2);

        QuizTemplate template3 = createTemplate("模板3", testCourse);
        template3.setUsageCount(3);
        quizTemplateRepository.save(template3);

        List<QuizTemplateResponse> templates = 
                quizTemplateService.getPopularTemplates(testTeacher.getTeacherId());

        assertNotNull(templates);
        assertTrue(templates.size() >= 3);
        // 应该按使用次数降序排列
        assertEquals("模板2", templates.get(0).getName());
        assertEquals(10, templates.get(0).getUsageCount());
    }

    /**
     * 测试应用模板组卷
     */
    @Test
    void testApplyTemplate() {
        // 创建模板
        QuizTemplate template = createTemplate("测试模板", testCourse);

        // 应用模板组卷
        QuizResponse response = quizTemplateService.applyTemplate(
                template.getId(), 
                testTeacher.getTeacherId(), 
                "应用模板生成的试卷");

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("应用模板生成的试卷", response.getTitle());

        // 验证模板使用次数增加
        QuizTemplate updated = quizTemplateRepository.findById(template.getId()).orElse(null);
        assertNotNull(updated);
        assertEquals(1, updated.getUsageCount());
    }

    /**
     * 测试应用模板 - 权限验证
     */
    @Test
    void testApplyTemplate_PermissionDenied() {
        // 创建其他教师的模板
        Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        Course otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(otherTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        QuizTemplate template = createTemplate("其他教师的模板", otherCourse);

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            quizTemplateService.applyTemplate(template.getId(), testTeacher.getTeacherId(), "测试");
        });
    }

    /**
     * 测试删除模板
     */
    @Test
    void testDeleteTemplate() {
        QuizTemplate template = createTemplate("测试模板", testCourse);
        Long templateId = template.getId();

        quizTemplateService.deleteTemplate(templateId, testTeacher.getTeacherId());

        // 验证模板已删除
        assertFalse(quizTemplateRepository.findById(templateId).isPresent());
    }

    /**
     * 测试删除模板 - 权限验证
     */
    @Test
    void testDeleteTemplate_PermissionDenied() {
        // 创建其他教师的模板
        Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        Course otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(otherTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        QuizTemplate template = createTemplate("其他教师的模板", otherCourse);

        // 应该抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            quizTemplateService.deleteTemplate(template.getId(), testTeacher.getTeacherId());
        });
    }

    /**
     * 辅助方法：创建模板
     */
    private QuizTemplate createTemplate(String name, Course course) {
        // 确定使用哪个教师ID
        Long teacherId = course != null ? course.getTeacherId() : testTeacher.getTeacherId();
        
        QuizTemplateRequest request = new QuizTemplateRequest();
        request.setName(name);
        request.setDescription("描述");
        request.setCourseId(course != null ? course.getCourseId() : null);
        request.setKnowledgePointIds(Arrays.asList(testKnowledgePoint.getId()));
        request.setTypeList(Arrays.asList("SINGLE_CHOICE"));
        request.setMinDifficulty(1);
        request.setMaxDifficulty(1);
        request.setTotalQuestions(5);
        request.setTotalPoints(100);

        QuizTemplateResponse response = quizTemplateService.saveTemplate(request, teacherId);
        return quizTemplateRepository.findById(response.getId()).orElse(null);
    }
}

