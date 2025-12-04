package com.example.smartlearn.controller.teacher;

import com.example.smartlearn.dto.request.TaskReminderConfigRequest;
import com.example.smartlearn.model.TaskReminderConfig;
import com.example.smartlearn.service.teacher.TaskReminderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 任务提醒配置控制器
 */
@RestController
@RequestMapping("/api/teacher/task-reminders")
public class TaskReminderController {

    @Autowired
    private TaskReminderService taskReminderService;

    /**
     * 创建或更新任务提醒配置
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> saveReminderConfig(@RequestBody TaskReminderConfigRequest request) {
        TaskReminderConfig config = taskReminderService.saveReminderConfig(
                request.getTaskId(),
                request.getReminderDays(),
                request.getEnableStartReminder(),
                request.getEnableDueReminder()
        );

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "提醒配置已保存");
        response.put("configId", config.getId());
        return ResponseEntity.ok(response);
    }

    /**
     * 获取任务的提醒配置
     */
    @GetMapping("/task/{taskId}")
    public ResponseEntity<Map<String, Object>> getReminderConfig(@PathVariable Long taskId) {
        Optional<TaskReminderConfig> config = taskReminderService.getReminderConfig(taskId);
        
        Map<String, Object> response = new HashMap<>();
        if (config.isPresent()) {
            response.put("success", true);
            response.put("config", config.get());
        } else {
            response.put("success", false);
            response.put("message", "未找到提醒配置");
        }
        return ResponseEntity.ok(response);
    }
}

