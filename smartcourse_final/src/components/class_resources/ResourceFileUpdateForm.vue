<template>
  <div class="file-update-form">
    <!-- 简洁的信息提示区 -->
    <div class="info-section">
      <div class="info-item">
        <span class="info-label">当前类型：</span>
        <span class="type-value">{{ resource.type.toUpperCase() }}</span>
      </div>
      <div class="info-item">
        <span class="info-label">更换规则：</span>
        <span class="info-text">请选择相同类型的新文件</span>
      </div>
    </div>

    <el-form label-position="top">
      <el-form-item label="选择新文件">
        <el-upload
          class="upload-demo"
          drag
          :limit="1"
          :auto-upload="false"
          :on-change="handleFileChange"
        >
          <el-icon class="el-icon--upload"><upload-filled /></el-icon>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">支持 PDF, PPT, Word, MP4 格式文件，大小不超过100MB</div>
          </template>
        </el-upload>
      </el-form-item>

      <el-form-item>
        <div class="form-actions">
          <el-button type="primary" @click="submitForm" :disabled="!file"> 更新文件 </el-button>
          <el-button @click="$emit('cancel')">取消</el-button>
        </div>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { UploadFilled } from '@element-plus/icons-vue'
import type { Resource } from '@/types/resource'

const props = defineProps({
  resource: {
    type: Object as () => Resource,
    required: true,
  },
})

const emit = defineEmits(['submit', 'cancel'])

const file = ref<File | null>(null)

const handleFileChange = (uploadedFile: any) => {
  file.value = uploadedFile.raw
}

const submitForm = () => {
  if (file.value) {
    emit('submit', file.value)
  }
}
</script>

<style scoped>
.file-update-form {
  max-width: 600px;
  margin: 0 auto;
  padding: 20px;
}

/* 信息区域 */
.info-section {
  margin-bottom: 20px;
  padding: 16px 18px;
  background: #f8fafc;
  border-radius: 10px;
  border-left: 4px solid #409eff;
}

.info-item {
  display: flex;
  margin-bottom: 6px;
  font-size: 14px;
}
.info-item:last-child {
  margin-bottom: 0;
}

.info-label {
  color: #606266;
  min-width: 70px;
}

.type-value {
  font-weight: 600;
  color: #1a73e8;
}

.info-text {
  color: #5a7da0;
}

/* --- 上传区域美化 --- */
/* 让上传区与上面的 info 区域宽度一致 */
.upload-demo {
  width: 100%;
}

/* 美化上传框的主体 */
:deep(.el-upload-dragger) {
  width: 100% !important;
  border: 2px dashed #d3d7de !important;
  background: #fbfdff;
  border-radius: 10px !important;
  padding: 40px 20px !important;
  transition: all 0.25s ease !important;
}

/* 鼠标悬停效果 */
:deep(.el-upload-dragger:hover) {
  border-color: #409eff !important;
  background: #f0f7ff !important;
}

/* 上传图标样式 */
.el-icon--upload {
  font-size: 46px;
  margin-bottom: 6px;
  color: #409eff;
}

/* 提示文字 */
.el-upload__text {
  font-size: 14px;
  color: #606266;
}
.el-upload__text em {
  color: #409eff;
  font-weight: 500;
  font-style: normal;
}

/* 底部 TIP */
:deep(.el-upload__tip) {
  margin-top: 6px;
  font-size: 13px;
  color: #909399 !important;
}

/* 按钮区域 */
.form-actions {
  text-align: right;
  margin-top: 20px;
}

.el-button {
  padding: 10px 22px;
}
</style>
