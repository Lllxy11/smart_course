package com.example.smartlearn.controller.ai;

import com.example.smartlearn.dto.request.ExportTaskRequest;
import com.example.smartlearn.dto.response.ExportTaskResponse;
import com.example.smartlearn.service.ai.AiReportExportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai-export")
public class AiExportController {

    private final AiReportExportService aiReportExportService;

    public AiExportController(AiReportExportService aiReportExportService) {
        this.aiReportExportService = aiReportExportService;
    }

    @PostMapping("/task/{taskId}/summary")
    public ResponseEntity<?> exportTaskSummary(@PathVariable Long taskId,
                                               @RequestBody ExportTaskRequest request) {
        try {
            ExportTaskResponse response = aiReportExportService.exportTaskReport(taskId, request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "导出失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @GetMapping("/{recordId}")
    public ResponseEntity<?> getExportStatus(@PathVariable Long recordId) {
        try {
            ExportTaskResponse response = aiReportExportService.getExportStatus(recordId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "查询导出状态失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}








