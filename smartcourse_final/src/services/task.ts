import axios from 'axios';

export enum TaskType {
  HOMEWORK = 'HOMEWORK',
  QUIZ = 'QUIZ',
  REPORT = 'REPORT',
}

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081';

// 题目详情类型
export interface QuizQuestionDetail {
  questionId: number;
  type: string; // 'SINGLE_CHOICE' | 'MULTI_CHOICE' | 'FILL_IN_BLANK' | 'SHORT_ANSWER'
  body: string; // JSON格式的题目内容
  difficulty: number;
  score?: number;
  orderIndex?: number;
}

// 试卷详情响应类型
export interface QuizDetailResponse {
  id: number;
  title: string;
  creatorId: number;
  creatorName: string;
  totalPoints: number;
  questions: QuizQuestionDetail[];
}

// 更新 TaskResponse 接口
export interface TaskResponse {
  id: number;
  courseId: number;
  title: string;
  description?: string;
  type: TaskType | string; // ✅ 修复：后端返回的是字符串，支持两种类型
  quizId?: number | null;
  startDate?: string | null; // ✅ 添加开始时间字段
  dueDate?: string | null;
  createdAt: string;
  // 新增：当任务类型为QUIZ时，包含试卷详细信息
  quizDetail?: QuizDetailResponse;
}

// Task 请求和响应类型定义（根据你的 DTO 可适当调整）
export interface TaskRequest {
  courseId: number;
  title: string;
  description?: string;
  type: TaskType; // "HOMEWORK" | "QUIZ" | "REPORT"
  quizId?: number | null;
  startDate?: string | null; // ✅ ISO 日期字符串 - 任务开始时间
  dueDate?: string | null; // ISO 日期字符串
  // ✅ 新增：发布对象相关字段（支持所有任务类型）
  targetType?: 'CLASS' | 'STUDENT'; // 发布对象类型
  classNames?: string[]; // 班级名称列表（当targetType为CLASS时使用）
  studentIds?: number[]; // 学生ID列表（当targetType为STUDENT时使用）
}

// 编辑任务请求接口
export interface UpdateTaskRequest {
  courseId: number;
  title: string;
  description?: string;
  type: TaskType; // 必需字段
  quizId?: number | null; // 如果是QUIZ类型需要
  startDate?: string | null; // ✅ 添加开始时间字段
  dueDate?: string | null;
  // ✅ 新增：发布对象相关字段
  targetType?: 'CLASS' | 'STUDENT';
  classNames?: string[];
  studentIds?: number[];
}

// Task_Resource 响应类型
export interface TaskResourceResponse {
  id: number;
  name: string;
  fileType?: string | null;
  filePath: string;
  uploadDate: string;
  uploaderId?: number | null;
}

// ✅ 新增：发布考试请求类型
export interface PublishExamRequest {
  quizId: number;
  title?: string;
  description?: string;
  startDate: string; // ISO 日期字符串
  dueDate: string; // ISO 日期字符串
  targetType?: 'CLASS' | 'STUDENT'; // 发布对象类型
  classNames?: string[]; // 班级名称列表（当targetType为CLASS时使用）
  studentIds?: number[]; // 学生ID列表（当targetType为STUDENT时使用）
}

// 试卷响应类型
export interface QuizResponse {
  id: number;
  title: string;
  creatorId: number;
  creatorName: string;
  totalPoints: number;
  questionCount: number;
}

// === Task 相关 API ===

export function createTask(request: TaskRequest): Promise<TaskResponse> {
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks` 
    : `${API_BASE_URL}/api/tasks`;
  return axios.post(url, request).then(res => res.data);
}

// 修改：添加teacherId参数以匹配后端API要求
export function getTasksByCourse(courseId: number, teacherId: number): Promise<TaskResponse[]> {
  console.log(`[API调用] 获取任务: courseId=${courseId}, teacherId=${teacherId}`);
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/course/${courseId}` 
    : `${API_BASE_URL}/api/tasks/course/${courseId}`;
  return axios.get(url, {
    params: { teacherId }
  }).then(res => {
    console.log('[获取任务成功]', res.data);
    return res.data;
  }).catch(error => {
    console.error('[获取任务失败]', error);
    throw error;
  });
}

export function deleteTask(taskId: number): Promise<void> {
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/${taskId}` 
    : `${API_BASE_URL}/api/tasks/${taskId}`;
  return axios.delete(url).then(() => { });
}

// 获取单个任务详情
export function getTaskDetailById(taskId: number): Promise<TaskResponse> {
  console.log(`[API调用] 获取任务详情: taskId=${taskId}`);
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/${taskId}` 
    : `${API_BASE_URL}/api/tasks/${taskId}`;
  return axios.get(url).then(res => {
    console.log('[获取任务详情成功]', res.data);
    return res.data;
  }).catch(error => {
    console.error('[获取任务详情失败]', error);
    throw error;
  });
}

// 编辑任务 API
export function updateTask(taskId: number, request: UpdateTaskRequest): Promise<TaskResponse> {
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/${taskId}` 
    : `${API_BASE_URL}/api/tasks/${taskId}`;
  return axios.put(url, request).then(res => res.data);
}

// === TaskResource 相关 API ===

export function uploadTaskResources(
  taskId: number,
  teacherId: number,
  files: File[]
): Promise<TaskResourceResponse[]> {
  const formData = new FormData();
  files.forEach(file => {
    formData.append('files', file);
    console.log(`[上传准备] 文件名: ${file.name}, 大小: ${file.size} bytes`);
  });
  formData.append('teacherId', String(teacherId));

  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/${taskId}/resources/upload` 
    : `${API_BASE_URL}/api/tasks/${taskId}/resources/upload`;
  
  return axios
    .post(url, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    .then(res => {
      console.log('[上传成功] 服务器返回：', res.data);
      return res.data;
    })
    .catch(error => {
      console.error('[上传失败] 错误信息：', error);
      throw error;
    });
}

export function getResourcesByTask(taskId: number): Promise<TaskResourceResponse[]> {
  console.log(`[获取资源] 任务 ID: ${taskId}`);
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/${taskId}/resources` 
    : `${API_BASE_URL}/api/tasks/${taskId}/resources`;
  return axios
    .get(url)
    .then(res => {
      console.log('[获取成功] 资源列表：', res.data);
      return res.data;
    })
    .catch(error => {
      console.error('[获取失败] 错误信息：', error);
      throw error;
    });
}

// 删除任务资源
export function deleteTaskResource(resourceId: number, taskId?: number): Promise<void> {
  console.log(`[API调用] 删除任务资源: resourceId=${resourceId}`);
  // 使用正确的路径格式
  let url: string;
  if (taskId) {
    url = API_BASE_URL.endsWith('/api') 
      ? `${API_BASE_URL}/tasks/${taskId}/resources/${resourceId}`
      : `${API_BASE_URL}/api/tasks/${taskId}/resources/${resourceId}`;
  } else {
    url = API_BASE_URL.endsWith('/api') 
      ? `${API_BASE_URL}/task-resources/${resourceId}`
      : `${API_BASE_URL}/api/task-resources/${resourceId}`;
  }
    
  return axios.delete(url).then(() => {
    console.log('[删除资源成功]', resourceId);
  }).catch(error => {
    console.error('[删除资源失败]', error);
    throw error;
  });
}

// === Quiz 相关 API ===

/**
 * 解析题目内容JSON
 */
export function parseQuestionBody(body: string) {
  try {
    return JSON.parse(body);
  } catch (error) {
    console.error('解析题目内容失败:', error);
    return { question: body, options: [], answer: '', explanation: '' };
  }
}

/**
 * 获取题目类型名称
 */
export function getQuestionTypeName(type: string): string {
  const typeMap: Record<string, string> = {
    'SINGLE_CHOICE': '单选题',
    'MULTI_CHOICE': '多选题',
    'FILL_IN_BLANK': '填空题',
    'SHORT_ANSWER': '简答题'
  };
  return typeMap[type] || type;
}

/**
 * 获取难度等级名称
 */
export function getDifficultyName(difficulty: number): string {
  const difficultyMap: Record<number, string> = {
    1: '简单',
    2: '较简单',
    3: '中等',
    4: '较难',
    5: '困难'
  };
  return difficultyMap[difficulty] || `难度${difficulty}`;
}

// 获取教师可用的试卷列表
export function getAvailableQuizzes(teacherId: number, courseId?: number): Promise<QuizResponse[]> {
  // ✅ 修复：使用后端提供的专门接口
  if (courseId) {
    // 使用课程ID获取试卷列表（使用TaskController的接口）
    // ✅ 修复：使用GET请求，而不是POST
    const url = API_BASE_URL.endsWith('/api') 
      ? `${API_BASE_URL}/tasks/course/${courseId}/quizzes` 
      : `${API_BASE_URL}/api/tasks/course/${courseId}/quizzes`;
    return axios.get(url, {
      params: { teacherId }
    }).then(res => res.data);
  } else {
    // 获取教师的所有试卷（使用TaskController的接口）
    const url = API_BASE_URL.endsWith('/api') 
      ? `${API_BASE_URL}/tasks/available-quizzes` 
      : `${API_BASE_URL}/api/tasks/available-quizzes`;
    return axios.get(url, {
      params: { teacherId, courseId: courseId || undefined }
    }).then(res => res.data);
  }
}

// 获取试卷详情
export function getQuizDetail(quizId: number, teacherId: number): Promise<QuizDetailResponse> {
  // ✅ 修复：确保路径正确，避免重复 /api
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/teacher/quiz-v2/detail` 
    : `${API_BASE_URL}/api/teacher/quiz-v2/detail`;
  return axios.post(url, {
    quizId: quizId,
    teacherId: teacherId
  }).then(res => res.data);
}

// ✅ 新增：一键发布考试API
export function publishQuizAsExam(request: PublishExamRequest, teacherId: number): Promise<TaskResponse> {
  const url = API_BASE_URL.endsWith('/api') 
    ? `${API_BASE_URL}/tasks/publish-exam` 
    : `${API_BASE_URL}/api/tasks/publish-exam`;
  
  return axios.post(url, request, {
    params: { teacherId }
  }).then(res => res.data);
}