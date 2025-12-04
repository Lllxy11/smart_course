// KnowledgeGraphService.java
package com.example.smartlearn.service.teacher;

import com.example.smartlearn.dto.*;
import com.example.smartlearn.dto.response.KnowldegePointGet;
import com.example.smartlearn.model.*;
import com.example.smartlearn.repository.*;
import com.example.smartlearn.util.KnowledgePointExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class KnowledgeGraphService {
    private final KnowledgePointRepository pointRepository;
    private final KnowledgePointResourceRepository resourceRepo;
    private final KnowledgePointService knowledgePointService;
    private final CourseRepository courseRepository;
    private final Class_ResourceService class_ResourceService;
    private final KnowledgePointResourceRepository knowledgePointResourceRepository;
    private final KnowledgePointRepository knowledgePointRepository;
    private final ClassResourceRepository classResourceRepository;
    private final QuestionRepository questionRepository;
    
    // 创建知识点（AI 自动判断关联关系）
    public Long createKnowledgePoint(KnowledgePointDTO dto) {
        Course course = courseRepository.findById(dto.getCourseId())
                .orElseThrow(() -> new IllegalArgumentException("课程不存在: " + dto.getCourseId()));
        
        // 1. 先保存新知识点（不设置 parentId）
        KnowledgePoint point = new KnowledgePoint();
        point.setName(dto.getName());
        point.setDescription(dto.getDescription());
        point.setCourse(course);
        point.setPositionX(dto.getPositionX());
        point.setPositionY(dto.getPositionY());
        point = pointRepository.save(point);
        pointRepository.flush(); // 确保 ID 已生成
        
        // 2. 获取课程的所有现有知识点（包括刚创建的）
        List<KnowledgePoint> allPoints = knowledgePointRepository.findByCourse_CourseId(dto.getCourseId());
        List<String> existingConcepts = allPoints.stream()
                .map(KnowledgePoint::getName)
                .collect(Collectors.toList());
        
        // 3. 构建现有层级关系
        List<String> existingHierarchy = new ArrayList<>();
        Map<Long, String> idToNameMap = new HashMap<>();
        for (KnowledgePoint kp : allPoints) {
            idToNameMap.put(kp.getId(), kp.getName());
        }
        
        for (KnowledgePoint kp : allPoints) {
            if (kp.getParentId() != null && !kp.getParentId().trim().isEmpty()) {
                String[] parentIdArray = kp.getParentId().split(",");
                List<String> parentNames = new ArrayList<>();
                for (String parentIdStr : parentIdArray) {
                    try {
                        Long parentId = Long.valueOf(parentIdStr.trim());
                        String parentName = idToNameMap.get(parentId);
                        if (parentName != null) {
                            parentNames.add(parentName);
                        }
                    } catch (NumberFormatException e) {
                        System.err.println("警告：无效的父节点 ID 格式: " + parentIdStr);
                    }
                }
                if (!parentNames.isEmpty()) {
                    existingHierarchy.add(String.join(",", parentNames));
                } else {
                    existingHierarchy.add("");
                }
            } else {
                existingHierarchy.add("");
            }
        }
        
        // 4. 基于知识点名称分析关联关系（不依赖资源文件）
        System.out.println("========== AI 关联分析开始（基于名称） ==========");
        System.out.println("课程ID: " + dto.getCourseId());
        System.out.println("新知识点名称: " + dto.getName());
        System.out.println("现有知识点数量: " + existingConcepts.size());
        System.out.println("现有知识点列表: " + existingConcepts);
        
        // 5. 调用基于名称的 AI 分析（不依赖资源文件）
        try {
            System.out.println("正在调用 AI 服务分析关联关系（基于知识点名称）...");
            KnowldegePointGet aiResult = KnowledgePointExtractor.analyzeRelationshipsByNames(
                    existingConcepts, 
                    existingHierarchy
            );
            
            if (aiResult == null) {
                System.err.println("❌ AI 服务返回 null，可能服务未运行或连接失败");
                System.err.println("请检查 Python AI 服务是否在 http://127.0.0.1:5000 运行");
                return point.getId();
            }
            
            if (aiResult.getConcepts() == null || aiResult.getHierarchy() == null) {
                System.err.println("❌ AI 服务返回的数据格式不正确");
                return point.getId();
            }
            
            List<String> concepts = aiResult.getConcepts();
            List<String> hierarchy = aiResult.getHierarchy();
            System.out.println("✅ AI 分析完成，返回知识点数量: " + concepts.size());
            System.out.println("返回的层级关系数量: " + hierarchy.size());
            
            // 6. 找到新创建的知识点在 AI 结果中的索引
            int newPointIndex = -1;
            for (int i = 0; i < concepts.size(); i++) {
                if (concepts.get(i).equals(dto.getName())) {
                    newPointIndex = i;
                    break;
                }
            }
            
            System.out.println("新知识点在 AI 结果中的索引: " + newPointIndex);
            
            // 7. 如果找到，解析并设置父节点关系
            if (newPointIndex >= 0 && newPointIndex < hierarchy.size()) {
                String parentDataStr = hierarchy.get(newPointIndex);
                System.out.println("AI 返回的父节点数据: " + parentDataStr);
                
                if (parentDataStr != null && !parentDataStr.trim().isEmpty()) {
                    // 解析父节点名称（逗号分隔）
                    String[] parentNames = parentDataStr.split(",");
                    List<Long> parentIds = new ArrayList<>();
                    
                    for (String parentName : parentNames) {
                        String trimmedName = parentName.trim();
                        if (!trimmedName.isEmpty()) {
                            KnowledgePoint parentPoint = knowledgePointRepository
                                    .findByNameAndCourse_CourseId(trimmedName, dto.getCourseId());
                            if (parentPoint != null && !parentPoint.getId().equals(point.getId())) {
                                parentIds.add(parentPoint.getId());
                                System.out.println("  找到父节点: " + trimmedName + " (ID: " + parentPoint.getId() + ")");
                            } else {
                                System.out.println("  警告：未找到父节点 '" + trimmedName + "' 或节点是自身");
                            }
                        }
                    }
                    
                    // 设置父节点 ID（格式：逗号分隔的 ID 字符串）
                    if (!parentIds.isEmpty()) {
                        String parentIdStr = parentIds.stream()
                                .map(String::valueOf)
                                .collect(Collectors.joining(","));
                        point.setParentId(parentIdStr);
                        pointRepository.save(point);
                        System.out.println("✅ AI 分析成功：知识点 '" + dto.getName() + "' 的父节点: " + parentIdStr);
                    } else {
                        System.out.println("⚠️ AI 未检测到有效的关联关系");
                    }
                } else {
                    System.out.println("⚠️ AI 返回的父节点数据为空");
                }
            } else {
                System.err.println("❌ 未在 AI 结果中找到新知识点 '" + dto.getName() + "'");
            }
            
            System.out.println("========== AI 关联分析结束 ==========");
        } catch (Exception e) {
            System.err.println("❌ AI 分析关联关系失败: " + e.getMessage());
            System.err.println("错误详情:");
            e.printStackTrace();
            System.err.println("提示：请检查 AI 服务是否运行在 http://127.0.0.1:5000");
            // 如果 AI 分析失败，继续使用无父节点的设置
        }
        
        return point.getId();
    }

    // 获取知识图谱
    @Transactional
    public KnowledgeGraphDTO getCourseKnowledgeGraph(Long courseId) {
        List<KnowledgePoint> points = pointRepository.findByCourseCourseId(courseId);
        List<KnowledgeGraphNodeDTO> nodes = points.stream()
                .map(this::convertToNodeDTO)
                .collect(Collectors.toList());

        List<KnowledgeGraphEdgeDTO> edges = points.stream()
                .filter(point -> point.getParentId() != null)
                .map(point -> new KnowledgeGraphEdgeDTO(
                        "knowledge_" + point.getParentId(),
                        "knowledge_" + point.getId(),
                        "subtopic"
                ))
                .collect(Collectors.toList());

        return new KnowledgeGraphDTO(nodes, edges);
    }

    // 知识点转节点DTO
    public KnowledgeGraphNodeDTO convertToNodeDTO(KnowledgePoint point) {
        KnowledgeGraphNodeDTO node = new KnowledgeGraphNodeDTO();
        node.setId("knowledge_" + point.getId());
        node.setTitle(point.getName());
        node.setDescription(point.getDescription());
        node.setCourseId(point.getCourse().getCourseId());
        node.setPositionX(point.getPositionX());
        node.setPositionY(point.getPositionY());
        node.setResources(getPointResources(point.getId()));
        return node;
    }

    // 获取知识点资源
    public List<ResourceDTO> getPointResources(Long pointId) {
        List<KnowledgePointResource> associations = resourceRepo.findAssociationsWithResourceByPointId(pointId);

        return associations.stream()
                .map(assoc -> {
                    ResourceDTO dto = new ResourceDTO();
                    dto.setId(assoc.getResource().getResourceId());
                    dto.setName(assoc.getResource().getName());
                    dto.setType(assoc.getResource().getType().name());
                    dto.setUrl(assoc.getResource().getUrl());
                    dto.setLinkedAt(assoc.getLinkedAt().toString());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    // 更新位置
    public void updatePosition(Long pointId, PositionUpdateDTO position) {
        pointRepository.findById(pointId).ifPresent(point -> {
            point.setPositionX(position.getPositionX());
            point.setPositionY(position.getPositionY());
            pointRepository.save(point);
        });
    }

    // 删除知识点
    public void deleteKnowledgePoint(Long pointId) {
        // 递归删除子节点
        List<KnowledgePoint> knowledgePoints = pointRepository.findByParentId(pointId);
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            knowledgePoint.setParentId(null);
            knowledgePointRepository.save(knowledgePoint);
            System.out.println('B');
        }
        System.out.println('A');
        // 删除关联资源
        resourceRepo.deleteByKnowledgePointId(pointId);

        // 删除节点本身
        pointRepository.deleteById(pointId);
    }

    private void deleteKnowledgePointAll(Long courseId) {
        List<Question> questions = questionRepository.findByCourseCourseId(courseId);
        for (Question question : questions) {
            question.setKnowledgePoint(null);
            questionRepository.save(question);
        }
        resourceRepo.deleteAllByCourseId(courseId);
        pointRepository.deleteAllByCourseId(courseId);
    }

    // AI生成知识图谱
    public KnowledgeGraphDTO generateByAI(Long courseId, List<Long> resourceIds) {
        deleteKnowledgePointAll(courseId);
        pointRepository.deleteAllByCourseId(courseId);
        System.out.println("获取知识图谱：");
        KnowldegePointGet knowledgePointGet = knowledgePointService.saveKnowledgePointaAI(courseId, resourceIds);

        List<String> urls = knowledgePointGet.getSources();
        List<String> concepts = knowledgePointGet.getConcepts();
        for (int i = 0; i < concepts.size(); i++) {
            try {
                // 1. 验证知识点存在
                KnowledgePoint knowledgePoint = knowledgePointRepository.findByNameAndCourse_CourseId(concepts.get(i), courseId);
                if (knowledgePoint == null) {
                    System.err.println("知识点不存在: " + concepts.get(i));
                    continue;
                }
                System.out.println("知识点ID: " + knowledgePoint.getId());

                // 2. 验证资源存在
                String url = class_ResourceService.convertLocalPathToUrl(urls.get(i));
                Optional<ClassResource> resourceOpt = classResourceRepository.findByUrl(url);
                if (!resourceOpt.isPresent()) {
                    System.err.println("资源不存在: " + url);
                    continue;
                }
                ClassResource classResource = resourceOpt.get();
                System.out.println("资源ID: " + classResource.getResourceId());

                // 3. 创建并保存关联
                KnowledgePointResource kpr = new KnowledgePointResource();
                kpr.setKnowledgePoint(knowledgePoint);
                kpr.setResource(classResource);
                kpr.setLinkedAt(new Date());
                kpr.setKnowledgePoint(knowledgePoint);
                kpr.setResource(classResource);

                // 4. 保存并立即刷新
                knowledgePointResourceRepository.save(kpr);

            } catch (Exception e) {
                System.err.println("保存过程中出错: ");
                e.printStackTrace();
            }
        }
        System.out.println("AAAAAAAAAAAAAAAAAAAA");

        List<KnowledgePoint> points = pointRepository.findByCourseCourseId(courseId);
        List<KnowledgeGraphNodeDTO> nodes = points.stream()
                .map(this::convertToNodeDTO)
                .collect(Collectors.toList());

        List<KnowledgeGraphEdgeDTO> edges = points.stream()
                .filter(point -> point.getParentId() != null)
                .map(point -> new KnowledgeGraphEdgeDTO(
                        "knowledge_" + point.getParentId(),
                        "knowledge_" + point.getId(),
                        "subtopic"
                ))
                .collect(Collectors.toList());

        return new KnowledgeGraphDTO(nodes, edges);
    }

    // 添加资源关联
    public void addResourceAssociation(Long pointId, Long resourceId, String linkedAt) {
        // 将字符串时间转换为Date类型
        Date linkedAtDate = Date.from(Instant.parse(linkedAt));

        // 创建关联
        KnowledgePointResource association = new KnowledgePointResource();
        KnowledgePoint knowledgePoint = pointRepository.findById(pointId).get();
        association.setKnowledgePoint(knowledgePoint);
        ClassResource classResource = classResourceRepository.findById(resourceId.intValue()).orElse(null);
        association.setResource(classResource);
        association.setLinkedAt(linkedAtDate);

        // 保存关联
        resourceRepo.save(association);
    }

    // 移除资源关联
    public void removeResourceAssociation(Long pointId, Long resourceId) {
        resourceRepo.deleteByKnowledgePointIdAndResourceResourceId(pointId, resourceId);
    }

    /**
     * 构建层级结构字典（用于调用 Python API）
     * 返回格式: {"子概念": "父概念1,父概念2"}
     * 注意：此方法为 updateByAI 功能保留，当前未使用
     */
    @SuppressWarnings("unused")
    private Map<String, String> buildHierarchyMap(Long courseId) {
        // 1. 查询所有知识点
        List<KnowledgePoint> allPoints = knowledgePointRepository.findByCourse_CourseId(courseId);

        // 2. 构建 ID -> Name 的映射（用于快速查找）
        Map<Long, String> idToNameMap = new HashMap<>();
        for (KnowledgePoint kp : allPoints) {
            idToNameMap.put(kp.getId(), kp.getName());
        }

        // 3. 构建层级字典
        Map<String, String> hierarchy = new HashMap<>();

        for (KnowledgePoint kp : allPoints) {
            // 如果有父节点，建立映射关系
            if (kp.getParentId() != null && !kp.getParentId().trim().isEmpty()) {
                // 解析父节点 ID 字符串 "1,2,3"
                String[] parentIdArray = kp.getParentId().split(",");
                List<String> parentNames = new ArrayList<>();

                for (String parentIdStr : parentIdArray) {
                    try {
                        Long parentId = Long.valueOf(parentIdStr.trim());
                        String parentName = idToNameMap.get(parentId);

                        if (parentName != null) {
                            parentNames.add(parentName);
                        } else {
                            System.out.println("警告：找不到父节点 ID: " + parentId);
                        }
                    } catch (NumberFormatException e) {
                        System.err.println("警告：无效的父节点 ID 格式: " + parentIdStr);
                    }
                }

                // 将父节点名称用逗号拼接
                if (!parentNames.isEmpty()) {
                    String parentNamesStr = String.join(",", parentNames);
                    hierarchy.put(kp.getName(), parentNamesStr);
                }
            }
        }

        System.out.println("构建的层级关系: " + hierarchy.toString());
        return hierarchy;
    }

    // 在 Service 或 Repository 中
    // 注意：此方法为 updateByAI 功能保留，当前未使用
    @SuppressWarnings("unused")
    private List<String> getConceptNamesByCourseId(Long courseId) {
        List<KnowledgePoint> knowledgePoints = knowledgePointRepository.findByCourse_CourseId(courseId);

        // 使用 Stream 提取 name 字段
        List<String> concepts = knowledgePoints.stream()
                .map(KnowledgePoint::getName)
                .collect(Collectors.toList());

        return concepts;
    }

    // 更新知识图谱（基于AI）- 可选启用
    // public KnowledgeGraphDTO updateByAI(Long courseId) {
    //     // 先删除数据库里某个课程的所有知识点，之后再往里面写
    //     pointRepository.deleteAllByCourseId(courseId);
    //     Map<String,String> hierarchy = buildHierarchyMap(courseId);
    //     List<String> now_concepts = getConceptNamesByCourseId(courseId);
    //     KnowldegePointGet knowledgePointGet = knowledgePointService.updateKnowledgePoint(courseId, hierarchy, now_concepts);
    //     // ... 后续处理
    // }
}
