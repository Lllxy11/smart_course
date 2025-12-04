package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.request.SubmissionRequest;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 提交服务开始时间验证测试类
 * 测试任务开始时间对提交功能的影响
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SubmissionServiceStartDateTest {

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentCourseRepository studentCourseRepository;

    @Autowired
    private QuestionRepository questionRepository;

    private Teacher testTeacher;
    private Course testCourse;
    private Student testStudent;
    private Task testTask;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        studentCourseRepository.deleteAll();
        taskRepository.deleteAll();
        questionRepository.deleteAll();
        studentRepository.deleteAll();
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

        // 创建测试学生
        testStudent = new Student();
        testStudent.setStudentId(1L);
        testStudent.setStudentName("测试学生");
        testStudent = studentRepository.save(testStudent);

        // 创建学生选课关系
        StudentCourse studentCourse = new StudentCourse();
        studentCourse.setStudent(testStudent);
        studentCourse.setCourse(testCourse);
        studentCourse.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(studentCourse);
    }

    /**
     * 测试1: 任务尚未开始时不能提交
     */
    @Test
    void testSubmitTask_TaskNotStarted_ShouldThrowException() {
        // 创建未来开始时间的任务
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        Task task = new Task();
        task.setCourse(testCourse);
        task.setTitle("测试任务");
        task.setDescription("测试描述");
        task.setType(Task.TaskType.HOMEWORK);
        task.setStartDate(startDate);
        task.setDueDate(dueDate);
        task.setIsPublished(true);
        testTask = taskRepository.save(task);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试提交内容");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("任务尚未开始，无法提交", exception.getMessage());
    }

    /**
     * 测试2: 任务已开始时可以提交
     */
    @Test
    void testSubmitTask_TaskStarted_ShouldSucceed() throws Exception {
        // 创建已开始的任务（开始时间在过去）
        LocalDateTime startDate = LocalDateTime.now().minusDays(1);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        Task task = new Task();
        task.setCourse(testCourse);
        task.setTitle("测试任务");
        task.setDescription("测试描述");
        task.setType(Task.TaskType.HOMEWORK);
        task.setStartDate(startDate);
        task.setDueDate(dueDate);
        task.setIsPublished(true);
        testTask = taskRepository.save(task);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试提交内容");

        // 应该成功提交
        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });
    }

    /**
     * 测试3: 任务没有设置开始时间时可以提交（向后兼容）
     */
    @Test
    void testSubmitTask_NoStartDate_ShouldSucceed() throws Exception {
        // 创建没有开始时间的任务
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        Task task = new Task();
        task.setCourse(testCourse);
        task.setTitle("测试任务");
        task.setDescription("测试描述");
        task.setType(Task.TaskType.HOMEWORK);
        task.setStartDate(null); // 没有开始时间
        task.setDueDate(dueDate);
        task.setIsPublished(true);
        testTask = taskRepository.save(task);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试提交内容");

        // 应该成功提交（向后兼容，没有开始时间的任务可以随时提交）
        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });
    }

    /**
     * 测试4: 任务开始时间正好是当前时间时可以提交（边界情况）
     */
    @Test
    void testSubmitTask_StartDateIsNow_ShouldSucceed() throws Exception {
        // 创建开始时间正好是当前时间的任务
        LocalDateTime startDate = LocalDateTime.now();
        LocalDateTime dueDate = LocalDateTime.now().plusDays(7);

        Task task = new Task();
        task.setCourse(testCourse);
        task.setTitle("测试任务");
        task.setDescription("测试描述");
        task.setType(Task.TaskType.HOMEWORK);
        task.setStartDate(startDate);
        task.setDueDate(dueDate);
        task.setIsPublished(true);
        testTask = taskRepository.save(task);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试提交内容");

        // 应该成功提交（开始时间等于当前时间，视为已开始）
        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });
    }

    /**
     * 测试5: 任务已过期时不能提交（即使已开始）
     */
    @Test
    void testSubmitTask_TaskExpired_ShouldThrowException() {
        // 创建已过期但已开始的任务
        LocalDateTime startDate = LocalDateTime.now().minusDays(2);
        LocalDateTime dueDate = LocalDateTime.now().minusDays(1); // 已过期

        Task task = new Task();
        task.setCourse(testCourse);
        task.setTitle("测试任务");
        task.setDescription("测试描述");
        task.setType(Task.TaskType.HOMEWORK);
        task.setStartDate(startDate);
        task.setDueDate(dueDate);
        task.setIsPublished(true);
        testTask = taskRepository.save(task);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试提交内容");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("任务已过期，无法提交", exception.getMessage());
    }

    /**
     * 测试6: 任务未开始但已过期的情况（开始时间在未来，截止时间也在未来但早于开始时间）
     * 这种情况在创建任务时应该被拒绝，但这里测试提交时的行为
     */
    @Test
    void testSubmitTask_NotStartedButExpired_ShouldThrowNotStartedException() {
        // 创建开始时间在未来，但截止时间也在未来的任务
        // 注意：这种情况在创建任务时应该被拒绝，但这里测试提交时的行为
        LocalDateTime startDate = LocalDateTime.now().plusDays(7);
        LocalDateTime dueDate = LocalDateTime.now().plusDays(14);

        Task task = new Task();
        task.setCourse(testCourse);
        task.setTitle("测试任务");
        task.setDescription("测试描述");
        task.setType(Task.TaskType.HOMEWORK);
        task.setStartDate(startDate);
        task.setDueDate(dueDate);
        task.setIsPublished(true);
        testTask = taskRepository.save(task);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试提交内容");

        // 应该抛出"任务尚未开始"异常（先检查开始时间）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("任务尚未开始，无法提交", exception.getMessage());
    }
}

