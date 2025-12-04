<template>
  <div class="resource-form">
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="120px"
      label-position="top"
    >
      <!-- 关联课程 -->
      <el-form-item label="关联课程" prop="courseId">
        <!-- 编辑模式：只读显示 -->
        <div v-if="resource" class="course-inline">
          <el-tag type="success" class="course-tag">
            {{ currentCourseName }}
          </el-tag>
          <div class="type-disabled-hint">
            <el-icon><InfoFilled /></el-icon>
            <span>关联课程不可更改</span>
          </div>
        </div>

        <!-- 新增模式：下拉选择 -->
        <el-select 
          v-else 
          v-model="form.courseId" 
          placeholder="请选择关联课程" 
          class="full-width"
        >
          <el-option
            v-for="course in courses"
            :key="course.courseId"
            :label="course.name"
            :value="course.courseId"
          >
            <div class="course-option">
              <span>{{ course.name }}</span>
              <span class="course-id">ID: {{ course.courseId }}</span>
            </div>
          </el-option>
        </el-select>
      </el-form-item>

      <!-- 资源名称 -->
      <el-form-item label="资源名称" prop="name">
        <el-input v-model="form.name" placeholder="输入资源名称" clearable />
      </el-form-item>

      <!-- 资源类型 -->
      <el-form-item label="资源类型" prop="type">
        <el-select v-model="form.type" placeholder="选择资源类型" :disabled="!!resource" class="full-width">
          <el-option label="PDF文档" value="pdf" />
          <el-option label="PPT演示稿" value="ppt" />
          <el-option label="视频文件" value="video" />
          <el-option label="Word文档" value="doc" />
          <el-option label="其他" value="other" />
        </el-select>

        <div v-if="resource" class="type-disabled-hint">
          <el-icon><InfoFilled /></el-icon>
          <span>资源类型不可更改，如需更改文件类型请使用"更新文件"功能</span>
        </div>
      </el-form-item>

      <!-- 文件上传（仅新增时） -->
      <el-form-item v-if="!resource" label="选择文件" prop="file">
        <el-upload
          class="upload-demo"
          drag
          :limit="1"
          :auto-upload="false"
          :on-change="handleFileChange"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">
            将文件拖到此处，或<em>点击上传</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">支持 PDF, PPT, Word, MP4 格式文件，大小不超过100MB</div>
          </template>
        </el-upload>
      </el-form-item>

      <!-- 资源描述 -->
      <el-form-item label="资源描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          placeholder="输入资源描述（可选）"
        />
      </el-form-item>

      <!-- 操作按钮 -->
      <el-form-item>
        <div class="form-actions">
          <el-button type="primary" @click="submitForm">
            {{ resource ? "保存修改" : "上传资源" }}
          </el-button>
          <el-button @click="$emit('cancel')">取消</el-button>
        </div>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch } from "vue";
import { UploadFilled, InfoFilled } from "@element-plus/icons-vue";
import type { Resource, ResourceType } from "@/types/resource";
import type { Course } from "@/types/course";
import { ElNotification } from "element-plus";

const props = defineProps({
  resource: { 
    type: Object as () => Resource | null, 
    default: null 
  },
  courses: { 
    type: Array as () => Course[], 
    default: () => [] 
  },
  courseId: { 
    type: Number, 
    default: 0 
  },
  defaultCourseId: {
    type: Number,
    default: 0,
  },
});

const emit = defineEmits(["submit", "cancel"]);

// 获取初始课程ID（避免循环引用）
const getInitialCourseId = (): number => {
  // 编辑模式下优先使用资源的课程ID
  if (props.resource?.courseId) {
    return props.resource.courseId;
  }

  // 使用 courseId prop（向后兼容文件1的用法）
  if (props.courseId && props.courseId > 0) {
    return props.courseId;
  }

  // 使用 defaultCourseId prop（文件3的新功能）
  if (props.defaultCourseId && props.defaultCourseId > 0) {
    return props.defaultCourseId;
  }

  // 尝试使用课程列表中的第一个
  if (props.courses.length > 0) {
    return props.courses[0].courseId;
  }

  // 都没有则返回0
  return 0;
};

// 表单内容
const form = reactive({
  courseId: getInitialCourseId(),
  name: props.resource?.name || "",
  type: (props.resource?.type as ResourceType) || ("" as ResourceType),
  file: null as File | null,
  description: props.resource?.description || "",
});

// 计算有效的课程ID（用于提交时验证）
const validCourseId = computed<number>(() => {
  // 编辑模式下优先使用资源的课程ID
  if (props.resource?.courseId) {
    return props.resource.courseId;
  }

  // 使用表单中的课程ID（大于0）
  if (form.courseId && form.courseId > 0) {
    return form.courseId;
  }

  // 使用 courseId prop（向后兼容文件1的用法）
  if (props.courseId && props.courseId > 0) {
    return props.courseId;
  }

  // 使用 defaultCourseId prop（文件3的新功能）
  if (props.defaultCourseId && props.defaultCourseId > 0) {
    return props.defaultCourseId;
  }

  // 尝试使用课程列表中的第一个
  if (props.courses.length > 0) {
    return props.courses[0].courseId;
  }

  // 都没有则返回0
  return 0;
});

// 当前课程名
const currentCourseName = computed(() => {
  const course = props.courses.find((c) => c.courseId === form.courseId);
  return course ? course.name : "未知课程";
});

// 表单校验
const rules = reactive({
  courseId: props.resource
    ? []
    : [{ required: true, message: "请选择关联课程", trigger: "change" }],
  name: [
    { required: true, message: "请输入资源名称", trigger: "blur" },
    { min: 2, max: 50, message: "长度在 2 到 50 个字符", trigger: "blur" },
  ],
  type: [{ required: true, message: "请选择资源类型", trigger: "change" }],
  file: props.resource ? [] : [{ required: true, message: "请上传资源文件" }],
});

// 文件选择
const handleFileChange = (file: any) => {
  form.file = file.raw;
};

// 提交
const submitForm = () => {
  // 编辑模式
  if (props.resource) {
    emit("submit", {
      name: form.name,
      description: form.description,
      courseId: form.courseId,
    });
  } else {
    // 上传模式 - 验证课程ID
    if (!validCourseId.value || validCourseId.value <= 0) {
      ElNotification.error({ message: "请选择关联课程" });
      return;
    }

    // 验证文件
    if (!form.file) {
      ElNotification.error({ message: "请选择资源文件" });
      return;
    }

    // 确保使用有效的课程ID
    form.courseId = validCourseId.value;

    emit("submit", {
      ...form,
      file: form.file,
    });
  }
};

// 监听 resource 变化
watch(
  () => props.resource,
  (newResource) => {
    if (newResource) {
      form.name = newResource.name;
      form.type = newResource.type as ResourceType;
      form.description = newResource.description || "";
      form.courseId = newResource.courseId;
    } else {
      // 重置表单时使用初始课程ID
      form.courseId = getInitialCourseId();
      form.name = "";
      form.type = "" as ResourceType;
      form.description = "";
      form.file = null;
    }
  },
  { immediate: true }
);

// 监听 courseId prop 变化（向后兼容文件1）
watch(
  () => props.courseId,
  (newCourseId) => {
    if (!props.resource && newCourseId && newCourseId > 0) {
      form.courseId = newCourseId;
    }
  }
);

// 监听 defaultCourseId prop 变化（文件3的新功能）
watch(
  () => props.defaultCourseId,
  (newDefault) => {
    if (!props.resource && newDefault && newDefault > 0) {
      form.courseId = newDefault;
    }
  }
);
</script>

<style scoped>
.resource-form {
  max-width: 700px;
  margin: 0 auto;
  padding: 20px;
}

.course-inline {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.course-tag {
  font-size: 14px;
  padding: 8px 12px;
  width: fit-content;
}

.course-option {
  display: flex;
  justify-content: space-between;
  width: 100%;
}

.course-id {
  color: #909399;
  font-size: 12px;
  margin-left: 10px;
}

.full-width {
  width: 100%;
}

.form-actions {
  text-align: right;
}

.type-disabled-hint {
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 6px;
}

.upload-demo {
  width: 100%;
}

.upload-demo :deep(.el-upload-dragger) {
  width: 100%;
  height: 180px;
}

.el-form-item {
  margin-bottom: 24px;
}
</style>