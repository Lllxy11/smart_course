package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.AiModelRequest;
import com.example.smartlearn.dto.response.AiModelResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class EnhancedAiRecommendationService {

    @Value("${ai.model.api-key}")
    private String apiKey;

    @Value("${ai.model.base-url}")
    private String baseUrl;

    @Value("${ai.model.name:qwen2:1.5b}")
    private String modelName;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Generate AI-powered teaching suggestions using a real AI model
     * @param systemPrompt System prompt defining the AI's role and expertise
     * @param userPrompt User prompt containing the data for analysis
     * @return AI-generated suggestion text
     */
    public String generateTeachingSuggestion(String systemPrompt, String userPrompt) {
        try {
            AiModelRequest request = new AiModelRequest(modelName, systemPrompt, userPrompt);
            AiModelResponse response = callAiModelWithRetry(request);
            
            if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                String content = response.getChoices().get(0).getMessage().getContent();
                if (content != null && !content.trim().isEmpty()) {
                    return content;
                }
            }
            
            return "Unable to generate suggestion at this time.";
        } catch (Exception e) {
            System.err.println("Error generating AI suggestion: " + e.getMessage());
            e.printStackTrace();
            return "系统正在学习您的学习模式，个性化建议将在稍后提供。";
        }
    }

    /**
     * Call the AI model API with retry mechanism
     * @param request The request object containing model parameters and prompts
     * @return The AI model response
     */
    private AiModelResponse callAiModelWithRetry(AiModelRequest request) {
        int maxRetries = 3;
        int retryDelay = 1000; // 1秒
        
        for (int i = 0; i < maxRetries; i++) {
            try {
                return callAiModel(request);
            } catch (HttpServerErrorException e) {
                System.err.println("Server error (attempt " + (i+1) + "/" + maxRetries + "): " + e.getMessage());
                if (i == maxRetries - 1) throw e; // 最后一次尝试，抛出异常
            } catch (HttpClientErrorException.TooManyRequests e) {
                System.err.println("Too many requests (attempt " + (i+1) + "/" + maxRetries + "): " + e.getMessage());
                if (i == maxRetries - 1) throw e; // 最后一次尝试，抛出异常
            } catch (Exception e) {
                System.err.println("Unexpected error (attempt " + (i+1) + "/" + maxRetries + "): " + e.getMessage());
                if (i == maxRetries - 1) throw new RuntimeException("Failed to call AI model after " + maxRetries + " attempts", e);
            }
            
            // 等待后重试
            try {
                TimeUnit.MILLISECONDS.sleep(retryDelay * (i + 1)); // 递增延迟
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while waiting to retry", ie);
            }
        }
        
        return null;
    }

    /**
     * Call the AI Model API
     * @param request The request object containing model parameters and prompts
     * @return The AI model response
     */
    private AiModelResponse callAiModel(AiModelRequest request) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            
            // 使用AI Model API的聊天完成端点
            String url = baseUrl + "/v1/chat/completions";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            // AI Model API使用Authorization头和Bearer认证
            headers.set("Authorization", "Bearer " + apiKey);
            // 同时设置api-key头部以兼容某些API
            headers.set("api-key", apiKey);
            
            HttpEntity<AiModelRequest> entity = new HttpEntity<>(request, headers);
            
            ResponseEntity<AiModelResponse> response = restTemplate.postForEntity(url, entity, AiModelResponse.class);
            
            return response.getBody();
        } catch (Exception e) {
            System.err.println("Error calling AI Model API: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Generate multiple AI-powered suggestions
     * @param systemPrompt System prompt defining the AI's role and expertise
     * @param userPrompts List of user prompts for batch processing
     * @return List of AI-generated suggestion texts
     */
    public List<String> generateMultipleSuggestions(String systemPrompt, List<String> userPrompts) {
        return userPrompts.stream()
                .map(prompt -> generateTeachingSuggestion(systemPrompt, prompt))
                .toList();
    }
}