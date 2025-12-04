package com.example.smartlearn.util;

import com.example.smartlearn.dto.response.KnowldegePointGet;
import com.example.smartlearn.dto.request.AddConceptRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.smartlearn.dto.response.RecommendResponse;
import com.example.smartlearn.dto.request.RecommendRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class KnowledgePointExtractor {
    private static final String API_URL = "http://127.0.0.1:5000/extract";
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String UPDATE_API_URL = "http://127.0.0.1:5000/add_concept";
    private static final String RECOMMEND_API_URL= "http://127.0.0.1:5000/recommend";
    private static final String ANALYZE_RELATIONSHIPS_API_URL = "http://127.0.0.1:5000/analyze_relationships";

    //资源知识点推荐
    public static RecommendResponse recommendKnowledge(List<String> filePaths,List<String> concepts){
        try {
            System.out.println("开始调取知识点推荐的API");
            List<String> paths = new ArrayList<>();
            for (int i = 0; i < filePaths.size(); i++) {
                String escapedPath = filePaths.get(i)
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\"");
                paths.add(escapedPath);
            }

            RecommendRequest recommendRequest = RecommendRequest.builder().file_path(paths).knowledge_points(concepts).build();
            String requestBody = OBJECT_MAPPER.writeValueAsString(recommendRequest);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RECOMMEND_API_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofMinutes(5))  // 设置超时时间
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request,HttpResponse.BodyHandlers.ofString());
            System.out.println("API响应状态码: " + response.statusCode());

            // 检查响应状态
            if (response.statusCode() != 200) {
                System.err.println("API返回错误: " + response.body());
                return new RecommendResponse(null,null);
            }
            // 解析响应
            RecommendResponse result = OBJECT_MAPPER.readValue(
                    response.body(),
                    RecommendResponse.class
            );

            System.out.println("推荐的知识点数: " + result.getConcepts().size());
            return result;

        }catch (Exception e) {
            System.err.println("知识图谱更新失败: " + e.getMessage());
            e.printStackTrace();
            return new RecommendResponse(null,null);
        }
    }

    //更新知识图谱
    public static KnowldegePointGet updateGraph(List<String> filePaths, List<String>concepts, List<String> hierarchy) {
        try {
            System.out.println("开始调取更新的API");
            List<String> paths = new ArrayList<>();
            for (int i = 0; i < filePaths.size(); i++) {
                String escapedPath = filePaths.get(i)
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\"");
                paths.add(escapedPath);
            }

            AddConceptRequest requestDto = AddConceptRequest.builder()
                    .new_file_paths(paths)
                    .existing_concepts(concepts)
                    .existing_hierarchy(hierarchy).build();
            String requestBody = OBJECT_MAPPER.writeValueAsString(requestDto);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(UPDATE_API_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofMinutes(5))  // 设置超时时间
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request,HttpResponse.BodyHandlers.ofString());
            System.out.println("API响应状态码: " + response.statusCode());

            // 检查响应状态
            if (response.statusCode() != 200) {
                System.err.println("API返回错误: " + response.body());
                return new KnowldegePointGet(null);
            }

            // 解析响应
            KnowldegePointGet result = OBJECT_MAPPER.readValue(
                    response.body(),
                    KnowldegePointGet.class
            );

            System.out.println("更新后知识点数: " + result.getConcepts().size());
            return result;

        } catch (Exception e) {
            System.err.println("知识图谱更新失败: " + e.getMessage());
            e.printStackTrace();
            return new KnowldegePointGet(null);
        }
    }

    /**
     * 从多个文件提取知识点
     */
    public static KnowldegePointGet extractFromFiles(List<String> filePaths) {
        try {
            System.out.println("开始调取python封装的API");
            // 构建请求体
            String requestBody = buildRequestBody(filePaths);

            // 创建HTTP请求
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            // 发送请求并获取响应
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("返回: " + response.body());
            // 检查响应状态
            if (response.statusCode() != 200) {
                return new KnowldegePointGet(null); // 返回空对象
            }

            // 解析响应
            return OBJECT_MAPPER.readValue(response.body(), KnowldegePointGet.class);

        } catch (Exception e) {
            // 记录错误日志
            System.err.println("知识提取失败: " + e.getMessage());
            return new KnowldegePointGet(null); // 返回空对象
        }
    }

    /**
     * 构建JSON请求体
     */
    private static String buildRequestBody(List<String> filePaths) {
        StringBuilder sb = new StringBuilder("{\"file_path\":[");
        for (int i = 0; i < filePaths.size(); i++) {
            String escapedPath = filePaths.get(i)
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"");
            sb.append("\"").append(escapedPath).append("\"");
            if (i < filePaths.size() - 1) {
                sb.append(",");
            }
        }
        sb.append("]}");
        return sb.toString();
    }

    /**
     * 基于知识点名称分析关联关系（不依赖资源文件）
     * 只传入知识点名称列表，AI 基于语义相似度判断关联关系
     */
    public static KnowldegePointGet analyzeRelationshipsByNames(List<String> concepts, List<String> existingHierarchy) {
        try {
            System.out.println("开始调用基于名称的关联关系分析 API");
            System.out.println("知识点列表: " + concepts);
            
            // 构建请求体：只包含知识点名称和现有层级关系
            Map<String, Object> requestMap = new java.util.HashMap<>();
            requestMap.put("concepts", concepts);
            requestMap.put("existing_hierarchy", existingHierarchy != null ? existingHierarchy : new ArrayList<>());
            
            String requestBody = OBJECT_MAPPER.writeValueAsString(requestMap);
            System.out.println("请求体: " + requestBody);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ANALYZE_RELATIONSHIPS_API_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofMinutes(5))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("API 响应状态码: " + response.statusCode());
            
            // 检查响应状态
            if (response.statusCode() != 200) {
                System.err.println("API 返回错误: " + response.body());
                // 如果 API 不存在，使用本地算法
                System.out.println("AI 服务不支持基于名称的分析，使用本地相似度算法");
                return analyzeRelationshipsLocally(concepts, existingHierarchy);
            }
            
            // 解析响应
            KnowldegePointGet result = OBJECT_MAPPER.readValue(
                    response.body(),
                    KnowldegePointGet.class
            );
            
            System.out.println("AI 分析完成，返回知识点数量: " + 
                    (result.getConcepts() != null ? result.getConcepts().size() : 0));
            return result;
            
        } catch (Exception e) {
            System.err.println("基于名称的 AI 分析失败，使用本地算法: " + e.getMessage());
            // 如果 AI 服务不可用，使用本地算法
            return analyzeRelationshipsLocally(concepts, existingHierarchy);
        }
    }
    
    /**
     * 本地算法：基于知识点名称的相似度分析关联关系
     * 使用简单的文本相似度和关键词匹配
     */
    private static KnowldegePointGet analyzeRelationshipsLocally(List<String> concepts, List<String> existingHierarchy) {
        System.out.println("使用本地算法分析知识点关联关系");
        
        List<String> hierarchy = new ArrayList<>();
        List<String> descriptions = new ArrayList<>();
        
        // 为每个知识点分析关联关系
        for (int i = 0; i < concepts.size(); i++) {
            String currentConcept = concepts.get(i);
            List<String> parentNames = new ArrayList<>();
            
            // 分析与其他知识点的相似度
            for (int j = 0; j < concepts.size(); j++) {
                if (i == j) continue;
                
                String otherConcept = concepts.get(j);
                double similarity = calculateNameSimilarity(currentConcept, otherConcept);
                
                // 如果相似度超过阈值，认为是关联关系
                // 判断层级关系：如果 otherConcept 是 currentConcept 的上位概念，则作为父节点
                if (similarity > 0.3 && isParentConcept(otherConcept, currentConcept)) {
                    if (!parentNames.contains(otherConcept)) {
                        parentNames.add(otherConcept);
                    }
                }
            }
            
            // 设置层级关系
            if (!parentNames.isEmpty()) {
                hierarchy.add(String.join(",", parentNames));
            } else {
                hierarchy.add("");
            }
            
            // 生成简单描述
            descriptions.add("知识点: " + currentConcept);
        }
        
        KnowldegePointGet result = new KnowldegePointGet(null);
        result.setConcepts(concepts);
        result.setHierarchy(hierarchy);
        result.setDescription(descriptions);
        result.setSources(new ArrayList<>()); // 没有资源文件
        
        return result;
    }
    
    /**
     * 计算两个知识点名称的相似度
     */
    private static double calculateNameSimilarity(String name1, String name2) {
        if (name1 == null || name2 == null) return 0.0;
        
        name1 = name1.toLowerCase().trim();
        name2 = name2.toLowerCase().trim();
        
        if (name1.equals(name2)) return 1.0;
        
        // 1. 检查是否包含关系（包含关系通常表示层级关系）
        if (name1.contains(name2) || name2.contains(name1)) {
            return 0.8;
        }
        
        // 2. 计算共同字符比例
        int commonChars = 0;
        String shorter = name1.length() < name2.length() ? name1 : name2;
        String longer = name1.length() >= name2.length() ? name1 : name2;
        
        for (char c : shorter.toCharArray()) {
            if (longer.indexOf(c) >= 0) {
                commonChars++;
            }
        }
        
        double charSimilarity = (double) commonChars / Math.max(name1.length(), name2.length());
        
        // 3. 检查关键词匹配（常见的技术术语）
        String[] keywords1 = extractKeywords(name1);
        String[] keywords2 = extractKeywords(name2);
        int commonKeywords = 0;
        for (String k1 : keywords1) {
            for (String k2 : keywords2) {
                if (k1.equals(k2)) {
                    commonKeywords++;
                    break;
                }
            }
        }
        
        double keywordSimilarity = keywords1.length > 0 && keywords2.length > 0 
                ? (double) commonKeywords / Math.max(keywords1.length, keywords2.length) 
                : 0.0;
        
        // 综合相似度
        return Math.max(charSimilarity * 0.6 + keywordSimilarity * 0.4, charSimilarity);
    }
    
    /**
     * 提取关键词（去除常见停用词）
     */
    private static String[] extractKeywords(String text) {
        String[] stopWords = {"的", "和", "与", "或", "是", "在", "有", "为", "基础", "高级", "入门"};
        String[] words = text.split("[\\s、，,]+");
        List<String> keywords = new ArrayList<>();
        
        for (String word : words) {
            word = word.trim();
            if (word.length() > 1) {
                boolean isStopWord = false;
                for (String stop : stopWords) {
                    if (word.equals(stop)) {
                        isStopWord = true;
                        break;
                    }
                }
                if (!isStopWord) {
                    keywords.add(word);
                }
            }
        }
        
        return keywords.toArray(new String[0]);
    }
    
    /**
     * 判断 otherConcept 是否是 currentConcept 的父概念
     * 基于名称的包含关系和常见层级模式
     */
    private static boolean isParentConcept(String otherConcept, String currentConcept) {
        // 1. 如果 otherConcept 包含 currentConcept，可能是父概念
        if (otherConcept.contains(currentConcept) && !currentConcept.contains(otherConcept)) {
            return true;
        }
        
        // 2. 检查常见的层级关系模式
        // 例如："面向对象" 是 "多态" 的父概念
        String[] parentPatterns = {
            "基础", "入门", "概述", "原理", "概念", "理论"
        };
        
        for (String pattern : parentPatterns) {
            if (otherConcept.contains(pattern) && !currentConcept.contains(pattern)) {
                // 如果 otherConcept 包含基础性词汇，更可能是父概念
                return true;
            }
        }
        
        // 3. 长度判断：通常父概念名称更短或更通用
        if (otherConcept.length() < currentConcept.length() && 
            calculateNameSimilarity(otherConcept, currentConcept) > 0.4) {
            return true;
        }
        
        return false;
    }

    /**
     * 自定义异常
     */
    public static class ExtractionException extends Exception {
        public ExtractionException(String message) {
            super(message);
        }

        public ExtractionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
