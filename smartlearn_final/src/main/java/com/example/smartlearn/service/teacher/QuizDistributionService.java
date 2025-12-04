package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.response.QuizDistributionResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 组卷分布统计服务
 * 提供难度分布、知识点分布、题型分布的可视化数据
 */
@Service
@Transactional(readOnly = true)
public class QuizDistributionService {

    @Autowired
    private QuizRepository quizRepository;

    /**
     * 获取试卷的难度分布统计
     */
    public QuizDistributionResponse getQuizDistribution(Long quizId, Long teacherId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 验证权限
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限查看此试卷的统计信息");
        }

        QuizDistributionResponse response = new QuizDistributionResponse();
        response.setQuizId(quizId);
        response.setQuizTitle(quiz.getTitle());
        response.setTotalQuestions(quiz.getQuestions() != null ? quiz.getQuestions().size() : 0);
        response.setTotalPoints(quiz.getTotalPoints());

        // 初始化空分布
        response.setDifficultyDistribution(new HashMap<>());
        response.setKnowledgePointDistribution(new HashMap<>());
        response.setTypeDistribution(new HashMap<>());
        response.setAverageDifficulty(0.0);
        response.setMinDifficulty(null);
        response.setMaxDifficulty(null);

        if (quiz.getQuestions() == null || quiz.getQuestions().isEmpty()) {
            return response;
        }

        // 统计难度分布
        Map<Integer, Integer> difficultyDist = new HashMap<>();
        Map<Long, Integer> knowledgePointDist = new HashMap<>();
        Map<String, Integer> typeDist = new HashMap<>();
        int totalDifficulty = 0;
        int minDifficulty = Integer.MAX_VALUE;
        int maxDifficulty = Integer.MIN_VALUE;

        for (Question question : quiz.getQuestions()) {
            // 难度分布
            Integer difficulty = question.getDifficulty();
            if (difficulty != null) {
                difficultyDist.put(difficulty, difficultyDist.getOrDefault(difficulty, 0) + 1);
                totalDifficulty += difficulty;
                minDifficulty = Math.min(minDifficulty, difficulty);
                maxDifficulty = Math.max(maxDifficulty, difficulty);
            }

            // 知识点分布
            if (question.getKnowledgePoint() != null) {
                Long kpId = question.getKnowledgePoint().getId();
                knowledgePointDist.put(kpId, knowledgePointDist.getOrDefault(kpId, 0) + 1);
            }

            // 题型分布
            String type = question.getType().name();
            typeDist.put(type, typeDist.getOrDefault(type, 0) + 1);
        }

        response.setDifficultyDistribution(difficultyDist);
        response.setKnowledgePointDistribution(knowledgePointDist);
        response.setTypeDistribution(typeDist);

        // 计算平均难度
        if (response.getTotalQuestions() > 0) {
            response.setAverageDifficulty((double) totalDifficulty / response.getTotalQuestions());
        } else {
            response.setAverageDifficulty(0.0);
        }

        response.setMinDifficulty(minDifficulty == Integer.MAX_VALUE ? null : minDifficulty);
        response.setMaxDifficulty(maxDifficulty == Integer.MIN_VALUE ? null : maxDifficulty);

        return response;
    }
}

