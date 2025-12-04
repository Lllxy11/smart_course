package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.response.TeachingReviewResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AI教学建议服务
 * 基于班级表现数据生成智能化教学建议
 */
@Service
public class AITeachingAdvisorService {

    @Autowired
    private EnhancedAiRecommendationService enhancedAiRecommendationService;

    /**
     * 生成AI教学建议
     * @param review 教学复盘数据
     * @return AI生成的教学建议列表
     */
    public List<TeachingReviewResponse.TeachingSuggestion> generateAITeachingSuggestions(
            TeachingReviewResponse review) {
        
        List<TeachingReviewResponse.TeachingSuggestion> suggestions = new ArrayList<>();
        
        // 基于班级整体表现的AI建议
        generateClassPerformanceSuggestions(review, suggestions);
        
        // 基于薄弱知识点的AI建议
        generateWeakKnowledgePointSuggestions(review, suggestions);
        
        // 基于学生分层的AI建议
        generateStudentLayerSuggestions(review, suggestions);
        
        // 基于任务完成情况的AI建议
        generateTaskCompletionSuggestions(review, suggestions);
        
        return suggestions;
    }

    /**
     * 基于班级整体表现生成AI建议
     */
    private void generateClassPerformanceSuggestions(
            TeachingReviewResponse review, 
            List<TeachingReviewResponse.TeachingSuggestion> suggestions) {
        
        TeachingReviewResponse.ClassPerformance performance = review.getClassPerformance();
        
        // 构建系统提示和用户提示
        String systemPrompt = "你是一位经验丰富的教育专家，擅长根据班级表现数据提供教学建议。";
        String userPrompt = String.format("班级整体平均分为%.2f分。请基于这个数据提供详细的教学建议，包括具体的教学策略和实施方法。", 
            performance.getClassAverage().doubleValue());
        
        // 调用增强的AI服务生成建议
        String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
        
        TeachingReviewResponse.TeachingSuggestion suggestion = new TeachingReviewResponse.TeachingSuggestion();
        suggestion.setCategory("整体教学");
        suggestion.setSuggestion(aiSuggestion);
        
        if (performance.getClassAverage().compareTo(java.math.BigDecimal.valueOf(60)) < 0) {
            suggestion.setPriority("high");
        } else if (performance.getClassAverage().compareTo(java.math.BigDecimal.valueOf(80)) < 0) {
            suggestion.setPriority("medium");
        } else {
            suggestion.setPriority("low");
        }
        
        suggestions.add(suggestion);
    }

    /**
     * 基于薄弱知识点生成AI建议
     */
    private void generateWeakKnowledgePointSuggestions(
            TeachingReviewResponse review, 
            List<TeachingReviewResponse.TeachingSuggestion> suggestions) {
        
        List<TeachingReviewResponse.WeakKnowledgePoint> weakPoints = review.getWeakKnowledgePoints();
        
        if (weakPoints != null && !weakPoints.isEmpty()) {
            // 找出错误率最高的3个知识点
            weakPoints.sort((a, b) -> Double.compare(b.getErrorRate(), a.getErrorRate()));
            
            for (int i = 0; i < Math.min(3, weakPoints.size()); i++) {
                TeachingReviewResponse.WeakKnowledgePoint weakPoint = weakPoints.get(i);
                
                // 构建系统提示和用户提示
                String systemPrompt = "你是一位教育专家，专门针对学生学习中的薄弱知识点提供教学建议。";
                String userPrompt = String.format("知识点《%s》的错误率为%.1f%%。请基于这个数据提供详细的教学建议，包括具体的教学方法、练习设计和巩固策略。", 
                    weakPoint.getKnowledgePointName(), weakPoint.getErrorRate());
                
                // 调用增强的AI服务生成建议
                String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
                
                TeachingReviewResponse.TeachingSuggestion suggestion = new TeachingReviewResponse.TeachingSuggestion();
                suggestion.setCategory("知识点教学");
                suggestion.setSuggestion(aiSuggestion);
                
                if (weakPoint.getErrorRate() > 50) {
                    suggestion.setPriority("high");
                } else if (weakPoint.getErrorRate() > 30) {
                    suggestion.setPriority("medium");
                } else {
                    suggestion.setPriority("low");
                }
                
                suggestions.add(suggestion);
            }
        }
    }

    /**
     * 基于学生分层生成AI建议
     */
    private void generateStudentLayerSuggestions(
            TeachingReviewResponse review, 
            List<TeachingReviewResponse.TeachingSuggestion> suggestions) {
        
        List<TeachingReviewResponse.StudentLayer> layers = review.getStudentLayers();
        
        if (layers != null && !layers.isEmpty()) {
            for (TeachingReviewResponse.StudentLayer layer : layers) {
                // 构建系统提示和用户提示
                String systemPrompt = "你是一位教育专家，专门针对不同层次的学生提供分层教学建议。";
                String userPrompt = String.format("学生分层情况：%s，占比%.1f%%。请基于这个数据提供详细的教学建议，包括针对该层学生的具体教学策略和方法。", 
                    layer.getLayerName(), layer.getPercentage());
                
                // 调用增强的AI服务生成建议
                String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
                
                TeachingReviewResponse.TeachingSuggestion suggestion = new TeachingReviewResponse.TeachingSuggestion();
                suggestion.setCategory("分层教学");
                suggestion.setSuggestion(aiSuggestion);
                suggestion.setPriority(layer.getPercentage() > 30 ? "high" : "medium");
                
                suggestions.add(suggestion);
            }
        }
    }

    /**
     * 基于任务完成情况生成AI建议
     */
    private void generateTaskCompletionSuggestions(
            TeachingReviewResponse review, 
            List<TeachingReviewResponse.TeachingSuggestion> suggestions) {
        
        TeachingReviewResponse.ClassPerformance performance = review.getClassPerformance();
        
        if (performance.getCompletionRate() != null) {
            // 构建系统提示和用户提示
            String systemPrompt = "你是一位教育管理专家，专门针对任务完成情况提供教学管理建议。";
            String userPrompt = String.format("班级任务完成率为%.1f%%。请基于这个数据提供详细的任务管理建议，包括具体的改进措施和实施方法。", 
                performance.getCompletionRate());
            
            // 调用增强的AI服务生成建议
            String aiSuggestion = enhancedAiRecommendationService.generateTeachingSuggestion(systemPrompt, userPrompt);
            
            TeachingReviewResponse.TeachingSuggestion suggestion = new TeachingReviewResponse.TeachingSuggestion();
            suggestion.setCategory("任务管理");
            suggestion.setSuggestion(aiSuggestion);
            
            if (performance.getCompletionRate() < 70) {
                suggestion.setPriority("high");
            } else if (performance.getCompletionRate() < 90) {
                suggestion.setPriority("medium");
            } else {
                suggestion.setPriority("low");
            }
            
            suggestions.add(suggestion);
        }
    }
}