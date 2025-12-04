<template>
  <div class="resource-management-view">

    <!-- 顶部标题 -->
    <div class="header">
      <div class="header-container">
        <h1 v-if="!showResourceForm && !showFileUpdateForm && !showCourseVideoAnalytics">
          学习资源管理 - 课程 {{ courseId }}（{{ currentCourseName }}）
        </h1>
        <h1 v-else-if="showResourceForm">
          {{ selectedResource ? "编辑资源" : "上传新资源" }}
        </h1>
        <h1 v-else-if="showFileUpdateForm">更新资源文件</h1>
        <h1 v-else-if="showCourseVideoAnalytics">课程视频分析</h1>
      </div>

      <!-- 搜索 + 操作按钮 -->
      <div class="actions">
        <div class="search-container">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索资源名称..."
            clearable
            @input="handleSearchInput"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>

        <!-- 课程级视频分析按钮 -->
        <el-button
          v-if="!showResourceForm && !showFileUpdateForm && !showCourseVideoAnalytics"
          type="success"
          size="default"
          @click="openCourseVideoAnalytics"
        >
          <el-icon><DataAnalysis /></el-icon> 
          课程视频分析
        </el-button>

        <!-- 返回按钮（在视频分析页面显示） -->
        <el-button 
          v-if="showCourseVideoAnalytics"
          type="info"
          size="default"
          @click="backToResourceList"
        >
          <el-icon><ArrowLeft /></el-icon> 返回资源列表
        </el-button>

        <div class="upload-container">
          <el-button
            v-if="!showResourceForm && !showFileUpdateForm && !showCourseVideoAnalytics"
            type="primary"
            size="default"
            @click="startUpload"
          >
            <el-icon><Upload /></el-icon> 上传新资源
          </el-button>

          <el-button
            v-if="(showResourceForm || showFileUpdateForm) && !showCourseVideoAnalytics"
            type="info"
            size="default"
            @click="closeAllForms"
          >
            <el-icon><Close /></el-icon> 取消
          </el-button>
        </div>
      </div>
    </div>

    <!-- 主体内容 -->
    <div class="content">
      
      <!-- 未选课程 -->
      <div v-if="courseId <= 0" class="course-warning">
        <el-alert title="请先选择课程" type="warning" :closable="false" show-icon />
      </div>

      <!-- 已选课程 -->
      <template v-else>

        <!-- 显示资源列表 -->
        <template v-if="!showResourceForm && !showFileUpdateForm && !showCourseVideoAnalytics">
          <ResourceList
            :resources="filteredResources"
            :loading="isSearching"
            :courses="courses"
            :course-id="props.courseId"
            @edit="editResource"
            @update-file="handleUpdateFileResource"
            @delete="handleDeleteResource"
            @download="handleDownloadResource"
            @refresh="fetchResources"
          />
        </template>

        <!-- 显示课程视频分析 -->
        <template v-if="showCourseVideoAnalytics">
          <CourseVideoAnalyticsPanel
            :course-id="courseId"
            @back="backToResourceList"
          />
        </template>

      </template>

      <!-- 上传/编辑弹窗 -->
      <el-dialog
        v-model="showResourceForm"
        :title="selectedResource ? '编辑资源' : '上传新资源'"
        width="650px"
      >
        <ResourceForm
          :resource="selectedResource"
          :courses="courses"
          :courseId="courseId"
          :default-course-id="courseId"
          @submit="handleFormSubmit"
          @cancel="closeResourceForm"
        />
      </el-dialog>

      <!-- 更新文件弹窗 -->
      <el-dialog
        v-model="showFileUpdateForm"
        :title="`更新资源：${selectedResource?.name || ''}`"
        width="600px"
      >
        <ResourceFileUpdateForm
          v-if="selectedResource"
          :resource="selectedResource"
          @submit="handleFileUpdateSubmit"
          @cancel="closeFileUpdateForm"
        />
      </el-dialog>

    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, onBeforeUnmount, computed } from 'vue';
import { Search, Upload, Close, SwitchButton, Loading, DataAnalysis, ArrowLeft } from '@element-plus/icons-vue';
import { useAuthStore } from '@/stores/auth';
import ResourceList from '@/components/class_resources/ResourceList.vue';
import ResourceForm from '@/components/class_resources/ResourceForm.vue';
import ResourceFileUpdateForm from '@/components/class_resources/ResourceFileUpdateForm.vue';
import CourseVideoAnalyticsPanel from '@/components/video/CourseVideoAnalyticsPanel.vue';
import { ElMessageBox, ElNotification } from 'element-plus';
import type { Course } from '@/types/course'; 
import { 
  getAllCourses,
  getCourseResources,
  getTeacherResourcesByCourse,
  uploadResource as uploadResourceApi,
  updateResource as updateResourceApi,
  deleteResource as deleteResourceApi,
  updateResourceFile as updateResourceFileApi
} from '@/services/resource.service';
import type { Resource, ResourceUpdateRequest, ResourceUploadRequest } from '@/types/resource';
import {
  updateResourceKnowledgePoints,
  updateIsNewFlag,
  getLinkedKnowledgePoints,
  getCourseKnowledgePoints
} from "@/services/resourceBind";   
import type { KnowledgePoint } from "@/types/knowledgePoint";

const props = defineProps({
  courseId: {
    type: Number,
    required: true
  }
});

const currentCourseName = computed(() =>
  courses.value.find(c => c.courseId === props.courseId)?.name ?? ''
);

const emit = defineEmits(['switch-to-courses']);

const authStore = useAuthStore();
const courses = ref<Course[]>([]);
const allResources = ref<Resource[]>([]);
const resources = ref<Resource[]>([]);
const loading = ref(false);
const showResourceForm = ref(false);
const showFileUpdateForm = ref(false);
const showCourseVideoAnalytics = ref(false); // 新增：课程视频分析
const selectedResource = ref<Resource | null>(null);

// 搜索相关状态
const searchKeyword = ref<string>('');
const isSearching = ref(false);
const searchApplied = ref(false);
const searchTimer = ref<number | null>(null);

// 实时搜索过滤的资源
const filteredResources = computed(() => {
  if (!searchApplied.value || !searchKeyword.value.trim()) {
    return resources.value;
  }
  
  const keyword = searchKeyword.value.toLowerCase();
  return allResources.value.filter(resource => 
    resource.name?.toLowerCase().includes(keyword)
  );
});

// 新增：打开课程视频分析
const openCourseVideoAnalytics = () => {
  if (props.courseId <= 0) {
    ElNotification.warning('请先选择课程');
    return;
  }
  
  showCourseVideoAnalytics.value = true;
};

// 新增：返回资源列表
const backToResourceList = () => {
  showCourseVideoAnalytics.value = false;
};

// 关闭所有表单
const closeAllForms = () => {
  showResourceForm.value = false;
  showFileUpdateForm.value = false;
  showCourseVideoAnalytics.value = false;
  selectedResource.value = null;
};

// 加载课程
const loadCourses = async () => {
  try {
    courses.value = await getAllCourses();
    
    if (authStore.user?.role === 'teacher') {
      if (authStore.user.teacherId === undefined || authStore.user.teacherId === 0) {
        const username = authStore.user.account;
        if (username?.startsWith('teacher_')) {
          const parts = username.split('_');
          if (parts.length >= 2) {
            const teacherId = parseInt(parts[1]);
            if (!isNaN(teacherId)) {
              authStore.user.teacherId = teacherId;
            }
          }
        }
        
        if (!authStore.user.teacherId) {
          ElNotification.error('无法识别教师身份');
          return;
        }
      }
    }
  } catch (error) {
    console.error('加载课程失败', error);
    ElNotification.error('加载课程列表失败');
  }
};

// 监听课程ID变化
watch(() => props.courseId, (newId) => {
  if (newId > 0) {
    fetchResources();
  } else {
    allResources.value = [];
    resources.value = [];
  }
});

// 处理搜索输入 (带防抖)
const handleSearchInput = () => {
  if (searchTimer.value) {
    clearTimeout(searchTimer.value);
  }
  
  searchTimer.value = setTimeout(() => {
    performSearch();
  }, 300) as unknown as number;
};

// 执行实时搜索
const performSearch = () => {
  if (searchKeyword.value.trim() === '') {
    clearSearch();
    return;
  }
  
  searchApplied.value = true;
  isSearching.value = true;
  
  setTimeout(() => {
    isSearching.value = false;
    ElNotification.success(`找到 ${filteredResources.value.length} 条结果`);
  }, 150);
};

// 清除搜索
const clearSearch = () => {
  searchKeyword.value = '';
  searchApplied.value = false;
  resources.value = [...allResources.value];
};

// 获取资源
const fetchResources = async () => {
  try {
    loading.value = true;

    const resourcesData = await getCourseResources(props.courseId);

    // 1) 获取课程下全部知识点（一次请求）
    const allKpsRaw = await getCourseKnowledgePoints(props.courseId);
    const allKps = allKpsRaw.map((kp: any) => ({
      ...kp,
      kpId: kp.id || kp.kpId,
    }));

    // 2) 遍历资源，补充 knowledgePoints
    for (const res of resourcesData) {
      const linkedIds = await getLinkedKnowledgePoints(res.resourceId);
      
      res.knowledgePoints = allKps.filter((kp: KnowledgePoint) => {
        return linkedIds.includes(kp.kpId);
      });
    }

    // 添加课程名称
    resourcesData.forEach(resource => {
      const course = courses.value.find(c => c.courseId === resource.courseId);
      resource.courseName = course ? course.name : "未知课程";
    });

    allResources.value = [...resourcesData];
    resources.value = [...resourcesData];

  } catch (err: any) {
    console.error("获取资源失败:", err);
    ElNotification.error(`获取资源失败: ${err.message || "未知错误"}`);
    allResources.value = [];
    resources.value = [];
  } finally {
    loading.value = false;
  }
};

// 启动资源上传
const startUpload = () => {
  selectedResource.value = null;
  showResourceForm.value = true;
};

// 关闭资源表单
const closeResourceForm = () => {
  showResourceForm.value = false;
  selectedResource.value = null;
};

// 编辑资源
const editResource = (resource: Resource) => {
  if (!resource.resourceId) {
    ElNotification.error('无法编辑资源：缺少资源ID');
    return;
  }
  
  selectedResource.value = { ...resource } as Resource;
  showResourceForm.value = true;
};

// 处理表单提交
const handleFormSubmit = async (data: any) => {
  if (selectedResource.value) {
    await handleUpdateResource(data);
  } else {
    await handleUploadResource(data);
  }
};

// 上传新资源
const handleUploadResource = async (data: any) => {
  // 改进：更完善的课程ID处理
  const effectiveCourseId = data.courseId && data.courseId > 0 
    ? data.courseId 
    : props.courseId;

  if (!effectiveCourseId || effectiveCourseId <= 0) {
    ElNotification.error('无法上传：课程ID缺失，请重新选择课程');
    return;
  }
  
  data.courseId = effectiveCourseId;

  try {
    loading.value = true;

    // 1. 上传资源
    const newResource = await uploadResourceApi(data);

    // 2. 若选择了知识点 → 调用绑定接口
    if (data.knowledgePoints && data.knowledgePoints.length > 0) {
      await updateResourceKnowledgePoints(
        newResource.resourceId,
        data.knowledgePoints
      );

      // 3. 设置 is_new 标记
      await updateIsNewFlag(newResource.resourceId, true);
    }

    // 4. 更新本地列表
    const course = courses.value.find(c => c.courseId === newResource.courseId);
    newResource.courseName = course ? course.name : "未知课程";

    resources.value.push(newResource);
    allResources.value.push(newResource);

    ElNotification.success("资源上传成功");
    closeResourceForm();
  } catch (err: any) {
    console.error("上传失败:", err);
    ElNotification.error(`上传失败: ${err.message || "未知错误"}`);
  } finally {
    loading.value = false;
  }
};

// 更新资源
const handleUpdateResource = async (data: any) => {
  if (!selectedResource.value) return;

  try {
    loading.value = true;

    const resourceId = selectedResource.value.resourceId;

    // 1. 更新资源基本信息
    const updatedResource = await updateResourceApi(resourceId, data);

    // 2. 更新知识点绑定
    if (data.knowledgePoints) {
      await updateResourceKnowledgePoints(resourceId, data.knowledgePoints);
      await updateIsNewFlag(resourceId, true);
    }

    // 3. 本地更新
    updatedResource.courseId = props.courseId;
    updatedResource.courseName = selectedResource.value.courseName;

    const index = resources.value.findIndex(r => r.resourceId === resourceId);
    if (index !== -1) {
      resources.value.splice(index, 1, updatedResource);
    }

    ElNotification.success("资源信息已更新");
    closeResourceForm();
  } catch (err: any) {
    ElNotification.error(`更新失败: ${err.message || "未知错误"}`);
  } finally {
    loading.value = false;
  }
};

// 处理文件更新请求
const handleUpdateFileResource = (resource: Resource) => {
  selectedResource.value = resource;
  showFileUpdateForm.value = true;
};

// 关闭文件更新表单
const closeFileUpdateForm = () => {
  showFileUpdateForm.value = false;
  selectedResource.value = null;
};

// 处理文件更新提交
const handleFileUpdateSubmit = async (file: File) => {
  if (!selectedResource.value || !selectedResource.value.resourceId) {
    ElNotification.error('无法更新文件：资源ID未定义');
    return;
  }

  if (!selectedResource.value.courseId) {
    const extractedCourseId = extractCourseIdFromResource(selectedResource.value);
    
    if (extractedCourseId > 0) {
      selectedResource.value.courseId = extractedCourseId;
      selectedResource.value.courseName = courses.value.find(c => 
        c.courseId === extractedCourseId)?.name || '未知课程';
    } else {
      ElNotification.error('资源缺少课程ID，请先编辑资源添加课程信息');
      return;
    }
  }

  try {
    loading.value = true;

    const updateData = {
      file: file,
      courseId: selectedResource.value.courseId
    };
    
    const updatedResource = await updateResourceFileApi(
      selectedResource.value.resourceId, 
      updateData
    );
    
    updatedResource.courseId = selectedResource.value.courseId;
    updatedResource.courseName = selectedResource.value.courseName;
    
    const index = resources.value.findIndex(r => r.resourceId === updatedResource.resourceId);
    if (index !== -1) {
      resources.value.splice(index, 1, updatedResource);
    }
    
    ElNotification.success('资源文件已更新');
    closeFileUpdateForm();
  } catch (err: any) {
    console.error('文件更新失败:', err);
    
    let errorMsg = '文件更新失败';
    if (err.response) {
      errorMsg = err.response.data?.message || JSON.stringify(err.response.data);
    } else if (err.message) {
      errorMsg = err.message;
    }
    
    ElNotification.error(`文件更新失败: ${errorMsg}`);
  } finally {
    loading.value = false;
  }
};

// 辅助函数：从资源描述中提取课程ID
const extractCourseIdFromResource = (resource: Resource): number => {
  if (!resource.description) return 0;
  
  const match = resource.description.match(/课程ID[:：]\s*(\d+)/);
  if (match && match[1]) {
    return parseInt(match[1]);
  }
  
  return 0;
};

// 下载资源
const handleDownloadResource = async (resource: Resource) => {
  try {
    const downloadUrl = `http://localhost:8081/api/resources/download/${resource.resourceId}`;
    
    const link = document.createElement('a');
    link.href = downloadUrl;
    link.download = resource.name || 'resource';
    link.style.display = 'none';
    
    document.body.appendChild(link);
    link.click();
    
    document.body.removeChild(link);
    
    ElNotification.success('下载已开始');
  } catch (err: any) {
    ElNotification.error(`下载失败: ${err.message || '未知错误'}`);
  }
};

// 删除资源
const handleDeleteResource = async (id: number) => {
  try {
    await ElMessageBox.confirm(
      '确定要删除此资源吗？删除后不可恢复',
      '删除确认',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    );
    
    await deleteResourceApi(id);
    resources.value = resources.value.filter(r => r.resourceId !== id);
    ElNotification.success('资源已删除');
  } catch (err: any) {
    if (err !== 'cancel') {
      ElNotification.error(`删除失败: ${err.message || '未知错误'}`);
    }
  }
};

// 初始化
onMounted(() => {
  loadCourses();
  if (props.courseId > 0) {
    fetchResources();
  }
});

// 清理定时器
onBeforeUnmount(() => {
  if (searchTimer.value) {
    clearTimeout(searchTimer.value);
  }
});
</script>

<style scoped>
.search-container {
  flex: 1;
  max-width: 400px;
}

.upload-container {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.search-info {
  padding: 10px 0;
  margin-bottom: 16px;
  color: #606266;
  font-size: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.loading-icon {
  margin-right: 8px;
  animation: rotate 2s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.resource-management-view {
  padding: 20px;
  background-color: #f5f7fa;
  border-radius: 8px;
  min-height: 80vh;
}

.header {
  display: flex;
  flex-direction: column;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #ebeef5;
}

.header h1 {
  margin: 0 auto;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
}

.actions {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.content {
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  padding: 24px;
}

.course-warning {
  padding: 20px;
  text-align: center;
  max-width: 600px;
  margin: 0 auto;
}

.course-warning p {
  margin: 10px 0;
  color: #606266;
}
</style>