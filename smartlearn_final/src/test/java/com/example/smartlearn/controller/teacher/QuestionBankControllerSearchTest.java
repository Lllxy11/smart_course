package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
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
 * 题目查询控制器测试类
 * 测试题目按知识点、题型、难度等查询的REST API接口
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QuestionBankControllerSearchTest {

    @Autowired
    private MockMvc mockMvc;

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
    private KnowledgePoint testKnowledgePoint1;
    private KnowledgePoint testKnowledgePoint2;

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

        // 创建测试知识点
        testKnowledgePoint1 = new KnowledgePoint();
        testKnowledgePoint1.setName("知识点1");
        testKnowledgePoint1.setCourse(testCourse);
        testKnowledgePoint1 = knowledgePointRepository.save(testKnowledgePoint1);

        testKnowledgePoint2 = new KnowledgePoint();
        testKnowledgePoint2.setName("知识点2");
        testKnowledgePoint2.setCourse(testCourse);
        testKnowledgePoint2 = knowledgePointRepository.save(testKnowledgePoint2);

        // 创建测试题目
        createQuestion("单选题1", testCourse, testKnowledgePoint1,
                Question.QuestionType.SINGLE_CHOICE, 1);
        createQuestion("单选题2", testCourse, testKnowledgePoint1,
                Question.QuestionType.SINGLE_CHOICE, 2);
        createQuestion("多选题1", testCourse, testKnowledgePoint1,
                Question.QuestionType.MULTI_CHOICE, 3);
        createQuestion("填空题1", testCourse, testKnowledgePoint2,
                Question.QuestionType.FILL_IN_BLANK, 2);
        createQuestion("简答题1", testCourse, testKnowledgePoint2,
                Question.QuestionType.SHORT_ANSWER, 4);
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
     * 测试按知识点查询题目API
     */
    @Test
    void testGetQuestionsByKnowledgePoint() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-knowledge-point")
                        .param("knowledgePointId", testKnowledgePoint1.getId().toString())
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].knowledgePointId").value(testKnowledgePoint1.getId()));
    }

    /**
     * 测试按知识点查询题目API - 知识点2
     */
    @Test
    void testGetQuestionsByKnowledgePoint_KnowledgePoint2() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-knowledge-point")
                        .param("knowledgePointId", testKnowledgePoint2.getId().toString())
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    /**
     * 测试按知识点查询题目API - 权限验证
     */
    @Test
    void testGetQuestionsByKnowledgePoint_PermissionDenied() throws Exception {
        // 创建其他教师
        Teacher otherTeacher = new Teacher();
        otherTeacher.setName("其他教师");
        otherTeacher = teacherRepository.save(otherTeacher);

        Course otherCourse = new Course();
        otherCourse.setName("其他课程");
        otherCourse.setTeacherId(otherTeacher.getTeacherId());
        otherCourse = courseRepository.save(otherCourse);

        KnowledgePoint otherKp = new KnowledgePoint();
        otherKp.setName("其他教师的知识点");
        otherKp.setCourse(otherCourse);
        otherKp = knowledgePointRepository.save(otherKp);

        mockMvc.perform(get("/api/teacher/question-bank/questions/by-knowledge-point")
                        .param("knowledgePointId", otherKp.getId().toString())
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试按题型查询题目API - 单选题
     */
    @Test
    void testGetQuestionsByType_SingleChoice() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-type")
                        .param("type", "SINGLE_CHOICE")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("SINGLE_CHOICE"));
    }

    /**
     * 测试按题型查询题目API - 多选题
     */
    @Test
    void testGetQuestionsByType_MultiChoice() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-type")
                        .param("type", "MULTI_CHOICE")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("MULTI_CHOICE"));
    }

    /**
     * 测试按题型查询题目API - 填空题
     */
    @Test
    void testGetQuestionsByType_FillInBlank() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-type")
                        .param("type", "FILL_IN_BLANK")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("FILL_IN_BLANK"));
    }

    /**
     * 测试按题型查询题目API - 简答题
     */
    @Test
    void testGetQuestionsByType_ShortAnswer() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-type")
                        .param("type", "SHORT_ANSWER")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("SHORT_ANSWER"));
    }

    /**
     * 测试按难度查询题目API - 难度1
     */
    @Test
    void testGetQuestionsByDifficulty_Level1() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-difficulty")
                        .param("difficulty", "1")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].difficulty").value(1));
    }

    /**
     * 测试按难度查询题目API - 难度2
     */
    @Test
    void testGetQuestionsByDifficulty_Level2() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-difficulty")
                        .param("difficulty", "2")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].difficulty").value(2));
    }

    /**
     * 测试按难度查询题目API - 无效难度
     */
    @Test
    void testGetQuestionsByDifficulty_InvalidDifficulty() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-difficulty")
                        .param("difficulty", "0")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试按课程和知识点组合查询API - 只指定课程
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_CourseOnly() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-course-and-knowledge-point")
                        .param("courseId", testCourse.getCourseId().toString())
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].courseId").value(testCourse.getCourseId()));
    }

    /**
     * 测试按课程和知识点组合查询API - 课程+知识点
     */
    @Test
    void testGetQuestionsByCourseAndKnowledgePoint_CourseAndKnowledgePoint() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-course-and-knowledge-point")
                        .param("courseId", testCourse.getCourseId().toString())
                        .param("knowledgePointId", testKnowledgePoint1.getId().toString())
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].courseId").value(testCourse.getCourseId()))
                .andExpect(jsonPath("$[0].knowledgePointId").value(testKnowledgePoint1.getId()));
    }

    /**
     * 测试缺少必需参数
     */
    @Test
    void testGetQuestionsByKnowledgePoint_MissingParams() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-knowledge-point")
                        .param("teacherId", testTeacher.getTeacherId().toString()))
                .andExpect(status().isBadRequest());
    }

    /**
     * 测试缺少teacherId参数
     */
    @Test
    void testGetQuestionsByType_MissingTeacherId() throws Exception {
        mockMvc.perform(get("/api/teacher/question-bank/questions/by-type")
                        .param("type", "SINGLE_CHOICE"))
                .andExpect(status().isBadRequest());
    }
}

