package com.example.smartlearn.controller.ai;

import com.example.smartlearn.dto.request.ExportTaskRequest;
import com.example.smartlearn.dto.response.ExportTaskResponse;
import com.example.smartlearn.service.ai.AiReportExportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AI导出控制器单元测试
 * 测试接口：
 * 8. 导出AI批改/反馈数据 - POST /api/ai-export/task/{taskId}/summary
 * 9. 查询导出状态 - GET /api/ai-export/{recordId} (需要先添加此接口)
 */
@WebMvcTest(controllers = AiExportController.class,
        excludeAutoConfiguration = {org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class})
@DisplayName("AI导出控制器测试")
class AiExportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiReportExportService aiReportExportService;

    private Long testTaskId;
    private Long testRecordId;

    @BeforeEach
    void setUp() {
        testTaskId = 1L;
        testRecordId = 100L;
    }

    // ========== 测试8: 导出AI批改/反馈数据 ==========
    @Test
    @DisplayName("测试8: 导出AI批改/反馈数据 - 成功（PDF格式）")
    void testExportTaskSummary_Success_PDF() throws Exception {
        ExportTaskRequest request = new ExportTaskRequest();
        request.setFormat("PDF");
        request.setIncludeFeedback(true);
        request.setNotify(false);

        ExportTaskResponse mockResponse = new ExportTaskResponse();
        mockResponse.setExportRecordId(testRecordId);
        mockResponse.setTaskId(testTaskId);
        mockResponse.setExportType("SUMMARY");
        mockResponse.setStatus("PENDING");
        mockResponse.setRequestedAt(LocalDateTime.now());

        when(aiReportExportService.exportTaskReport(eq(testTaskId), any(ExportTaskRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-export/task/{taskId}/summary", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exportRecordId").value(testRecordId))
                .andExpect(jsonPath("$.taskId").value(testTaskId))
                .andExpect(jsonPath("$.exportType").value("SUMMARY"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(aiReportExportService, times(1))
                .exportTaskReport(eq(testTaskId), any(ExportTaskRequest.class));
    }

    @Test
    @DisplayName("测试8: 导出AI批改/反馈数据 - 成功（XLSX格式）")
    void testExportTaskSummary_Success_XLSX() throws Exception {
        ExportTaskRequest request = new ExportTaskRequest();
        request.setFormat("XLSX");
        request.setIncludeFeedback(true);
        request.setNotify(true);

        ExportTaskResponse mockResponse = new ExportTaskResponse();
        mockResponse.setExportRecordId(testRecordId);
        mockResponse.setTaskId(testTaskId);
        mockResponse.setExportType("SUMMARY");
        mockResponse.setStatus("PENDING");

        when(aiReportExportService.exportTaskReport(eq(testTaskId), any(ExportTaskRequest.class)))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/ai-export/task/{taskId}/summary", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exportRecordId").value(testRecordId))
                .andExpect(jsonPath("$.format").doesNotExist()); // format不在响应中

        verify(aiReportExportService, times(1))
                .exportTaskReport(eq(testTaskId), any(ExportTaskRequest.class));
    }

    @Test
    @DisplayName("测试8: 导出AI批改/反馈数据 - 任务不存在")
    void testExportTaskSummary_TaskNotFound() throws Exception {
        ExportTaskRequest request = new ExportTaskRequest();
        request.setFormat("PDF");

        when(aiReportExportService.exportTaskReport(anyLong(), any(ExportTaskRequest.class)))
                .thenThrow(new IllegalArgumentException("任务不存在"));

        mockMvc.perform(post("/api/ai-export/task/{taskId}/summary", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("任务不存在"));
    }

    @Test
    @DisplayName("测试8: 导出AI批改/反馈数据 - 格式不支持")
    void testExportTaskSummary_UnsupportedFormat() throws Exception {
        ExportTaskRequest request = new ExportTaskRequest();
        request.setFormat("INVALID_FORMAT");

        when(aiReportExportService.exportTaskReport(anyLong(), any(ExportTaskRequest.class)))
                .thenThrow(new IllegalArgumentException("不支持的导出格式: INVALID_FORMAT"));

        mockMvc.perform(post("/api/ai-export/task/{taskId}/summary", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("不支持的导出格式: INVALID_FORMAT"));
    }

    @Test
    @DisplayName("测试8: 导出AI批改/反馈数据 - 格式为空")
    void testExportTaskSummary_EmptyFormat() throws Exception {
        ExportTaskRequest request = new ExportTaskRequest();
        // format为空

        when(aiReportExportService.exportTaskReport(anyLong(), any(ExportTaskRequest.class)))
                .thenThrow(new IllegalArgumentException("导出格式不能为空"));

        mockMvc.perform(post("/api/ai-export/task/{taskId}/summary", testTaskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("导出格式不能为空"));
    }

    // ========== 测试9: 查询导出状态 ==========
    @Test
    @DisplayName("测试9: 查询导出状态 - 成功（待处理）")
    void testGetExportStatus_Success_Pending() throws Exception {
        ExportTaskResponse mockResponse = new ExportTaskResponse();
        mockResponse.setExportRecordId(testRecordId);
        mockResponse.setStatus("PENDING");
        mockResponse.setRequestedAt(LocalDateTime.now());

        when(aiReportExportService.getExportStatus(eq(testRecordId)))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/ai-export/{recordId}", testRecordId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exportRecordId").value(testRecordId))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(aiReportExportService, times(1))
                .getExportStatus(eq(testRecordId));
    }

    @Test
    @DisplayName("测试9: 查询导出状态 - 成功（已完成）")
    void testGetExportStatus_Success_Completed() throws Exception {
        ExportTaskResponse mockResponse = new ExportTaskResponse();
        mockResponse.setExportRecordId(testRecordId);
        mockResponse.setStatus("COMPLETED");
        mockResponse.setRequestedAt(LocalDateTime.now());
        mockResponse.setCompletedAt(LocalDateTime.now());
        mockResponse.setDownloadUrl("/api/ai-export/download/" + testRecordId);

        when(aiReportExportService.getExportStatus(eq(testRecordId)))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/ai-export/{recordId}", testRecordId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exportRecordId").value(testRecordId))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.downloadUrl").exists());

        verify(aiReportExportService, times(1))
                .getExportStatus(eq(testRecordId));
    }

    @Test
    @DisplayName("测试9: 查询导出状态 - 记录不存在")
    void testGetExportStatus_RecordNotFound() throws Exception {
        when(aiReportExportService.getExportStatus(anyLong()))
                .thenThrow(new IllegalArgumentException("导出记录不存在"));

        mockMvc.perform(get("/api/ai-export/{recordId}", 999L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("导出记录不存在"));

        verify(aiReportExportService, times(1))
                .getExportStatus(eq(999L));
    }
}

