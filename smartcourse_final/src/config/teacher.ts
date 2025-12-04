// 该配置文件用于题库/组卷等需要教师身份的场景
// 通过 Pinia 的 authStore 或本地缓存动态获取 teacherId
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const getTeacherIdFromStorage = () => {
  try {
    const cached = localStorage.getItem('user')
    if (!cached) return 0

    const parsed = JSON.parse(cached)
    return Number(parsed?.teacherId ?? 0)
  } catch (error) {
    console.warn('[teacher-config] Failed to parse cached user', error)
    return 0
  }
}

export const getTeacherId = (): number => {
  const fromStore = Number(authStore?.teacherId ?? 0)
  if (fromStore) return fromStore

  return getTeacherIdFromStorage() || 0
}

// 兼容旧逻辑：如果调用方仍然使用常量，则退化为当前可用的 teacherId
export const TEACHER_ID = getTeacherId()

// 使用说明：
// 1. 优先从 Pinia 的 authStore 读取登录教师 ID
// 2. 如未登录或刷新后尚未恢复状态，则尝试从 localStorage 的 user 中恢复
// 3. 若仍无法获取，则返回 0，调用方需自行处理未登录场景
