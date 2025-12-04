<template>
  <div class="video-analysis-panel">
    <div class="analysis-header">
      <div class="video-info">
        <h3>{{ videoResource?.name }}</h3>
        <p class="video-meta">
          <span>资源ID: {{ videoResource?.resourceId }}</span>
          <span>课程ID: {{ courseId }}</span>
        </p>
      </div>
    </div>

    <div class="analysis-content">
      <!-- 视频播放器区域 -->
      <!-- <el-card class="player-section" shadow="hover">
        <template #header>
          <span>视频预览</span>
        </template>
        <div class="video-player">
          <div class="player-placeholder">
            <el-icon size="48"><VideoPlay /></el-icon>
            <p>视频播放器 - {{ videoResource?.name }}</p>
          </div>
        </div>
      </el-card> -->

      <!-- 热力图分析 -->
      <VideoHeatmapChart
        :courseId="courseId"
        :videoId="videoResource?.resourceId"
        :key="videoResource?.resourceId"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { VideoPlay } from '@element-plus/icons-vue'
import VideoHeatmapChart from '@/components/video/VideoHeatmapChart.vue'
import type { Resource } from '@/types/resource'

interface Props {
  courseId: number
  videoResource: Resource | null
}

defineProps<Props>()

const emit = defineEmits(['back'])
</script>

<style scoped>
.video-analysis-panel {
  padding: 0;
}

.analysis-header {
  background: #f8f9fa;
  padding: 16px 20px;
  border-radius: 8px;
  margin-bottom: 20px;
}

.video-info h3 {
  margin: 0 0 8px 0;
  color: #303133;
  font-size: 18px;
}

.video-meta {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.video-meta span {
  margin-right: 16px;
}

.analysis-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.player-section {
  width: 100%;
}

.video-player {
  width: 100%;
  height: 300px;
  background: #000;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.player-placeholder {
  text-align: center;
}

.player-placeholder p {
  margin-top: 12px;
  color: #ccc;
}
</style>