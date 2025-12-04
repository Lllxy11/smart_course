import axios, { type AxiosResponse } from 'axios'

const API_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

// 创建 axios 实例
const apiClient = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json'
  },
  timeout: 10000 // 添加超时设置
})

// 请求拦截器 - 添加 token
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器 - 统一处理响应
apiClient.interceptors.response.use(
  (response: AxiosResponse) => {
    return response.data // 直接返回 data
  },
  (error) => {
    console.error('API Error:', error)
    return Promise.reject(error)
  }
)

/**
 * 获取用户个人信息
 * @param userId 用户ID
 */
export function getUserProfile(userId: number) {
  return apiClient.get(`/api/profile/${userId}`)
}

/**
 * 修改昵称
 * @param userId 用户ID
 * @param nickname 新昵称
 */
export function updateNickname(userId: number, nickname: string) {
  return apiClient.put(`/api/profile/nickname/${userId}`, { nickName: nickname })
}

/**
 * 修改教师部门
 * @param userId 用户ID
 * @param department 新部门
 */
export function updateDepartment(userId: number, department: string) {
  return apiClient.put(`/api/profile/department/${userId}`, { department })
}

// 如果需要默认导出，也可以添加
export default {
  getUserProfile,
  updateNickname,
  updateDepartment
}