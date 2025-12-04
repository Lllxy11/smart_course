package com.example.smartlearn.behavior;


import com.example.smartlearn.service.dify.DifyAiClient;
 // 注意包名
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DifyAiClient 单元测试
 * 测试重点：HTTP请求构建是否正确、API Key是否正确放入Header、响应解析逻辑
 */
class DifyAiClientTest {

    private DifyAiClient difyAiClient;
    private HttpClient mockHttpClient;
    private HttpResponse<String> mockResponse;

    @BeforeEach
    void setUp() {
        difyAiClient = new DifyAiClient();
        mockHttpClient = mock(HttpClient.class);

        // ✅ 修复泛型匹配问题的关键：创建一个带泛型的 Mock 对象
        mockResponse = (HttpResponse<String>) mock(HttpResponse.class);

        // 通过反射注入私有字段（模拟 Spring 的 @Value 和构造函数注入）
        ReflectionTestUtils.setField(difyAiClient, "difyBaseUrl", "http://mock-dify-api.com/v1");
        ReflectionTestUtils.setField(difyAiClient, "httpClient", mockHttpClient); // 注入 Mock 的 HttpClient
    }

    @Test
    @DisplayName("测试：成功发送请求并解析标准响应")
    void testCallDify_Success() throws Exception {
        // 1. 准备
        String prompt = "test prompt";
        String apiKey = "test-api-key";
        String mockResponseBody = "{\"data\": {\"outputs\": {\"analysis_report\": \"测试报告内容\"}}}";

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(mockResponseBody);

        // ✅ 修复编译错误：使用具体的泛型匹配器
        // 我们告诉 Mockito：当 send 方法接收 HttpRequest 和 String 类型的 BodyHandler 时
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        // 2. 执行
        String result = difyAiClient.callDify(prompt, apiKey);

        // 3. 验证
        assertEquals("测试报告内容", result);

        // 验证请求头是否包含正确的 API Key
        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        // verify(mockHttpClient).send(requestCaptor.capture(), any()); // 也可以用这行
        verify(mockHttpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest request = requestCaptor.getValue();

        assertEquals("Bearer test-api-key", request.headers().firstValue("Authorization").orElse(""));
        assertEquals("http://mock-dify-api.com/v1/workflows/run", request.uri().toString());
    }

    @Test
    @DisplayName("测试：响应中缺少 analysis_report 但有 text 字段（兼容性测试）")
    void testCallDify_FallbackToText() throws Exception {
        // 模拟 Dify 返回了 text 而不是 analysis_report
        String mockResponseBody = "{\"data\": {\"outputs\": {\"text\": \"备用文本内容\"}}}";

        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn(mockResponseBody);
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        String result = difyAiClient.callDify("prompt", "key");

        assertEquals("备用文本内容", result);
    }

    @Test
    @DisplayName("测试：HTTP 状态码非 200（抛出异常）")
    void testCallDify_HttpError() throws Exception {
        when(mockResponse.statusCode()).thenReturn(401); // 未授权
        when(mockResponse.body()).thenReturn("Unauthorized");
        when(mockHttpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                difyAiClient.callDify("prompt", "key")
        );
        assertTrue(exception.getMessage().contains("Dify 请求失败: 401"));
    }
}
