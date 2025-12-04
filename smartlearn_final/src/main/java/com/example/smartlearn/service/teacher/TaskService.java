package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.PublishExamRequest;
import com.example.smartlearn.dto.request.TaskRequest;
import com.example.smartlearn.dto.response.QuizDetailResponse;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.dto.response.TaskResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.exception.SecurityException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.NotificationRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.TaskKnowledgePointRepository;
import com.example.smartlearn.repository.TaskReminderConfigRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.service.teacher.TaskKnowledgePointRecommendationService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final CourseRepository courseRepository;
    private final QuizRepository quizRepository;
    private final TaskKnowledgePointRepository taskKnowledgePointRepository;
    private final com.example.smartlearn.repository.StudentCourseRepository studentCourseRepository;
    private final com.example.smartlearn.repository.StudentRepository studentRepository;
    private final com.example.smartlearn.repository.TaskStudentRepository taskStudentRepository;
    private final com.example.smartlearn.service.teacher.TaskReminderService taskReminderService;
    private final TaskReminderConfigRepository taskReminderConfigRepository;
    private final NotificationRepository notificationRepository;
    private final TaskKnowledgePointRecommendationService recommendationService;

    private TaskResponse convertToResponse(Task task) {
        TaskResponse response = new TaskResponse();
        response.setId(task.getId());
        response.setCourseId(task.getCourse().getCourseId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setType(task.getType().name());
        response.setQuizId(task.getQuiz() != null ? task.getQuiz().getId() : null);
        response.setStartDate(task.getStartDate());
        response.setDueDate(task.getDueDate());
        response.setCreatedAt(task.getCreatedAt());
        response.setIsPublished(task.getIsPublished() != null ? task.getIsPublished() : false);
        return response;
    }

    @Autowired
    public TaskService(TaskRepository taskRepository, CourseRepository courseRepository, QuizRepository quizRepository,
                       TaskKnowledgePointRepository taskKnowledgePointRepository,
                       com.example.smartlearn.repository.StudentCourseRepository studentCourseRepository,
                       com.example.smartlearn.repository.StudentRepository studentRepository,
                       com.example.smartlearn.repository.TaskStudentRepository taskStudentRepository,
                       com.example.smartlearn.service.teacher.TaskReminderService taskReminderService,
                       TaskReminderConfigRepository taskReminderConfigRepository,
                       NotificationRepository notificationRepository,
                       TaskKnowledgePointRecommendationService recommendationService) {
        this.taskRepository = taskRepository;
        this.courseRepository = courseRepository;
        this.quizRepository = quizRepository;
        this.taskKnowledgePointRepository = taskKnowledgePointRepository;
        this.studentCourseRepository = studentCourseRepository;
        this.studentRepository = studentRepository;
        this.taskStudentRepository = taskStudentRepository;
        this.taskReminderService = taskReminderService;
        this.taskReminderConfigRepository = taskReminderConfigRepository;
        this.notificationRepository = notificationRepository;
        this.recommendationService = recommendationService;
    }
    // 新增：获取单个任务详情
    public TaskResponse getTaskById(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("任务不存在: " + taskId));

        TaskResponse response = convertToResponse(task);

        // 如果任务类型是QUIZ且有关联的试卷，则获取试卷详情
        if (task.getType() == Task.TaskType.QUIZ && task.getQuiz() != null) {
            QuizDetailResponse quizDetail = new QuizDetailResponse(task.getQuiz());
            response.setQuizDetail(quizDetail);
        }

        return response;
    }


    // 新增：编辑任务
    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("任务不存在: " + taskId));

        // 验证课程权限（如果需要）
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在: " + request.getCourseId()));

        // 更新基本信息
        task.setCourse(course);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
//        task.setType(Task.TaskType.valueOf(request.getType()));
        task.setDueDate(request.getDueDate());

        // 更新关联的试卷（如果是QUIZ类型）
        if (request.getQuizId() != null && task.getType() == Task.TaskType.QUIZ) {
            Quiz quiz = quizRepository.findById(request.getQuizId())
                    .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));
            // 验证试卷是否属于该课程
            if (!quiz.getCourse().getCourseId().equals(course.getCourseId())) {
                throw new IllegalArgumentException("试卷不属于该课程");
            }
            task.setQuiz(quiz);
        } else {
            task.setQuiz(null);
        }

        Task updated = taskRepository.save(task);

        // 重要：任务内容更新后，清空旧的推荐记录
        // 这样用户在编辑后重新进入关联页面时，会触发新的推荐
        recommendationService.clearRecommendations(taskId); // 使用注入的服务

        return convertToResponse(updated);
    }

    @Transactional
    public TaskResponse createTask(TaskRequest request) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在：" + request.getCourseId()));

        Task task = new Task();
        task.setCourse(course);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setType(Task.TaskType.valueOf(request.getType()));

        if (request.getQuizId() != null) {
            Quiz quiz = quizRepository.findById(request.getQuizId())
                    .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));
            
            // 验证试卷是否属于指定课程
            if (quiz.getCourse() == null || !quiz.getCourse().getCourseId().equals(request.getCourseId())) {
                throw new IllegalArgumentException("试卷不属于指定课程");
            }
            
            // 检查 quiz_id 是否已经被其他任务使用（唯一约束验证）
            List<Task> existingTasks = taskRepository.findByQuizId(request.getQuizId());
            if (!existingTasks.isEmpty()) {
                Task existingTask = existingTasks.get(0);
                throw new IllegalArgumentException(
                    String.format("该试卷已被任务「%s」(ID: %d) 使用，无法重复使用。请先删除原任务或使用其他试卷。", 
                        existingTask.getTitle(), existingTask.getId()));
            }
            
            task.setQuiz(quiz);
        }

        // 设置开始时间和截止时间
        task.setStartDate(request.getStartDate());
        task.setDueDate(request.getDueDate());
        // 根据请求决定是否立即发布，默认不发布
        task.setIsPublished(Boolean.TRUE.equals(request.getIsPublished()));

        // 验证开始时间和截止时间
        if (task.getStartDate() != null && task.getDueDate() != null) {
            if (task.getStartDate().isAfter(task.getDueDate())) {
                throw new IllegalArgumentException("任务开始时间不能晚于截止时间");
            }
        }

        Task saved = taskRepository.save(task);

        // ✅ 新增：处理发布对象（支持所有任务类型：HOMEWORK、QUIZ、REPORT）
        if (request.getTargetType() != null && "STUDENT".equalsIgnoreCase(request.getTargetType())) {
            if (request.getStudentIds() == null || request.getStudentIds().isEmpty()) {
                throw new IllegalArgumentException("指定学生发布时，必须提供学生ID列表");
            }
            
            // 验证学生是否属于该课程
            for (Long studentId : request.getStudentIds()) {
                com.example.smartlearn.model.Student student = studentRepository.findById(studentId)
                        .orElseThrow(() -> new ResourceNotFoundException("学生不存在: " + studentId));
                
                // 验证学生是否选课
                if (!studentCourseRepository.existsByStudentStudentIdAndCourseCourseId(studentId, course.getCourseId())) {
                    throw new IllegalArgumentException("学生 " + student.getStudentName() + " 未选此课程");
                }
                
                // 创建关联
                com.example.smartlearn.model.TaskStudent taskStudent = new com.example.smartlearn.model.TaskStudent();
                taskStudent.setTask(saved);
                taskStudent.setStudent(student);
                taskStudentRepository.save(taskStudent);
            }
        } else if (request.getTargetType() != null && "CLASS".equalsIgnoreCase(request.getTargetType())) {
            // 发布给指定班级：根据班级名称筛选学生
            if (request.getClassNames() == null || request.getClassNames().isEmpty()) {
                throw new IllegalArgumentException("指定班级发布时，必须提供班级名称列表");
            }
            
            // 查询指定班级的学生（且必须选此课程）
            List<com.example.smartlearn.model.Student> classStudents = 
                    studentRepository.findByCourseIdAndClassNames(course.getCourseId(), request.getClassNames());
            
            if (classStudents.isEmpty()) {
                throw new IllegalArgumentException("指定的班级中没有学生选此课程");
            }
            
            // 为每个学生创建 TaskStudent 关联
            for (com.example.smartlearn.model.Student student : classStudents) {
                com.example.smartlearn.model.TaskStudent taskStudent = new com.example.smartlearn.model.TaskStudent();
                taskStudent.setTask(saved);
                taskStudent.setStudent(student);
                taskStudentRepository.save(taskStudent);
            }
        }
        // 如果没有指定 targetType，默认发布给整个课程的所有学生（不创建 TaskStudent 关联，所有选课学生可见）

        // ✅ 重要：刷新持久化上下文，确保 TaskStudent 关联已保存到数据库
        taskRepository.flush();
        taskStudentRepository.flush();

        // ✅ 新增：任务发布后立即发送开始通知（如果任务已发布且有开始时间）
        // ✅ 修复：确保在 TaskStudent 关联创建后再发送通知
        if (saved.getIsPublished() != null && saved.getIsPublished() && saved.getStartDate() != null) {
            try {
                // ✅ 重要：重新从数据库加载任务，确保获取最新的 TaskStudent 关联
                Task taskForNotification = taskRepository.findById(saved.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("任务不存在: " + saved.getId()));
                
                // ✅ 修复：只要任务已发布且有开始时间，就立即发送通知（不限制时间范围）
                taskReminderService.sendStartReminder(taskForNotification);
                System.out.println("✅ 任务创建后已发送开始通知: taskId=" + saved.getId() + ", title=" + saved.getTitle());
            } catch (Exception e) {
                // 通知发送失败不影响任务创建，只记录日志
                System.err.println("❌ 发送任务开始通知失败: taskId=" + saved.getId() + ", error=" + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("⚠️ 任务未满足通知发送条件: taskId=" + saved.getId() + 
                ", isPublished=" + saved.getIsPublished() + ", startDate=" + saved.getStartDate());
        }

        TaskResponse response = convertToResponse(saved);

        // 如果任务类型是QUIZ且有关联的试卷，则获取试卷详情
        if (saved.getType() == Task.TaskType.QUIZ && saved.getQuiz() != null) {
            QuizDetailResponse quizDetail = new QuizDetailResponse(saved.getQuiz());
            response.setQuizDetail(quizDetail);
        }

        return response;
    }

//    public List<TaskResponse> getTasksByCourse(Long courseId) {
//        return taskRepository.findByCourseCourseId(courseId).stream().map(task -> {
//            TaskResponse response = new TaskResponse();
//            response.setId(task.getId());
//            response.setCourseId(courseId);
//            response.setTitle(task.getTitle());
//            response.setDescription(task.getDescription());
//            response.setType(task.getType().name());
//            response.setDueDate(task.getDueDate());
//            response.setCreatedAt(task.getCreatedAt());
//            return response;
//        }).collect(Collectors.toList());
//    }
// 修改：添加教师权限验证
public List<TaskResponse> getTasksByCourse(Long courseId, Long teacherId) {
    // 打印当前的输入值,帮助定位问题
    System.out.println("DEBUG - 尝试访问课程ID: " + courseId + ", 当前操作教师ID: " + teacherId);
    
    // 验证教师是否有权限访问该课程
    Course course = courseRepository.findById(courseId)
            .orElseThrow(() -> new ResourceNotFoundException("课程不存在：" + courseId));

    // 打印数据库中查到的课程老师ID
    System.out.println("DEBUG - 课程数据库中的教师ID: " + course.getTeacherId());

    if (course.getTeacherId() == null || !course.getTeacherId().equals(teacherId)) {
        System.out.println("ERROR - 权限验证失败: 课程拥有者ID(" + course.getTeacherId() + 
            ") != 当前操作教师ID(" + teacherId + ")");
        throw new SecurityException("无权访问此课程的任务");
    }

    return taskRepository.findByCourseCourseId(courseId).stream().map(task -> {
        TaskResponse response = new TaskResponse();
        response.setId(task.getId());
        response.setCourseId(courseId);
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setType(task.getType().name());
        response.setQuizId(task.getQuiz() != null ? task.getQuiz().getId() : null);
        response.setStartDate(task.getStartDate());
        response.setDueDate(task.getDueDate());
        response.setCreatedAt(task.getCreatedAt());
        
        // 新增：如果任务类型是QUIZ且有关联的试卷，则获取试卷详情
        if (task.getType() == Task.TaskType.QUIZ && task.getQuiz() != null) {
            QuizDetailResponse quizDetail = new QuizDetailResponse(task.getQuiz());
            response.setQuizDetail(quizDetail);
        }
        
        return response;
    }).collect(Collectors.toList());
}

    @Transactional
    public void deleteTask(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("任务不存在"));
        // 删除任务-知识点关联（来自远程仓库）
        taskKnowledgePointRepository.deleteByTaskId(task.getId());
        // 清理提醒配置、TaskStudent、通知等依赖实体
        taskReminderConfigRepository.deleteByTaskId(taskId);
        taskStudentRepository.deleteByTaskId(taskId);
        notificationRepository.deleteByTaskId(taskId);
        taskRepository.delete(task);
        taskRepository.flush(); // 确保立即删除，释放唯一约束
    }

    /**
     * 获取教师可用的试卷列表
     * 用于创建QUIZ任务时选择试卷
     */
    public List<QuizResponse> getAvailableQuizzes(Long teacherId, Long courseId) {
        // 验证课程是否存在且教师有权限
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在：" + courseId));

        if (course.getTeacherId() == null || !course.getTeacherId().equals(teacherId)) {
            throw new SecurityException("无权访问此课程的试卷");
        }

        List<Quiz> quizzes;
        
        if (courseId != null) {
            // 获取该课程下的试卷，并且创建者是当前教师
            quizzes = quizRepository.findAllByCourseCourseId(courseId).stream()
                    .filter(quiz -> quiz.getCreator().getTeacherId().equals(teacherId))
                    .collect(Collectors.toList());
        } else {
            // 获取教师创建的所有试卷
            quizzes = quizRepository.findByCreatorTeacherId(teacherId);
        }
        
        return quizzes.stream()
                .map(QuizResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 一键发布考试
     * 将试卷发布为QUIZ类型的任务，并自动设置为已发布状态
     */
    @Transactional
    public TaskResponse publishQuizAsExam(PublishExamRequest request, Long teacherId) {
        // 1. 验证试卷存在，使用JOIN FETCH加载creator避免懒加载问题
        Quiz quiz = quizRepository.findByIdWithCreator(request.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 2. 验证权限：只能发布自己创建的试卷（先检查，避免后续操作）
        if (quiz.getCreator() == null || !quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new SecurityException("您没有权限发布此试卷");
        }

        // 3. 验证课程是否存在（在检查题目之前）
        Course course = quiz.getCourse();
        if (course == null) {
            throw new ResourceNotFoundException("试卷未关联课程");
        }

        // 4. 验证教师有权限访问该课程
        if (course.getTeacherId() == null || !course.getTeacherId().equals(teacherId)) {
            throw new SecurityException("您没有权限在此课程下发布考试");
        }

        // 5. 验证试卷有题目（最后检查，避免懒加载问题）
        if (quiz.getQuestions() == null || quiz.getQuestions().isEmpty()) {
            throw new IllegalArgumentException("试卷没有题目，无法发布");
        }

        // 6. 创建QUIZ类型任务
        Task task = new Task();
        task.setType(Task.TaskType.QUIZ);
        task.setQuiz(quiz);
        task.setCourse(course);
        task.setTitle(request.getTitle() != null ? request.getTitle() : quiz.getTitle());
        task.setDescription(request.getDescription());
        task.setStartDate(request.getStartDate());
        task.setDueDate(request.getDueDate());
        task.setIsPublished(true); // 设置为已发布

        // 验证开始时间和截止时间
        if (task.getStartDate() == null || task.getDueDate() == null) {
            throw new IllegalArgumentException("考试必须设置开始时间和截止时间");
        }
        if (task.getStartDate().isAfter(task.getDueDate())) {
            throw new IllegalArgumentException("任务开始时间不能晚于截止时间");
        }

        // 7. 保存任务
        Task saved = taskRepository.save(task);

        // 8. 处理发布对象：如果指定了学生，创建 TaskStudent 关联
        if (request.getTargetType() != null && "STUDENT".equalsIgnoreCase(request.getTargetType())) {
            if (request.getStudentIds() == null || request.getStudentIds().isEmpty()) {
                throw new IllegalArgumentException("指定学生发布时，必须提供学生ID列表");
            }
            
            // 验证学生是否属于该课程
            for (Long studentId : request.getStudentIds()) {
                com.example.smartlearn.model.Student student = studentRepository.findById(studentId)
                        .orElseThrow(() -> new ResourceNotFoundException("学生不存在: " + studentId));
                
                // 验证学生是否选课
                if (!studentCourseRepository.existsByStudentStudentIdAndCourseCourseId(studentId, course.getCourseId())) {
                    throw new IllegalArgumentException("学生 " + student.getStudentName() + " 未选此课程");
                }
                
                // 创建关联
                com.example.smartlearn.model.TaskStudent taskStudent = new com.example.smartlearn.model.TaskStudent();
                taskStudent.setTask(saved);
                taskStudent.setStudent(student);
                taskStudentRepository.save(taskStudent);
            }
        } else if (request.getTargetType() != null && "CLASS".equalsIgnoreCase(request.getTargetType())) {
            // 发布给指定班级：根据班级名称筛选学生
            if (request.getClassNames() == null || request.getClassNames().isEmpty()) {
                throw new IllegalArgumentException("指定班级发布时，必须提供班级名称列表");
            }
            
            // 查询指定班级的学生（且必须选此课程）
            List<com.example.smartlearn.model.Student> classStudents = 
                    studentRepository.findByCourseIdAndClassNames(course.getCourseId(), request.getClassNames());
            
            if (classStudents.isEmpty()) {
                throw new IllegalArgumentException("指定的班级中没有学生选此课程");
            }
            
            // 为每个学生创建 TaskStudent 关联
            for (com.example.smartlearn.model.Student student : classStudents) {
                com.example.smartlearn.model.TaskStudent taskStudent = new com.example.smartlearn.model.TaskStudent();
                taskStudent.setTask(saved);
                taskStudent.setStudent(student);
                taskStudentRepository.save(taskStudent);
            }
        }
        // 如果没有指定 targetType，默认发布给整个课程的所有学生（不创建 TaskStudent 关联，所有选课学生可见）

        // ✅ 重要：刷新持久化上下文，确保 TaskStudent 关联已保存到数据库
        taskRepository.flush();
        taskStudentRepository.flush();

        // 9. ✅ 新增：任务发布后立即发送开始通知
        // ✅ 修复：确保在 TaskStudent 关联创建后再发送通知
        if (saved.getIsPublished() != null && saved.getIsPublished() && saved.getStartDate() != null) {
            try {
                // ✅ 重要：重新从数据库加载任务，确保获取最新的 TaskStudent 关联
                Task taskForNotification = taskRepository.findById(saved.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("任务不存在: " + saved.getId()));
                
                // ✅ 修复：只要任务已发布且有开始时间，就立即发送通知（不限制时间范围）
                taskReminderService.sendStartReminder(taskForNotification);
                System.out.println("✅ 考试发布后已发送开始通知: taskId=" + saved.getId() + ", title=" + saved.getTitle());
            } catch (Exception e) {
                // 通知发送失败不影响任务创建，只记录日志
                System.err.println("❌ 发送任务开始通知失败: taskId=" + saved.getId() + ", error=" + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("⚠️ 任务未满足通知发送条件: taskId=" + saved.getId() + 
                ", isPublished=" + saved.getIsPublished() + ", startDate=" + saved.getStartDate());
        }

        // 10. 构建响应
        TaskResponse response = convertToResponse(saved);
        if (saved.getQuiz() != null) {
            QuizDetailResponse quizDetail = new QuizDetailResponse(saved.getQuiz());
            response.setQuizDetail(quizDetail);
        }

        return response;
    }

    /**
     * 取消发布考试
     * 将任务设置为未发布状态
     */
    @Transactional
    public TaskResponse unpublishExam(Long taskId, Long teacherId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("任务不存在"));

        // 验证权限
        if (task.getCourse().getTeacherId() == null || !task.getCourse().getTeacherId().equals(teacherId)) {
            throw new SecurityException("您没有权限取消发布此考试");
        }

        // 设置为未发布
        task.setIsPublished(false);
        Task saved = taskRepository.save(task);

        return convertToResponse(saved);
    }
}