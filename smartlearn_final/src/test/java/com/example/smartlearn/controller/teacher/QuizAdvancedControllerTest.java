package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.QuizAdvancedRequest;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 智能组卷控制器测试类
 * 测试REST API接口
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QuizAdvancedControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private QuestionRepository questionRepository;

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
        questionRepository.deleteAll();
        taskRepository.deleteAll();
        studentCourseRepository.deleteAll();
        knowledgePointRepository.deleteAll();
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

        testKnowledgePoint = new KnowledgePoint();
        testKnowledgePoint.setName("测试知识点");
        testKnowledgePoint.setCourse(testCourse);
        testKnowledgePoint = knowledgePointRepository.save(testKnowledgePoint);

        // 创建测试题目
        for (int i = 1; i <= 5; i++) {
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
     * 测试智能组卷API接口
     */
    @Test
    void testAutoGenerateQuiz_API() throws Exception {
        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.minDifficulty = 1;
        request.maxDifficulty = 5;
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "API测试试卷";

        mockMvc.perform(post("/api/teacher/quiz/advanced/auto-generate")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("API测试试卷"))
                .andExpect(jsonPath("$.totalPoints").value(100));
    }

    /**
     * 测试缺少teacherId参数的情况
     */
    @Test
    void testAutoGenerateQuiz_MissingTeacherId() throws Exception {
        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.totalQuestions = 3;
        request.totalPoints = 100;

        mockMvc.perform(post("/api/teacher/quiz/advanced/auto-generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试无效请求体
     */
    @Test
    void testAutoGenerateQuiz_InvalidRequestBody() throws Exception {
        mockMvc.perform(post("/api/teacher/quiz/advanced/auto-generate")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("invalid json"))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试权限验证 - 非课程教师无法组卷
     */
    @Test
    void testAutoGenerateQuiz_PermissionDenied() throws Exception {
        // 创建其他教师
        Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 3;
        request.totalPoints = 100;
        request.quizTitle = "权限测试";

        mockMvc.perform(post("/api/teacher/quiz/advanced/auto-generate")
                        .param("teacherId", otherTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试题目不足的情况
     */
    @Test
    void testAutoGenerateQuiz_InsufficientQuestions() throws Exception {
        // 清理setUp中创建的5道题目
        questionRepository.deleteAll();
        
        // 只创建1道题目
        Question question1 = new Question();
        question1.setBody("题目1");
        question1.setCourse(testCourse);
        question1.setKnowledgePoint(testKnowledgePoint);
        question1.setType(Question.QuestionType.SINGLE_CHOICE);
        question1.setDifficulty(1);
        questionRepository.save(question1);

        QuizAdvancedRequest.AutoGenerateQuizRequest request = new QuizAdvancedRequest.AutoGenerateQuizRequest();
        request.courseId = testCourse.getCourseId();
        request.knowledgePointIds = Arrays.asList(testKnowledgePoint.getId());
        request.typeList = Arrays.asList("SINGLE_CHOICE");
        request.totalQuestions = 5; // 要求5道，但只有1道
        request.totalPoints = 100;
        request.quizTitle = "题目不足测试";

        mockMvc.perform(post("/api/teacher/quiz/advanced/auto-generate")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}

