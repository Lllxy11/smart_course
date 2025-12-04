<template>
  <el-dialog
    v-model="dialogVisible"
    title="选择资源生成知识图谱"
    width="600px"
    :close-on-click-modal="false"
  >
    <div v-loading="loading">
      <el-alert
        v-if="resources.length === 0"
        title="暂无可用资源"
        type="info"
        :closable="false"
        style="margin-bottom: 16px"
      />
      
      <el-checkbox-group v-model="selectedIds" v-if="resources.length > 0">
        <div class="resource-list">
          <el-checkbox
            v-for="resource in resources"
            :key="resource.resourceId"
            :label="resource.resourceId"
            class="resource-item"
          >
            <div class="resource-info">
              <span class="resource-name">{{ resource.name }}</span>
              <el-tag size="small" :type="getResourceTypeTag(resource.type)">
                {{ resource.type }}
              </el-tag>
            </div>
          </el-checkbox>
        </div>
      </el-checkbox-group>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" @click="handleConfirm" :disabled="selectedIds.length === 0">
          确定生成（已选 {{ selectedIds.length }} 个）
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import type { ResourceDTO } from '@/stores/knowledgeGraphStore';
import  type{ClassResource}  from '@/types/class_resource';
interface Props {
  visible: boolean;
  resources: ClassResource[];
  loading?: boolean;
}

interface Emits {
  (e: 'update:visible', value: boolean): void;
  (e: 'confirm', resourceIds: number[]): void;
}

const props = withDefaults(defineProps<Props>(), {
  loading: false
});

// ⚠️ 重点：确保 emit 定义正确
const emit = defineEmits<{
  'update:visible': [value: boolean]
  'confirm': [resourceIds: number[]]
}>()
const dialogVisible = ref(false);
const selectedIds = ref<number[]>([]);

// 监听外部visible变化
watch(() => props.visible, (val) => {
  dialogVisible.value = val;
  if (val) {
    // 对话框打开时重置选择
    selectedIds.value = [];
  }
});

// 监听内部dialogVisible变化
watch(dialogVisible, (val) => {
  emit('update:visible', val);
});

const handleCancel = () => {
  dialogVisible.value = false;
  selectedIds.value = [];
};
const handleConfirm = () => {
  console.log('========== 子组件 handleConfirm 开始 ==========')
  console.log('子组件: selectedIds =', selectedIds.value)
  
  if (selectedIds.value.length === 0) {
    console.log('子组件: 没有选中资源')
    return
  }
  
  console.log('子组件: 触发 confirm 事件，参数 =', selectedIds.value)
  
  // 触发事件
  emit('confirm', selectedIds.value)
  
  console.log('子组件: emit 执行完成')
  
  // 关闭对话框
  dialogVisible.value = false
}
const getResourceTypeTag = (type: string) => {
  const typeMap: Record<string, string> = {
    'VIDEO': 'success',
    'DOCUMENT': 'primary',
    'IMAGE': 'warning',
    'AUDIO': 'info',
  };
  return typeMap[type] || '';
};
</script>

<style scoped>
.resource-list {
  max-height: 400px;
  overflow-y: auto;
}

.resource-item {
  display: block;
  width: 100%;
  padding: 12px;
  margin-bottom: 8px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  transition: all 0.3s;
}

.resource-item:hover {
  background-color: #f5f7fa;
  border-color: #409eff;
}

.resource-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  margin-left: 8px;
}

.resource-name {
  flex: 1;
  font-size: 14px;
  color: #303133;
}
</style>