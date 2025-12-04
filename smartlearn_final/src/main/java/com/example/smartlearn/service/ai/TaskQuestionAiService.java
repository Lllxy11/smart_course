package com.example.smartlearn.service.ai;

import com.example.smartlearn.dto.request.BatchQuestionAiRequest;
import com.example.smartlearn.dto.request.SingleQuestionAiRequest;
import com.example.smartlearn.dto.response.BatchQuestionAiResponse;
import com.example.smartlearn.model.Submission;
import com.example.smartlearn.model.StudentAnswer;
import com.example.smartlearn.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TaskQuestionAiService {

    private final SubmissionRepository submissionRepository;
    private final QuestionAiGradingService questionAiGradingService;

    public TaskQuestionAiService(SubmissionRepository submissionRepository,
                                 QuestionAiGradingService questionAiGradingService) {
        this.submissionRepository = submissionRepository;
        this.questionAiGradingService = questionAiGradingService;
    }

    @Transactional
    public BatchQuestionAiResponse gradeTaskQuestions(Long taskId, BatchQuestionAiRequest request) {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId不能为空");
        }
        List<Submission> submissions = submissionRepository.findByTaskId(taskId);
        if (submissions.isEmpty()) {
            throw new IllegalArgumentException("该任务没有提交记录");
        }

        Set<Long> targetStudents = request != null && request.getStudentIds() != null
                ? new HashSet<>(request.getStudentIds())
                : null;
        Set<Long> targetQuestions = request != null && request.getQuestionIds() != null
                ? new HashSet<>(request.getQuestionIds())
                : null;

        SingleQuestionAiRequest singleRequest = new SingleQuestionAiRequest();
        if (request != null) {
            singleRequest.setMaxScore(request.getMaxScore());
            singleRequest.setScoringPoints(request.getScoringPoints());
        }

        BatchQuestionAiResponse response = new BatchQuestionAiResponse();
        response.setTaskId(taskId);

        List<StudentAnswer> targetAnswers = submissions.stream()
                .filter(sub -> targetStudents == null ||
                        targetStudents.contains(sub.getStudent().getStudentId()))
                .flatMap(sub -> sub.getStudentAnswers().stream())
                .filter(ans -> targetQuestions == null ||
                        targetQuestions.contains(ans.getQuestion().getId()))
                .collect(Collectors.toList());

        response.setTotalTargets(targetAnswers.size());

        for (StudentAnswer answer : targetAnswers) {
            try {
                questionAiGradingService.gradeSingleAnswer(answer.getId(), singleRequest);
                response.setGradedCount(response.getGradedCount() + 1);
            } catch (Exception ex) {
                response.addFailure(answer.getId(), ex.getMessage());
            }
        }
        return response;
    }
}















