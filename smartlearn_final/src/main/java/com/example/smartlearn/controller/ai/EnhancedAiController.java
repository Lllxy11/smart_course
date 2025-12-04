package com.example.smartlearn.controller.ai;

import com.example.smartlearn.service.ai.EnhancedAiRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai-enhanced")
public class EnhancedAiController {

    @Autowired
    private EnhancedAiRecommendationService enhancedAiRecommendationService;

    /**
     * 生成教学建议接口
     * @param requestBody 包含systemPrompt和userPrompt的请求体
     * @return AI生成的建议
     */
    @PostMapping("/teaching-suggestion")
    public ResponseEntity<Map<String, String>> generateTeachingSuggestion(@RequestBody Map<String, String> requestBody) {
        try {
            String systemPrompt = requestBody.get("systemPrompt");
            String userPrompt = requestBody.get("userPrompt");
            
            if (systemPrompt == null || userPrompt == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "systemPrompt和userPrompt都是必需的"));
            }
            
            String suggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
            
            return ResponseEntity.ok(Map.of("suggestion", suggestion));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "生成建议时发生错误: " + e.getMessage()));
        }
    }

    /**
     * 生成多个教学建议接口
     * @param requestBody 包含systemPrompt和userPrompts的请求体
     * @return AI生成的建议列表
     */
    @PostMapping("/multiple-teaching-suggestions")
    public ResponseEntity<Map<String, Object>> generateMultipleTeachingSuggestions(@RequestBody Map<String, Object> requestBody) {
        try {
            String systemPrompt = (String) requestBody.get("systemPrompt");
            java.util.List<String> userPrompts = (java.util.List<String>) requestBody.get("userPrompts");
            
            if (systemPrompt == null || userPrompts == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "systemPrompt和userPrompts都是必需的"));
            }
            
            java.util.List<String> suggestions = enhancedAiRecommendationService.generateMultipleSuggestions(systemPrompt, userPrompts);
            
            return ResponseEntity.ok(Map.of("suggestions", suggestions));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "生成建议时发生错误: " + e.getMessage()));
        }
    }
}