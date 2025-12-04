package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 创建试卷功能测试类
 * 验证试卷创建的各种场景
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizServiceCreateTest {

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    private Teacher testTeacher;
    private Course testCourse;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        quizRepository.deleteAll();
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
    }

    /**
     * 测试1: 正常创建试卷
     */
    @Test
    void testCreateQuiz_Success() {
        QuizRequest request = new QuizRequest();
        request.setTitle("期中考试试卷");
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(100);

        QuizResponse response = quizService.createQuiz(request);

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("期中考试试卷", response.getTitle());
        assertEquals(100, response.getTotalPoints());
        assertEquals(testTeacher.getTeacherId(), response.getCreatorId());
        assertEquals(testCourse.getCourseId(), response.getCourseId());

        // 验证数据库中的记录
        Quiz savedQuiz = quizRepository.findById(response.getId()).orElseThrow();
        assertEquals("期中考试试卷", savedQuiz.getTitle());
        assertEquals(100, savedQuiz.getTotalPoints());
        assertEquals(testTeacher.getTeacherId(), savedQuiz.getCreator().getTeacherId());
        assertEquals(testCourse.getCourseId(), savedQuiz.getCourse().getCourseId());
    }

    /**
     * 测试2: 创建试卷 - 教师不存在
     */
    @Test
    void testCreateQuiz_TeacherNotFound() {
        QuizRequest request = new QuizRequest();
        request.setTitle("测试试卷");
        request.setCreatorId(99999L); // 不存在的教师ID
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(100);

        assertThrows(ResourceNotFoundException.class, () -> {
            quizService.createQuiz(request);
        });
    }

    /**
     * 测试3: 创建试卷 - 课程不存在
     */
    @Test
    void testCreateQuiz_CourseNotFound() {
        QuizRequest request = new QuizRequest();
        request.setTitle("测试试卷");
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(99999L); // 不存在的课程ID
        request.setTotalPoints(100);

        assertThrows(ResourceNotFoundException.class, () -> {
            quizService.createQuiz(request);
        });
    }

    /**
     * 测试4: 创建试卷 - 总分为null（允许）
     */
    @Test
    void testCreateQuiz_TotalPointsNull() {
        QuizRequest request = new QuizRequest();
        request.setTitle("测试试卷");
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(null); // 总分为null

        QuizResponse response = quizService.createQuiz(request);

        assertNotNull(response);
        assertNotNull(response.getId());
        assertNull(response.getTotalPoints());
    }

    /**
     * 测试5: 创建试卷 - 总分为0（允许）
     */
    @Test
    void testCreateQuiz_TotalPointsZero() {
        QuizRequest request = new QuizRequest();
        request.setTitle("测试试卷");
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(0);

        QuizResponse response = quizService.createQuiz(request);

        assertNotNull(response);
        assertEquals(0, response.getTotalPoints());
    }

    /**
     * 测试6: 创建试卷 - 总分为负数（允许，但可能不合理）
     */
    @Test
    void testCreateQuiz_TotalPointsNegative() {
        QuizRequest request = new QuizRequest();
        request.setTitle("测试试卷");
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(-10);

        QuizResponse response = quizService.createQuiz(request);

        assertNotNull(response);
        assertEquals(-10, response.getTotalPoints());
    }

    /**
     * 测试7: 创建试卷 - 标题为空字符串（允许）
     */
    @Test
    void testCreateQuiz_EmptyTitle() {
        QuizRequest request = new QuizRequest();
        request.setTitle(""); // 空字符串
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(100);

        QuizResponse response = quizService.createQuiz(request);

        assertNotNull(response);
        assertEquals("", response.getTitle());
    }

    /**
     * 测试8: 创建试卷 - 标题为null（不允许，数据库约束）
     */
    @Test
    void testCreateQuiz_NullTitle() {
        QuizRequest request = new QuizRequest();
        request.setTitle(null); // null标题
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(100);

        // 数据库约束不允许 title 为 null，应该抛出异常
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> {
            quizService.createQuiz(request);
        });
    }

    /**
     * 测试9: 创建多个试卷
     */
    @Test
    void testCreateQuiz_MultipleQuizzes() {
        // 创建第一个试卷
        QuizRequest request1 = new QuizRequest();
        request1.setTitle("试卷1");
        request1.setCreatorId(testTeacher.getTeacherId());
        request1.setCourseId(testCourse.getCourseId());
        request1.setTotalPoints(100);

        QuizResponse response1 = quizService.createQuiz(request1);
        assertNotNull(response1.getId());

        // 创建第二个试卷
        QuizRequest request2 = new QuizRequest();
        request2.setTitle("试卷2");
        request2.setCreatorId(testTeacher.getTeacherId());
        request2.setCourseId(testCourse.getCourseId());
        request2.setTotalPoints(150);

        QuizResponse response2 = quizService.createQuiz(request2);
        assertNotNull(response2.getId());

        // 验证两个试卷的ID不同
        assertNotEquals(response1.getId(), response2.getId());

        // 验证数据库中有两条记录
        assertEquals(2, quizRepository.count());
    }

    /**
     * 测试10: 创建试卷 - 验证关联关系
     */
    @Test
    void testCreateQuiz_VerifyRelationships() {
        QuizRequest request = new QuizRequest();
        request.setTitle("测试试卷");
        request.setCreatorId(testTeacher.getTeacherId());
        request.setCourseId(testCourse.getCourseId());
        request.setTotalPoints(100);

        QuizResponse response = quizService.createQuiz(request);

        // 从数据库重新加载，验证关联关系
        Quiz savedQuiz = quizRepository.findById(response.getId()).orElseThrow();
        
        // 验证创建者关联
        assertNotNull(savedQuiz.getCreator());
        assertEquals(testTeacher.getTeacherId(), savedQuiz.getCreator().getTeacherId());
        assertEquals(testTeacher.getName(), savedQuiz.getCreator().getName());

        // 验证课程关联
        assertNotNull(savedQuiz.getCourse());
        assertEquals(testCourse.getCourseId(), savedQuiz.getCourse().getCourseId());
        assertEquals(testCourse.getName(), savedQuiz.getCourse().getName());
    }

    /**
     * 测试11: 创建试卷 - 不同教师创建试卷
     */
    @Test
    void testCreateQuiz_DifferentTeachers() {
        // 创建第二个教师
        Teacher teacher2 = new Teacher();
        teacher2.setName("教师2");
        teacher2 = teacherRepository.save(teacher2);

        // 教师1创建试卷
        QuizRequest request1 = new QuizRequest();
        request1.setTitle("教师1的试卷");
        request1.setCreatorId(testTeacher.getTeacherId());
        request1.setCourseId(testCourse.getCourseId());
        request1.setTotalPoints(100);

        QuizResponse response1 = quizService.createQuiz(request1);

        // 教师2创建试卷（使用同一个课程）
        QuizRequest request2 = new QuizRequest();
        request2.setTitle("教师2的试卷");
        request2.setCreatorId(teacher2.getTeacherId());
        request2.setCourseId(testCourse.getCourseId());
        request2.setTotalPoints(100);

        QuizResponse response2 = quizService.createQuiz(request2);

        // 验证两个试卷的创建者不同
        Quiz quiz1 = quizRepository.findById(response1.getId()).orElseThrow();
        Quiz quiz2 = quizRepository.findById(response2.getId()).orElseThrow();

        assertEquals(testTeacher.getTeacherId(), quiz1.getCreator().getTeacherId());
        assertEquals(teacher2.getTeacherId(), quiz2.getCreator().getTeacherId());
    }

    /**
     * 测试12: 创建试卷 - 不同课程创建试卷
     */
    @Test
    void testCreateQuiz_DifferentCourses() {
        // 创建第二个课程
        Course course2 = new Course();
        course2.setName("课程2");
        course2.setTeacherId(testTeacher.getTeacherId());
        course2 = courseRepository.save(course2);

        // 在课程1中创建试卷
        QuizRequest request1 = new QuizRequest();
        request1.setTitle("课程1的试卷");
        request1.setCreatorId(testTeacher.getTeacherId());
        request1.setCourseId(testCourse.getCourseId());
        request1.setTotalPoints(100);

        QuizResponse response1 = quizService.createQuiz(request1);

        // 在课程2中创建试卷
        QuizRequest request2 = new QuizRequest();
        request2.setTitle("课程2的试卷");
        request2.setCreatorId(testTeacher.getTeacherId());
        request2.setCourseId(course2.getCourseId());
        request2.setTotalPoints(100);

        QuizResponse response2 = quizService.createQuiz(request2);

        // 验证两个试卷的课程不同
        Quiz quiz1 = quizRepository.findById(response1.getId()).orElseThrow();
        Quiz quiz2 = quizRepository.findById(response2.getId()).orElseThrow();

        assertEquals(testCourse.getCourseId(), quiz1.getCourse().getCourseId());
        assertEquals(course2.getCourseId(), quiz2.getCourse().getCourseId());
    }
}

