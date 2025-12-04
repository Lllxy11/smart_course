package com.example.smartlearn.repository;

import com.example.smartlearn.model.KnowledgePoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 该Repository接口用于知识点数据访问功能。
 * 提供知识点的基本CRUD操作。
 */
@Repository
public interface KnowledgePointRepository extends JpaRepository<KnowledgePoint, Long> {
    List<KnowledgePoint> findByCourseCourseId(Long courseId);
    
    // 查找 parent_id 字符串中包含指定ID的知识点（支持多父节点格式："1,2,3"）
    // 将 Long 类型的 parentId 转换为 String 进行匹配
    // 使用原生SQL查询，因为JPQL不支持类型转换函数
    @Query(value = "SELECT * FROM knowledge_points WHERE parent_id LIKE CONCAT('%', CAST(:parentId AS CHAR), '%')", nativeQuery = true)
    List<KnowledgePoint> findByParentId(@Param("parentId") Long parentId);
    @Query("delete from KnowledgePoint k where k.course.courseId = :courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);


    // 按知识点ID和资源ID删除关联
    @Modifying
    @Transactional
    @Query("DELETE FROM KnowledgePoint k WHERE k.course.courseId = :courseId")
    void deleteAllByCourseId(@Param("courseId") Long courseId);
    List<KnowledgePoint> findByCourse_CourseId(Long courseId);
    List<KnowledgePoint> findByCourse_CourseIdAndNameContaining(Long courseId, String name);


    boolean existsByNameAndCourse_CourseId(String name, Long courseId);
    KnowledgePoint findByNameAndCourse_CourseId(String name, Long courseId);

    /**
     * 统计指定课程的知识点数量
     */
    @Query("SELECT COUNT(kp) FROM KnowledgePoint kp WHERE kp.course.courseId = :courseId")
    int countByCourseId(@Param("courseId") Long courseId);

    /**
     * 批量统计多个课程的知识点数量
     * 返回 List<Object[]>，其中 Object[0] 是 courseId，Object[1] 是 count
     */
    @Query("SELECT kp.course.courseId, COUNT(kp) FROM KnowledgePoint kp WHERE kp.course.courseId IN :courseIds GROUP BY kp.course.courseId")
    List<Object[]> countByCourseIdsRaw(@Param("courseIds") List<Long> courseIds);

    /**
     * 批量统计多个课程的知识点数量，返回 Map
     * 注意：JPA 不能直接返回 Map，所以需要默认方法进行转换
     */
    default Map<Long, Integer> countByCourseIds(List<Long> courseIds) {
        return countByCourseIdsRaw(courseIds).stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> ((Number) row[1]).intValue()
                ));
    }
} 