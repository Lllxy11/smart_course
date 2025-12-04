package com.example.smartlearn.controller.notification;

import com.example.smartlearn.dto.response.NotificationResponse;
import com.example.smartlearn.service.notification.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通知控制器
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    /**
     * 获取学生的通知列表（分页）
     */
    @GetMapping("/student/{studentId}")
    public ResponseEntity<Map<String, Object>> getStudentNotifications(
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> notifications = notificationService.getStudentNotifications(studentId, pageable)
                .map(NotificationResponse::new);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("notifications", notifications.getContent());
        response.put("totalElements", notifications.getTotalElements());
        response.put("totalPages", notifications.getTotalPages());
        response.put("currentPage", page);
        return ResponseEntity.ok(response);
    }

    /**
     * 获取教师的通知列表（分页）
     */
    @GetMapping("/teacher/{teacherId}")
    public ResponseEntity<Map<String, Object>> getTeacherNotifications(
            @PathVariable Long teacherId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> notifications = notificationService.getTeacherNotifications(teacherId, pageable)
                .map(NotificationResponse::new);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("notifications", notifications.getContent());
        response.put("totalElements", notifications.getTotalElements());
        response.put("totalPages", notifications.getTotalPages());
        response.put("currentPage", page);
        return ResponseEntity.ok(response);
    }

    /**
     * 获取未读通知
     */
    @GetMapping("/student/{studentId}/unread")
    public ResponseEntity<Map<String, Object>> getUnreadStudentNotifications(@PathVariable Long studentId) {
        List<NotificationResponse> notifications = notificationService.getUnreadStudentNotifications(studentId)
                .stream()
                .map(NotificationResponse::new)
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("notifications", notifications);
        response.put("count", notifications.size());
        return ResponseEntity.ok(response);
    }

    /**
     * 获取未读通知（教师）
     */
    @GetMapping("/teacher/{teacherId}/unread")
    public ResponseEntity<Map<String, Object>> getUnreadTeacherNotifications(@PathVariable Long teacherId) {
        List<NotificationResponse> notifications = notificationService.getUnreadTeacherNotifications(teacherId)
                .stream()
                .map(NotificationResponse::new)
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("notifications", notifications);
        response.put("count", notifications.size());
        return ResponseEntity.ok(response);
    }

    /**
     * 统计未读通知数量
     */
    @GetMapping("/student/{studentId}/unread-count")
    public ResponseEntity<Map<String, Object>> getUnreadCountByStudent(@PathVariable Long studentId) {
        Long count = notificationService.countUnreadByStudentId(studentId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("count", count);
        return ResponseEntity.ok(response);
    }

    /**
     * 统计未读通知数量（教师）
     */
    @GetMapping("/teacher/{teacherId}/unread-count")
    public ResponseEntity<Map<String, Object>> getUnreadCountByTeacher(@PathVariable Long teacherId) {
        Long count = notificationService.countUnreadByTeacherId(teacherId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("count", count);
        return ResponseEntity.ok(response);
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<Map<String, Object>> markAsRead(@PathVariable Long notificationId) {
        notificationService.markAsRead(notificationId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "通知已标记为已读");
        return ResponseEntity.ok(response);
    }

    /**
     * 批量标记为已读
     */
    @PutMapping("/mark-all-read")
    public ResponseEntity<Map<String, Object>> markAllAsRead(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long teacherId) {
        notificationService.markAllAsRead(studentId, teacherId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "所有通知已标记为已读");
        return ResponseEntity.ok(response);
    }

    /**
     * 删除通知
     */
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Map<String, Object>> deleteNotification(@PathVariable Long notificationId) {
        notificationService.deleteNotification(notificationId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "通知已删除");
        return ResponseEntity.ok(response);
    }
}

