package com.example.smartlearn.dto.request;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class AiModelRequest {
    private String model;
    private List<Message> messages;
    private Double temperature;
    private Integer maxTokens;
    
    @Data
    public static class Message {
        private String role; // "system", "user", "assistant"
        private String content;
        
        public Message() {}
        
        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
    
    public AiModelRequest() {}
    
    public AiModelRequest(String model, String systemPrompt, String userPrompt) {
        this.model = model;
        this.messages = List.of(
            new Message("system", systemPrompt),
            new Message("user", userPrompt)
        );
        this.temperature = 0.7;
        this.maxTokens = 1000;
    }
}