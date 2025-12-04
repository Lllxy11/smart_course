import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { login as apiLogin } from '@/services/authService';
import { getUserProfile } from '@/api/profile';

// 用户接口定义
interface User {
  id: number;
  account: string;
  role: string;
  name: string;
  teacherId?: number; // 添加可选属性
  studentId?: number; // 添加可选属性
  avatarUrl?: string; // 头像URL
  teacherName?: string; // 教师姓名
  studentName?: string; // 学生姓名
}

export const useAuthStore = defineStore('auth', () => {
  // 当前用户信息
  const user = ref<User | null>(null);
  
  // JWT 认证令牌
  const token = ref<string | null>(localStorage.getItem('token'));
  
  // 用户是否已认证
  const isAuthenticated = computed(() => !!token.value);
  
  // 用户角色 (student 或 teacher)
  const userRole = computed(() => user.value?.role || '');
  
  // 登录方法
  const login = async (loginData: { 
    account: string; 
    password: string; 
    role: string 
  }) => {
    try {
      const response = await apiLogin(loginData);
      
      // 先设置基本用户信息
      user.value = {
        id: response.userId,
        account: response.account,
        role: loginData.role, // 使用前端传递的角色
        name: loginData.role === 'teacher' ? '教师用户' : '学生用户',
        teacherId: response.teacherId, // 存储教师ID
        studentId: response.studentId  // 存储学生ID
      };
      
      token.value = response.token || '';
      
      // 本地存储
      localStorage.setItem('token', token.value);
      localStorage.setItem('user', JSON.stringify(user.value));
      
      // 登录成功后，获取完整的用户信息（包括头像和姓名）
      try {
        const profile: any = await getUserProfile(response.userId);
        if (profile && user.value) {
          user.value = {
            ...user.value,
            avatarUrl: profile.avatarUrl,
            teacherName: profile.teacherName,
            studentName: profile.studentName,
            name: profile.teacherName || profile.studentName || user.value.name
          };
          // 更新本地存储
          localStorage.setItem('user', JSON.stringify(user.value));
        }
      } catch (profileError) {
        console.warn('获取用户详细信息失败，使用基本信息:', profileError);
        // 如果获取详细信息失败，继续使用基本信息
      }
      
      return user.value;
    } catch (error) {
      throw error;
    }
  };
  
  // 登出方法
  const logout = () => {
    // 清除用户信息
    user.value = null;
    token.value = null;
    
    // 清除本地存储
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    
    console.log('用户已登出');
  };
  
  // 初始化方法 - 从本地存储加载用户信息
  const initializeAuth = async () => {
    const storedUser = localStorage.getItem('user');
    if (storedUser) {
      try {
  const parsedUser = JSON.parse(storedUser);
      
      // 确保 teacherId 存在
      if (parsedUser.role === 'teacher' && !parsedUser.teacherId) {
          // 尝试从用户名中提取教师ID（仅作为后备方案）
        const username = parsedUser.account;
        if (username.startsWith('teacher_')) {
          const parts = username.split('_');
          if (parts.length >= 2) {
            parsedUser.teacherId = parseInt(parts[1]);
          }
        }
      }

        // 修复：使用已解析的 parsedUser，而不是重复解析
        user.value = parsedUser;
        if (user.value) {
        console.log('用户信息已从本地存储加载:', {
          userId: user.value.id,
          teacherId: user.value.teacherId,
          account: user.value.account
        });
        }
        
        // 如果用户信息不完整（缺少头像或姓名），尝试从服务器获取
        if (user.value && user.value.id && (!user.value.avatarUrl || !user.value.teacherName)) {
          try {
            const profile: any = await getUserProfile(user.value.id);
            if (profile && user.value) {
              user.value = {
                ...user.value,
                avatarUrl: profile.avatarUrl,
                teacherName: profile.teacherName,
                studentName: profile.studentName,
                name: profile.teacherName || profile.studentName || user.value.name
              };
              // 更新本地存储
              localStorage.setItem('user', JSON.stringify(user.value));
            }
          } catch (profileError) {
            console.warn('获取用户详细信息失败:', profileError);
            // 如果获取详细信息失败，继续使用本地存储的信息
          }
        }
      } catch (e) {
        console.error('加载用户信息失败', e);
        localStorage.removeItem('user');
      }
    }
  };
  
  // 检查用户角色权限
  const hasPermission = (requiredRole: string) => {
    return userRole.value === requiredRole;
  };
  const teacherId = computed(() => user.value?.teacherId || 0);
  // 返回所有状态和方法
  return {
    user,
    teacherId,
    token,
    isAuthenticated,
    userRole,
    login,
    logout,
    initializeAuth,
    hasPermission
  };
});