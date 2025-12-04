package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 试卷查询控制器测试类
 * 测试试卷搜索和筛选的REST API接口
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QuizControllerSearchTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private Quiz testQuiz1;
    private Quiz testQuiz2;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        questionRepository.deleteAll();
        studentCourseRepository.deleteAll();
        taskRepository.deleteAll();
        quizRepository.deleteAll();
        courseRepository.deleteAll();
        teacherRepository.deleteAll();

        // 创建测试数据
        testTeacher = new Teacher();
        testTeacher.setName("测试教师");
        testTeacher = teacherRepository.save(testTeacher);

        testCourse = new Course();
        testCourse.setName("测试课程");
        testCourse.setTeacherId(testTeacher.getTeacherId());
        testCourse = courseRepository.save(testCourse);

        // 创建测试试卷
        testQuiz1 = new Quiz();
        testQuiz1.setTitle("期中测试");
        testQuiz1.setCreator(testTeacher);
        testQuiz1.setCourse(testCourse);
        testQuiz1.setTotalPoints(100);
        testQuiz1 = quizRepository.save(testQuiz1);

        testQuiz2 = new Quiz();
        testQuiz2.setTitle("单元测试");
        testQuiz2.setCreator(testTeacher);
        testQuiz2.setCourse(testCourse);
        testQuiz2.setTotalPoints(50);
        testQuiz2 = quizRepository.save(testQuiz2);

        // 创建发布任务（testQuiz1已发布）
        Task task = new Task();
        task.setType(Task.TaskType.QUIZ);
        task.setQuiz(testQuiz1);
        task.setCourse(testCourse);
        task.setTitle("期中测试");
        task.setIsPublished(true);
        taskRepository.save(task);
    }

    /**
     * 测试获取所有试卷API
     */
    @Test
    void testGetAllQuizzes() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].title").exists())
                .andExpect(jsonPath("$[0].isPublished").exists());
    }

    /**
     * 测试按ID搜索试卷API
     */
    @Test
    void testSearchQuizzes_ById() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/search")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .param("keyword", testQuiz1.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(testQuiz1.getId()))
                .andExpect(jsonPath("$[0].title").value("期中测试"));
    }

    /**
     * 测试按标题搜索试卷API
     */
    @Test
    void testSearchQuizzes_ByTitle() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/search")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .param("keyword", "期中"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("期中测试"));
    }

    /**
     * 测试按标题模糊搜索API
     */
    @Test
    void testSearchQuizzes_ByTitlePartial() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/search")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .param("keyword", "测试"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    /**
     * 测试搜索不存在的试卷API
     */
    @Test
    void testSearchQuizzes_NotFound() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/search")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .param("keyword", "不存在的试卷"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    /**
     * 测试按课程筛选试卷API
     */
    @Test
    void testGetQuizzesByCourseAndTeacher() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/by-course")
                        .param("courseId", testCourse.getCourseId().toString())
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].courseId").value(testCourse.getCourseId()));
    }

    /**
     * 测试查询试卷发布状态API - 已发布
     */
    @Test
    void testGetQuizPublishStatus_Published() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/{quizId}/publish-status", testQuiz1.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    /**
     * 测试查询试卷发布状态API - 未发布
     */
    @Test
    void testGetQuizPublishStatus_Unpublished() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/{quizId}/publish-status", testQuiz2.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string("false"));
    }

    /**
     * 测试缺少teacherId参数
     */
    @Test
    void testGetAllQuizzes_MissingTeacherId() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes"))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试缺少keyword参数
     */
    @Test
    void testSearchQuizzes_MissingKeyword() throws Exception {
        mockMvc.perform(get("/api/teacher/quiz/quizzes/search")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isBadRequest());
    }
}

