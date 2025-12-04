package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.request.SubmissionRequest;
import com.example.smartlearn.dto.response.GeneralSubmissionResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 提交服务查询功能测试类
 * 测试提交记录查询和文件大小限制验证功能
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SubmissionServiceQueryTest {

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
    private Course testCourse1;
    private Course testCourse2;
    private Student testStudent1;
    private Student testStudent2;
    private Task homeworkTask1;
    private Task homeworkTask2;
    private Task reportTask1;
    private Submission homeworkSubmission1;
    private Submission homeworkSubmission2;
    private Submission reportSubmission1;

    @BeforeEach
    void setUp() throws IOException {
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
        testCourse1 = new Course();
        testCourse1.setName("测试课程1");
        testCourse1.setTeacherId(testTeacher.getTeacherId());
        testCourse1 = courseRepository.save(testCourse1);

        testCourse2 = new Course();
        testCourse2.setName("测试课程2");
        testCourse2.setTeacherId(testTeacher.getTeacherId());
        testCourse2 = courseRepository.save(testCourse2);

        // 创建测试学生
        testStudent1 = new Student();
        testStudent1.setStudentId(1L);
        testStudent1.setStudentName("学生1");
        testStudent1 = studentRepository.save(testStudent1);

        testStudent2 = new Student();
        testStudent2.setStudentId(2L);
        testStudent2.setStudentName("学生2");
        testStudent2 = studentRepository.save(testStudent2);

        // 创建学生选课关系
        StudentCourse sc1 = new StudentCourse();
        sc1.setStudent(testStudent1);
        sc1.setCourse(testCourse1);
        sc1.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc1);

        StudentCourse sc2 = new StudentCourse();
        sc2.setStudent(testStudent1);
        sc2.setCourse(testCourse2);
        sc2.setEnrollDate(LocalDateTime.now());
        studentCourseRepository.save(sc2);

        // 创建测试任务
        homeworkTask1 = new Task();
        homeworkTask1.setCourse(testCourse1);
        homeworkTask1.setTitle("作业任务1");
        homeworkTask1.setDescription("作业描述1");
        homeworkTask1.setType(Task.TaskType.HOMEWORK);
        homeworkTask1.setStartDate(LocalDateTime.now().minusDays(1));
        homeworkTask1.setDueDate(LocalDateTime.now().plusDays(7));
        homeworkTask1.setIsPublished(true);
        homeworkTask1 = taskRepository.save(homeworkTask1);

        homeworkTask2 = new Task();
        homeworkTask2.setCourse(testCourse2);
        homeworkTask2.setTitle("作业任务2");
        homeworkTask2.setDescription("作业描述2");
        homeworkTask2.setType(Task.TaskType.HOMEWORK);
        homeworkTask2.setStartDate(LocalDateTime.now().minusDays(1));
        homeworkTask2.setDueDate(LocalDateTime.now().plusDays(7));
        homeworkTask2.setIsPublished(true);
        homeworkTask2 = taskRepository.save(homeworkTask2);

        reportTask1 = new Task();
        reportTask1.setCourse(testCourse1);
        reportTask1.setTitle("报告任务1");
        reportTask1.setDescription("报告描述1");
        reportTask1.setType(Task.TaskType.REPORT);
        reportTask1.setStartDate(LocalDateTime.now().minusDays(1));
        reportTask1.setDueDate(LocalDateTime.now().plusDays(7));
        reportTask1.setIsPublished(true);
        reportTask1 = taskRepository.save(reportTask1);

        // 创建测试提交记录
        // 学生1的作业提交1
        homeworkSubmission1 = new Submission();
        homeworkSubmission1.setTask(homeworkTask1);
        homeworkSubmission1.setStudent(testStudent1);
        homeworkSubmission1.setContent("这是作业提交内容1");
        homeworkSubmission1.setGrade(new BigDecimal("85.5"));
        homeworkSubmission1.setFeedback("完成得很好");
        homeworkSubmission1 = submissionRepository.save(homeworkSubmission1);

        // 学生1的作业提交2
        homeworkSubmission2 = new Submission();
        homeworkSubmission2.setTask(homeworkTask2);
        homeworkSubmission2.setStudent(testStudent1);
        homeworkSubmission2.setContent("这是作业提交内容2");
        homeworkSubmission2.setGrade(new BigDecimal("90.0"));
        homeworkSubmission2 = submissionRepository.save(homeworkSubmission2);

        // 学生1的报告提交1
        reportSubmission1 = new Submission();
        reportSubmission1.setTask(reportTask1);
        reportSubmission1.setStudent(testStudent1);
        reportSubmission1.setFilePath("[{\"index\":0,\"original\":\"report1.pdf\",\"saved\":\"/uploads/report_1_3_1234567890.pdf\"}]");
        reportSubmission1.setGrade(new BigDecimal("88.0"));
        reportSubmission1 = submissionRepository.save(reportSubmission1);
    }

    /**
     * 测试1: 获取学生所有提交记录（不分页）
     */
    @Test
    void testGetStudentSubmissions_AllSubmissions() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<GeneralSubmissionResponse> result = submissionService.getStudentSubmissions(
                testStudent1.getStudentId(), null, null, pageable);

        assertNotNull(result);
        assertEquals(3, result.getTotalElements());
        assertEquals(3, result.getContent().size());
    }

    /**
     * 测试2: 按课程筛选提交记录
     */
    @Test
    void testGetStudentSubmissions_FilterByCourse() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<GeneralSubmissionResponse> result = submissionService.getStudentSubmissions(
                testStudent1.getStudentId(), testCourse1.getCourseId(), null, pageable);

        assertNotNull(result);
        assertEquals(2, result.getTotalElements()); // 课程1有2个提交
        assertEquals(2, result.getContent().size());
        
        // 验证都是课程1的提交
        for (GeneralSubmissionResponse response : result.getContent()) {
            assertEquals(testCourse1.getCourseId(), response.getCourseId());
        }
    }

    /**
     * 测试3: 按任务类型筛选提交记录
     */
    @Test
    void testGetStudentSubmissions_FilterByTaskType() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<GeneralSubmissionResponse> result = submissionService.getStudentSubmissions(
                testStudent1.getStudentId(), null, Task.TaskType.HOMEWORK, pageable);

        assertNotNull(result);
        assertEquals(2, result.getTotalElements()); // 有2个作业提交
        assertEquals(2, result.getContent().size());
        
        // 验证都是作业类型
        for (GeneralSubmissionResponse response : result.getContent()) {
            assertEquals(Task.TaskType.HOMEWORK.name(), response.getTaskType());
        }
    }

    /**
     * 测试4: 按课程和任务类型组合筛选
     */
    @Test
    void testGetStudentSubmissions_FilterByCourseAndTaskType() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<GeneralSubmissionResponse> result = submissionService.getStudentSubmissions(
                testStudent1.getStudentId(), testCourse1.getCourseId(), Task.TaskType.HOMEWORK, pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements()); // 课程1的作业只有1个
        assertEquals(1, result.getContent().size());
        
        GeneralSubmissionResponse response = result.getContent().get(0);
        assertEquals(testCourse1.getCourseId(), response.getCourseId());
        assertEquals(Task.TaskType.HOMEWORK.name(), response.getTaskType());
        assertEquals(homeworkTask1.getId(), response.getTaskId());
    }

    /**
     * 测试5: 分页功能
     */
    @Test
    void testGetStudentSubmissions_Pagination() {
        // 第一页
        Pageable pageable1 = PageRequest.of(0, 2);
        Page<GeneralSubmissionResponse> page1 = submissionService.getStudentSubmissions(
                testStudent1.getStudentId(), null, null, pageable1);

        assertEquals(3, page1.getTotalElements());
        assertEquals(2, page1.getContent().size());
        assertEquals(0, page1.getNumber());
        assertEquals(2, page1.getTotalPages());

        // 第二页
        Pageable pageable2 = PageRequest.of(1, 2);
        Page<GeneralSubmissionResponse> page2 = submissionService.getStudentSubmissions(
                testStudent1.getStudentId(), null, null, pageable2);

        assertEquals(3, page2.getTotalElements());
        assertEquals(1, page2.getContent().size());
        assertEquals(1, page2.getNumber());
    }

    /**
     * 测试6: 学生不存在时抛出异常
     */
    @Test
    void testGetStudentSubmissions_StudentNotFound() {
        Pageable pageable = PageRequest.of(0, 10);
        
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            submissionService.getStudentSubmissions(99999L, null, null, pageable);
        });

        assertEquals("学生不存在", exception.getMessage());
    }

    /**
     * 测试7: 获取提交记录详情（作业类型）
     */
    @Test
    void testGetSubmissionDetail_Homework() {
        GeneralSubmissionResponse result = submissionService.getSubmissionDetail(
                homeworkSubmission1.getId(), testStudent1.getStudentId());

        assertNotNull(result);
        assertEquals(homeworkSubmission1.getId(), result.getSubmissionId());
        assertEquals(testStudent1.getStudentId(), result.getStudentId());
        assertEquals(testStudent1.getStudentName(), result.getStudentName());
        assertEquals(homeworkTask1.getId(), result.getTaskId());
        assertEquals(homeworkTask1.getTitle(), result.getTaskTitle());
        assertEquals(Task.TaskType.HOMEWORK.name(), result.getTaskType());
        assertEquals("这是作业提交内容1", result.getContent());
        assertEquals(new BigDecimal("85.5"), result.getGrade());
        assertEquals("完成得很好", result.getFeedback());
        assertNull(result.getFiles()); // 作业类型没有文件
    }

    /**
     * 测试8: 获取提交记录详情（报告类型）
     */
    @Test
    void testGetSubmissionDetail_Report() {
        GeneralSubmissionResponse result = submissionService.getSubmissionDetail(
                reportSubmission1.getId(), testStudent1.getStudentId());

        assertNotNull(result);
        assertEquals(reportSubmission1.getId(), result.getSubmissionId());
        assertEquals(testStudent1.getStudentId(), result.getStudentId());
        assertEquals(reportTask1.getId(), result.getTaskId());
        assertEquals(Task.TaskType.REPORT.name(), result.getTaskType());
        assertNull(result.getContent()); // 报告类型没有文本内容
        assertNotNull(result.getFiles()); // 报告类型有文件
        assertEquals(1, result.getFiles().size());
        assertEquals("report1.pdf", result.getFiles().get(0).getOriginalName());
    }

    /**
     * 测试9: 权限验证 - 不能查看其他学生的提交
     */
    @Test
    void testGetSubmissionDetail_UnauthorizedAccess() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.getSubmissionDetail(homeworkSubmission1.getId(), testStudent2.getStudentId());
        });

        assertEquals("无权访问此提交记录", exception.getMessage());
    }

    /**
     * 测试10: 提交记录不存在时抛出异常
     */
    @Test
    void testGetSubmissionDetail_NotFound() {
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            submissionService.getSubmissionDetail(99999L, testStudent1.getStudentId());
        });

        assertEquals("提交记录不存在", exception.getMessage());
    }

    /**
     * 测试11: 文件大小限制验证 - 文件过大
     */
    @Test
    void testFileSizeLimit_FileTooLarge() throws IOException {
        // 创建一个新的报告任务用于测试
        Task testTask = new Task();
        testTask.setCourse(testCourse1);
        testTask.setTitle("测试文件大小限制任务");
        testTask.setDescription("测试描述");
        testTask.setType(Task.TaskType.REPORT);
        testTask.setStartDate(LocalDateTime.now().minusDays(1));
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);

        // 创建一个大文件（超过100MB限制，使用101MB来测试）
        MultipartFile largeFile = new MockMultipartFile(
                "file",
                "large.pdf",
                "application/pdf",
                new byte[101 * 1024 * 1024] // 101MB，超过100MB限制
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent1.getStudentId());
        request.setFiles(List.of(largeFile));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertTrue(exception.getMessage().contains("文件大小超出限制"));
        assertTrue(exception.getMessage().contains("large.pdf"));
    }

    /**
     * 测试12: 文件大小限制验证 - 文件大小正常
     */
    @Test
    void testFileSizeLimit_FileSizeNormal() throws IOException {
        // 创建一个新的报告任务用于测试
        Task testTask = new Task();
        testTask.setCourse(testCourse1);
        testTask.setTitle("测试正常文件大小任务");
        testTask.setDescription("测试描述");
        testTask.setType(Task.TaskType.REPORT);
        testTask.setStartDate(LocalDateTime.now().minusDays(1));
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);

        // 创建一个正常大小的文件（5MB，在限制内）
        MultipartFile normalFile = new MockMultipartFile(
                "file",
                "normal.pdf",
                "application/pdf",
                new byte[5 * 1024 * 1024] // 5MB，在100MB限制内
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent1.getStudentId());
        request.setFiles(List.of(normalFile));

        // 应该成功提交（不会抛出异常）
        assertDoesNotThrow(() -> {
            submissionService.submitTask(request);
        });
    }

    /**
     * 测试13: 文件数量限制验证 - 超过10个文件
     */
    @Test
    void testFileCountLimit_TooManyFiles() throws IOException {
        // 创建一个新的报告任务用于测试
        Task testTask = new Task();
        testTask.setCourse(testCourse1);
        testTask.setTitle("测试文件数量限制任务");
        testTask.setDescription("测试描述");
        testTask.setType(Task.TaskType.REPORT);
        testTask.setStartDate(LocalDateTime.now().minusDays(1));
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);

        // 创建11个文件
        List<MultipartFile> files = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            MultipartFile file = new MockMultipartFile(
                    "file" + i,
                    "file" + i + ".pdf",
                    "application/pdf",
                    new byte[1024] // 1KB
            );
            files.add(file);
        }

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent1.getStudentId());
        request.setFiles(files);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertEquals("一次最多只能上传10个文件", exception.getMessage());
    }

    /**
     * 测试14: 空文件验证
     */
    @Test
    void testFileValidation_EmptyFile() throws IOException {
        // 创建一个新的报告任务用于测试
        Task testTask = new Task();
        testTask.setCourse(testCourse1);
        testTask.setTitle("测试空文件验证任务");
        testTask.setDescription("测试描述");
        testTask.setType(Task.TaskType.REPORT);
        testTask.setStartDate(LocalDateTime.now().minusDays(1));
        testTask.setDueDate(LocalDateTime.now().plusDays(7));
        testTask.setIsPublished(true);
        testTask = taskRepository.save(testTask);

        MultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.pdf",
                "application/pdf",
                new byte[0] // 空文件
        );

        SubmissionRequest request = new SubmissionRequest();
        request.setTaskId(testTask.getId());
        request.setStudentId(testStudent1.getStudentId());
        request.setFiles(List.of(emptyFile));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            submissionService.submitTask(request);
        });

        assertTrue(exception.getMessage().contains("文件不能为空"));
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

