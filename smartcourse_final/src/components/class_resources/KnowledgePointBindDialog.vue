<template>
  <el-dialog
    v-model="visible"
    width="650px"
    :title="`关联知识点 - ${resourceName || ''}`"
  >
    <!-- 顶部两个按钮 -->
    <div class="mode-buttons">
      <el-button
        type="primary"
        :plain="mode !== 'ai'"
        @click="switchMode('ai')"
      >智能推荐知识点</el-button>

      <el-button
        type="success"
        :plain="mode !== 'manual'"
        @click="switchMode('manual')"
      >手动关联知识点</el-button>
    </div>

    <!-- AI 推荐 -->
    <div v-if="mode === 'ai'" class="panel">
      <el-table
        :data="aiList"
        ref="aiTableRef"
        height="320"
        @selection-change="handleAISelection"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="name" label="知识点" min-width="200" />
        <el-table-column label="置信度" width="120">
          <template #default="{ row }">
            <span :style="{ color: getScoreColor(row.score) }">
              {{ formatScore(row.score) }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 手动关联 -->
    <div v-if="mode === 'manual'" class="panel">
      <el-input
        v-model="keyword"
        clearable
        placeholder="搜索知识点"
        style="margin-bottom: 10px"
      />

      <el-table
        :data="filteredManualList"
        ref="manualTableRef"
        height="320"
        row-key="kpId"
      >
        <!-- ⭐ 自定义勾选列 -->
        <el-table-column label="选择" width="70">
          <template #default="{ row }">
            <el-checkbox
              :model-value="isChecked(row)"
              @change="toggleCheck(row)"
            />
          </template>
        </el-table-column>

        <el-table-column prop="name" label="知识点" />
      </el-table>
    </div>

    <template #footer>
      <el-button @click="close">取消</el-button>
      <el-button type="primary" @click="confirm">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick } from "vue";
import {
  getRecommendations,
  getCourseKnowledgePoints,
  getLinkedKnowledgePoints,
  updateRecommendationStatus,
  updateResourceKnowledgePoints,
} from "@/services/resourceBind";
import { triggerAIAnalyze } from "@/services/resourceAI";
import { ElNotification } from "element-plus";
import type { KnowledgePoint } from "@/types/knowledgePoint";
import { useRoute } from 'vue-router'

const route = useRoute()
// ---------------- props ----------------
const props = defineProps({
  modelValue: { type: Boolean, required: true },
  resourceId: { type: Number, required: true },
  courseId: { type: Number, required: true },
  resourceName: { type: String, default: "" }
});
const courseId = computed(() => {
  const id = Number(route.params.courseId)
  console.log('TeacherCourseDetailView - 课程ID:', id, '路由参数:', route.params)
  return id
})
const emit = defineEmits(["update:modelValue", "updated"]);

// 弹窗控制
const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit("update:modelValue", v)
});

// 模式：ai / manual
const mode = ref<"ai" | "manual">("manual");

function formatScore(score?: number) {
  if (score == null) return "-";
  return (score * 100).toFixed(0) + "%";
}

function getScoreColor(score?: number) {
  if (score == null) return "#95a5a6";
  if (score >= 0.85) return "#2ecc71";
  if (score >= 0.75) return "#e67e22";
  if (score >= 0.6) return "#b39b5f";
  return "#95a5a6";
}

// ---------------- 数据结构 ----------------
const aiList = ref<KnowledgePoint[]>([]);
const aiSelected = ref<KnowledgePoint[]>([]);
const aiTableRef = ref();

const manualList = ref<KnowledgePoint[]>([]);
const manualSelected = ref<KnowledgePoint[]>([]);
const manualTableRef = ref();

const keyword = ref("");

// 过滤列表
const filteredManualList = computed(() =>
  keyword.value
    ? manualList.value.filter((k) => k.name.includes(keyword.value))
    : manualList.value
);

// 判断是否选中（UI 显示）
const isChecked = (row: KnowledgePoint) => {
  return manualSelected.value.some((s) => s.kpId === row.kpId);
};

// 用户点击 checkbox（完整逻辑）
const toggleCheck = (row: KnowledgePoint) => {
  const exists = isChecked(row);
  if (exists) {
    // 取消勾选
    manualSelected.value = manualSelected.value.filter(
      (s) => s.kpId !== row.kpId
    );
  } else {
    // 新增勾选
    manualSelected.value.push(row);
  }
};

// ---------------- 模式切换 ----------------
const switchMode = async (m: "ai" | "manual") => {
  mode.value = m;

  if (m === "ai") {
    await loadAIRecommend();
  }
};

// ---------------- 打开弹窗时加载数据 ----------------
watch(
  () => props.modelValue,
  async (v) => {
    if (!v) return;

    mode.value = "manual";

    const rawList = await getCourseKnowledgePoints(props.courseId);
    const linkedIds = await getLinkedKnowledgePoints(props.resourceId);

    // 排序：已关联放前
    manualList.value = rawList
      .map((i: any) => ({
        kpId: i.id,
        name: i.name,
        description: i.description
      }))
      .sort((a: KnowledgePoint, b: KnowledgePoint) => {
  const aSel = linkedIds.includes(a.kpId) ? 1 : 0;
  const bSel = linkedIds.includes(b.kpId) ? 1 : 0;
  return bSel - aSel;
});


    manualSelected.value = manualList.value.filter((kp) =>
      linkedIds.includes(kp.kpId)
    );
  }
);

// ---------------- AI 推荐加载 ----------------
async function loadAIRecommend() {
  try {
    await triggerAIAnalyze(props.resourceId);
    const resp = await getRecommendations(props.resourceId,courseId.value);
    const rec = resp.data ?? [];

    aiList.value = rec
      .map((item: any) => ({
        recId: item.id,
        kpId: item.kpId,
        name: item.name,
        score: item.score
      }))
      .sort((a: any, b: any) => (b.score ?? 0) - (a.score ?? 0));

    // ⭐ JS 层的选中
    aiSelected.value = aiList.value.filter(k => (k.score ?? 0) >= 0.75);

    // ⭐ UI 层的选中（必须加）
    nextTick(() => {
      if (!aiTableRef.value) return;

      aiTableRef.value.clearSelection();

      aiSelected.value.forEach(kp => {
        const row = aiList.value.find(r => r.kpId === kp.kpId);
        if (row) {
          aiTableRef.value.toggleRowSelection(row, true);
        }
      });
    });

  } catch (e) {
    aiList.value = [];
    aiSelected.value = [];
  }
}


const handleAISelection = (rows: KnowledgePoint[]) => {
  aiSelected.value = rows;
};

// ---------------- 提交 ----------------
async function confirm() {
  let selectedIds: number[];

  if (mode.value === "ai") {
    selectedIds = aiSelected.value.map((k) => k.kpId);
    aiList.value.forEach((r) => {
      if (!r.recId) return;
      updateRecommendationStatus(
        r.recId,
        selectedIds.includes(r.kpId) ? "ACCEPTED" : "REJECTED"
      );
    });
  } else {
    selectedIds = manualSelected.value.map((k) => k.kpId);
  }

  await updateResourceKnowledgePoints(props.resourceId, selectedIds);
  
  ElNotification.success("知识点关联更新成功");
  emit("updated");
  close();
}

function close() {
  visible.value = false;
}
</script>

<style scoped>
.mode-buttons {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.panel {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 10px;
  background: #fafafa;
}
</style>