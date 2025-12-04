import axios from 'axios'

const API_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

// 创建axios实例
const apiClient = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器：添加认证token
apiClient.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：处理错误
apiClient.interceptors.response.use(
  response => response,
  error => {
    const { response } = error
    if (response) {
      console.error('API错误:', {
        status: response.status,
        url: response.config?.url,
        message: response.data?.message || '请求失败'
      })
    }
    return Promise.reject(error)
  }
)

export default {
  // 获取课程知识图谱
  getCourseKnowledgeGraph(teacherId: number, courseId: number) {
    const url = `/api/teachers/${teacherId}/new-knowledge-graph/course/${courseId}`
    const fullUrl = `${API_URL}${url}`
    console.log('调用API - 完整URL:', fullUrl)
    console.log('调用API - 路径:', url)
    return apiClient.get(url)
  },

  // 更新课程知识图谱
  updateCourseKnowledgeGraph(teacherId: number, courseId: number, data: {
    nodes: any[]
    edges: any[]
  }) {
    const url = `/api/teachers/${teacherId}/new-knowledge-graph/course/${courseId}`
    const fullUrl = `${API_URL}${url}`
    console.log('调用更新API - 完整URL:', fullUrl)
    console.log('调用更新API - 路径:', url)
    console.log('请求数据:', data)
    return apiClient.put(url, data)
  },
}

