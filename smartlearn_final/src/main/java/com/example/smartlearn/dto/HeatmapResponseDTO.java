package com.example.smartlearn.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 【接口 1】视频热力图返回对象
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HeatmapResponseDTO {
    private Long courseId;
    private List<VideoHeatmapDTO> videos;

    @Data
    @AllArgsConstructor
    public static class VideoHeatmapDTO {
        private Long videoId;
        private String videoName;
        private List<HeatmapPointDTO> heatmap;
    }

    @Data
    @AllArgsConstructor
    public static class HeatmapPointDTO {
        private String timeSegment; // 例如 "00:00-00:05"
        private Long viewCount;     // 观看次数
    }
}