<script setup lang="ts">
import { ref, computed, watch } from 'vue';
import type { Course } from '@/types/course';
import { Search, MoreFilled } from '@element-plus/icons-vue';
import { useRouter } from 'vue-router';
const props = defineProps<{
  courses: Course[]
  loading: boolean
  error?: string
}>();
const router=useRouter()
const emit = defineEmits<{
  (e: 'edit', course: Course): void
  (e: 'delete', courseId: number): void
}>();

// 搜索关键词
const searchQuery = ref('');
const searchCategory = ref<'all' | 'code' | 'name' | 'term'>('all');

// 清空搜索
const clearSearch = () => {
  searchQuery.value = '';
};

// 过滤课程列表
const filteredCourses = computed(() => {
  if (!searchQuery.value.trim()) {
    return [...props.courses];
  }
  
  const query = searchQuery.value.trim().toLowerCase();
  
  return props.courses.filter(course => {
    switch (searchCategory.value) {
      case 'code':
        return course.code?.toLowerCase().includes(query);
      case 'name':
        return course.name?.toLowerCase().includes(query);
      case 'term':
        return course.term?.toLowerCase().includes(query);
      default: // 'all'
        return (
          course.code?.toLowerCase().includes(query) ||
          course.name?.toLowerCase().includes(query) ||
          course.term?.toLowerCase().includes(query) ||
          (course.description?.toLowerCase().includes(query) && query.length > 2)
        );
    }
  });
});

// 按创建时间排序
const sortedCourses = computed(() => {
  return [...filteredCourses.value].sort((a, b) => 
    new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
  );
});
const enterDetail = (courseId: number) => {
  router.push(`/detail/${courseId}`)
}

// 进入课程详情页面（包含所有功能模块）
const enterCourseDetail = (courseId: number) => {
  if (!courseId || courseId <= 0) {
    console.error('无效的课程ID:', courseId)
    return
  }
  console.log('点击课程，准备跳转到:', `/teacher/course/${courseId}`)
  // 立即跳转，不等待异步操作
  router.push(`/teacher/course/${courseId}`).catch((err) => {
    // 忽略导航重复的错误
    if (err.name !== 'NavigationDuplicated') {
      console.error('路由跳转失败:', err)
    }
  })
}

// 处理下拉菜单命令
const handleCommand = (command: { action: string; course: Course }) => {
  const { action, course } = command;
  switch (action) {
    case 'courseDetail':
      enterCourseDetail(course.courseId);
      break;
    case 'resourceDetail':
      enterDetail(course.courseId);
      break;
    case 'edit':
      emit('edit', course);
      break;
    case 'delete':
      emit('delete', course.courseId);
      break;
  }
};

// 当课程数据变化时重置搜索
watch(() => props.courses, () => {
  clearSearch();
});
</script>

<template>
  <div class="course-list">
    <!-- 错误提示 -->
    <div v-if="error" class="error-message">
      <el-alert :title="error" type="error" show-icon />
    </div>
    
    <!-- 搜索框区域 -->
    <div v-if="!loading" class="search-container">
      <el-input
        v-model="searchQuery"
        placeholder="搜索课程..."
        clearable
        @clear="clearSearch"
        class="search-input"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
        <template #append>
          <el-select 
            v-model="searchCategory"
            placeholder="搜索范围"
            class="search-category"
          >
            <el-option label="全部" value="all" />
            <el-option label="课程编号" value="code" />
            <el-option label="课程名称" value="name" />
            <el-option label="学期" value="term" />
          </el-select>
        </template>
      </el-input>
      
      <div class="search-status">
        <span v-if="filteredCourses.length === props.courses.length">
          显示全部课程 ({{ filteredCourses.length }})
        </span>
        <span v-else>
          找到 {{ filteredCourses.length }} 门匹配课程（共 {{ props.courses.length }} 门）
        </span>
      </div>
    </div>
    
    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <el-skeleton :rows="5" animated />
    </div>
    
    <!-- 空状态 -->
    <div v-if="!loading && sortedCourses.length === 0" class="empty-state">
      <el-empty :description="searchQuery ? '未找到匹配课程' : '暂无课程数据'" />
      <el-button 
        type="primary" 
        plain 
        class="mt-4"
        v-if="searchQuery"
        @click="clearSearch"
      >
        清除搜索
      </el-button>
    </div>
    
    <!-- 课程列表 - 卡片式布局 -->
    <div v-if="!loading && sortedCourses.length > 0" class="course-list-content">
      <h2 class="list-title">我的课程</h2>
      <div class="course-grid">
        <div
          v-for="course in sortedCourses"
          :key="course.courseId"
          class="course-card"
          @click.stop="enterCourseDetail(course.courseId)"
        >
          <div class="course-card-header" @click.stop>
            <div class="course-code">{{ course.code }}</div>
            <el-dropdown trigger="click" @command="handleCommand" @click.stop>
              <el-icon class="course-actions-icon">
                <MoreFilled />
              </el-icon>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item 
                    :command="{ action: 'courseDetail', course }"
                  >
                    课程管理
                  </el-dropdown-item>
                  <el-dropdown-item 
                    :command="{ action: 'resourceDetail', course }"
                  >
                    资源详情
                  </el-dropdown-item>
                  <el-dropdown-item 
                    :command="{ action: 'edit', course }"
                  >
                    编辑
                  </el-dropdown-item>
                  <el-dropdown-item 
                    :command="{ action: 'delete', course }"
                    divided
                  >
                    删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
          <div 
            class="course-name" 
            :title="course.name"
          >
            <span v-if="searchQuery" class="highlight">
              {{ course.name }}
            </span>
            <span v-else>{{ course.name }}</span>
          </div>
          <div class="course-info">
            <div class="info-item" v-if="course.credit">
              <span class="info-label">学分：</span>
              <span class="info-value">{{ course.credit }}</span>
            </div>
            <div class="info-item" v-if="course.term">
              <span class="info-label">学期：</span>
              <span class="info-value">{{ course.term }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.course-list {
  margin-top: 20px;
}

.search-container {
  background: white;
  padding: 15px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  margin-bottom: 20px;
}

.search-input {
  width: 100%;
  max-width: 600px;
  margin-bottom: 10px;
}

.search-category {
  width: 120px;
}

.search-status {
  font-size: 14px;
  color: #606266;
  margin-top: 8px;
}

.loading-container,
.empty-state,
.error-message {
  margin-top: 30px;
}

.highlight {
  background-color: #fffd99;
  padding: 1px 3px;
  border-radius: 3px;
}

.empty-state .mt-4 {
  margin-top: 16px;
}

/* 卡片式布局样式 */
.course-list-content {
  width: 100%;
}

.list-title {
  text-align: center;
  margin-bottom: 30px;
  color: #2c3e50;
  font-weight: 600;
  font-size: 24px;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.course-card {
  background: white;
  border-radius: 10px;
  box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
  padding: 20px;
  transition: all 0.3s ease;
  border: 1px solid #eaeaea;
  display: flex;
  flex-direction: column;
  position: relative;
  cursor: pointer;
}

.course-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 6px 12px rgba(0, 0, 0, 0.15);
  border-color: #3498db;
}

.course-card:active {
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.12);
}

.course-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.course-code {
  font-size: 1.2rem;
  font-weight: bold;
  color: #3498db;
  font-family: 'Courier New', monospace;
}

.course-actions-icon {
  cursor: pointer;
  color: #909399;
  font-size: 18px;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;
}

.course-actions-icon:hover {
  background-color: #f5f7fa;
  color: #409eff;
}

.course-name {
  font-size: 1rem;
  color: #555;
  line-height: 1.4;
  margin-bottom: 12px;
  flex: 1;
  word-break: break-word;
  transition: color 0.2s;
}

.course-info {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.info-item {
  font-size: 0.875rem;
  color: #666;
}

.info-label {
  color: #909399;
}

.info-value {
  color: #303133;
  font-weight: 500;
}

@media (max-width: 768px) {
  .course-grid {
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  }
}
</style>