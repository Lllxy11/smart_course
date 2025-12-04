package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.PublishExamRequest;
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
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 一键发布考试控制器测试类
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskControllerPublishTest {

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
    private QuizRepository quizRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;
    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        taskRepository.deleteAll();
        quizRepository.deleteAll();
        studentCourseRepository.deleteAll();
        questionRepository.deleteAll();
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

        // 创建测试试卷
        testQuiz = new Quiz();
        testQuiz.setTitle("测试试卷");
        testQuiz.setCreator(testTeacher);
        testQuiz.setCourse(testCourse);
        testQuiz.setTotalPoints(100);
        testQuiz = quizRepository.save(testQuiz);

        // 创建测试题目并添加到试卷
        Question question1 = new Question();
        question1.setBody("题目1");
        question1.setCourse(testCourse);
        question1.setKnowledgePoint(testKnowledgePoint);
        question1.setType(Question.QuestionType.SINGLE_CHOICE);
        question1 = questionRepository.save(question1);

        Question question2 = new Question();
        question2.setBody("题目2");
        question2.setCourse(testCourse);
        question2.setKnowledgePoint(testKnowledgePoint);
        question2.setType(Question.QuestionType.SINGLE_CHOICE);
        question2 = questionRepository.save(question2);

        testQuiz.setQuestions(new ArrayList<>(Arrays.asList(question1, question2)));
        testQuiz = quizRepository.save(testQuiz);
    }

    /**
     * 测试发布考试API接口
     */
    @Test
    void testPublishExam_API() throws Exception {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setDescription("请认真作答");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        mockMvc.perform(post("/api/tasks/publish-exam")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("期中考试"))
                .andExpect(jsonPath("$.type").value("QUIZ"))
                .andExpect(jsonPath("$.isPublished").value(true))
                .andExpect(jsonPath("$.quizId").value(testQuiz.getId()));
    }

    /**
     * 测试取消发布API接口
     */
    @Test
    void testUnpublishExam_API() throws Exception {
        // 先发布考试
        PublishExamRequest publishRequest = new PublishExamRequest();
        publishRequest.setQuizId(testQuiz.getId());
        publishRequest.setTitle("期中考试");
        publishRequest.setStartDate(LocalDateTime.now().plusDays(1));
        publishRequest.setDueDate(LocalDateTime.now().plusDays(7));

        String publishResponse = mockMvc.perform(post("/api/tasks/publish-exam")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(publishRequest)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 提取任务ID
        Long taskId = objectMapper.readTree(publishResponse).get("id").asLong();

        // 取消发布
        mockMvc.perform(post("/api/tasks/" + taskId + "/unpublish")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPublished").value(false));
    }

    /**
     * 测试权限验证 - 非创建者无法发布
     */
    @Test
    void testPublishExam_PermissionDenied() throws Exception {
        // 创建其他教师
        Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        mockMvc.perform(post("/api/tasks/publish-exam")
                        .param("teacherId", otherTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    /**
     * 测试缺少teacherId参数
     */
    @Test
    void testPublishExam_MissingTeacherId() throws Exception {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        mockMvc.perform(post("/api/tasks/publish-exam")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试无效请求体
     */
    @Test
    void testPublishExam_InvalidRequestBody() throws Exception {
        mockMvc.perform(post("/api/tasks/publish-exam")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("invalid json"))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试空试卷无法发布
     */
    @Test
    void testPublishExam_EmptyQuiz() throws Exception {
        // 创建空试卷
        Quiz emptyQuiz = new Quiz();
        emptyQuiz.setTitle("空试卷");
        emptyQuiz.setCreator(testTeacher);
        emptyQuiz.setCourse(testCourse);
        emptyQuiz.setTotalPoints(100);
        emptyQuiz = quizRepository.save(emptyQuiz);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(emptyQuiz.getId());
        request.setTitle("空试卷测试");
        request.setDueDate(LocalDateTime.now().plusDays(7));

        mockMvc.perform(post("/api/tasks/publish-exam")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试试卷不存在
     */
    @Test
    void testPublishExam_QuizNotFound() throws Exception {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(99999L);
        request.setTitle("不存在的试卷");
        request.setDueDate(LocalDateTime.now().plusDays(7));

        mockMvc.perform(post("/api/tasks/publish-exam")
                        .param("teacherId", testTeacher.getTeacherId().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    /**
     * 测试取消发布缺少teacherId
     */
    @Test
    void testUnpublishExam_MissingTeacherId() throws Exception {
        mockMvc.perform(post("/api/tasks/1/unpublish"))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试取消发布任务不存在
     */
    @Test
    void testUnpublishExam_TaskNotFound() throws Exception {
        mockMvc.perform(post("/api/tasks/99999/unpublish")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isNotFound());
    }
}

