package com.example.smartlearn.repository;

import com.example.smartlearn.model.VideoResourceAnalytics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 奶奶专用的增量 Repository
 * 专门用于行为分析服务，不影响旧的业务代码
 */
@Repository("aanalysisVideoRepository") // 给它起个别名，防止冲突
public interface AnalysisVideoRepository extends JpaRepository<VideoResourceAnalytics, Long> {

    /**
     * 新增功能：查询某门课程下所有的视频分析记录
     * 关联路径：VideoResourceAnalytics -> ClassResource(resource) -> courseId
     */
    @Query("SELECT va FROM VideoResourceAnalytics va WHERE va.resource.courseId = :courseId")
    List<VideoResourceAnalytics> findAllByCourseId(@Param("courseId") Long courseId);
}