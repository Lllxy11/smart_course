import { http } from "./http";

/**
 * 触发 AI 分析（Mock）
 * POST /api/resource-ai/{resourceId}/analyze
 */
export function triggerAIAnalyze(resourceId: number) {
  return http(`/api/resource-ai/${resourceId}/analyze`, {
    method: "POST"
  });
}
