package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.ExamProgressResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.exception.SecurityException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Student;
import com.example.smartlearn.model.StudentCourse;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考试监控服务
 * 用于教师实时监控学生答题进度
 */
@Service
@Transactional
public class ExamMonitoringService {
    
    private static final Logger logger = LoggerFactory.getLogger(ExamMonitoringService.class);
    
    @Autowired
    private TaskRepository taskRepository;
    
    @Autowired
    private com.example.smartlearn.repository.StudentRepository studentRepository;
    
    @Autowired
    private StudentCourseRepository studentCourseRepository;
    
    @Autowired
    private SubmissionRepository submissionRepository;
    
    @Autowired
    private TaskStudentRepository taskStudentRepository;
    
    /**
     * 获取考试进度监控信息
     * @param taskId 任务ID
     * @param teacherId 教师ID
     * @return 考试进度响应
     */
    public ExamProgressResponse getExamProgress(Long taskId, Long teacherId) {
        // 1. 验证任务存在并重新加载，确保获取最新的 startDate（特别是在测试中修改了 startDate 后）
        // 先刷新持久化上下文，然后重新加载
        taskRepository.flush();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("任务不存在"));
        
        // 2. 验证任务类型为QUIZ
        if (task.getType() != Task.TaskType.QUIZ) {
            throw new IllegalArgumentException("只能监控测验类型的任务");
        }
        
        // 3. 验证教师权限
        Course course = task.getCourse();
        if (course == null || course.getTeacherId() == null || !course.getTeacherId().equals(teacherId)) {
            throw new SecurityException("您没有权限查看此考试的进度");
        }
        
        // 获取 courseId，确保在事务内正确获取
        Long courseId = course.getCourseId();
        logger.debug("获取考试进度 - taskId: {}, courseId: {}, teacherId: {}", taskId, courseId, teacherId);
        
        // 获取任务的开始时间，确保使用最新的值
        // 重新从数据库加载任务，确保获取最新的 startDate
        task = taskRepository.findById(taskId).orElseThrow();
        LocalDateTime taskStartDate = task.getStartDate();
        logger.info("任务开始时间 - taskId: {}, startDate: {}, task对象hashCode: {}", taskId, taskStartDate, task.hashCode());
        
        // 再次验证 startDate
        LocalDateTime taskStartDate2 = task.getStartDate();
        logger.info("再次获取任务开始时间 - taskId: {}, startDate: {}, 两次是否相同: {}", 
                taskId, taskStartDate2, taskStartDate.equals(taskStartDate2));
        
        // 4. 获取所有应该参加考试的学生
        List<Student> targetStudents = getTargetStudents(task, courseId);
        logger.info("获取目标学生 - taskId: {}, courseId: {}, 学生数量: {}", taskId, courseId, targetStudents.size());
        
        // 5. 获取所有提交记录
        Map<Long, Submission> submissionMap = submissionRepository.findByTaskId(taskId).stream()
                .collect(Collectors.toMap(
                        s -> s.getStudent().getStudentId(),
                        s -> s,
                        (s1, s2) -> s1 // 如果有重复，保留第一个
                ));
        
        // 6. 构建学生进度列表
        List<ExamProgressResponse.StudentProgress> studentProgressList = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        
        for (Student student : targetStudents) {
            ExamProgressResponse.StudentProgress progress = new ExamProgressResponse.StudentProgress();
            progress.setStudentId(student.getStudentId());
            progress.setStudentName(student.getStudentName());
            progress.setClassName(student.getClassName());
            
            Submission submission = submissionMap.get(student.getStudentId());
            
            if (submission != null) {
                // 已提交
                progress.setStatus("SUBMITTED");
                progress.setSubmissionId(submission.getId());
                progress.setSubmittedAt(submission.getSubmittedAt());
                progress.setGrade(submission.getGrade());
                
                // 计算答题时长 - 使用重新加载后的 taskStartDate
                if (submission.getSubmittedAt() != null && taskStartDate != null) {
                    long minutes = ChronoUnit.MINUTES.between(taskStartDate, submission.getSubmittedAt());
                    logger.info("计算答题时长 - studentId: {}, startDate: {}, submittedAt: {}, 时长(分钟): {}", 
                            student.getStudentId(), taskStartDate, submission.getSubmittedAt(), minutes);
                    // 如果计算结果是负数，说明时间顺序有问题
                    if (minutes < 0) {
                        logger.error("时长计算错误 - 结果为负数，可能时间顺序有问题: startDate={}, submittedAt={}, minutes={}", 
                                taskStartDate, submission.getSubmittedAt(), minutes);
                    }
                    progress.setDurationMinutes(minutes);
                } else {
                    logger.warn("无法计算答题时长 - studentId: {}, startDate: {}, submittedAt: {}", 
                            student.getStudentId(), taskStartDate, submission.getSubmittedAt());
                }
            } else {
                // 判断是否已开始
                if (taskStartDate != null && now.isBefore(taskStartDate)) {
                    progress.setStatus("NOT_STARTED");
                } else if (task.getDueDate() != null && now.isAfter(task.getDueDate())) {
                    progress.setStatus("NOT_STARTED"); // 已过期但未提交
                } else {
                    progress.setStatus("IN_PROGRESS");
                    progress.setStartTime(taskStartDate);
                }
            }
            
            studentProgressList.add(progress);
        }
        
        logger.info("构建学生进度列表完成 - taskId: {}, targetStudents数量: {}, studentProgressList数量: {}", 
                taskId, targetStudents.size(), studentProgressList.size());
        
        // 7. 计算统计信息
        ExamProgressResponse.Statistics statistics = new ExamProgressResponse.Statistics();
        statistics.setTotalStudents(targetStudents.size());
        logger.info("设置统计信息 - taskId: {}, totalStudents: {}", taskId, statistics.getTotalStudents());
        statistics.setNotStartedCount((int) studentProgressList.stream()
                .filter(p -> "NOT_STARTED".equals(p.getStatus()))
                .count());
        statistics.setInProgressCount((int) studentProgressList.stream()
                .filter(p -> "IN_PROGRESS".equals(p.getStatus()))
                .count());
        statistics.setSubmittedCount((int) studentProgressList.stream()
                .filter(p -> "SUBMITTED".equals(p.getStatus()))
                .count());
        
        if (statistics.getTotalStudents() > 0) {
            statistics.setSubmissionRate(
                    (double) statistics.getSubmittedCount() / statistics.getTotalStudents() * 100);
        } else {
            statistics.setSubmissionRate(0.0);
        }
        
        // 8. 构建响应
        ExamProgressResponse response = new ExamProgressResponse();
        response.setTaskId(task.getId());
        response.setTaskTitle(task.getTitle());
        response.setCourseId(course.getCourseId());
        response.setCourseName(course.getName());
        response.setStartDate(task.getStartDate());
        response.setDueDate(task.getDueDate());
        response.setStudentProgressList(studentProgressList);
        response.setStatistics(statistics);
        
        logger.info("返回响应 - taskId: {}, statistics.totalStudents: {}, studentProgressList.size: {}, statistics对象: {}", 
                taskId, response.getStatistics() != null ? response.getStatistics().getTotalStudents() : "null", 
                response.getStudentProgressList() != null ? response.getStudentProgressList().size() : "null",
                response.getStatistics());
        
        return response;
    }
    
    /**
     * 获取目标学生列表
     * 如果任务指定了学生，返回指定学生；否则返回课程的所有选课学生
     */
    private List<Student> getTargetStudents(Task task, Long courseId) {
        logger.debug("getTargetStudents - taskId: {}, courseId: {}", task.getId(), courseId);
        
        // 检查是否有指定的学生
        List<com.example.smartlearn.model.TaskStudent> taskStudents = taskStudentRepository.findByTaskId(task.getId());
        logger.debug("查询TaskStudent - taskId: {}, 数量: {}", task.getId(), taskStudents != null ? taskStudents.size() : 0);
            
            // 使用JOIN FETCH预加载Student，避免懒加载问题
            List<StudentCourse> studentCourses = studentCourseRepository.findByCourseCourseIdWithStudent(courseId);
            logger.info("查询到StudentCourse - courseId: {}, 数量: {}", courseId, studentCourses.size());
            
            if (!studentCourses.isEmpty()) {
                logger.info("第一个StudentCourse - id: {}, studentId: {}, courseId: {}", 
                        studentCourses.get(0).getId(), 
                        studentCourses.get(0).getStudent() != null ? studentCourses.get(0).getStudent().getStudentId() : "null",
                        studentCourses.get(0).getCourse() != null ? studentCourses.get(0).getCourse().getCourseId() : "null");
            }
            
        List<Student> courseStudents = new ArrayList<>();
            for (StudentCourse sc : studentCourses) {
                try {
                    Student s = sc.getStudent();
                    logger.info("提取学生 - StudentCourse.id: {}, Student.id: {}, Student.name: {}", 
                            sc.getId(), s != null ? s.getStudentId() : "null", s != null ? s.getStudentName() : "null");
                    if (s != null) {
                    courseStudents.add(s);
                    } else {
                        logger.warn("StudentCourse.id: {} 的Student为null", sc.getId());
                    }
                } catch (Exception e) {
                    logger.error("提取学生时出错 - StudentCourse.id: {}", sc.getId(), e);
                }
            }
            
        if (taskStudents != null && !taskStudents.isEmpty()) {
            // 任务指定了学生，优先这些学生，但合并课程中新增的学生，防止遗漏
            List<Student> students = new ArrayList<>();
            Set<Long> addedIds = new HashSet<>();
            for (com.example.smartlearn.model.TaskStudent ts : taskStudents) {
                Student s = ts.getStudent();
                if (s != null && addedIds.add(s.getStudentId())) {
                    students.add(s);
                }
            }
            for (Student s : courseStudents) {
                if (s != null && addedIds.add(s.getStudentId())) {
                    students.add(s);
                }
            }
            logger.debug("返回指定学生 + 新增课程学生 - 数量: {}", students.size());
            return students;
        }
        
        logger.info("返回课程学生 - courseId: {}, 数量: {}", courseId, courseStudents.size());
        return courseStudents;
    }
}

