package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.PublishExamRequest;
import com.example.smartlearn.dto.response.TaskResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.exception.SecurityException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import com.example.smartlearn.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 一键发布考试功能测试类
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskServicePublishTest {

    @Autowired
    private TaskService taskService;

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
    private StudentRepository studentRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private TaskStudentRepository taskStudentRepository;

    private Teacher testTeacher;
    private Teacher otherTeacher;
    private Course testCourse;
    private KnowledgePoint testKnowledgePoint;
    private Quiz testQuiz;
    private Student student1;
    private Student student2;
    private Student student3;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        taskStudentRepository.deleteAll();
        studentCourseRepository.deleteAll();
        studentRepository.deleteAll();
        taskRepository.deleteAll();
        quizRepository.deleteAll();
        questionRepository.deleteAll();
        knowledgePointRepository.deleteAll();
        courseRepository.deleteAll();
        teacherRepository.deleteAll();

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

        // 创建测试知识点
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
        Question question1 = createQuestion("题目1", testCourse, testKnowledgePoint);
        Question question2 = createQuestion("题目2", testCourse, testKnowledgePoint);
        testQuiz.setQuestions(new ArrayList<>(Arrays.asList(question1, question2)));
        testQuiz = quizRepository.save(testQuiz);

        // 创建测试学生
        student1 = new Student();
        student1.setStudentId(1L);
        student1.setStudentName("学生1");
        student1.setClassName("计算机1班");
        student1 = studentRepository.save(student1);

        student2 = new Student();
        student2.setStudentId(2L);
        student2.setStudentName("学生2");
        student2.setClassName("计算机1班");
        student2 = studentRepository.save(student2);

        student3 = new Student();
        student3.setStudentId(3L);
        student3.setStudentName("学生3");
        student3.setClassName("计算机2班");
        student3 = studentRepository.save(student3);

        // 创建学生选课关系
        StudentCourse sc1 = new StudentCourse();
        sc1.setStudent(student1);
        sc1.setCourse(testCourse);
        sc1.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc1);

        StudentCourse sc2 = new StudentCourse();
        sc2.setStudent(student2);
        sc2.setCourse(testCourse);
        sc2.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc2);

        StudentCourse sc3 = new StudentCourse();
        sc3.setStudent(student3);
        sc3.setCourse(testCourse);
        sc3.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc3);
    }

    private Question createQuestion(String body, Course course, KnowledgePoint knowledgePoint) {
        Question question = new Question();
        question.setBody(body);
        question.setCourse(course);
        question.setKnowledgePoint(knowledgePoint);
        question.setType(Question.QuestionType.SINGLE_CHOICE);
        question.setDifficulty(1);
        return questionRepository.save(question);
    }

    /**
     * 测试1: 正常发布考试
     * 验证可以成功发布试卷为考试
     */
    @Test
    void testPublishQuizAsExam_Success() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setDescription("请认真作答");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals("期中考试", response.getTitle());
        assertEquals("请认真作答", response.getDescription());
        assertEquals("QUIZ", response.getType());
        assertTrue(response.getIsPublished(), "任务应该被标记为已发布");
        assertEquals(testQuiz.getId(), response.getQuizId());

        // 验证数据库中的状态
        Task task = taskRepository.findById(response.getId()).orElseThrow();
        assertTrue(task.getIsPublished());
        assertEquals(Task.TaskType.QUIZ, task.getType());
        assertEquals(testQuiz.getId(), task.getQuiz().getId());
    }

    /**
     * 测试2: 测试权限验证
     * 验证非创建者无法发布试卷
     */
    @Test
    void testPublishQuizAsExam_PermissionDenied() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        // 使用其他教师的ID尝试发布
        assertThrows(SecurityException.class, () -> {
            taskService.publishQuizAsExam(request, otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试3: 测试空试卷无法发布
     * 验证没有题目的试卷无法发布
     */
    @Test
    void testPublishQuizAsExam_EmptyQuiz() {
        // 创建一个空试卷
        Quiz emptyQuiz = new Quiz();
        emptyQuiz.setTitle("空试卷");
        emptyQuiz.setCreator(testTeacher);
        emptyQuiz.setCourse(testCourse);
        emptyQuiz.setTotalPoints(100);
        emptyQuiz = quizRepository.save(emptyQuiz);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(emptyQuiz.getId());
        request.setTitle("空试卷测试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试4: 测试试卷不存在
     */
    @Test
    void testPublishQuizAsExam_QuizNotFound() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(99999L); // 不存在的试卷ID
        request.setTitle("不存在的试卷");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        assertThrows(ResourceNotFoundException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试5: 测试取消发布功能
     */
    @Test
    void testUnpublishExam_Success() {
        // 先发布考试
        PublishExamRequest publishRequest = new PublishExamRequest();
        publishRequest.setQuizId(testQuiz.getId());
        publishRequest.setTitle("期中考试");
        publishRequest.setStartDate(LocalDateTime.now().plusDays(1));
        publishRequest.setDueDate(LocalDateTime.now().plusDays(7));
        TaskResponse publishedTask = taskService.publishQuizAsExam(publishRequest, testTeacher.getTeacherId());

        // 取消发布
        TaskResponse unpublishedTask = taskService.unpublishExam(publishedTask.getId(), testTeacher.getTeacherId());

        assertNotNull(unpublishedTask);
        assertFalse(unpublishedTask.getIsPublished(), "任务应该被标记为未发布");

        // 验证数据库中的状态
        Task task = taskRepository.findById(unpublishedTask.getId()).orElseThrow();
        assertFalse(task.getIsPublished());
    }

    /**
     * 测试6: 测试取消发布的权限验证
     */
    @Test
    void testUnpublishExam_PermissionDenied() {
        // 先发布考试
        PublishExamRequest publishRequest = new PublishExamRequest();
        publishRequest.setQuizId(testQuiz.getId());
        publishRequest.setTitle("期中考试");
        publishRequest.setStartDate(LocalDateTime.now().plusDays(1));
        publishRequest.setDueDate(LocalDateTime.now().plusDays(7));
        TaskResponse publishedTask = taskService.publishQuizAsExam(publishRequest, testTeacher.getTeacherId());

        // 其他教师尝试取消发布
        assertThrows(SecurityException.class, () -> {
            taskService.unpublishExam(publishedTask.getId(), otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试7: 测试发布时使用试卷标题作为默认标题
     */
    @Test
    void testPublishQuizAsExam_DefaultTitle() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle(null); // 不设置标题
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(testQuiz.getTitle(), response.getTitle(), "应该使用试卷标题作为默认标题");
    }

    /**
     * 测试8: 测试发布后任务关联的试卷
     */
    @Test
    void testPublishQuizAsExam_QuizAssociation() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getQuizDetail(), "应该包含试卷详情");
        assertEquals(testQuiz.getId(), response.getQuizDetail().getId());
        assertEquals(testQuiz.getTitle(), response.getQuizDetail().getTitle());
    }

    /**
     * 测试9: 测试发布后任务关联的课程
     */
    @Test
    void testPublishQuizAsExam_CourseAssociation() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(testCourse.getCourseId(), response.getCourseId());
    }

    /**
     * 测试10: 测试试卷未关联课程的情况
     */
    @Test
    void testPublishQuizAsExam_QuizWithoutCourse() {
        // 创建一个未关联课程的试卷
        Quiz quizWithoutCourse = new Quiz();
        quizWithoutCourse.setTitle("无课程试卷");
        quizWithoutCourse.setCreator(testTeacher);
        quizWithoutCourse.setCourse(null);
        quizWithoutCourse.setTotalPoints(100);
        quizWithoutCourse = quizRepository.save(quizWithoutCourse);

        Question question = createQuestion("题目", testCourse, testKnowledgePoint);
        quizWithoutCourse.setQuestions(new ArrayList<>(Arrays.asList(question)));
        quizWithoutCourse = quizRepository.save(quizWithoutCourse);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(quizWithoutCourse.getId());
        request.setTitle("无课程测试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        assertThrows(ResourceNotFoundException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试11: 测试发布后任务创建时间
     */
    @Test
    void testPublishQuizAsExam_CreatedAt() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getCreatedAt(), "应该设置创建时间");
        assertTrue(response.getCreatedAt().isBefore(LocalDateTime.now().plusSeconds(1)),
                "创建时间应该早于或等于当前时间");
    }

    /**
     * 测试12: 测试发布后任务截止日期
     */
    @Test
    void testPublishQuizAsExam_DueDate() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getDueDate(), "应该设置截止日期");
        assertEquals(dueDate, response.getDueDate());
    }

    /**
     * 测试15: 测试发布考试时设置开始时间
     */
    @Test
    void testPublishQuizAsExam_WithStartDate() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getStartDate(), "应该设置开始时间");
        assertEquals(startDate, response.getStartDate());
        assertEquals(dueDate, response.getDueDate());
    }

    /**
     * 测试16: 测试发布考试时开始时间不能晚于截止时间
     */
    @Test
    void testPublishQuizAsExam_StartDateAfterDueDate_ShouldThrowException() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(7);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(1); // 截止时间早于开始时间
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(startDate);
        request.setDueDate(dueDate);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("任务开始时间不能晚于截止时间", exception.getMessage());
    }

    /**
     * 测试13: 测试重复发布同一试卷
     * 验证可以多次发布同一试卷为不同的任务
     */
    @Test
    void testPublishQuizAsExam_MultiplePublish() {
        PublishExamRequest request1 = new PublishExamRequest();
        request1.setQuizId(testQuiz.getId());
        request1.setTitle("第一次发布");
        request1.setStartDate(LocalDateTime.now().plusDays(1));
        request1.setDueDate(LocalDateTime.now().plusDays(7));

        // 第一次发布
        TaskResponse response1 = taskService.publishQuizAsExam(request1, testTeacher.getTeacherId());
        assertNotNull(response1);
        assertEquals(testQuiz.getId(), response1.getQuizId());
        
        // 删除第一次的任务（因为quiz_id有唯一约束，必须先删除才能再次发布）
        taskService.deleteTask(response1.getId());
        
        // 第二次发布（同一个试卷）
        PublishExamRequest request2 = new PublishExamRequest();
        request2.setQuizId(testQuiz.getId());
        request2.setTitle("第二次发布");
        request2.setStartDate(LocalDateTime.now().plusDays(1));
        request2.setDueDate(LocalDateTime.now().plusDays(14));

        TaskResponse response2 = taskService.publishQuizAsExam(request2, testTeacher.getTeacherId());

        assertNotNull(response2);
        assertNotEquals(response1.getId(), response2.getId(), "应该创建不同的任务");
        assertEquals(testQuiz.getId(), response2.getQuizId());
    }

    /**
     * 测试14: 测试取消发布不存在的任务
     */
    @Test
    void testUnpublishExam_TaskNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            taskService.unpublishExam(99999L, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试15: 测试发布后任务类型验证
     */
    @Test
    void testPublishQuizAsExam_TaskType() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals("QUIZ", response.getType(), "任务类型应该是QUIZ");

        Task task = taskRepository.findById(response.getId()).orElseThrow();
        assertEquals(Task.TaskType.QUIZ, task.getType());
    }

    /**
     * 测试16: 测试发布后任务描述
     */
    @Test
    void testPublishQuizAsExam_Description() {
        String description = "这是一次重要的考试，请认真作答";
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setDescription(description);
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(description, response.getDescription());
    }

    /**
     * 测试17: 测试发布后任务描述为空
     */
    @Test
    void testPublishQuizAsExam_EmptyDescription() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setDescription(null);
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        // 描述可以为null
    }

    /**
     * 测试18: 测试发布后任务截止日期为null
     */
    @Test
    void testPublishQuizAsExam_NullDueDate() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("期中考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(null); // 不设置截止时间

        // 考试必须设置开始时间和截止时间
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("考试必须设置开始时间和截止时间", exception.getMessage());
    }

    /**
     * 测试19: 测试发布后验证试卷题目数量
     */
    @Test
    void testPublishQuizAsExam_QuizQuestionCount() {
        // 创建包含5道题目的试卷
        Quiz quizWithMoreQuestions = new Quiz();
        quizWithMoreQuestions.setTitle("多题目试卷");
        quizWithMoreQuestions.setCreator(testTeacher);
        quizWithMoreQuestions.setCourse(testCourse);
        quizWithMoreQuestions.setTotalPoints(100);
        quizWithMoreQuestions = quizRepository.save(quizWithMoreQuestions);

        List<Question> questions = new ArrayList<>(Arrays.asList(
                createQuestion("题目1", testCourse, testKnowledgePoint),
                createQuestion("题目2", testCourse, testKnowledgePoint),
                createQuestion("题目3", testCourse, testKnowledgePoint),
                createQuestion("题目4", testCourse, testKnowledgePoint),
                createQuestion("题目5", testCourse, testKnowledgePoint)
        ));
        quizWithMoreQuestions.setQuestions(questions);
        quizWithMoreQuestions = quizRepository.save(quizWithMoreQuestions);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(quizWithMoreQuestions.getId());
        request.setTitle("多题目考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getQuizDetail());
        assertEquals(5, response.getQuizDetail().getQuestions().size());
    }

    /**
     * 测试20: 测试发布后验证试卷总分
     */
    @Test
    void testPublishQuizAsExam_QuizTotalPoints() {
        Quiz quizWithPoints = new Quiz();
        quizWithPoints.setTitle("有总分试卷");
        quizWithPoints.setCreator(testTeacher);
        quizWithPoints.setCourse(testCourse);
        quizWithPoints.setTotalPoints(150);
        quizWithPoints = quizRepository.save(quizWithPoints);

        Question question = createQuestion("题目", testCourse, testKnowledgePoint);
        quizWithPoints.setQuestions(new ArrayList<>(Arrays.asList(question)));
        quizWithPoints = quizRepository.save(quizWithPoints);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(quizWithPoints.getId());
        request.setTitle("有总分考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertNotNull(response.getQuizDetail());
        assertEquals(150, response.getQuizDetail().getTotalPoints());
    }

    /**
     * 测试21: 发布给指定学生
     */
    @Test
    void testPublishQuizAsExam_ToSpecificStudents() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定学生考试");
        request.setDescription("只发布给指定学生");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("STUDENT");
        request.setStudentIds(Arrays.asList(student1.getStudentId(), student2.getStudentId()));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertTrue(response.getIsPublished());

        // 验证 TaskStudent 关联已创建
        List<com.example.smartlearn.model.TaskStudent> taskStudents = 
                taskStudentRepository.findByTaskId(response.getId());
        assertEquals(2, taskStudents.size());
        
        List<Long> studentIds = taskStudents.stream()
                .map(ts -> ts.getStudent().getStudentId())
                .collect(java.util.stream.Collectors.toList());
        assertTrue(studentIds.contains(student1.getStudentId()));
        assertTrue(studentIds.contains(student2.getStudentId()));
        assertFalse(studentIds.contains(student3.getStudentId()));
    }

    /**
     * 测试22: 发布给指定学生 - 学生未选课
     */
    @Test
    void testPublishQuizAsExam_ToSpecificStudents_NotEnrolled() {
        // 创建一个未选课的学生
        Student unenrolledStudent = new Student();
        unenrolledStudent.setStudentId(99L);
        unenrolledStudent.setStudentName("未选课学生");
        unenrolledStudent = studentRepository.save(unenrolledStudent);

        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定学生考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("STUDENT");
        request.setStudentIds(Arrays.asList(unenrolledStudent.getStudentId()));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertTrue(exception.getMessage().contains("未选此课程"));
    }

    /**
     * 测试23: 发布给指定学生 - 学生ID列表为空
     */
    @Test
    void testPublishQuizAsExam_ToSpecificStudents_EmptyList() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定学生考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("STUDENT");
        request.setStudentIds(new ArrayList<>()); // 空列表

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("指定学生发布时，必须提供学生ID列表", exception.getMessage());
    }

    /**
     * 测试24: 发布给指定班级
     */
    @Test
    void testPublishQuizAsExam_ToSpecificClasses() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定班级考试");
        request.setDescription("只发布给指定班级");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("CLASS");
        request.setClassNames(Arrays.asList("计算机1班"));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertTrue(response.getIsPublished());

        // 验证 TaskStudent 关联已创建（只包含计算机1班的学生）
        List<com.example.smartlearn.model.TaskStudent> taskStudents = 
                taskStudentRepository.findByTaskId(response.getId());
        assertEquals(2, taskStudents.size()); // student1 和 student2 都是计算机1班
        
        List<Long> studentIds = taskStudents.stream()
                .map(ts -> ts.getStudent().getStudentId())
                .collect(java.util.stream.Collectors.toList());
        assertTrue(studentIds.contains(student1.getStudentId()));
        assertTrue(studentIds.contains(student2.getStudentId()));
        assertFalse(studentIds.contains(student3.getStudentId())); // student3 是计算机2班
    }

    /**
     * 测试25: 发布给多个班级
     */
    @Test
    void testPublishQuizAsExam_ToMultipleClasses() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("多班级考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("CLASS");
        request.setClassNames(Arrays.asList("计算机1班", "计算机2班"));

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertTrue(response.getIsPublished());

        // 验证 TaskStudent 关联已创建（包含所有班级的学生）
        List<com.example.smartlearn.model.TaskStudent> taskStudents = 
                taskStudentRepository.findByTaskId(response.getId());
        assertEquals(3, taskStudents.size()); // 所有3个学生
        
        List<Long> studentIds = taskStudents.stream()
                .map(ts -> ts.getStudent().getStudentId())
                .collect(java.util.stream.Collectors.toList());
        assertTrue(studentIds.contains(student1.getStudentId()));
        assertTrue(studentIds.contains(student2.getStudentId()));
        assertTrue(studentIds.contains(student3.getStudentId()));
    }

    /**
     * 测试26: 发布给指定班级 - 班级名称列表为空
     */
    @Test
    void testPublishQuizAsExam_ToSpecificClasses_EmptyList() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定班级考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("CLASS");
        request.setClassNames(new ArrayList<>()); // 空列表

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("指定班级发布时，必须提供班级名称列表", exception.getMessage());
    }

    /**
     * 测试27: 发布给指定班级 - 班级中没有学生选课
     */
    @Test
    void testPublishQuizAsExam_ToSpecificClasses_NoStudents() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定班级考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("CLASS");
        request.setClassNames(Arrays.asList("不存在的班级"));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertTrue(exception.getMessage().contains("没有学生选此课程"));
    }

    /**
     * 测试28: 发布给整个课程（默认）
     */
    @Test
    void testPublishQuizAsExam_ToEntireCourse() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("整个课程考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType(null); // 不指定类型，默认发布给整个课程

        TaskResponse response = taskService.publishQuizAsExam(request, testTeacher.getTeacherId());

        assertNotNull(response);
        assertTrue(response.getIsPublished());

        // 验证没有创建 TaskStudent 关联（所有选课学生都可见）
        List<com.example.smartlearn.model.TaskStudent> taskStudents = 
                taskStudentRepository.findByTaskId(response.getId());
        assertEquals(0, taskStudents.size());
    }

    /**
     * 测试29: 发布给指定学生 - 学生不存在
     */
    @Test
    void testPublishQuizAsExam_ToSpecificStudents_StudentNotFound() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("指定学生考试");
        request.setStartDate(LocalDateTime.now().plusDays(1));
        request.setDueDate(LocalDateTime.now().plusDays(7));
        request.setTargetType("STUDENT");
        request.setStudentIds(Arrays.asList(99999L)); // 不存在的学生ID

        assertThrows(ResourceNotFoundException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试30: 发布考试必须设置开始和截止时间
     */
    @Test
    void testPublishQuizAsExam_MustSetStartAndDueDate() {
        PublishExamRequest request = new PublishExamRequest();
        request.setQuizId(testQuiz.getId());
        request.setTitle("考试");
        request.setStartDate(null); // 未设置开始时间
        request.setDueDate(LocalDateTime.now().plusDays(7));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            taskService.publishQuizAsExam(request, testTeacher.getTeacherId());
        });

        assertEquals("考试必须设置开始时间和截止时间", exception.getMessage());
    }
}

