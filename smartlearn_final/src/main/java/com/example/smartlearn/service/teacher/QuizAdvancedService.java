package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.request.QuizAdvancedRequest;
import com.example.smartlearn.dto.request.QuizQuestionRequest;
import com.example.smartlearn.dto.response.QuizResponse;
import com.example.smartlearn.dto.response.QuizPreviewResponse;
import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.Course;
import com.example.smartlearn.model.Question;
import com.example.smartlearn.model.Quiz;
import com.example.smartlearn.model.QuizGenerationHistory;
import com.example.smartlearn.model.QuizTemplate;
import com.example.smartlearn.model.Teacher;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.QuestionRepository;
import com.example.smartlearn.repository.QuizGenerationHistoryRepository;
import com.example.smartlearn.repository.QuizRepository;
import com.example.smartlearn.repository.TeacherRepository;
import com.example.smartlearn.util.QuestionSimilarityUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 该服务类用于组卷管理的高级功能（题目替换、批量排序、智能组卷等）。
 */
@Service
@Transactional
public class QuizAdvancedService {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private KnowledgePointRepository knowledgePointRepository;

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizGenerationHistoryRepository quizGenerationHistoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 替换试卷中的题目
     * 将试卷中的旧题目替换为新题目，并保持原有的分数和顺序（如果未指定）
     */
    public void replaceQuestion(QuizAdvancedRequest.ReplaceQuestionRequest request, Long teacherId) {
        // 1. 验证试卷是否存在
        Quiz quiz = quizRepository.findById(request.quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 2. 验证权限：只能修改自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此试卷");
        }

        // 3. 验证旧题目是否存在且在试卷中
        if (!questionRepository.existsById(request.oldQuestionId)) {
            throw new ResourceNotFoundException("旧题目不存在");
        }

        boolean oldQuestionExists = quiz.getQuestions().stream()
                .anyMatch(q -> q.getId().equals(request.oldQuestionId));
        if (!oldQuestionExists) {
            throw new IllegalArgumentException("旧题目不在试卷中");
        }

        // 4. 验证新题目是否存在
        Question newQuestion = questionRepository.findById(request.newQuestionId)
                .orElseThrow(() -> new ResourceNotFoundException("新题目不存在"));

        // 5. 检查新题目是否已经在试卷中
        boolean newQuestionExists = quiz.getQuestions().stream()
                .anyMatch(q -> q.getId().equals(request.newQuestionId));
        if (newQuestionExists) {
            throw new IllegalArgumentException("新题目已在试卷中");
        }

        // 6. 获取旧题目的分数和顺序（如果请求中未指定）
        Integer score = request.score;
        Integer orderIndex = request.orderIndex;

        if (score == null) {
            score = quizRepository.findScoreByQuizIdAndQuestionId(request.quizId, request.oldQuestionId);
            if (score == null) {
                throw new IllegalStateException("无法获取旧题目的分数");
            }
        }

        if (orderIndex == null) {
            orderIndex = quizRepository.findOrderIndexByQuizIdAndQuestionId(request.quizId, request.oldQuestionId);
            if (orderIndex == null) {
                throw new IllegalStateException("无法获取旧题目的顺序");
            }
        }

        // 7. 从试卷中移除旧题目
        quiz.getQuestions().removeIf(q -> q.getId().equals(request.oldQuestionId));
        quizRepository.saveAndFlush(quiz);

        // 8. 添加新题目到试卷
        quiz.getQuestions().add(newQuestion);
        quizRepository.saveAndFlush(quiz);

        // 9. 更新新题目的分数和顺序
        QuizQuestionRequest quizQuestionRequest = new QuizQuestionRequest();
        quizQuestionRequest.setQuestionId(request.newQuestionId);
        quizQuestionRequest.setScore(score);
        quizQuestionRequest.setOrderIndex(orderIndex);
        quizService.addQuestionToQuiz(request.quizId, quizQuestionRequest, teacherId);
    }

    /**
     * 批量重新排序试卷题目
     * 根据提供的题目ID和顺序列表，批量更新试卷中题目的顺序
     */
    public void reorderQuestions(QuizAdvancedRequest.ReorderQuestionsRequest request, Long teacherId) {
        // 1. 验证试卷是否存在
        Quiz quiz = quizRepository.findById(request.quizId)
                .orElseThrow(() -> new ResourceNotFoundException("试卷不存在"));

        // 2. 验证权限：只能修改自己创建的试卷
        if (!quiz.getCreator().getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限修改此试卷");
        }

        // 3. 验证请求参数
        if (request.questionOrderList == null || request.questionOrderList.isEmpty()) {
            throw new IllegalArgumentException("题目顺序列表不能为空");
        }

        // 4. 验证所有题目都在试卷中
        for (QuizAdvancedRequest.ReorderQuestionsRequest.QuestionOrder order : request.questionOrderList) {
            boolean exists = quiz.getQuestions().stream()
                    .anyMatch(q -> q.getId().equals(order.questionId));
            if (!exists) {
                throw new IllegalArgumentException("题目ID " + order.questionId + " 不在试卷中");
            }
            if (order.orderIndex == null || order.orderIndex < 1) {
                throw new IllegalArgumentException("题目ID " + order.questionId + " 的顺序无效");
            }
        }

        // 5. 批量更新题目的顺序
        for (QuizAdvancedRequest.ReorderQuestionsRequest.QuestionOrder order : request.questionOrderList) {
            // 获取当前题目的分数（保持不变）
            Integer currentScore = quizRepository.findScoreByQuizIdAndQuestionId(
                    request.quizId, order.questionId);
            if (currentScore == null) {
                throw new IllegalStateException("无法获取题目ID " + order.questionId + " 的分数");
            }

            // 更新顺序（分数保持不变）
            QuizQuestionRequest quizQuestionRequest = new QuizQuestionRequest();
            quizQuestionRequest.setQuestionId(order.questionId);
            quizQuestionRequest.setScore(currentScore);
            quizQuestionRequest.setOrderIndex(order.orderIndex);

            quizService.addQuestionToQuiz(request.quizId, quizQuestionRequest, teacherId);
        }
    }

    /**
     * 智能组卷
     * 根据知识点、题型、难度等条件自动生成试卷
     */
    public QuizResponse autoGenerateQuiz(QuizAdvancedRequest.AutoGenerateQuizRequest request, Long teacherId) {
        // 1. 验证课程是否存在
        Course course = courseRepository.findById(request.courseId)
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));

        // 验证教师权限
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限在此课程下创建试卷");
        }

        // 2. 验证创建者是否存在
        Teacher creator = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("教师不存在"));

        // 3. 转换题型列表
        List<Question.QuestionType> questionTypes = null;
        if (request.typeList != null && !request.typeList.isEmpty()) {
            questionTypes = request.typeList.stream()
                    .map(typeStr -> {
                        try {
                            return Question.QuestionType.valueOf(typeStr.toUpperCase());
                        } catch (IllegalArgumentException e) {
                            throw new IllegalArgumentException("无效的题型: " + typeStr);
                        }
                    })
                    .collect(Collectors.toList());
        }

        // 处理空列表：如果列表为空，传入null以便查询正确处理
        List<Long> knowledgePointIds = request.knowledgePointIds;
        if (knowledgePointIds != null && knowledgePointIds.isEmpty()) {
            knowledgePointIds = null;
        }

        // 4. 处理随机组卷：如果启用随机组卷，不限制知识点
        boolean isRandomGenerate = request.randomGenerate != null && request.randomGenerate;
        if (isRandomGenerate) {
            knowledgePointIds = null; // 随机组卷不限制知识点
        }

        // 5. 处理按题型数量组卷：如果指定了typeCountMap，需要重新计算totalQuestions
        Map<Question.QuestionType, Integer> typeCountMap = null;
        if (request.typeCountMap != null && !request.typeCountMap.isEmpty()) {
            typeCountMap = new HashMap<>();
            int calculatedTotal = 0;
            for (Map.Entry<String, Integer> entry : request.typeCountMap.entrySet()) {
                try {
                    Question.QuestionType type = Question.QuestionType.valueOf(entry.getKey().toUpperCase());
                    typeCountMap.put(type, entry.getValue());
                    calculatedTotal += entry.getValue();
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("无效的题型: " + entry.getKey());
                }
            }
            // 如果指定了typeCountMap，使用计算出的总题数
            if (request.totalQuestions == null || request.totalQuestions == 0) {
                request.totalQuestions = calculatedTotal;
            } else if (request.totalQuestions != calculatedTotal) {
                throw new IllegalArgumentException(
                    String.format("题型数量总和(%d)与总题数(%d)不匹配", calculatedTotal, request.totalQuestions));
            }
        }

        // 6. 筛选候选题目
        // ✅ 如果指定了难度分布，自动计算难度范围用于查询
        Integer queryMinDifficulty = request.minDifficulty;
        Integer queryMaxDifficulty = request.maxDifficulty;
        
        if (request.difficultyDistribution != null && !request.difficultyDistribution.isEmpty()) {
            // 从难度分布中提取最小和最大难度
            int minDistDifficulty = request.difficultyDistribution.keySet().stream()
                    .mapToInt(Integer::intValue).min().orElse(0);
            int maxDistDifficulty = request.difficultyDistribution.keySet().stream()
                    .mapToInt(Integer::intValue).max().orElse(0);
            
            // 如果用户没有指定难度范围，使用难度分布的范围
            if (queryMinDifficulty == null) {
                queryMinDifficulty = minDistDifficulty;
            } else {
                // 如果用户指定了范围，取两者的交集（较小值）
                queryMinDifficulty = Math.min(queryMinDifficulty, minDistDifficulty);
            }
            
            if (queryMaxDifficulty == null) {
                queryMaxDifficulty = maxDistDifficulty;
            } else {
                // 如果用户指定了范围，取两者的交集（较大值）
                queryMaxDifficulty = Math.max(queryMaxDifficulty, maxDistDifficulty);
            }
        }
        
        List<Question> candidateQuestions = questionRepository.findByConditionsForAutoGenerate(
                request.courseId,
                knowledgePointIds,
                questionTypes,
                queryMinDifficulty,
                queryMaxDifficulty
        );

        if (candidateQuestions.isEmpty()) {
            // ✅ 构建详细的错误信息，说明为什么没有符合条件的题目
            StringBuilder errorMsg = new StringBuilder("没有符合条件的题目。\n");
            errorMsg.append("筛选条件：\n");
            errorMsg.append("  - 课程ID: ").append(request.courseId).append("\n");
            
            if (knowledgePointIds != null && !knowledgePointIds.isEmpty()) {
                errorMsg.append("  - 知识点: ").append(knowledgePointIds).append("\n");
            } else {
                errorMsg.append("  - 知识点: 未指定\n");
            }
            
            if (questionTypes != null && !questionTypes.isEmpty()) {
                errorMsg.append("  - 题型: ").append(questionTypes.stream()
                    .map(Question.QuestionType::name)
                    .collect(Collectors.joining(", "))).append("\n");
            } else {
                errorMsg.append("  - 题型: 未指定\n");
            }
            
            // ✅ 显示难度范围或难度分布
            if (request.difficultyDistribution != null && !request.difficultyDistribution.isEmpty()) {
                errorMsg.append("  - 难度分布: ");
                List<String> distItems = new ArrayList<>();
                for (Map.Entry<Integer, Integer> entry : request.difficultyDistribution.entrySet()) {
                    distItems.add(String.format("难度%d需要%d道", entry.getKey(), entry.getValue()));
                }
                errorMsg.append(String.join(", ", distItems)).append("\n");
                
                // ✅ 显示实际查询使用的难度范围
                if (queryMinDifficulty != null || queryMaxDifficulty != null) {
                    errorMsg.append("  - 查询难度范围: ");
                    if (queryMinDifficulty != null && queryMaxDifficulty != null) {
                        errorMsg.append(queryMinDifficulty).append("-").append(queryMaxDifficulty);
                    } else if (queryMinDifficulty != null) {
                        errorMsg.append("≥").append(queryMinDifficulty);
                    } else {
                        errorMsg.append("≤").append(queryMaxDifficulty);
                    }
                    errorMsg.append("（从难度分布中提取）\n");
                }
            } else if (request.minDifficulty != null || request.maxDifficulty != null) {
                errorMsg.append("  - 难度范围: ");
                if (request.minDifficulty != null && request.maxDifficulty != null) {
                    errorMsg.append(request.minDifficulty).append("-").append(request.maxDifficulty);
                } else if (request.minDifficulty != null) {
                    errorMsg.append("≥").append(request.minDifficulty);
                } else {
                    errorMsg.append("≤").append(request.maxDifficulty);
                }
                errorMsg.append("\n");
            } else {
                errorMsg.append("  - 难度范围: 未指定\n");
            }
            
            // ✅ 查询该课程下的题目总数，帮助用户了解题库情况
            long totalQuestionsInCourse = questionRepository.findByCourseCourseId(request.courseId).size();
            errorMsg.append("\n提示：该课程下共有 ").append(totalQuestionsInCourse).append(" 道题目。");
            
            // ✅ 如果指定了知识点，检查知识点是否存在，并显示实际的知识点信息
            if (knowledgePointIds != null && !knowledgePointIds.isEmpty()) {
                errorMsg.append("\n\n知识点诊断：\n");
                
                // 查询该课程下所有实际存在的知识点
                List<com.example.smartlearn.model.KnowledgePoint> allKnowledgePoints = 
                        knowledgePointRepository.findByCourseCourseId(request.courseId);
                Set<Long> existingKpIds = allKnowledgePoints.stream()
                        .map(kp -> kp.getId())
                        .collect(Collectors.toSet());
                
                // 检查用户指定的知识点是否存在
                List<Long> missingKpIds = knowledgePointIds.stream()
                        .filter(kpId -> !existingKpIds.contains(kpId))
                        .collect(Collectors.toList());
                
                if (!missingKpIds.isEmpty()) {
                    errorMsg.append("  ⚠️ 指定的知识点ID不存在: ").append(missingKpIds).append("\n");
                }
                
                // 显示该课程下实际存在的知识点及其题目数量
                if (!allKnowledgePoints.isEmpty()) {
                    errorMsg.append("  该课程下实际存在的知识点：\n");
                    List<Question> allQuestions = questionRepository.findByCourseCourseId(request.courseId);
                    for (com.example.smartlearn.model.KnowledgePoint kp : allKnowledgePoints) {
                        long questionCount = allQuestions.stream()
                                .filter(q -> q.getKnowledgePoint() != null && 
                                        q.getKnowledgePoint().getId().equals(kp.getId()))
                                .count();
                        errorMsg.append("    - 知识点ID: ").append(kp.getId())
                                .append(", 名称: ").append(kp.getName())
                                .append(", 题目数量: ").append(questionCount).append(" 道");
                        if (knowledgePointIds.contains(kp.getId())) {
                            errorMsg.append(" ✓");
                        }
                        errorMsg.append("\n");
                    }
                } else {
                    errorMsg.append("  该课程下没有任何知识点。\n");
                }
            }
            
            // ✅ 显示该课程下题目的分布情况（按知识点、题型、难度）
            if (totalQuestionsInCourse > 0) {
                List<Question> allQuestions = questionRepository.findByCourseCourseId(request.courseId);
                
                errorMsg.append("\n题目分布情况：\n");
                
                // 按知识点统计
                Map<Long, Long> kpCount = allQuestions.stream()
                        .filter(q -> q.getKnowledgePoint() != null)
                        .collect(Collectors.groupingBy(
                                q -> q.getKnowledgePoint().getId(), 
                                Collectors.counting()));
                if (!kpCount.isEmpty()) {
                    errorMsg.append("  - 按知识点分布：\n");
                    kpCount.entrySet().stream()
                            .sorted(Map.Entry.comparingByKey())
                            .forEach(e -> errorMsg.append("    * 知识点").append(e.getKey())
                                    .append(": ").append(e.getValue()).append(" 道\n"));
                }
                
                // 按题型统计
                Map<Question.QuestionType, Long> typeCount = allQuestions.stream()
                        .collect(Collectors.groupingBy(Question::getType, Collectors.counting()));
                if (!typeCount.isEmpty()) {
                    errorMsg.append("  - 按题型分布：\n");
                    typeCount.entrySet().stream()
                            .forEach(e -> errorMsg.append("    * ").append(e.getKey().name())
                                    .append(": ").append(e.getValue()).append(" 道\n"));
                }
                
                // 按难度统计
                Map<Integer, Long> difficultyCount = allQuestions.stream()
                        .filter(q -> q.getDifficulty() != null)
                        .collect(Collectors.groupingBy(Question::getDifficulty, Collectors.counting()));
                if (!difficultyCount.isEmpty()) {
                    errorMsg.append("  - 按难度分布：\n");
                    difficultyCount.entrySet().stream()
                            .sorted(Map.Entry.comparingByKey())
                            .forEach(e -> errorMsg.append("    * 难度").append(e.getKey())
                                    .append(": ").append(e.getValue()).append(" 道\n"));
                }
            }
            
            errorMsg.append("\n建议：请检查知识点ID是否正确，或尝试放宽筛选条件（如不指定知识点、题型或难度范围）。");
            
            throw new IllegalArgumentException(errorMsg.toString());
        }

        // 7. 智能选择题目（支持按题型数量、按难度分布或随机组卷）
        List<Question> selectedQuestions;
        if (request.difficultyDistribution != null && !request.difficultyDistribution.isEmpty()) {
            // 按难度分布组卷
            selectedQuestions = selectQuestionsByDifficultyDistribution(
                    candidateQuestions,
                    request.difficultyDistribution,
                    request.totalQuestions
            );
        } else if (typeCountMap != null && !typeCountMap.isEmpty()) {
            // 按题型数量组卷
            selectedQuestions = selectQuestionsByTypeCount(
                    candidateQuestions,
                    knowledgePointIds,
                    typeCountMap,
                    request.totalPoints
            );
        } else if (isRandomGenerate) {
            // 随机组卷：打乱顺序后选择
            Collections.shuffle(candidateQuestions);
            int count = Math.min(request.totalQuestions, candidateQuestions.size());
            selectedQuestions = candidateQuestions.subList(0, count);
        } else {
            // 原有的智能选择逻辑
            selectedQuestions = selectQuestionsIntelligently(
                    candidateQuestions,
                    request.knowledgePointIds,
                    questionTypes,
                    request.totalQuestions,
                    request.totalPoints
            );
        }

        // 5.1 题目去重（如果启用）
        boolean enableDeduplication = request.enableDeduplication != null ? request.enableDeduplication : true;
        double similarityThreshold = request.similarityThreshold != null ? request.similarityThreshold : 0.7;
        
        if (enableDeduplication && selectedQuestions.size() > 1) {
            List<Question> deduplicatedQuestions = QuestionSimilarityUtil.filterSimilarQuestions(
                    selectedQuestions, 
                    true, 
                    similarityThreshold
            );
            
            // 如果去重后题目数量不足，尝试从候选题目中补充
            if (deduplicatedQuestions.size() < request.totalQuestions) {
                final List<Question> finalDeduplicated = deduplicatedQuestions;
                List<Question> remaining = candidateQuestions.stream()
                        .filter(q -> !finalDeduplicated.contains(q))
                        .collect(Collectors.toList());
                
                int needed = request.totalQuestions - deduplicatedQuestions.size();
                for (int i = 0; i < Math.min(needed, remaining.size()); i++) {
                    deduplicatedQuestions.add(remaining.get(i));
                }
            }
            
            selectedQuestions = deduplicatedQuestions;
        }

        if (selectedQuestions.size() < request.totalQuestions) {
            throw new IllegalArgumentException(
                    String.format("符合条件的题目不足，需要%d道，但只找到%d道", 
                            request.totalQuestions, selectedQuestions.size()));
        }

        // 6. 创建试卷
        Quiz quiz = new Quiz();
        quiz.setTitle(request.quizTitle != null ? request.quizTitle : "智能组卷 - " + LocalDateTime.now());
        quiz.setCreator(creator);
        quiz.setCourse(course);
        quiz.setTotalPoints(request.totalPoints);
        quiz.setQuestions(new ArrayList<>());

        Quiz savedQuiz = quizRepository.save(quiz);

        // 7. 添加题目到试卷并设置分数和顺序
        // 注意：为了避免事务问题，我们使用批量更新而不是循环调用
        int orderIndex = 1;
        int averageScore = request.totalPoints / request.totalQuestions;
        int remainingPoints = request.totalPoints;
        
        System.out.println("[DEBUG] autoGenerateQuiz: 开始添加题目, 总题目数=" + selectedQuestions.size() + 
                ", 总分数=" + request.totalPoints + ", 平均分数=" + averageScore);

        // 先添加所有题目的ManyToMany关系
        for (Question question : selectedQuestions) {
            savedQuiz.getQuestions().add(question);
        }
        quizRepository.saveAndFlush(savedQuiz);
        System.out.println("[DEBUG] autoGenerateQuiz: 已保存所有ManyToMany关系");

        // 然后批量更新分数和顺序
        for (int i = 0; i < selectedQuestions.size(); i++) {
            Question question = selectedQuestions.get(i);
            
            // 计算分数：最后一个题目分配剩余的所有分数
            int score = (i == selectedQuestions.size() - 1) ? remainingPoints : averageScore;
            remainingPoints -= score;
            
            System.out.println("[DEBUG] autoGenerateQuiz: 处理第" + (i + 1) + "道题目, questionId=" + question.getId() + 
                    ", 分配分数=" + score + ", 剩余分数=" + remainingPoints);

            // 直接使用addQuestionToQuiz方法，它会处理添加和设置分数顺序
            QuizQuestionRequest quizQuestionRequest = new QuizQuestionRequest();
            quizQuestionRequest.setQuestionId(question.getId());
            quizQuestionRequest.setScore(score);
            quizQuestionRequest.setOrderIndex(orderIndex++);

            quizService.addQuestionToQuiz(savedQuiz.getId(), quizQuestionRequest, teacherId);
        }
        
        System.out.println("[DEBUG] autoGenerateQuiz: 所有题目添加完成, quizId=" + savedQuiz.getId());

        // 刷新以确保所有更新都提交到数据库
        quizRepository.flush();

        // 重新加载试卷以获取最新数据
        Quiz finalQuiz = quizRepository.findById(savedQuiz.getId())
                .orElseThrow(() -> new ResourceNotFoundException("试卷创建失败"));

        // 8. 记录组卷历史
        saveGenerationHistory(request, teacherId, course, finalQuiz, null);

        return new QuizResponse(finalQuiz);
    }

    /**
     * 智能选择题目算法
     * 平衡知识点分布、题型分布和难度分布
     */
    private List<Question> selectQuestionsIntelligently(
            List<Question> candidateQuestions,
            List<Long> knowledgePointIds,
            List<Question.QuestionType> questionTypes,
            Integer totalQuestions,
            Integer totalPoints) {

        // 如果候选题目数量小于需要的数量，返回所有可用的题目（但会在外层检查数量）
        if (candidateQuestions.size() < totalQuestions) {
            return candidateQuestions; // 返回所有可用题目，外层会检查数量并抛出异常
        }
        
        // 如果候选题目数量等于需要的数量，直接返回
        if (candidateQuestions.size() == totalQuestions) {
            return candidateQuestions;
        }

        // 获取题目使用频率（用于优化选择）
        Map<Long, Long> questionUsageCount = getQuestionUsageCount(candidateQuestions);

        // 按知识点分组
        Map<Long, List<Question>> questionsByKnowledgePoint = candidateQuestions.stream()
                .filter(q -> q.getKnowledgePoint() != null)
                .collect(Collectors.groupingBy(q -> q.getKnowledgePoint().getId()));

        // 按题型分组
        Map<Question.QuestionType, List<Question>> questionsByType = candidateQuestions.stream()
                .collect(Collectors.groupingBy(Question::getType));

        List<Question> selected = new ArrayList<>();
        // ✅ 移除 usedQuestionIds，允许题目在不同试卷中重复使用

        // 如果同时指定了知识点和题型，需要平衡题型和知识点分布
        if (questionTypes != null && !questionTypes.isEmpty() && 
            knowledgePointIds != null && !knowledgePointIds.isEmpty()) {
            
            // 如果只有一种题型，优先平衡知识点分布
            if (questionTypes.size() == 1) {
                // 按知识点平均分配
                int questionsPerPoint = totalQuestions / knowledgePointIds.size();
                int remainingQuestions = totalQuestions % knowledgePointIds.size();
                Question.QuestionType targetType = questionTypes.get(0);
                
                for (Long kpId : knowledgePointIds) {
                    List<Question> kpQuestions = questionsByKnowledgePoint.getOrDefault(kpId, new ArrayList<>());
                    int targetCount = questionsPerPoint + (remainingQuestions-- > 0 ? 1 : 0);
                    
                    // ✅ 从该知识点的指定题型题目中平衡选择不同使用频率的题目（允许重复使用）
                    List<Question> typeQuestions = kpQuestions.stream()
                            .filter(q -> q.getType() == targetType)
                            .collect(Collectors.toList());
                    
                    // 使用平衡选择方法，确保既有低频率也有高频率的题目
                    List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                            typeQuestions, questionUsageCount, null, targetCount);
                    
                    for (Question q : balancedSelection) {
                        if (selected.size() >= totalQuestions) break;
                        selected.add(q);
                    }
                }
            } else {
                // 多种题型：先确保每种题型至少有一道题目，同时尽量平衡知识点和使用频率
                for (Question.QuestionType type : questionTypes) {
                    // 从指定知识点的题目中，选择该题型的题目，尽量从不同知识点选择，平衡选择不同频率的题目
                    Question matchingQuestion = null;
                    
                    // ✅ 收集所有候选题目（允许重复使用）
                    List<Question> allCandidates = new ArrayList<>();
                    for (Long kpId : knowledgePointIds) {
                        List<Question> kpQuestions = questionsByKnowledgePoint.getOrDefault(kpId, new ArrayList<>());
                        List<Question> candidates = kpQuestions.stream()
                                .filter(q -> q.getType() == type)
                                .collect(Collectors.toList());
                        allCandidates.addAll(candidates);
                    }
                    
                    // 使用平衡选择方法选择一道题目
                    List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                            allCandidates, questionUsageCount, null, 1);
                    
                    if (!balancedSelection.isEmpty()) {
                        matchingQuestion = balancedSelection.get(0);
                        selected.add(matchingQuestion);
                    }
                }
                
                // 如果还没选够，继续按知识点和题型平衡分配
                if (selected.size() < totalQuestions) {
                    int remainingQuestions = totalQuestions - selected.size();
                    int questionsPerType = remainingQuestions / questionTypes.size();
                    int extraQuestions = remainingQuestions % questionTypes.size();
                    
                    // 按知识点循环，确保知识点平衡
                    int kpIndex = 0;
                    while (selected.size() < totalQuestions && kpIndex < knowledgePointIds.size() * 10) { // 防止无限循环
                        Long kpId = knowledgePointIds.get(kpIndex % knowledgePointIds.size());
                        List<Question> kpQuestions = questionsByKnowledgePoint.getOrDefault(kpId, new ArrayList<>());
                        
                        // 从该知识点中，按题型平衡选择
                        for (Question.QuestionType type : questionTypes) {
                            if (selected.size() >= totalQuestions) break;
                            
                            // 计算该题型还需要多少道题
                            long currentTypeCount = selected.stream()
                                    .filter(q -> q.getType() == type)
                                    .count();
                            int targetTypeCount = questionsPerType + (extraQuestions > 0 ? 1 : 0);
                            if (currentTypeCount >= targetTypeCount) continue;
                            
                            // ✅ 允许重复使用题目
                            List<Question> typeQuestions = kpQuestions.stream()
                                    .filter(q -> q.getType() == type)
                                    .collect(Collectors.toList());
                            
                            // 使用平衡选择方法，确保既有低频率也有高频率的题目
                            List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                                    typeQuestions, questionUsageCount, null, 1);
                            
                            if (!balancedSelection.isEmpty()) {
                                selected.add(balancedSelection.get(0));
                            }
                        }
                        kpIndex++;
                    }
                }
            }
        } else if (knowledgePointIds != null && !knowledgePointIds.isEmpty()) {
            // 只指定了知识点，按知识点平均分配
            int questionsPerPoint = totalQuestions / knowledgePointIds.size();
            int remainingQuestions = totalQuestions % knowledgePointIds.size();

            for (Long kpId : knowledgePointIds) {
                List<Question> kpQuestions = questionsByKnowledgePoint.getOrDefault(kpId, new ArrayList<>());
                int targetCount = questionsPerPoint + (remainingQuestions-- > 0 ? 1 : 0);
                
                // ✅ 从该知识点的题目中平衡选择不同使用频率的题目（允许重复使用）
                List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                        kpQuestions, questionUsageCount, null, targetCount);
                
                for (Question q : balancedSelection) {
                    selected.add(q);
                }
            }
        } else if (questionTypes != null && !questionTypes.isEmpty()) {
            // 只指定了题型，按题型平衡分配
            int questionsPerType = totalQuestions / questionTypes.size();
            int remainingQuestions = totalQuestions % questionTypes.size();
            
            for (Question.QuestionType type : questionTypes) {
                List<Question> typeQuestions = questionsByType.getOrDefault(type, new ArrayList<>());
                int targetCount = questionsPerType + (remainingQuestions-- > 0 ? 1 : 0);
                
                // ✅ 使用平衡选择方法，确保既有低频率也有高频率的题目（允许重复使用）
                List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                        typeQuestions, questionUsageCount, null, targetCount);
                
                for (Question q : balancedSelection) {
                    if (selected.size() >= totalQuestions) break;
                    selected.add(q);
                }
            }
        }

        // ✅ 策略3: 如果还没有选够，从剩余题目中平衡选择不同使用频率的题目（允许重复使用）
        if (selected.size() < totalQuestions) {
            // ✅ 允许从所有候选题目中选择，包括已选中的题目
            List<Question> remaining = new ArrayList<>(candidateQuestions);

            // 使用平衡选择方法，确保既有低频率也有高频率的题目
            int needed = totalQuestions - selected.size();
            List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                    remaining, questionUsageCount, null, needed);

            for (Question q : balancedSelection) {
                selected.add(q);
            }
        }

        // 打乱顺序，避免题目按知识点或题型聚集
        Collections.shuffle(selected);

        return selected;
    }

    /**
     * 获取题目使用频率
     * 返回题目ID到使用次数的映射
     */
    /**
     * 按难度分布组卷
     * 根据指定的难度分布来选择题目
     * @param candidateQuestions 候选题目列表
     * @param difficultyDistribution 难度分布 Map<难度等级, 题目数量>，例如 {1: 3, 2: 5, 3: 2}
     * @param totalQuestions 总题目数（用于验证）
     * @return 选中的题目列表
     */
    private List<Question> selectQuestionsByDifficultyDistribution(
            List<Question> candidateQuestions,
            Map<Integer, Integer> difficultyDistribution,
            Integer totalQuestions) {
        
        List<Question> selected = new ArrayList<>();
        // ✅ 移除 usedQuestionIds，允许题目在不同试卷中重复使用
        
        // 按难度分组
        Map<Integer, List<Question>> questionsByDifficulty = candidateQuestions.stream()
                .filter(q -> q.getDifficulty() != null)
                .collect(Collectors.groupingBy(Question::getDifficulty));
        
        // 验证总题目数
        int totalFromDistribution = difficultyDistribution.values().stream()
                .mapToInt(Integer::intValue)
                .sum();
        if (totalQuestions != null && totalFromDistribution != totalQuestions) {
            throw new IllegalArgumentException(
                String.format("难度分布总和(%d)与总题数(%d)不匹配", totalFromDistribution, totalQuestions));
        }
        
        // ✅ 按难度分布选择题目（允许重复使用）
        for (Map.Entry<Integer, Integer> entry : difficultyDistribution.entrySet()) {
            Integer difficulty = entry.getKey();
            Integer count = entry.getValue();
            
            List<Question> available = questionsByDifficulty.getOrDefault(difficulty, new ArrayList<>());
            
            // ✅ 如果题目不足，允许重复使用（如果可用题目数量为0，则抛出异常）
            if (available.isEmpty()) {
                // ✅ 提供更详细的错误信息
                StringBuilder errorMsg = new StringBuilder();
                errorMsg.append(String.format("难度 %d 的题目不足：需要 %d 道，但没有可用题目\n\n", difficulty, count));
                
                // 统计所有候选题目中该难度的题目数量（包括已使用的）
                long totalInCandidates = candidateQuestions.stream()
                        .filter(q -> q.getDifficulty() != null && q.getDifficulty() == difficulty)
                        .count();
                
                if (totalInCandidates == 0) {
                    errorMsg.append("原因：候选题目中没有任何难度为 ").append(difficulty).append(" 的题目。\n");
                    errorMsg.append("候选题目总数: ").append(candidateQuestions.size()).append(" 道\n");
                    
                    // 显示候选题目的难度分布
                    Map<Integer, Long> difficultyDist = candidateQuestions.stream()
                            .filter(q -> q.getDifficulty() != null)
                            .collect(Collectors.groupingBy(Question::getDifficulty, Collectors.counting()));
                    if (!difficultyDist.isEmpty()) {
                        errorMsg.append("候选题目难度分布：\n");
                        difficultyDist.entrySet().stream()
                                .sorted(Map.Entry.comparingByKey())
                                .forEach(e -> errorMsg.append("  - 难度").append(e.getKey())
                                        .append(": ").append(e.getValue()).append(" 道\n"));
                    }
                } else {
                    errorMsg.append("原因：候选题目中有 ").append(totalInCandidates)
                            .append(" 道难度为 ").append(difficulty).append(" 的题目，但可能已被使用。\n");
                    errorMsg.append("提示：系统已允许题目重复使用，如果仍然不足，请检查筛选条件。\n");
                }
                
                errorMsg.append("\n建议：请调整难度分布或放宽筛选条件。");
                
                throw new IllegalArgumentException(errorMsg.toString());
            }
            
            // ✅ 如果可用题目数量少于需要的数量，允许重复使用（循环选择）
            List<Question> selectedForDifficulty = new ArrayList<>();
            if (available.size() >= count) {
                // 题目充足，随机打乱后选择指定数量
                Collections.shuffle(available);
                selectedForDifficulty = available.subList(0, count);
            } else {
                // 题目不足，允许重复使用：先随机打乱，然后循环选择
                Collections.shuffle(available);
                for (int i = 0; i < count; i++) {
                    selectedForDifficulty.add(available.get(i % available.size()));
                }
            }
            
            for (Question q : selectedForDifficulty) {
                selected.add(q);
            }
        }
        
        return selected;
    }

    /**
     * 按题型数量组卷
     * 根据指定的每种题型的数量来选择题目
     */
    private List<Question> selectQuestionsByTypeCount(
            List<Question> candidateQuestions,
            List<Long> knowledgePointIds,
            Map<Question.QuestionType, Integer> typeCountMap,
            Integer totalPoints) {
        
        List<Question> selected = new ArrayList<>();
        // ✅ 移除 usedQuestionIds，允许题目在不同试卷中重复使用
        Map<Long, Long> questionUsageCount = getQuestionUsageCount(candidateQuestions);
        
        // 按知识点分组（如果指定了知识点）
        Map<Long, List<Question>> questionsByKnowledgePoint = null;
        if (knowledgePointIds != null && !knowledgePointIds.isEmpty()) {
            questionsByKnowledgePoint = candidateQuestions.stream()
                    .filter(q -> q.getKnowledgePoint() != null)
                    .collect(Collectors.groupingBy(q -> q.getKnowledgePoint().getId()));
        }
        
        // 按题型分组
        Map<Question.QuestionType, List<Question>> questionsByType = candidateQuestions.stream()
                .collect(Collectors.groupingBy(Question::getType));
        
        // ✅ 按题型数量选择题目（允许重复使用）
        for (Map.Entry<Question.QuestionType, Integer> entry : typeCountMap.entrySet()) {
            Question.QuestionType type = entry.getKey();
            Integer count = entry.getValue();
            
            List<Question> typeQuestions = questionsByType.getOrDefault(type, new ArrayList<>());
            
            // 如果指定了知识点，只从这些知识点的题目中选择
            if (knowledgePointIds != null && !knowledgePointIds.isEmpty() && questionsByKnowledgePoint != null) {
                List<Question> kpTypeQuestions = new ArrayList<>();
                for (Long kpId : knowledgePointIds) {
                    List<Question> kpQuestions = questionsByKnowledgePoint.getOrDefault(kpId, new ArrayList<>());
                    // ✅ 允许重复使用题目
                    kpTypeQuestions.addAll(kpQuestions.stream()
                            .filter(q -> q.getType() == type)
                            .collect(Collectors.toList()));
                }
                typeQuestions = kpTypeQuestions;
            }
            // ✅ 如果题目不足，允许重复使用（如果可用题目数量为0，则抛出异常）
            if (typeQuestions.isEmpty()) {
                // ✅ 提供更详细的错误信息
                StringBuilder errorMsg = new StringBuilder();
                errorMsg.append(String.format("题型 %s 的题目不足：需要 %d 道，但没有可用题目\n\n", 
                        type.name(), count));
                
                // 统计所有候选题目中该题型的题目数量
                long totalInCandidates = candidateQuestions.stream()
                        .filter(q -> q.getType() == type)
                        .count();
                
                if (totalInCandidates == 0) {
                    errorMsg.append("原因：候选题目中没有任何 ").append(type.name()).append(" 类型的题目。\n");
                    errorMsg.append("候选题目总数: ").append(candidateQuestions.size()).append(" 道\n");
                    
                    // 显示候选题目的题型分布
                    Map<Question.QuestionType, Long> typeDist = candidateQuestions.stream()
                            .collect(Collectors.groupingBy(Question::getType, Collectors.counting()));
                    if (!typeDist.isEmpty()) {
                        errorMsg.append("候选题目题型分布：\n");
                        typeDist.entrySet().stream()
                                .forEach(e -> errorMsg.append("  - ").append(e.getKey().name())
                                        .append(": ").append(e.getValue()).append(" 道\n"));
                    }
                } else {
                    errorMsg.append("原因：候选题目中有 ").append(totalInCandidates)
                            .append(" 道 ").append(type.name()).append(" 类型的题目，但可能已被使用。\n");
                    errorMsg.append("提示：系统已允许题目重复使用，如果仍然不足，请检查筛选条件。\n");
                }
                
                // 如果指定了知识点，显示该知识点下该题型的题目数量
                if (knowledgePointIds != null && !knowledgePointIds.isEmpty()) {
                    errorMsg.append("\n按知识点统计：\n");
                    for (Long kpId : knowledgePointIds) {
                        long kpTypeCount = candidateQuestions.stream()
                                .filter(q -> q.getKnowledgePoint() != null 
                                        && q.getKnowledgePoint().getId().equals(kpId)
                                        && q.getType() == type)
                                .count();
                        errorMsg.append("  - 知识点").append(kpId).append(": ").append(kpTypeCount).append(" 道\n");
                    }
                }
                
                errorMsg.append("\n建议：请调整题型数量或放宽筛选条件。");
                
                throw new IllegalArgumentException(errorMsg.toString());
            }
            
            // ✅ 使用平衡选择方法选择指定数量的题目（允许重复使用）
            List<Question> balancedSelection = selectQuestionsWithBalancedUsage(
                    typeQuestions, questionUsageCount, null, count);
            
            for (Question q : balancedSelection) {
                selected.add(q);
            }
        }
        
        return selected;
    }

    private Map<Long, Long> getQuestionUsageCount(List<Question> questions) {
        Map<Long, Long> usageCount = new HashMap<>();
        for (Question question : questions) {
            Long count = quizRepository.countQuizzesByQuestionId(question.getId());
            usageCount.put(question.getId(), count != null ? count : 0L);
        }
        return usageCount;
    }

    /**
     * 从题目列表中平衡选择不同使用频率的题目
     * 确保既有使用频率低的题目，也有使用频率高的题目
     */
    private List<Question> selectQuestionsWithBalancedUsage(
            List<Question> candidates,
            Map<Long, Long> questionUsageCount,
            Set<Long> usedQuestionIds, // ✅ 保留参数以保持兼容性，但不再使用
            int targetCount) {
        
        if (candidates.isEmpty() || targetCount <= 0) {
            return new ArrayList<>();
        }

        // ✅ 允许重复使用题目，不再过滤已使用的题目
        List<Question> available = new ArrayList<>(candidates);

        if (available.isEmpty()) {
            return new ArrayList<>();
        }

        // 计算使用频率的中位数，用于分组
        List<Long> usageCounts = available.stream()
                .map(q -> questionUsageCount.getOrDefault(q.getId(), 0L))
                .sorted()
                .collect(Collectors.toList());
        
        long medianUsage = usageCounts.isEmpty() ? 0 : 
                usageCounts.get(usageCounts.size() / 2);

        // 将题目按使用频率分为三组：低、中、高
        List<Question> lowUsage = new ArrayList<>();
        List<Question> mediumUsage = new ArrayList<>();
        List<Question> highUsage = new ArrayList<>();

        for (Question q : available) {
            Long usage = questionUsageCount.getOrDefault(q.getId(), 0L);
            if (usage < medianUsage / 2) {
                lowUsage.add(q);
            } else if (usage > medianUsage * 1.5) {
                highUsage.add(q);
            } else {
                mediumUsage.add(q);
            }
        }

        // 如果分组后某些组为空，重新分组（简单二分）
        if (lowUsage.isEmpty() && highUsage.isEmpty()) {
            // 所有题目使用频率相近，按频率排序后交替选择
            available.sort((q1, q2) -> {
                Long count1 = questionUsageCount.getOrDefault(q1.getId(), 0L);
                Long count2 = questionUsageCount.getOrDefault(q2.getId(), 0L);
                return count1.compareTo(count2);
            });
            
            List<Question> result = new ArrayList<>();
            // 交替从低频率和高频率选择
            int lowIndex = 0;
            int highIndex = available.size() - 1;
            boolean selectFromLow = true;
            
            while (result.size() < targetCount && lowIndex <= highIndex) {
                if (selectFromLow && lowIndex < available.size()) {
                    result.add(available.get(lowIndex++));
                } else if (!selectFromLow && highIndex >= 0) {
                    result.add(available.get(highIndex--));
                }
                selectFromLow = !selectFromLow;
            }
            
            return result;
        }

        // 打乱各组内的顺序
        Collections.shuffle(lowUsage);
        Collections.shuffle(mediumUsage);
        Collections.shuffle(highUsage);

        // 交替从不同频率组中选择题目
        List<Question> result = new ArrayList<>();
        int lowIndex = 0, mediumIndex = 0, highIndex = 0;
        int round = 0; // 轮次：0=低频率, 1=中频率, 2=高频率

        while (result.size() < targetCount) {
            boolean added = false;
            
            // 按轮次选择，确保不同频率的题目都能被选中
            switch (round % 3) {
                case 0: // 优先选择低频率
                    if (lowIndex < lowUsage.size()) {
                        result.add(lowUsage.get(lowIndex++));
                        added = true;
                    } else if (mediumIndex < mediumUsage.size()) {
                        result.add(mediumUsage.get(mediumIndex++));
                        added = true;
                    } else if (highIndex < highUsage.size()) {
                        result.add(highUsage.get(highIndex++));
                        added = true;
                    }
                    break;
                case 1: // 优先选择中频率
                    if (mediumIndex < mediumUsage.size()) {
                        result.add(mediumUsage.get(mediumIndex++));
                        added = true;
                    } else if (lowIndex < lowUsage.size()) {
                        result.add(lowUsage.get(lowIndex++));
                        added = true;
                    } else if (highIndex < highUsage.size()) {
                        result.add(highUsage.get(highIndex++));
                        added = true;
                    }
                    break;
                case 2: // 优先选择高频率
                    if (highIndex < highUsage.size()) {
                        result.add(highUsage.get(highIndex++));
                        added = true;
                    } else if (mediumIndex < mediumUsage.size()) {
                        result.add(mediumUsage.get(mediumIndex++));
                        added = true;
                    } else if (lowIndex < lowUsage.size()) {
                        result.add(lowUsage.get(lowIndex++));
                        added = true;
                    }
                    break;
            }
            
            if (!added) {
                // 所有组都用完了，退出循环
                break;
            }
            
            round++;
        }

        return result;
    }

    /**
     * 保存组卷历史
     */
    private void saveGenerationHistory(
            QuizAdvancedRequest.AutoGenerateQuizRequest request,
            Long teacherId,
            Course course,
            Quiz quiz,
            QuizTemplate template) {
        try {
            Teacher teacher = teacherRepository.findById(teacherId)
                    .orElseThrow(() -> new ResourceNotFoundException("教师不存在"));

            QuizGenerationHistory history = new QuizGenerationHistory();
            history.setTeacher(teacher);
            history.setCourse(course);
            history.setQuiz(quiz);
            history.setTemplate(template);
            history.setQuizTitle(quiz.getTitle());
            history.setTotalQuestions(request.totalQuestions);
            history.setTotalPoints(request.totalPoints);
            history.setGeneratedAt(LocalDateTime.now()); // 手动设置时间，确保不为null

            // 保存组卷参数
            Map<String, Object> params = new HashMap<>();
            params.put("courseId", request.courseId);
            params.put("knowledgePointIds", request.knowledgePointIds);
            params.put("typeList", request.typeList);
            params.put("minDifficulty", request.minDifficulty);
            params.put("maxDifficulty", request.maxDifficulty);
            params.put("totalQuestions", request.totalQuestions);
            params.put("totalPoints", request.totalPoints);
            params.put("enableDeduplication", request.enableDeduplication);
            params.put("similarityThreshold", request.similarityThreshold);
            history.setGenerationParams(objectMapper.writeValueAsString(params));

            // 计算并保存组卷结果统计
            Map<String, Object> result = calculateQuizDistribution(quiz);
            history.setGenerationResult(objectMapper.writeValueAsString(result));

            quizGenerationHistoryRepository.saveAndFlush(history);
        } catch (Exception e) {
            // 记录历史失败不影响组卷结果，只记录日志
            // 不抛出异常，避免影响组卷流程
        }
    }

    /**
     * 计算试卷分布统计
     */
    private Map<String, Object> calculateQuizDistribution(Quiz quiz) {
        Map<String, Object> result = new HashMap<>();
        
        if (quiz.getQuestions() == null || quiz.getQuestions().isEmpty()) {
            return result;
        }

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

        result.put("difficultyDistribution", difficultyDist);
        result.put("knowledgePointDistribution", knowledgePointDist);
        result.put("typeDistribution", typeDist);
        
        if (quiz.getQuestions().size() > 0) {
            result.put("averageDifficulty", (double) totalDifficulty / quiz.getQuestions().size());
        } else {
            result.put("averageDifficulty", 0.0);
        }
        
        result.put("minDifficulty", minDifficulty == Integer.MAX_VALUE ? null : minDifficulty);
        result.put("maxDifficulty", maxDifficulty == Integer.MIN_VALUE ? null : maxDifficulty);

        return result;
    }

    /**
     * 智能组卷预览
     * 根据配置预览生成的试卷结构，但不实际创建试卷
     * 
     * @param request 组卷请求参数
     * @param teacherId 教师ID
     * @return 预览响应数据
     */
    public QuizPreviewResponse previewIntelligentQuiz(
            QuizAdvancedRequest.AutoGenerateQuizRequest request, 
            Long teacherId) {
        
        // 1. 验证课程是否存在
        Course course = courseRepository.findById(request.courseId)
                .orElseThrow(() -> new ResourceNotFoundException("课程不存在"));

        // 验证教师权限
        if (!course.getTeacherId().equals(teacherId)) {
            throw new IllegalArgumentException("您没有权限在此课程下预览组卷");
        }

        // 2. 转换题型列表
        List<Question.QuestionType> questionTypes = null;
        if (request.typeList != null && !request.typeList.isEmpty()) {
            questionTypes = request.typeList.stream()
                    .map(typeStr -> {
                        try {
                            return Question.QuestionType.valueOf(typeStr.toUpperCase());
                        } catch (IllegalArgumentException e) {
                            throw new IllegalArgumentException("无效的题型: " + typeStr);
                        }
                    })
                    .collect(Collectors.toList());
        }

        // 处理空列表
        List<Long> knowledgePointIds = request.knowledgePointIds;
        if (knowledgePointIds != null && knowledgePointIds.isEmpty()) {
            knowledgePointIds = null;
        }

        // 处理随机组卷
        boolean isRandomGenerate = request.randomGenerate != null && request.randomGenerate;
        if (isRandomGenerate) {
            knowledgePointIds = null;
        }

        // 处理按题型数量组卷
        Map<Question.QuestionType, Integer> typeCountMap = null;
        if (request.typeCountMap != null && !request.typeCountMap.isEmpty()) {
            typeCountMap = new HashMap<>();
            int calculatedTotal = 0;
            for (Map.Entry<String, Integer> entry : request.typeCountMap.entrySet()) {
                try {
                    Question.QuestionType type = Question.QuestionType.valueOf(entry.getKey().toUpperCase());
                    typeCountMap.put(type, entry.getValue());
                    calculatedTotal += entry.getValue();
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("无效的题型: " + entry.getKey());
                }
            }
            if (request.totalQuestions == null || request.totalQuestions == 0) {
                request.totalQuestions = calculatedTotal;
            }
        }

        // 3. 筛选候选题目
        Integer queryMinDifficulty = request.minDifficulty;
        Integer queryMaxDifficulty = request.maxDifficulty;
        
        if (request.difficultyDistribution != null && !request.difficultyDistribution.isEmpty()) {
            int minDistDifficulty = request.difficultyDistribution.keySet().stream()
                    .mapToInt(Integer::intValue).min().orElse(0);
            int maxDistDifficulty = request.difficultyDistribution.keySet().stream()
                    .mapToInt(Integer::intValue).max().orElse(0);
            
            if (queryMinDifficulty == null) {
                queryMinDifficulty = minDistDifficulty;
            } else {
                queryMinDifficulty = Math.min(queryMinDifficulty, minDistDifficulty);
            }
            
            if (queryMaxDifficulty == null) {
                queryMaxDifficulty = maxDistDifficulty;
            } else {
                queryMaxDifficulty = Math.max(queryMaxDifficulty, maxDistDifficulty);
            }
        }
        
        List<Question> candidateQuestions = questionRepository.findByConditionsForAutoGenerate(
                request.courseId,
                knowledgePointIds,
                questionTypes,
                queryMinDifficulty,
                queryMaxDifficulty
        );

        // 4. 构建预览响应
        QuizPreviewResponse response = new QuizPreviewResponse();
        response.setTotalQuestions(request.totalQuestions);
        response.setTotalScore(request.totalPoints);
        
        // 计算预估时长（根据题目数量和类型估算，每题约2-3分钟）
        int estimatedMinutes = request.totalQuestions * 2 + (request.totalQuestions / 5); // 基础时间 + 缓冲
        response.setEstimatedDuration(estimatedMinutes);
        
        List<String> warnings = new ArrayList<>();
        
        // 5. 如果候选题目为空，返回警告
        if (candidateQuestions.isEmpty()) {
            warnings.add("没有符合条件的题目，请检查筛选条件");
            response.setWarnings(warnings);
            return response;
        }

        // 6. 智能选择题目（复用现有逻辑，但不保存）
        List<Question> selectedQuestions;
        try {
            if (request.difficultyDistribution != null && !request.difficultyDistribution.isEmpty()) {
                selectedQuestions = selectQuestionsByDifficultyDistribution(
                        candidateQuestions,
                        request.difficultyDistribution,
                        request.totalQuestions
                );
            } else if (typeCountMap != null && !typeCountMap.isEmpty()) {
                selectedQuestions = selectQuestionsByTypeCount(
                        candidateQuestions,
                        knowledgePointIds,
                        typeCountMap,
                        request.totalPoints
                );
            } else if (isRandomGenerate) {
                Collections.shuffle(candidateQuestions);
                int count = Math.min(request.totalQuestions, candidateQuestions.size());
                selectedQuestions = candidateQuestions.subList(0, count);
            } else {
                selectedQuestions = selectQuestionsIntelligently(
                        candidateQuestions,
                        request.knowledgePointIds,
                        questionTypes,
                        request.totalQuestions,
                        request.totalPoints
                );
            }

            // 题目去重（如果启用）
            boolean enableDeduplication = request.enableDeduplication != null ? request.enableDeduplication : true;
            double similarityThreshold = request.similarityThreshold != null ? request.similarityThreshold : 0.7;
            
            if (enableDeduplication && selectedQuestions.size() > 1) {
                List<Question> deduplicatedQuestions = QuestionSimilarityUtil.filterSimilarQuestions(
                        selectedQuestions, 
                        true, 
                        similarityThreshold
                );
                
                if (deduplicatedQuestions.size() < selectedQuestions.size()) {
                    warnings.add(String.format("去重后题目数量从 %d 道减少到 %d 道", 
                            selectedQuestions.size(), deduplicatedQuestions.size()));
                }
                
                if (deduplicatedQuestions.size() < request.totalQuestions) {
                    final List<Question> finalDeduplicated = deduplicatedQuestions;
                    List<Question> remaining = candidateQuestions.stream()
                            .filter(q -> !finalDeduplicated.contains(q))
                            .collect(Collectors.toList());
                    
                    int needed = request.totalQuestions - deduplicatedQuestions.size();
                    for (int i = 0; i < Math.min(needed, remaining.size()); i++) {
                        deduplicatedQuestions.add(remaining.get(i));
                    }
                }
                
                selectedQuestions = deduplicatedQuestions;
            }

            if (selectedQuestions.size() < request.totalQuestions) {
                warnings.add(String.format("符合条件的题目不足，需要%d道，但只找到%d道", 
                        request.totalQuestions, selectedQuestions.size()));
            }

        } catch (IllegalArgumentException e) {
            warnings.add(e.getMessage());
            response.setWarnings(warnings);
            return response;
        }

        // 7. 计算题型分布
        Map<Question.QuestionType, Integer> typeCount = selectedQuestions.stream()
                .collect(Collectors.groupingBy(Question::getType, Collectors.collectingAndThen(
                        Collectors.counting(), Long::intValue)));
        
        int baseScore = request.totalPoints / request.totalQuestions;
        int remainder = request.totalPoints % request.totalQuestions;
        
        List<QuizPreviewResponse.QuestionDistribution> questionDistributions = new ArrayList<>();
        for (Map.Entry<Question.QuestionType, Integer> entry : typeCount.entrySet()) {
            QuizPreviewResponse.QuestionDistribution dist = new QuizPreviewResponse.QuestionDistribution();
            dist.setType(entry.getKey().name());
            dist.setCount(entry.getValue());
            
            // 计算该题型的平均分数
            int typeAvgScore = baseScore + (entry.getValue() <= remainder ? 1 : 0);
            dist.setAvgScore(typeAvgScore);
            dist.setScore(typeAvgScore);
            dist.setTotalScore(entry.getValue() * typeAvgScore);
            
            questionDistributions.add(dist);
        }
        response.setQuestionDistribution(questionDistributions);

        // 8. 计算难度分布
        Map<Integer, Integer> difficultyCount = selectedQuestions.stream()
                .filter(q -> q.getDifficulty() != null)
                .collect(Collectors.groupingBy(
                        Question::getDifficulty, 
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
        
        List<QuizPreviewResponse.DifficultyDistribution> difficultyDistributions = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : difficultyCount.entrySet()) {
            QuizPreviewResponse.DifficultyDistribution dist = new QuizPreviewResponse.DifficultyDistribution();
            dist.setLevel(entry.getKey());
            dist.setCount(entry.getValue());
            dist.setPercentage((double) entry.getValue() * 100.0 / selectedQuestions.size());
            difficultyDistributions.add(dist);
        }
        response.setDifficultyDistribution(difficultyDistributions);

        // 9. 计算知识点覆盖
        Map<Long, Integer> kpCount = selectedQuestions.stream()
                .filter(q -> q.getKnowledgePoint() != null)
                .collect(Collectors.groupingBy(
                        q -> q.getKnowledgePoint().getId(),
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
        
        List<QuizPreviewResponse.KnowledgePointCoverage> kpCoverages = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : kpCount.entrySet()) {
            QuizPreviewResponse.KnowledgePointCoverage coverage = new QuizPreviewResponse.KnowledgePointCoverage();
            coverage.setKnowledgePointId(entry.getKey());
            
            // 获取知识点名称
            com.example.smartlearn.model.KnowledgePoint kp = knowledgePointRepository.findById(entry.getKey())
                    .orElse(null);
            if (kp != null) {
                coverage.setKnowledgePointName(kp.getName());
            } else {
                coverage.setKnowledgePointName("未知知识点");
            }
            
            coverage.setQuestionCount(entry.getValue());
            kpCoverages.add(coverage);
        }
        response.setKnowledgePointsCovered(kpCoverages);

        // 10. 构建预览题目列表
        List<QuizPreviewResponse.PreviewQuestion> previewQuestions = new ArrayList<>();
        for (int i = 0; i < selectedQuestions.size(); i++) {
            Question question = selectedQuestions.get(i);
            QuizPreviewResponse.PreviewQuestion previewQ = new QuizPreviewResponse.PreviewQuestion();
            previewQ.setQuestionId(question.getId());
            previewQ.setType(question.getType().name());
            previewQ.setContent(question.getBody());
            previewQ.setDifficultyLevel(question.getDifficulty());
            previewQ.setOrderIndex(i + 1);
            
            // 计算分数
            int score = baseScore + (i < remainder ? 1 : 0);
            previewQ.setScore(score);
            
            previewQuestions.add(previewQ);
        }
        response.setQuestions(previewQuestions);

        // 11. 设置警告信息
        if (!warnings.isEmpty()) {
            response.setWarnings(warnings);
        }

        return response;
    }
} 