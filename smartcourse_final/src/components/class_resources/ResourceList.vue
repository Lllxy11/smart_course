<template>
  <div class="resource-list">
    <!-- 加载 skeleton -->
    <el-skeleton v-if="loading" :rows="5" animated />

    <!-- 空状态 -->
    <el-empty v-else-if="resources.length === 0" description="暂无资源" />

    <!-- 表格 -->
    <el-table v-else :data="resources" style="width: 100%">

      <!-- 资源名称（带图标 + 配色） -->
      <el-table-column prop="name" label="名称" min-width="200">
        <template #default="{ row }">
          <div class="resource-name">
            <el-icon v-if="row.type === 'pdf'" color="#F56C6C"><Document /></el-icon>
            <el-icon v-else-if="row.type === 'ppt'" color="#E6A23C"><Histogram /></el-icon>
            <el-icon v-else-if="row.type === 'video'" color="#409EFF"><VideoPlay /></el-icon>
            <el-icon v-else><Folder /></el-icon>

            <span class="name-text">{{ row.name }}</span>
          </div>
        </template>
      </el-table-column>

      <!-- 知识点（最多展示3个） -->
      <el-table-column label="关联知识点" min-width="200">
        <template #default="{ row }">
          <div class="kp-display">
            <template v-if="row.knowledgePoints?.length">
              <el-tag
                v-for="kp in row.knowledgePoints.slice(0, 3)"
                :key="kp.id"
                class="kp-tag"
                size="small"
                type="info"
              >
                {{ kp.name }}
              </el-tag>

              <el-tag
                v-if="row.knowledgePoints.length > 3"
                type="warning"
                size="small"
                class="kp-tag"
              >
                +{{ row.knowledgePoints.length - 3 }}
              </el-tag>
            </template>

            <el-tag v-else size="small" type="info">无关联</el-tag>
          </div>
        </template>
      </el-table-column>

      <!-- 类型 -->
      <el-table-column label="类型" width="120">
        <template #default="{ row }">
          <el-tag :type="getTagType(row.type)" size="small">
            {{ getTypeText(row.type) }}
          </el-tag>
        </template>
      </el-table-column>

      <!-- 描述 -->
      <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.description || "无描述" }}
        </template>
      </el-table-column>

      <!-- 上传时间 -->
      <el-table-column prop="createdAt" label="上传时间" width="150" sortable>
        <template #default="{ row }">
          {{ formatDate(row.createdAt) }}
        </template>
      </el-table-column>

      <!-- 图谱参与状态 -->
      <el-table-column label="知识图谱" width="110" align="center">
        <template #default="{ row }">
          <el-button
            :type="row.is_new === 1 ? 'primary' : 'info'"
            size="small"
            @click="toggleGraph(row)"
          >
           {{ row.is_new === 1 ? "已参与" : "未参与" }}
          </el-button>
        </template>
      </el-table-column>

      <!-- 操作 -->
      <el-table-column label="操作" width="280" fixed="right" align="center">
        <template #default="{ row }">
          <div class="resource-actions">

            <!-- 关联知识点 -->
            <el-tooltip content="关联知识点" placement="top">
              <el-button
                circle
                size="small"
                type="success"
                @click="openBindDialog(row)"
              >
                <el-icon><Collection /></el-icon>
              </el-button>
            </el-tooltip>

            <!-- 下载 -->
            <el-tooltip content="下载" placement="top">
              <el-button
                circle
                size="small"
                type="primary"
                @click="$emit('download', row)"
              >
                <el-icon><Download /></el-icon>
              </el-button>
            </el-tooltip>

            <!-- 编辑 -->
            <el-tooltip content="编辑" placement="top">
              <el-button
                circle
                size="small"
                type="warning"
                @click="$emit('edit', row)"
              >
                <el-icon><Edit /></el-icon>
              </el-button>
            </el-tooltip>

            <!-- 更新文件 -->
            <el-tooltip content="更新文件" placement="top">
              <el-button
                circle
                size="small"
                type="info"
                @click="$emit('update-file', row)"
              >
                <el-icon><Refresh /></el-icon>
              </el-button>
            </el-tooltip>

            <!-- 删除 -->
            <el-tooltip content="删除" placement="top">
              <el-button
                circle
                size="small"
                type="danger"
                @click="$emit('delete', row.resourceId)"
              >
                <el-icon><Delete /></el-icon>
              </el-button>
            </el-tooltip>

          </div>
        </template>
      </el-table-column>

    </el-table>

    <!-- ✨ 知识点关联弹窗（完全接入） -->
    <KnowledgePointBindDialog
      v-model="kpDialogVisible"
      :resource-id="currentResource?.resourceId ?? 0"
      :course-id="courseId"
      :resource-name="currentResource?.name"
      @updated="refreshList"
    />
  </div>
</template>

<script setup lang="ts">
import { ref } from "vue";
import {
  Document, Histogram, VideoPlay, Folder,
  Download, Edit, Delete, Refresh, Collection
} from "@element-plus/icons-vue";
import type { Resource, ResourceType } from "@/types/resource";

import { updateIsNewFlag } from "../../services/resourceBind";
import { ElNotification } from "element-plus";
import KnowledgePointBindDialog from "@/components/class_resources/KnowledgePointBindDialog.vue";

const props = defineProps<{
  resources: Resource[];
  loading: boolean;
  courseId: number;
}>();
// console.log(props)
const emit = defineEmits(["edit", "delete", "download", "update-file", "refresh"]);

const kpDialogVisible = ref(false);
const currentResource = ref<Resource | null>(null);

// 打开绑定弹窗
const openBindDialog = (row: Resource) => {
  currentResource.value = row;
  kpDialogVisible.value = true;
};

// 刷新资源列表
const refreshList = () => {
  setTimeout(() => emit("refresh"), 50);
};


// --- 工具函数 ---
const getTypeText = (t: ResourceType) =>
  ({ pdf: "PDF文档", ppt: "PPT演示稿", video: "视频文件", doc: "Word文档" }[t] || "其他");

const getTagType = (t: ResourceType) =>
  ({ pdf: "danger", ppt: "warning", video: "primary", doc: "success" }[t] || "info");

const formatDate = (d: string) => {
  const date = new Date(d);
  return `${date.getFullYear()}-${String(date.getMonth()+1).padStart(2,'0')}-${String(date.getDate()).padStart(2,'0')}`;
};

// --- 切换 is_new 状态 ---
const toggleGraph = async (row: Resource & { is_new: number }) => {
  // 点击后取反，并且最终转成整数 1 或 0
  const newIsNew = row.is_new === 1 ? 0 : 1;

  try {
    // 后端接收 boolean，所以 newIsNew===1 才是 true
    await updateIsNewFlag(row.resourceId, newIsNew === 1);

    // 前端同步
    row.is_new = newIsNew;

    ElNotification.success("图谱参与状态已更新");
  } catch (err) {
    ElNotification.error("修改失败");
  }
};
</script>

<style scoped>
.resource-actions {
  display: flex;
  gap: 6px;
  justify-content: center;
}

.kp-display {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.resource-name {
  display: flex;
  align-items: center;
  gap: 6px;
}

.kp-tag {
  margin-top: 2px;
  margin-right: 4px;
}

.name-text {
  font-weight: 500;
  color: #2c3e50;
}

.el-tag--warning {
  background-color: #fdf6ec !important;
}
</style>
