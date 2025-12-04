import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
});

// 请求拦截器：添加认证token
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// 响应拦截器：处理错误
api.interceptors.response.use(
  response => response,
  error => {
    const { response } = error;
    if (response) {
      // ✅ 改进：保留完整的错误信息，包括后端返回的详细错误
      const errorMessage = response.data?.message || response.data?.error || response.data?.errorMessage || '请求失败'
      console.error('[API错误]', {
        status: response.status,
        url: response.config?.url,
        data: response.data,
        message: errorMessage
      })
      return Promise.reject({
        status: response.status,
        message: errorMessage,
        data: response.data, // ✅ 保留完整错误数据
        response: response // ✅ 保留完整响应对象以便调试
      });
    }
    return Promise.reject(error);
  }
);

export default api;