package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.PublishExamRequest;
import com.example.smartlearn.dto.request.TaskRequest;
import com.example.smartlearn.dto.response.ExamProgressResponse;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.dto.response.TaskResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.exception.SecurityException;
import com.example.smartlearn.service.teacher.ExamMonitoringService;
import com.example.smartlearn.service.teacher.TaskService;
import com.example.smartlearn.util.UserContextUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks") // 修改：移除 courseId 占位符，因为我们从 request 中获取
public class TaskController {

    @Autowired
    private TaskService taskService;
    
    @Autowired
    private ExamMonitoringService examMonitoringService;
    // 新增：编辑任务
    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long taskId,
            @RequestBody TaskRequest request) {
        TaskResponse task = taskService.updateTask(taskId, request);
        return ResponseEntity.ok(task);
    }

    // 新增：获取单个任务详情
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getTaskById(@PathVariable Long taskId) {
        TaskResponse task = taskService.getTaskById(taskId);
        return ResponseEntity.ok(task);
    }

    // 创建任务
    @PostMapping
    public ResponseEntity<?> createTask(@RequestBody TaskRequest request) {
        try {
            System.out.println("创建任务请求: " + request);
            TaskResponse task = taskService.createTask(request);
            return ResponseEntity.ok(task);
        } catch (IllegalArgumentException e) {
            System.err.println("创建任务失败（参数错误）: " + e.getMessage());
            return ResponseEntity.badRequest()
                .body(java.util.Map.of("error", e.getMessage()));
        } catch (com.example.smartlearn.exception.ResourceNotFoundException e) {
            System.err.println("创建任务失败（资源不存在）: " + e.getMessage());
            return ResponseEntity.status(404)
                .body(java.util.Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.err.println("创建任务失败（服务器错误）: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500)
                .body(java.util.Map.of("error", "创建任务失败: " + e.getMessage()));
        }
    }

    // 获取某课程下的所有任务
//    @GetMapping("/course/{courseId}")
//    public ResponseEntity<List<TaskResponse>> getTasksByCourse(@PathVariable Long courseId) {
//        return ResponseEntity.ok(taskService.getTasksByCourse(courseId));
//    }
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<TaskResponse>> getTasksByCourse(
            @PathVariable Long courseId,
            @RequestParam(required = false) Long teacherId) {
        try {
            // 详细日志：记录请求参数和请求头
            Long headerTeacherId = UserContextUtil.getCurrentTeacherId();
            System.out.println("=== 权限验证开始 ===");
            System.out.println("DEBUG - 请求参数中的teacherId: " + teacherId);
            System.out.println("DEBUG - 请求头X-Teacher-Id: " + headerTeacherId);
            System.out.println("DEBUG - 课程ID: " + courseId);
            
            // 优先从请求头获取teacherId，如果没有则使用请求参数（向后兼容）
            Long currentTeacherId = UserContextUtil.getTeacherId(teacherId);
            
            // 如果请求参数和请求头都不存在，返回错误
            if (currentTeacherId == null) {
                System.out.println("ERROR - 无法获取teacherId：请求头和请求参数都不存在");
                return ResponseEntity.status(400).build(); // 400 Bad Request
            }
            
            // 如果请求参数存在，验证是否与请求头匹配
            if (teacherId != null && headerTeacherId != null && !headerTeacherId.equals(teacherId)) {
                System.out.println("WARN - 请求参数中的teacherId(" + teacherId + 
                    ")与请求头中的teacherId(" + headerTeacherId + ")不匹配，使用请求头中的值");
                // 使用请求头中的teacherId，忽略请求参数
                currentTeacherId = headerTeacherId;
            } else if (teacherId != null && headerTeacherId == null) {
                System.out.println("INFO - 未找到请求头X-Teacher-Id，使用请求参数中的teacherId: " + teacherId);
            } else if (headerTeacherId != null) {
                System.out.println("INFO - 使用请求头X-Teacher-Id中的teacherId: " + headerTeacherId);
            }
            
            System.out.println("DEBUG - 最终使用的教师ID: " + currentTeacherId);
            System.out.println("===================");
            
            return ResponseEntity.ok(taskService.getTasksByCourse(courseId, currentTeacherId));
        } catch (SecurityException e) {
            System.out.println("ERROR - 权限验证失败: " + e.getMessage());
            return ResponseEntity.status(403).build(); // 返回403 Forbidden
        }
    }


    // 删除任务
    @DeleteMapping("/{taskId}")
    public ResponseEntity<?> deleteTask(@PathVariable Long taskId) {
        taskService.deleteTask(taskId);
        return ResponseEntity.noContent().build();
    }

    // 获取教师可用的试卷列表（用于创建QUIZ任务时选择）
    @GetMapping("/available-quizzes")
    public ResponseEntity<List<QuizResponse>> getAvailableQuizzes(
            @RequestParam Long teacherId,
            @RequestParam(required = false) Long courseId) {
        return ResponseEntity.ok(taskService.getAvailableQuizzes(teacherId, courseId));
    }

    // 获取指定课程下的试卷列表（用于创建QUIZ任务时选择）
    @GetMapping("/course/{courseId}/quizzes")
    public ResponseEntity<List<QuizResponse>> getQuizzesByCourse(
            @PathVariable Long courseId,
            @RequestParam Long teacherId) {
        try {
            return ResponseEntity.ok(taskService.getAvailableQuizzes(teacherId, courseId));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).build(); // 返回403 Forbidden
        }
    }

    /**
     * 一键发布考试
     * 将试卷发布为QUIZ类型的任务
     */
    @PostMapping("/publish-exam")
    public ResponseEntity<TaskResponse> publishExam(
            @RequestBody PublishExamRequest request,
            @RequestParam Long teacherId) {
        try {
            TaskResponse response = taskService.publishQuizAsExam(request, teacherId);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).build();
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(404).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * 取消发布考试
     * 将任务设置为未发布状态
     */
    @PostMapping("/{taskId}/unpublish")
    public ResponseEntity<TaskResponse> unpublishExam(
            @PathVariable Long taskId,
            @RequestParam Long teacherId) {
        try {
            TaskResponse response = taskService.unpublishExam(taskId, teacherId);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).build();
        }
    }
    
    /**
     * 获取考试进度监控信息
     * 实时监控学生答题进度（未开始、进行中、已提交）
     */
    @GetMapping("/{taskId}/exam-progress")
    public ResponseEntity<ExamProgressResponse> getExamProgress(
            @PathVariable Long taskId,
            @RequestParam Long teacherId) {
        try {
            ExamProgressResponse response = examMonitoringService.getExamProgress(taskId, teacherId);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).build();
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(404).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }
}
