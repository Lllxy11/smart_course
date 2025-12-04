package com.example.smartlearn.service.ai;

import com.example.smartlearn.model.ClassResource;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.service.student.RecommendationService;
import com.example.smartlearn.service.student.WeightedResource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class DefaultPersonalizedFeedbackStrategy implements AiFeedbackStrategy {

    private final RecommendationService recommendationService;

    public DefaultPersonalizedFeedbackStrategy(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @Override
    public FeedbackResult generate(Submission submission, FeedbackOptions options) {
        FeedbackResult result = new FeedbackResult();
        String tone = options.getTone() != null ? options.getTone() : "BALANCED";

        StringBuilder feedback = new StringBuilder();
        feedback.append("【").append(tone).append("】");
        feedback.append("你在任务《").append(submission.getTask().getTitle()).append("》中的表现值得肯定。");
        if (submission.getGrade() != null) {
            feedback.append("当前得分为 ").append(submission.getGrade()).append(" 分。");
        }
        feedback.append("继续保持，并关注老师的建议，逐步完善答案。");
        result.setFeedbackText(feedback.toString());

        if (options.isIncludeResources()) {
            List<WeightedResource> weightedResources = recommendationService
                    .getWeightedRecommendations(submission.getStudent().getStudentId(),
                            submission.getTask().getCourse().getCourseId());
            List<FeedbackResource> feedbackResources = new ArrayList<>();
            for (WeightedResource weightedResource : weightedResources.stream().limit(3).collect(Collectors.toList())) {
                ClassResource resource = weightedResource.getResource();
                feedbackResources.add(new FeedbackResource(resource.getResourceId(),
                        resource.getName(), resource.getType().name().toLowerCase()));
            }
            result.setResources(feedbackResources);
        }

        if (options.isIncludePlan()) {
            String plan = "Day1: 回顾基础概念；Day2: 针对弱项专项练习；Day3: 完成一次模拟训练并总结。";
            result.setLearningPlan(plan);
        }

        return result;
    }
}




















