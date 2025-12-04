package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.ExamProgressResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.exception.SecurityException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.TaskStudent;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 考试进度监控服务测试类
 * 测试实时监控学生答题进度功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ExamMonitoringServiceTest {

    @Autowired
    private ExamMonitoringService examMonitoringService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private TaskStudentRepository taskStudentRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Teacher otherTeacher;
    private Course testCourse;
    private Quiz testQuiz;
    private Task testTask;
    private Student student1;
    private Student student2;
    private Student student3;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        submissionRepository.deleteAll();
        taskStudentRepository.deleteAll();
        studentCourseRepository.deleteAll();
        taskRepository.deleteAll();
        questionRepository.deleteAll();
        quizRepository.deleteAll();
        studentRepository.deleteAll();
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

        // 创建测试试卷
        testQuiz = new Quiz();
        testQuiz.setTitle("测试试卷");
        testQuiz.setCreator(testTeacher);
        testQuiz.setCourse(testCourse);
        testQuiz.setTotalPoints(100);
        testQuiz = quizRepository.save(testQuiz);

        // 创建测试任务
        testTask = new Task();
        testTask.setCourse(testCourse);
        testTask.setTitle("测试考试");
        testTask.setType(Task.TaskType.QUIZ);
        testTask.setQuiz(testQuiz);
        // 设置开始时间为未来，确保学生状态为NOT_STARTED
        testTask.setStartDate(LocalDateTime.now().plusDays(1));
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);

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
        
        // 刷新数据，确保保存到数据库
        studentCourseRepository.flush();
    }

    /**
     * 测试1: 获取考试进度 - 所有学生未开始
     */
    @Test
    void testGetExamProgress_AllNotStarted() {
        // 验证测试数据
        long studentCount = studentRepository.count();
        long studentCourseCount = studentCourseRepository.count();
        System.out.println("测试前 - 学生总数: " + studentCount + ", 选课记录总数: " + studentCourseCount);
        
        // 验证testCourse的ID
        System.out.println("testCourse ID: " + testCourse.getCourseId());
        
        // 验证StudentCourse数据
        List<StudentCourse> allStudentCourses = studentCourseRepository.findAll();
        System.out.println("所有StudentCourse记录: " + allStudentCourses.size());
        for (StudentCourse sc : allStudentCourses) {
            System.out.println("  StudentCourse - id: " + sc.getId() + 
                    ", studentId: " + (sc.getStudent() != null ? sc.getStudent().getStudentId() : "null") +
                    ", courseId: " + (sc.getCourse() != null ? sc.getCourse().getCourseId() : "null"));
        }
        
        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        System.out.println("测试中获取响应 - statistics: " + response.getStatistics());
        System.out.println("测试中获取响应 - statistics.totalStudents: " + 
                (response.getStatistics() != null ? response.getStatistics().getTotalStudents() : "null"));
        System.out.println("测试中获取响应 - studentProgressList.size: " + 
                (response.getStudentProgressList() != null ? response.getStudentProgressList().size() : "null"));

        assertNotNull(response);
        assertEquals(testTask.getId(), response.getTaskId());
        assertEquals(testTask.getTitle(), response.getTaskTitle());
        assertEquals(3, response.getStatistics().getTotalStudents());
        assertEquals(3, response.getStatistics().getNotStartedCount());
        assertEquals(0, response.getStatistics().getInProgressCount());
        assertEquals(0, response.getStatistics().getSubmittedCount());
        assertEquals(0.0, response.getStatistics().getSubmissionRate());

        // 验证所有学生状态为未开始
        for (ExamProgressResponse.StudentProgress progress : response.getStudentProgressList()) {
            assertEquals("NOT_STARTED", progress.getStatus());
        }
    }

    /**
     * 测试2: 获取考试进度 - 部分学生已提交
     */
    @Test
    void testGetExamProgress_SomeSubmitted() {
        // 学生1提交
        Submission submission1 = new Submission();
        submission1.setTask(testTask);
        submission1.setStudent(student1);
        submission1.setContent("提交内容1");
        submission1.setSubmittedAt(LocalDateTime.now());
        submission1.setGrade(new BigDecimal("85.5"));
        submissionRepository.save(submission1);

        // 学生2提交
        Submission submission2 = new Submission();
        submission2.setTask(testTask);
        submission2.setStudent(student2);
        submission2.setContent("提交内容2");
        submission2.setSubmittedAt(LocalDateTime.now());
        submission2.setGrade(new BigDecimal("90.0"));
        submissionRepository.save(submission2);

        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(3, response.getStatistics().getTotalStudents());
        assertEquals(1, response.getStatistics().getNotStartedCount());
        assertEquals(0, response.getStatistics().getInProgressCount());
        assertEquals(2, response.getStatistics().getSubmittedCount());
        assertEquals(66.67, response.getStatistics().getSubmissionRate(), 0.01);

        // 验证学生状态
        ExamProgressResponse.StudentProgress progress1 = response.getStudentProgressList().stream()
                .filter(p -> p.getStudentId().equals(student1.getStudentId()))
                .findFirst()
                .orElseThrow();
        assertEquals("SUBMITTED", progress1.getStatus());
        assertNotNull(progress1.getSubmissionId());
        assertEquals(new BigDecimal("85.5"), progress1.getGrade());

        ExamProgressResponse.StudentProgress progress3 = response.getStudentProgressList().stream()
                .filter(p -> p.getStudentId().equals(student3.getStudentId()))
                .findFirst()
                .orElseThrow();
        assertEquals("NOT_STARTED", progress3.getStatus());
    }

    /**
     * 测试3: 获取考试进度 - 考试进行中（部分学生进行中）
     */
    @Test
    void testGetExamProgress_InProgress() {
        // 设置任务开始时间为过去，截止时间为未来（考试进行中）
        testTask.setStartDate(LocalDateTime.now().minusHours(1));
        testTask.setDueDate(LocalDateTime.now().plusHours(1));
        testTask = taskRepository.save(testTask);

        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        // 所有学生都应该是在进行中（因为已开始但未提交）
        for (ExamProgressResponse.StudentProgress progress : response.getStudentProgressList()) {
            assertEquals("IN_PROGRESS", progress.getStatus());
            assertNotNull(progress.getStartTime());
        }
    }

    /**
     * 测试4: 获取考试进度 - 权限验证失败
     */
    @Test
    void testGetExamProgress_Unauthorized() {
        assertThrows(SecurityException.class, () -> {
            examMonitoringService.getExamProgress(testTask.getId(), otherTeacher.getTeacherId());
        });
    }

    /**
     * 测试5: 获取考试进度 - 任务不存在
     */
    @Test
    void testGetExamProgress_TaskNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> {
            examMonitoringService.getExamProgress(99999L, testTeacher.getTeacherId());
        });
    }

    /**
     * 测试6: 获取考试进度 - 非测验类型任务
     */
    @Test
    void testGetExamProgress_NotQuizType() {
        final Task homeworkTask = new Task();
        homeworkTask.setCourse(testCourse);
        homeworkTask.setTitle("作业任务");
        homeworkTask.setType(Task.TaskType.HOMEWORK);
        homeworkTask.setStartDate(LocalDateTime.now().minusDays(1));
        homeworkTask.setDueDate(LocalDateTime.now().plusDays(7));
        homeworkTask.setIsPublished(true);
        Task savedHomeworkTask = taskRepository.save(homeworkTask);

        assertThrows(IllegalArgumentException.class, () -> {
            examMonitoringService.getExamProgress(savedHomeworkTask.getId(), testTeacher.getTeacherId());
        });
    }

    /**
     * 测试7: 获取考试进度 - 指定学生发布
     */
    @Test
    void testGetExamProgress_WithSpecificStudents() {
        // 创建 TaskStudent 关联（只指定学生1和学生2）
        TaskStudent ts1 = new TaskStudent();
        ts1.setTask(testTask);
        ts1.setStudent(student1);
        taskStudentRepository.save(ts1);

        TaskStudent ts2 = new TaskStudent();
        ts2.setTask(testTask);
        ts2.setStudent(student2);
        taskStudentRepository.save(ts2);

        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        assertEquals(2, response.getStatistics().getTotalStudents()); // 只有2个学生
        assertEquals(2, response.getStudentProgressList().size());
        
        // 验证只包含指定的学生
        List<Long> studentIds = response.getStudentProgressList().stream()
                .map(ExamProgressResponse.StudentProgress::getStudentId)
                .toList();
        assertTrue(studentIds.contains(student1.getStudentId()));
        assertTrue(studentIds.contains(student2.getStudentId()));
        assertFalse(studentIds.contains(student3.getStudentId()));
    }

    /**
     * 测试8: 获取考试进度 - 计算答题时长
     */
    @Test
    void testGetExamProgress_DurationCalculation() {
        // 设置任务开始时间为2小时前
        LocalDateTime startTime = LocalDateTime.now().minusHours(2);
        System.out.println("设置开始时间: " + startTime);
        testTask.setStartDate(startTime);
        testTask = taskRepository.save(testTask);
        
        // 刷新并重新加载，确保数据同步
        taskRepository.flush();
        // 清除持久化上下文，强制从数据库重新加载
        taskRepository.findById(testTask.getId()).ifPresent(t -> {
            // 确保获取最新的 startDate
        });
        testTask = taskRepository.findById(testTask.getId()).orElseThrow();
        System.out.println("重新加载后的开始时间: " + testTask.getStartDate());

        // 学生1在1小时前提交（从开始时间算起，已经过了1小时）
        LocalDateTime submittedAt = LocalDateTime.now().minusHours(1);
        System.out.println("提交时间: " + submittedAt);
        System.out.println("期望时长（分钟）: " + java.time.temporal.ChronoUnit.MINUTES.between(startTime, submittedAt));
        Submission submission = new Submission();
        submission.setTask(testTask);
        submission.setStudent(student1);
        submission.setContent("提交内容");
        submission.setSubmittedAt(submittedAt);
        submission.setGrade(new BigDecimal("85.0"));
        submissionRepository.save(submission);
        submissionRepository.flush();

        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        ExamProgressResponse.StudentProgress progress = response.getStudentProgressList().stream()
                .filter(p -> p.getStudentId().equals(student1.getStudentId()))
                .findFirst()
                .orElseThrow();

        assertEquals("SUBMITTED", progress.getStatus());
        assertNotNull(progress.getDurationMinutes());
        
        // 从响应中获取任务的开始时间（这是服务中实际使用的值）
        LocalDateTime actualStartTime = response.getStartDate();
        
        // 从开始时间到提交时间，时长应该是60分钟
        long expectedMinutes = java.time.temporal.ChronoUnit.MINUTES.between(
                actualStartTime != null ? actualStartTime : startTime, submittedAt);
        
        // 允许2分钟的误差（由于时间计算的精度问题和数据库时间戳精度）
        assertTrue(Math.abs(expectedMinutes - progress.getDurationMinutes()) <= 2,
                String.format("期望时长: %d分钟, 实际时长: %d分钟, 开始时间: %s, 提交时间: %s, 响应开始时间: %s", 
                        expectedMinutes, progress.getDurationMinutes(), 
                        startTime, submittedAt, actualStartTime));
    }

    /**
     * 测试9: 获取考试进度 - 统计信息准确性
     */
    @Test
    void testGetExamProgress_StatisticsAccuracy() {
        // 学生1已提交
        Submission submission1 = new Submission();
        submission1.setTask(testTask);
        submission1.setStudent(student1);
        submission1.setContent("提交1");
        submission1.setSubmittedAt(LocalDateTime.now());
        submission1.setGrade(new BigDecimal("80.0"));
        submissionRepository.save(submission1);

        // 学生2已提交
        Submission submission2 = new Submission();
        submission2.setTask(testTask);
        submission2.setStudent(student2);
        submission2.setContent("提交2");
        submission2.setSubmittedAt(LocalDateTime.now());
        submission2.setGrade(new BigDecimal("90.0"));
        submissionRepository.save(submission2);

        // 学生3未提交

        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        ExamProgressResponse.Statistics stats = response.getStatistics();
        assertEquals(3, stats.getTotalStudents());
        assertEquals(1, stats.getNotStartedCount());
        assertEquals(0, stats.getInProgressCount());
        assertEquals(2, stats.getSubmittedCount());
        assertEquals(66.67, stats.getSubmissionRate(), 0.01);
    }

    /**
     * 测试10: 获取考试进度 - 考试已过期但未提交
     */
    @Test
    void testGetExamProgress_ExpiredNotSubmitted() {
        // 设置任务已过期
        testTask.setStartDate(LocalDateTime.now().minusDays(2));
        testTask.setDueDate(LocalDateTime.now().minusDays(1));
        testTask = taskRepository.save(testTask);

        ExamProgressResponse response = examMonitoringService.getExamProgress(
                testTask.getId(), testTeacher.getTeacherId());

        assertNotNull(response);
        // 所有未提交的学生应该显示为未开始（已过期）
        for (ExamProgressResponse.StudentProgress progress : response.getStudentProgressList()) {
            assertEquals("NOT_STARTED", progress.getStatus());
        }
    }
}

