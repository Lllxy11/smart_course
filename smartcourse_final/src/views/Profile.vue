<!-- views/Profile.vue -->
<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <span class="title">个人中心</span>
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="6" animated />
      </div>

      <!-- 个人信息展示 -->
      <div v-else class="profile-content">
        <!-- 基本信息 -->
        <el-descriptions title="基本信息" :column="2" border>
          <el-descriptions-item label="账号">
            {{ profile.account }}
          </el-descriptions-item>
          
          <el-descriptions-item label="昵称">
            <span>{{ profile.nickName || '未设置' }}</span>
            <el-button 
              type="primary" 
              link 
              size="small" 
              @click="showNicknameDialog"
              style="margin-left: 10px"
            >
              修改
            </el-button>
          </el-descriptions-item>
          
          <el-descriptions-item label="角色">
            <el-tag :type="profile.role === 'teacher' ? 'success' : 'primary'">
              {{ profile.role === 'teacher' ? '教师' : '学生' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 学生信息 -->
        <el-descriptions 
          v-if="profile.role === 'student'" 
          title="学生信息" 
          :column="2" 
          border
          style="margin-top: 20px"
        >
          <el-descriptions-item label="学号">
            {{ profile.studentId }}
          </el-descriptions-item>
          
          <el-descriptions-item label="姓名">
            {{ profile.studentName }}
          </el-descriptions-item>
          
          <el-descriptions-item label="班级">
            {{ profile.className || '未分配' }}
          </el-descriptions-item>
        </el-descriptions>

        <!-- 教师信息 -->
        <el-descriptions 
          v-if="profile.role === 'teacher'" 
          title="教师信息" 
          :column="2" 
          border
          style="margin-top: 20px"
        >
          <el-descriptions-item label="姓名">
            {{ profile.teacherName }}
          </el-descriptions-item>
          
          <el-descriptions-item label="所属部门">
            <span>{{ profile.department || '未设置' }}</span>
            <el-button 
              type="primary" 
              link 
              size="small" 
              @click="showDepartmentDialog"
              style="margin-left: 10px"
            >
              修改
            </el-button>
          </el-descriptions-item>
          
          <el-descriptions-item label="头像" v-if="profile.avatarUrl">
            <el-avatar :src="profile.avatarUrl" :size="50" />
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-card>

    <!-- 修改昵称对话框 -->
    <el-dialog 
      v-model="nicknameDialogVisible" 
      title="修改昵称" 
      width="400px"
    >
      <el-form :model="nicknameForm" :rules="nicknameRules" ref="nicknameFormRef">
        <el-form-item label="新昵称" prop="nickName">
          <el-input 
            v-model="nicknameForm.nickName" 
            placeholder="请输入新昵称"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="nicknameDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateNickname" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 修改部门对话框 -->
    <el-dialog 
      v-model="departmentDialogVisible" 
      title="修改所属部门" 
      width="400px"
    >
      <el-form :model="departmentForm" :rules="departmentRules" ref="departmentFormRef">
        <el-form-item label="所属部门" prop="department">
          <el-input 
            v-model="departmentForm.department" 
            placeholder="请输入所属部门"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="departmentDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateDepartment" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {getUserProfile,
  updateNickname,
  updateDepartment}  from '@/api/profile'
import { useAuthStore } from '@/stores/auth'
const authStore = useAuthStore()
// 数据
const loading = ref(false)
const submitting = ref(false)
const profile = ref({})

// 昵称对话框
const nicknameDialogVisible = ref(false)
const nicknameFormRef = ref(null)
const nicknameForm = reactive({
  nickName: ''
})
const nicknameRules = {
  nickName: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 1, max: 50, message: '昵称长度在1-50个字符', trigger: 'blur' }
  ]
}

// 部门对话框
const departmentDialogVisible = ref(false)
const departmentFormRef = ref(null)
const departmentForm = reactive({
  department: ''
})
const departmentRules = {
  department: [
    { required: true, message: '请输入所属部门', trigger: 'blur' }
  ]
}

// 方法
const fetchProfile = async () => {
  loading.value = true
  try {
    const res = await getUserProfile(authStore.user.id)
    // console.log(res.data)
    profile.value = res
  } catch (error) {
    ElMessage.error('获取个人信息失败')
  } finally {
    loading.value = false
  }
}

const showNicknameDialog = () => {
  nicknameForm.nickName = profile.value.nickName || ''
  nicknameDialogVisible.value = true
}

const handleUpdateNickname = async () => {
  const valid = await nicknameFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  submitting.value = true
  try {
    await updateNickname(authStore.user.id,nicknameForm.nickName)
    ElMessage.success('昵称修改成功')
    nicknameDialogVisible.value = false
    await fetchProfile() // 刷新数据
  } catch (error) {
    ElMessage.error('昵称修改失败')
  } finally {
    submitting.value = false
  }
}

const showDepartmentDialog = () => {
  departmentForm.department = profile.value.department || ''
  departmentDialogVisible.value = true
}

const handleUpdateDepartment = async () => {
  const valid = await departmentFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  submitting.value = true
  try {
    await updateDepartment(authStore.user.id,departmentForm.department)
    ElMessage.success('部门修改成功')
    departmentDialogVisible.value = false
    await fetchProfile() // 刷新数据
  } catch (error) {
    ElMessage.error(error.message || '部门修改失败')
  } finally {
    submitting.value = false
  }
}

// 生命周期
onMounted(() => {
  fetchProfile()
})
</script>

<style scoped>
.profile-container {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.profile-card {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: bold;
}

.profile-content {
  padding: 20px 0;
}

.loading-container {
  padding: 20px;
}
</style>