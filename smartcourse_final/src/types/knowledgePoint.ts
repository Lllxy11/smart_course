// 该文件用于试卷与题库功能--曹雨荷

// 知识点响应结构
export interface KnowledgePointResponse {
  id: number
  name: string
  description: string
  questionCount?: number // ✅ 新增：题目数量（可选，用于显示）
}

// 知识点响应结构（支持 AI 推荐 + 手动绑定）
export interface KnowledgePoint {
  /** 推荐记录ID（AI推荐表主键，只用于 updateRecommendationStatus） */
  recId?: number;

  /** 真实知识点ID（knowledge_points.id）⭐绑定时使用 */
  kpId: number;

  /** 名称 */
  name: string;

  /** 可选描述 */
  description?: string;

  /** AI 推荐置信度 */
  score?: number;

  /** 题目数量（可选，用于显示） */
  questionCount?: number;
}