package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.request.SubmissionRequest;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.StudentRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 作业提交管理服务测试类
 * 测试作业提交、查询、管理等完整功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SubmissionServiceManagementTest {

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private SubmissionRepository submissionRepository;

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
    private Task homeworkTask;
    private Task reportTask;

    @BeforeEach
    void setUp() {
        // 清理测试数据
        submissionRepository.deleteAll();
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

        // 创建测试任务
        homeworkTask = new Task();
        homeworkTask.setCourse(testCourse);
        homeworkTask.setTitle("作业任务");
        homeworkTask.setDescription("完成第一章作业");
        homeworkTask.setType(Task.TaskType.HOMEWORK);
        homeworkTask.setStartDate(LocalDateTime.now().minusDays(1));
        homeworkTask.setDueDate(LocalDateTime.now().plusDays(7));
        homeworkTask.setIsPublished(true);
        homeworkTask = taskRepository.save(homeworkTask);

        reportTask = new Task();
        reportTask.setCourse(testCourse);
        reportTask.setTitle("报告任务");
        reportTask.setDescription("提交实验报告");
        reportTask.setType(Task.TaskType.REPORT);
        reportTask.setStartDate(LocalDateTime.now().minusDays(1));
        reportTask.setDueDate(LocalDateTime.now().plusDays(14));
        reportTask.setIsPublished(true);
        reportTask = taskRepository.save(reportTask);
    }

    /**
     * 测试1: 提交作业 - 成功
     */
    @Test
    void testSubmitTask_Homework_Success() throws IOException {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(homeworkTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("这是作业提交内容");

        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });

        // 验证提交记录已创建
        List<Submission> submissions = submissionRepository.findByTaskId(homeworkTask.getId());
        assertEquals(1, submissions.size());
        Submission submission = submissions.get(0);
        assertEquals(testStudent.getStudentId(), submission.getStudent().getStudentId());
        assertEquals("这是作业提交内容", submission.getContent());
        assertNull(submission.getFilePath());
    }

    /**
     * 测试2: 提交报告 - 成功
     */
    @Test
    void testSubmitTask_Report_Success() throws IOException {
        MultipartFile file = new MockMultipartFile(
                "file",
                "report.pdf",
                "application/pdf",
                new byte[1024] // 1KB
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(reportTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setFiles(List.of(file));

        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });

        // 验证提交记录已创建
        List<Submission> submissions = submissionRepository.findByTaskId(reportTask.getId());
        assertEquals(1, submissions.size());
        Submission submission = submissions.get(0);
        assertNotNull(submission.getFilePath());
        assertNull(submission.getContent());
    }

    /**
     * 测试3: 提交作业 - 任务不存在
     */
    @Test
    void testSubmitTask_TaskNotFound() {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(99999L);
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试内容");

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("任务不存在", exception.getMessage());
    }

    /**
     * 测试4: 提交作业 - 学生不存在
     */
    @Test
    void testSubmitTask_StudentNotFound() {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(homeworkTask.getId());
        request.setStudentId(99999L);
        request.setContent("测试内容");

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("学生不存在", exception.getMessage());
    }

    /**
     * 测试5: 提交作业 - 任务尚未开始
     */
    @Test
    void testSubmitTask_TaskNotStarted() {
        Task futureTask = new Task();
        futureTask.setCourse(testCourse);
        futureTask.setTitle("未来任务");
        futureTask.setType(Task.TaskType.HOMEWORK);
        futureTask.setStartDate(LocalDateTime.now().plusDays(1));
        futureTask.setDueDate(LocalDateTime.now().plusDays(7));
        futureTask.setIsPublished(true);
        futureTask = taskRepository.save(futureTask);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(futureTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试内容");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("任务尚未开始，无法提交", exception.getMessage());
    }

    /**
     * 测试6: 提交作业 - 任务已过期
     */
    @Test
    void testSubmitTask_TaskExpired() {
        Task expiredTask = new Task();
        expiredTask.setCourse(testCourse);
        expiredTask.setTitle("过期任务");
        expiredTask.setType(Task.TaskType.HOMEWORK);
        expiredTask.setStartDate(LocalDateTime.now().minusDays(2));
        expiredTask.setDueDate(LocalDateTime.now().minusDays(1));
        expiredTask.setIsPublished(true);
        expiredTask = taskRepository.save(expiredTask);

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(expiredTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("测试内容");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("任务已过期，无法提交", exception.getMessage());
    }

    /**
     * 测试7: 提交作业 - 重复提交
     */
    @Test
    void testSubmitTask_DuplicateSubmission() throws IOException {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(homeworkTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("第一次提交");

        // 第一次提交
        submissionService.submitTask(request);

        // 第二次提交应该失败
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("已提交过该任务", exception.getMessage());
    }

    /**
     * 测试8: 提交作业 - 作业类型不能提交文件
     */
    @Test
    void testSubmitTask_Homework_NoFiles() throws IOException {
        MultipartFile file = new MockMultipartFile(
                "file",
                "file.pdf",
                "application/pdf",
                new byte[1024]
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(homeworkTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setFiles(List.of(file));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("作业类型任务只能提交文本内容", exception.getMessage());
    }

    /**
     * 测试9: 提交报告 - 报告类型不能提交文本
     */
    @Test
    void testSubmitTask_Report_NoContent() {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(reportTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("文本内容");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("报告类型任务只能提交文件", exception.getMessage());
    }

    /**
     * 测试10: 提交作业 - 内容为空
     */
    @Test
    void testSubmitTask_Homework_EmptyContent() {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(homeworkTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setContent("");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("作业内容不能为空", exception.getMessage());
    }

    /**
     * 测试11: 提交报告 - 文件为空
     */
    @Test
    void testSubmitTask_Report_NoFiles() {
        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(reportTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setFiles(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("请上传报告文件", exception.getMessage());
    }

    /**
     * 测试12: 提交报告 - 文件格式不正确
     */
    @Test
    void testSubmitTask_Report_InvalidFileFormat() throws IOException {
        MultipartFile file = new MockMultipartFile(
                "file",
                "report.txt",
                "text/plain",
                new byte[1024]
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(reportTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setFiles(List.of(file));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("只支持word(.docx)或pdf(.pdf)格式文件", exception.getMessage());
    }

    /**
     * 测试13: 提交报告 - 多文件上传
     */
    @Test
    void testSubmitTask_Report_MultipleFiles() throws IOException {
        MultipartFile file1 = new MockMultipartFile(
                "file1",
                "report1.pdf",
                "application/pdf",
                new byte[1024]
        );
        MultipartFile file2 = new MockMultipartFile(
                "file2",
                "report2.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                new byte[2048]
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(reportTask.getId());
        request.setStudentId(testStudent.getStudentId());
        request.setFiles(List.of(file1, file2));

        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });

        // 验证提交记录已创建
        List<Submission> submissions = submissionRepository.findByTaskId(reportTask.getId());
        assertEquals(1, submissions.size());
        Submission submission = submissions.get(0);
        assertNotNull(submission.getFilePath());
        // 验证文件路径包含两个文件的信息
        assertTrue(submission.getFilePath().contains("report1.pdf"));
        assertTrue(submission.getFilePath().contains("report2.docx"));
    }

    /**
     * MockMultipartFile 实现类
     */
    private static class MockMultipartFile implements MultipartFile {
        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] content;

        public MockMultipartFile(String name, String originalFilename, String contentType, byte[] content) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.content = content;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return content == null || content.length == 0;
        }

        @Override
        public long getSize() {
            return content != null ? content.length : 0;
        }

        @Override
        public byte[] getBytes() throws IOException {
            return content;
        }

        @Override
        public java.io.InputStream getInputStream() throws IOException {
            return new ByteArrayInputStream(content);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            java.nio.file.Files.write(dest.toPath(), content);
        }
    }
}

