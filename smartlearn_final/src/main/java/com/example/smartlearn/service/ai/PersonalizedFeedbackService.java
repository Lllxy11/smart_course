package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.GenerateFeedbackRequest;
import com.example.smartlearn.dto.request.BatchRecommendRequest;
import com.example.smartlearn.dto.response.GenerateFeedbackResponse;
import com.example.smartlearn.dto.response.FeedbackListResponse;
import com.example.smartlearn.dto.response.BatchRecommendationResponse;
import com.example.smartlearn.model.PersonalizedFeedback;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.repository.PersonalizedFeedbackRepository;
import com.example.smartlearn.repository.SubmissionRepository;
import com.example.smartlearn.service.student.RecommendationService;
import com.example.smartlearn.service.student.WeightedResource;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PersonalizedFeedbackService {

    private final SubmissionRepository submissionRepository;
    private final PersonalizedFeedbackRepository feedbackRepository;
    private final DefaultPersonalizedFeedbackStrategy feedbackStrategy;
    private final ObjectMapper objectMapper;
    private final RecommendationService recommendationService;

    public PersonalizedFeedbackService(SubmissionRepository submissionRepository,
                                       PersonalizedFeedbackRepository feedbackRepository,
                                       DefaultPersonalizedFeedbackStrategy feedbackStrategy,
                                       ObjectMapper objectMapper,
                                       RecommendationService recommendationService) {
        this.submissionRepository = submissionRepository;
        this.feedbackRepository = feedbackRepository;
        this.feedbackStrategy = feedbackStrategy;
        this.objectMapper = objectMapper;
        this.recommendationService = recommendationService;
    }

    @Transactional
    public GenerateFeedbackResponse generateFeedback(Long submissionId,
                                                     GenerateFeedbackRequest request) throws Exception {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("提交记录不存在"));

        boolean includeResources = request.getIncludeResources() == null || request.getIncludeResources();
        boolean includePlan = request.getIncludePlan() == null || request.getIncludePlan();

        AiFeedbackStrategy.FeedbackOptions options = new AiFeedbackStrategy.FeedbackOptions(
                request.getTone(), includeResources, includePlan
        );
        AiFeedbackStrategy.FeedbackResult result = feedbackStrategy.generate(submission, options);

        PersonalizedFeedback feedback = new PersonalizedFeedback();
        feedback.setSubmission(submission);
        feedback.setStudentId(submission.getStudent().getStudentId());
        feedback.setTaskId(submission.getTask().getId());
        feedback.setTone(request.getTone());
        feedback.setFeedbackText(result.getFeedbackText());
        feedback.setIncludePlan(includePlan);
        feedback.setIncludeResources(includeResources);
        feedback.setLearningPlan(result.getLearningPlan());
        feedback.setStatus("GENERATED");
        if (result.getResources() != null && !result.getResources().isEmpty()) {
            feedback.setRecommendedResourcesJson(objectMapper.writeValueAsString(result.getResources()));
        }
        feedback = feedbackRepository.save(feedback);

        return mapToResponse(feedback);
    }

    private GenerateFeedbackResponse mapToResponse(PersonalizedFeedback feedback) throws Exception {
        GenerateFeedbackResponse response = new GenerateFeedbackResponse();
        response.setFeedbackId(feedback.getId());
        response.setStudentId(feedback.getStudentId());
        response.setTaskId(feedback.getTaskId());
        response.setFeedbackText(feedback.getFeedbackText());
        response.setLearningPlan(feedback.getLearningPlan());
        response.setGeneratedAt(feedback.getGeneratedAt());

        if (feedback.getRecommendedResourcesJson() != null) {
            List<GenerateFeedbackResponse.ResourceItem> resources =
                    objectMapper.readValue(feedback.getRecommendedResourcesJson(),
                            new TypeReference<List<AiFeedbackStrategy.FeedbackResource>>() {})
                            .stream()
                            .map(res -> {
                                GenerateFeedbackResponse.ResourceItem item = new GenerateFeedbackResponse.ResourceItem();
                                item.setResourceId(res.getResourceId());
                                item.setTitle(res.getTitle());
                                item.setType(res.getType());
                                return item;
                            }).collect(Collectors.toList());
            response.setRecommendedResources(resources);
        } else {
            response.setRecommendedResources(Collections.emptyList());
        }

        return response;
    }

    @Transactional(readOnly = true)
    public FeedbackListResponse listFeedbackByTask(Long taskId, int page, int size,
                                                   Long studentId, String status) {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size);
        Page<PersonalizedFeedback> feedbackPage;

        if (studentId != null && status != null && !status.isEmpty()) {
            feedbackPage = feedbackRepository.findByTaskIdAndStudentIdAndStatus(taskId, studentId, status, pageable);
        } else if (studentId != null) {
            feedbackPage = feedbackRepository.findByTaskIdAndStudentId(taskId, studentId, pageable);
        } else if (status != null && !status.isEmpty()) {
            feedbackPage = feedbackRepository.findByTaskIdAndStatus(taskId, status, pageable);
        } else {
            feedbackPage = feedbackRepository.findByTaskId(taskId, pageable);
        }

        List<FeedbackListResponse.FeedbackSummary> summaries = feedbackPage.getContent().stream()
                .map(feedback -> {
                    FeedbackListResponse.FeedbackSummary summary = new FeedbackListResponse.FeedbackSummary();
                    summary.setFeedbackId(feedback.getId());
                    summary.setStudentId(feedback.getStudentId());
                    
                    // 尝试获取学生姓名
                    try {
                        if (feedback.getSubmission() != null && 
                                feedback.getSubmission().getStudent() != null) {
                            summary.setStudentName(feedback.getSubmission().getStudent().getStudentName());
                        }
                    } catch (Exception e) {
                        // 忽略获取学生姓名失败的情况
                    }
                    
                    String text = feedback.getFeedbackText();
                    if (text != null && text.length() > 40) {
                        text = text.substring(0, 40) + "...";
                    }
                    summary.setSummary(text);
                    summary.setHasPlan(feedback.getLearningPlan() != null && !feedback.getLearningPlan().isEmpty());
                    summary.setHasResources(feedback.getRecommendedResourcesJson() != null && 
                            !feedback.getRecommendedResourcesJson().trim().isEmpty());
                    summary.setStatus(feedback.getStatus() != null ? feedback.getStatus() : "GENERATED");
                    summary.setGeneratedAt(feedback.getGeneratedAt());
                    return summary;
                })
                .collect(java.util.stream.Collectors.toList());

        FeedbackListResponse response = new FeedbackListResponse();
        response.setTaskId(taskId);
        response.setFeedbackList(summaries);
        response.setPage(page);
        response.setSize(size);
        response.setTotal(feedbackPage.getTotalElements());
        return response;
    }

    @Transactional(readOnly = true)
    public BatchRecommendationResponse recommendResources(Long taskId,
                                                          BatchRecommendRequest request) {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        if (submissions.isEmpty()) {
            throw new IllegalArgumentException("该任务没有提交记录");
        }
        Long courseId = submissions.get(0).getTask().getCourse().getCourseId();

        List<Long> targetStudentIds;
        if (request != null && request.getStudentIds() != null && !request.getStudentIds().isEmpty()) {
            targetStudentIds = request.getStudentIds();
        } else {
            targetStudentIds = submissions.stream()
                    .map(sub -> sub.getStudent().getStudentId())
                    .distinct()
                    .collect(Collectors.toList());
        }

        int topN = (request == null || request.getTopN() == null || request.getTopN() <= 0) ? 3 : request.getTopN();
        Set<String> typeFilter = (request != null && request.getResourceTypes() != null)
                ? request.getResourceTypes().stream()
                .filter(type -> type != null && !type.isEmpty())
                .map(String::toLowerCase)
                .collect(Collectors.toSet())
                : null;

        List<BatchRecommendationResponse.StudentRecommendation> studentRecommendations = new java.util.ArrayList<>();
        for (Long studentId : targetStudentIds) {
            try {
            List<WeightedResource> weightedResources =
                    recommendationService.getWeightedRecommendations(studentId, courseId);
            List<BatchRecommendationResponse.ResourceSummary> summaries = new java.util.ArrayList<>();
            for (WeightedResource weightedResource : weightedResources) {
                if (summaries.size() >= topN) break;
                String type = weightedResource.getResource().getType().name().toLowerCase();
                if (typeFilter != null && !typeFilter.contains(type)) {
                    continue;
                }
                    BatchRecommendationResponse.ResourceSummary summary = 
                            new BatchRecommendationResponse.ResourceSummary();
                summary.setResourceId(weightedResource.getResource().getResourceId());
                summary.setTitle(weightedResource.getResource().getName());
                summary.setType(type);
                    // 设置推荐权重
                    double weight = weightedResource.getWeight();
                    summary.setWeight(weight);
                    // 设置推荐原因（基于权重生成简单描述）
                    if (weight > 0.7) {
                        summary.setReason("高度匹配您的学习需求");
                    } else if (weight > 0.5) {
                        summary.setReason("与您的学习情况相关");
                    } else {
                        summary.setReason("推荐学习资源");
                    }
                summaries.add(summary);
            }
            BatchRecommendationResponse.StudentRecommendation studentRec =
                    new BatchRecommendationResponse.StudentRecommendation();
            studentRec.setStudentId(studentId);
            studentRec.setResources(summaries);
            studentRecommendations.add(studentRec);
            } catch (Exception e) {
                // 如果某个学生的推荐失败，记录日志但继续处理其他学生
                org.slf4j.LoggerFactory.getLogger(PersonalizedFeedbackService.class)
                        .warn("为学生 {} 推荐资源失败: {}", studentId, e.getMessage());
                // 仍然添加一个空的结果，避免前端报错
                BatchRecommendationResponse.StudentRecommendation studentRec =
                        new BatchRecommendationResponse.StudentRecommendation();
                studentRec.setStudentId(studentId);
                studentRec.setResources(new java.util.ArrayList<>());
                studentRecommendations.add(studentRec);
            }
        }

        BatchRecommendationResponse response = new BatchRecommendationResponse();
        response.setTaskId(taskId);
        response.setRecommendations(studentRecommendations);
        return response;
    }
}

