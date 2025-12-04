package com.example.smartlearn.service.dify; // 注意包名保持一致

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * 与 Dify 通信的通用客户端类
 * 奶奶版本 ❤️ - 现在是公共电话亭模式
 */
@Service
public class DifyAiClient {

    // 基础地址仍然配置在类里，因为所有工作流通常在同一个服务器上
    @Value("${dify.base-url}")
    private String difyBaseUrl;

    // ❌ 删除：不再持有具体的 api-key
    // @Value("${dify.behave.api-key}")
    // private String difyApiKey;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 通用的工作流调用方法
     * @param prompt 要发送给 Dify 的数据（学生数据的 JSON 字符串）
     * @param apiKey 【关键】本次通话使用的电话卡（API Key）
     * @return AI 返回的结构化字符串
     */
    public String callDify(String prompt, String apiKey) {
        try {
            // 1. 拼接接口地址 (/v1/workflows/run)
            // 确保 base-url 没有以此结尾
            String endpoint = difyBaseUrl + "/workflows/run";

            // 2. 构造请求体
            // Workflow 需要 inputs 字段，我们将 prompt 放入 student_data 变量中
            Map<String, Object> inputs = new HashMap<>();
            inputs.put("student_data", prompt);

            Map<String, Object> requestBodyMap = new HashMap<>();
            requestBodyMap.put("inputs", inputs);
            requestBodyMap.put("response_mode", "blocking"); // 阻塞模式
            requestBodyMap.put("user", "GrandmaTestUser");   // 用户标识

            String jsonBody = objectMapper.writeValueAsString(requestBodyMap);

            // 3. 发送请求
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Authorization", "Bearer " + apiKey) // 🟢 使用传入的 apiKey
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("Dify 请求失败: " + response.statusCode() + " - " + response.body());
            }

            // 4. 解析 Dify Workflow 响应
            // 结构: { "data": { "outputs": { "analysis_report": "..." } } }
            JsonNode rootNode = objectMapper.readTree(response.body());
            JsonNode outputsNode = rootNode.path("data").path("outputs");

            if (outputsNode.isMissingNode()) {
                // 容错处理
                if (rootNode.has("answer")) {
                    return rootNode.get("answer").asText();
                }
                throw new RuntimeException("Dify 响应格式错误，未找到 data.outputs 字段: " + response.body());
            }

            // 获取名为 analysis_report 的输出变量
            // 如果您的工作流输出变量名不一样，这里需要改，默认按我们之前的约定是 analysis_report
            if (outputsNode.has("analysis_report")) {
                return outputsNode.get("analysis_report").asText("");
            } else if (outputsNode.has("text")) {
                return outputsNode.get("text").asText("");
            } else {
                // 如果找不到特定字段，返回整个 outputs 的字符串，防止报错
                return outputsNode.toString();
            }

        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("调用 Dify 出错", e);
        }
    }
}