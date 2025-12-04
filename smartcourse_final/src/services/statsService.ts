// src/services/statsService.ts
import { useApiStore } from '@/stores/api';

interface CourseStats {
  pointCount: number;
  resourceCount: number;
}

interface BatchCourseStats {
  [courseId: number]: CourseStats;
}

const StatsService = {
  // 获取单个课程的统计信息
  async getCourseStats(teacherId: number, courseId: number): Promise<CourseStats> {
    const apiStore = useApiStore();
    try {
      const response = await apiStore.get(`/teachers/${teacherId}/new-knowledge-graph/course/${courseId}`);
      return response.data;
    } catch (error) {
      console.error(`获取课程 ${courseId} 统计失败:`, error);
      return { pointCount: 0, resourceCount: 0 };
    }
  },

  // 批量获取课程统计信息
  async getBatchCourseStats(teacherId: number, courseIds: number[]): Promise<BatchCourseStats> {
    const apiStore = useApiStore();
    const batchStats: BatchCourseStats = {};
    
    // 由于新API是单个课程获取，改为并发请求所有课程
    try {
      const promises = courseIds.map(courseId => 
        StatsService.getCourseStats(teacherId, courseId)
          .then(stats => ({ courseId, stats }))
          .catch(error => {
            console.error(`获取课程 ${courseId} 统计失败:`, error);
            return { courseId, stats: { pointCount: 0, resourceCount: 0 } };
          })
      );
      
      const results = await Promise.all(promises);
      results.forEach(({ courseId, stats }) => {
        batchStats[courseId] = stats;
      });
      
      return batchStats;
    } catch (error) {
      console.error('批量获取统计失败:', error);
      throw new Error('批量接口请求失败，回退到逐个获取');
    }
  }
};

export default StatsService;