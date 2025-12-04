package com.example.smartlearn.util;

import com.example.smartlearn.model.Question;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 题目相似度计算和去重工具类
 * 用于智能组卷时过滤相似题目
 */
@Component
public class QuestionSimilarityUtil {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 过滤相似题目
     * @param questions 候选题目列表
     * @param enableDeduplication 是否启用去重
     * @param similarityThreshold 相似度阈值（0-1），超过此阈值视为相似
     * @return 去重后的题目列表
     */
    public static List<Question> filterSimilarQuestions(
            List<Question> questions,
            boolean enableDeduplication,
            double similarityThreshold) {
        
        if (!enableDeduplication || questions == null || questions.size() <= 1) {
            return questions;
        }

        List<Question> result = new ArrayList<>();
        Set<Long> removedIds = new HashSet<>();

        for (int i = 0; i < questions.size(); i++) {
            Question current = questions.get(i);
            
            // 如果当前题目已被标记为重复，跳过
            if (removedIds.contains(current.getId())) {
                continue;
            }

            // 保留第一个题目
            result.add(current);

            // 检查后续题目是否与当前题目相似
            for (int j = i + 1; j < questions.size(); j++) {
                Question other = questions.get(j);
                
                // 如果已被标记为重复，跳过
                if (removedIds.contains(other.getId())) {
                    continue;
                }

                // 计算相似度
                double similarity = calculateSimilarity(current, other);
                
                // 如果相似度超过阈值，标记为重复
                if (similarity >= similarityThreshold) {
                    removedIds.add(other.getId());
                }
            }
        }

        return result;
    }

    /**
     * 计算两个题目的相似度
     * 综合考虑文本相似度、难度和知识点
     */
    private static double calculateSimilarity(Question q1, Question q2) {
        // 1. 文本相似度（权重：0.7）
        double textSimilarity = calculateTextSimilarity(q1, q2);
        
        // 2. 难度匹配（权重：0.15）
        double difficultyBonus = calculateDifficultyBonus(q1, q2);
        
        // 3. 知识点匹配（权重：0.15）
        double knowledgePointBonus = calculateKnowledgePointBonus(q1, q2);

        // 综合相似度
        double similarity = textSimilarity * 0.7 + difficultyBonus * 0.15 + knowledgePointBonus * 0.15;
        
        return Math.min(similarity, 1.0);
    }

    /**
     * 计算文本相似度
     * 使用Jaccard相似度和Levenshtein距离
     */
    private static double calculateTextSimilarity(Question q1, Question q2) {
        String text1 = extractQuestionText(q1);
        String text2 = extractQuestionText(q2);

        if (text1.isEmpty() && text2.isEmpty()) {
            return 1.0;
        }
        if (text1.isEmpty() || text2.isEmpty()) {
            return 0.0;
        }

        // Jaccard相似度
        double jaccardSimilarity = calculateJaccardSimilarity(text1, text2);
        
        // Levenshtein距离相似度
        double levenshteinSimilarity = calculateLevenshteinSimilarity(text1, text2);

        // 综合两种相似度
        return (jaccardSimilarity * 0.6 + levenshteinSimilarity * 0.4);
    }

    /**
     * 提取题目文本（排除选项，只比较题干）
     */
    private static String extractQuestionText(Question question) {
        if (question.getBody() == null || question.getBody().trim().isEmpty()) {
            return "";
        }
        try {
            String body = question.getBody().trim();
            if (body.startsWith("{") || body.startsWith("[")) {
                JsonNode jsonNode = objectMapper.readTree(body);
                StringBuilder text = new StringBuilder();
                if (jsonNode.has("stem")) {
                    text.append(jsonNode.get("stem").asText()).append(" ");
                }
                if (jsonNode.has("question")) {
                    text.append(jsonNode.get("question").asText()).append(" ");
                }
                if (jsonNode.has("content")) {
                    text.append(jsonNode.get("content").asText()).append(" ");
                }
                // Options are intentionally excluded from similarity calculation
                return text.toString().trim();
            } else {
                return body;
            }
        } catch (Exception e) {
            return question.getBody();
        }
    }

    /**
     * 计算Jaccard相似度
     */
    private static double calculateJaccardSimilarity(String text1, String text2) {
        Set<String> set1 = tokenize(text1);
        Set<String> set2 = tokenize(text2);

        if (set1.isEmpty() && set2.isEmpty()) {
            return 1.0;
        }
        if (set1.isEmpty() || set2.isEmpty()) {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    /**
     * 计算Levenshtein相似度
     */
    private static double calculateLevenshteinSimilarity(String s1, String s2) {
        if (s1.equals(s2)) {
            return 1.0;
        }
        
        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) {
            return 1.0;
        }

        int distance = levenshteinDistance(s1, s2);
        return 1.0 - (double) distance / maxLength;
    }

    /**
     * 计算Levenshtein距离
     */
    private static int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                if (s1.charAt(i - 1) == s2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = Math.min(Math.min(dp[i - 1][j], dp[i][j - 1]), dp[i - 1][j - 1]) + 1;
                }
            }
        }

        return dp[s1.length()][s2.length()];
    }

    /**
     * 分词（简单实现）
     */
    private static Set<String> tokenize(String text) {
        if (text == null || text.isEmpty()) {
            return new HashSet<>();
        }
        
        // 简单分词：按空格和标点符号分割
        String[] tokens = text.toLowerCase()
                .replaceAll("[\\p{Punct}]", " ")
                .split("\\s+");
        
        return Arrays.stream(tokens)
                .filter(token -> token.length() > 1) // 过滤单字符
                .collect(Collectors.toSet());
    }

    /**
     * 计算难度匹配奖励
     */
    private static double calculateDifficultyBonus(Question q1, Question q2) {
        Integer d1 = q1.getDifficulty();
        Integer d2 = q2.getDifficulty();

        if (d1 == null || d2 == null) {
            return 0.5; // 如果难度未知，给中等奖励
        }

        int diff = Math.abs(d1 - d2);
        if (diff == 0) {
            return 1.0; // 完全相同
        } else if (diff == 1) {
            return 0.5; // 相差1级
        } else {
            return 0.0; // 相差2级及以上
        }
    }

    /**
     * 计算知识点匹配奖励
     */
    private static double calculateKnowledgePointBonus(Question q1, Question q2) {
        if (q1.getKnowledgePoint() == null && q2.getKnowledgePoint() == null) {
            return 0.5; // 都没有知识点，给中等奖励
        }
        if (q1.getKnowledgePoint() == null || q2.getKnowledgePoint() == null) {
            return 0.0; // 一个有知识点，一个没有，不奖励
        }

        if (q1.getKnowledgePoint().getId().equals(q2.getKnowledgePoint().getId())) {
            return 1.0; // 相同知识点
        } else {
            return 0.0; // 不同知识点
        }
    }
}

