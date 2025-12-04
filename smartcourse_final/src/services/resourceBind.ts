import type { isNamedExportBindings } from "typescript";
import { http } from "./http";

// ---------------------- 基础知识点绑定 ------------------------

/** 获取某资源已关联知识点 ID 列表 */
export function getLinkedKnowledgePoints(resourceId: number) {
  return http<number[]>(`/api/resource-bind/${resourceId}/knowledge-points`);
}

/** 获取课程下全部知识点 */
export function getCourseKnowledgePoints(courseId: number) {
  return http(`/api/resource-bind/course/${courseId}/knowledge-points`);
}

/** 搜索知识点 */
export function searchKnowledgePoints(courseId: number, keyword: string) {
  return http(`/api/resource-bind/course/${courseId}/knowledge-points/search?keyword=${encodeURIComponent(keyword)}`);
}

/** 更新资源绑定知识点 */
export function updateResourceKnowledgePoints(resourceId: number, kpIds: number[]) {
  return http(`/api/resource-bind/update/${resourceId}/knowledge-points`, {
    method: "POST",
    body: JSON.stringify(kpIds)
  });
}

/** 设置 is_new 标记 */
export function updateIsNewFlag(resourceId: number, value: boolean) {
  return fetch(`/api/resource-bind/${resourceId}/is-new?value=${value}`, {
    method: "PUT"
  }).then(res => {
    if (!res.ok) throw new Error("更新失败");
    return res.text();
  });
}


// ---------------------- AI 推荐模块 ------------------------

/** 获取推荐知识点 */
export function getRecommendations(resourceId: number,courseId:number) {
  return http(`/api/resource-bind/${resourceId}/recommendations/${courseId}`);
}

/** 更新推荐状态（ACCEPTED / REJECTED） */
export function updateRecommendationStatus(recId: number, status: string) {
  return http(`/api/resource-bind/recommendations/${recId}/status?status=${status}`, {
    method: "PUT"
  });
}

/** 清空推荐项 */
export function clearRecommendations(resourceId: number) {
  return http(`/api/resource-bind/${resourceId}/recommendations`, {
    method: "DELETE"
  });
}
