package com.example.smartlearn.service.student;

import com.example.smartlearn.dto.response.TaskDetailResponse;
import com.example.smartlearn.dto.response.TaskResponse;
import com.example.smartlearn.dto.response.Task_ResourceResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.exception.SecurityException;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.Task;
import com.example.smartlearn.model.Task_Resource;
import com.example.smartlearn.repository.StudentCourseRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.Task_ResourceRepository;
import com.example.smartlearn.repository.TaskStudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TaskStudentService {

    private final TaskRepository taskRepository;
    private final StudentCourseRepository studentCourseRepository;
    private final SubmissionRepository submissionRepository;
    private final Task_ResourceRepository taskResourceRepository;
    private final TaskStudentRepository taskStudentRepository;

    @Autowired
    public TaskStudentService(TaskRepository taskRepository,
                              StudentCourseRepository studentCourseRepository,
                              SubmissionRepository submissionRepository,
                              Task_ResourceRepository taskResourceRepository,
                              TaskStudentRepository taskStudentRepository) {
        this.taskRepository = taskRepository;
        this.studentCourseRepository = studentCourseRepository;
        this.submissionRepository = submissionRepository;
        this.taskResourceRepository = taskResourceRepository;
        this.taskStudentRepository = taskStudentRepository;
    }

    /**
     * 获取学生任务列表（带筛选条件）
     */
    @Transactional(readOnly = true)
    public List<TaskResponse> getStudentTasks(Long studentId,
                                              String courseCode,
                                              String courseName,
                                              String term,
                                              String taskType,
                                              Boolean submitted) {
        List<Long> courseIds = studentCourseRepository.findByStudentStudentId(studentId)
                .stream()
                .map(sc -> sc.getCourse().getCourseId())
                .collect(Collectors.toList());

        System.out.println("[TaskStudentService] 学生ID: " + studentId + ", 已选课程ID: " + courseIds);

        List<Task> allTasks = taskRepository.findByCourseCourseIdIn(courseIds);
        System.out.println("[TaskStudentService] 找到任务总数: " + allTasks.size());

        List<Task> accessibleTasks = allTasks.stream()
                .filter(task -> {
                    boolean accessible = isTaskAccessibleToStudent(task, studentId);
                    if (!accessible) {
                        System.out.println("[TaskStudentService] 任务 " + task.getId() + " (" + task.getTitle() + ") 对学生 " + studentId + " 不可见");
                    }
                    return accessible;
                })
                .collect(Collectors.toList());
        System.out.println("[TaskStudentService] 可访问任务数: " + accessibleTasks.size());

        List<Task> filteredTasks = accessibleTasks.stream()
                .filter(task -> {
                    boolean pass = applyFilters(task, courseCode, courseName, term, taskType);
                    if (!pass) {
                        System.out.println("[TaskStudentService] 任务 " + task.getId() + " (" + task.getTitle() + ") 未通过筛选条件");
                    }
                    return pass;
                })
                .collect(Collectors.toList());
        System.out.println("[TaskStudentService] 筛选后任务数: " + filteredTasks.size());
        System.out.println("[TaskStudentService] 筛选条件: courseCode=" + courseCode + ", courseName=" + courseName + ", term=" + term + ", taskType=" + taskType);

        List<TaskResponse> responses = filteredTasks.stream()
                .map(task -> convertToTaskResponse(task, studentId))
                .collect(Collectors.toList());

        List<TaskResponse> finalResponses = responses.stream()
                .filter(response -> filterBySubmittedStatus(response, submitted))
                .collect(Collectors.toList());
        System.out.println("[TaskStudentService] 最终返回任务数: " + finalResponses.size());

        return finalResponses;
    }

    /**
     * 获取任务详情（学生视角）
     */
    @Transactional(readOnly = true)
    public TaskDetailResponse getTaskDetailForStudent(Long studentId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("任务不存在"));

        validateTaskAccess(studentId, task);

        TaskDetailResponse response = new TaskDetailResponse();
        populateTaskDetailResponse(task, studentId, response);
        populateTaskResources(taskId, response);

        if (task.getType() == Task.TaskType.HOMEWORK || task.getType() == Task.TaskType.REPORT) {
            Submission submission = submissionRepository.findByStudentStudentIdAndTaskId(studentId, task.getId())
                    .stream().findFirst().orElse(null);
            if (submission != null) {
                response.setGrade(submission.getGrade());
                response.setFeedback(submission.getFeedback());
            }
        }

        return response;
    }

    private boolean applyFilters(Task task, String courseCode, String courseName,
                                 String term, String taskType) {
        if (courseCode != null && !courseCode.trim().isEmpty()) {
            String taskCourseCode = task.getCourse().getCode();
            if (taskCourseCode == null || !taskCourseCode.contains(courseCode)) {
                System.out.println("[TaskStudentService] 课程编号不匹配: 任务课程编号=" + taskCourseCode + ", 筛选条件=" + courseCode);
                return false;
            }
        }

        if (courseName != null && !courseName.trim().isEmpty()) {
            String taskCourseName = task.getCourse().getName();
            if (taskCourseName == null || !taskCourseName.contains(courseName)) {
                System.out.println("[TaskStudentService] 课程名称不匹配: 任务课程名称=" + taskCourseName + ", 筛选条件=" + courseName);
                return false;
            }
        }

        if (term != null && !term.trim().isEmpty()) {
            String taskTerm = task.getCourse().getTerm();
            if (taskTerm == null || !taskTerm.equals(term)) {
                System.out.println("[TaskStudentService] 学期不匹配: 任务学期=" + taskTerm + ", 筛选条件=" + term);
                return false;
            }
        }

        if (taskType != null && !taskType.trim().isEmpty()) {
            if (!task.getType().name().equals(taskType)) {
                System.out.println("[TaskStudentService] 任务类型不匹配: 任务类型=" + task.getType().name() + ", 筛选条件=" + taskType);
                return false;
            }
        }
        return true;
    }

    private TaskResponse convertToTaskResponse(Task task, Long studentId) {
        TaskResponse response = new TaskResponse();
        response.setId(task.getId());
        response.setCourseId(task.getCourse().getCourseId());
        response.setCourseName(task.getCourse().getName());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setType(task.getType().name());
        response.setDueDate(task.getDueDate());
        response.setCreatedAt(task.getCreatedAt());

        response.setExpired(isTaskExpired(task));
        response.setSubmitted(isTaskSubmitted(task.getId(), studentId));

        return response;
    }

    private boolean filterBySubmittedStatus(TaskResponse response, Boolean submitted) {
        return submitted == null || response.isSubmitted() == submitted;
    }

    private boolean isTaskExpired(Task task) {
        return task.getDueDate() != null && task.getDueDate().isBefore(LocalDateTime.now());
    }

    private boolean isTaskSubmitted(Long taskId, Long studentId) {
        return submissionRepository.existsByTaskIdAndStudentStudentId(taskId, studentId);
    }

    private boolean isTaskAccessibleToStudent(Task task, Long studentId) {
        List<com.example.smartlearn.model.TaskStudent> taskStudents =
                taskStudentRepository.findByTaskId(task.getId());

        System.out.println("[TaskStudentService] 检查任务 " + task.getId() + " 对学生 " + studentId + " 的可见性，TaskStudent 关联数: " +
                (taskStudents != null ? taskStudents.size() : 0));

        if (taskStudents != null && !taskStudents.isEmpty()) {
            boolean accessible = taskStudents.stream()
                    .anyMatch(ts -> {
                        if (ts.getStudent() == null) {
                            System.out.println("[TaskStudentService] TaskStudent 关联的 Student 为 null");
                            return false;
                        }
                        boolean match = ts.getStudent().getStudentId().equals(studentId);
                        if (match) {
                            System.out.println("[TaskStudentService] 找到匹配的 TaskStudent 关联: studentId=" + ts.getStudent().getStudentId());
                        }
                        return match;
                    });
            System.out.println("[TaskStudentService] 任务 " + task.getId() + " 对学生 " + studentId + " 可见: " + accessible);
            return accessible;
        } else {
            System.out.println("[TaskStudentService] 任务 " + task.getId() + " 没有 TaskStudent 关联，所有选课学生可见");
            return true;
        }
    }

    private void validateStudentCourseAccess(Long studentId, Long courseId) {
        if (!studentCourseRepository.existsByStudentStudentIdAndCourseCourseId(
                studentId, courseId)) {
            throw new SecurityException("无权访问此任务");
        }
    }

    private void validateTaskAccess(Long studentId, Task task) {
        validateStudentCourseAccess(studentId, task.getCourse().getCourseId());
        if (!isTaskAccessibleToStudent(task, studentId)) {
            throw new SecurityException("您没有权限访问此任务（任务未发布给您）");
        }
    }

    private void populateTaskDetailResponse(Task task, Long studentId, TaskDetailResponse response) {
        response.setId(task.getId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setType(task.getType().name());
        response.setDueDate(task.getDueDate());
        response.setExpired(isTaskExpired(task));
        response.setSubmitted(isTaskSubmitted(task.getId(), studentId));
    }

    private void populateTaskResources(Long taskId, TaskDetailResponse response) {
        List<Task_Resource> resources = taskResourceRepository.findByTaskId(taskId);
        response.setResources(resources.stream()
                .map(this::convertToResourceResponse)
                .collect(Collectors.toList()));
    }

    private Task_ResourceResponse convertToResourceResponse(Task_Resource resource) {
        Task_ResourceResponse response = new Task_ResourceResponse();
        response.setId(resource.getId());
        response.setName(resource.getName());
        response.setFileType(resource.getFileType());
        response.setFilePath(resource.getFilePath());
        response.setUploadDate(resource.getUploadDate());
        return response;
    }
}
