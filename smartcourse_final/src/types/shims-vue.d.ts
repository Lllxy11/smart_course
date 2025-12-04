// src/types/shims-vue.d.ts
declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<{}, {}, any>
  export default component
}

// Element Plus 类型声明
declare module 'element-plus' {
  import type { ElMessage as ElMessageType } from 'element-plus'
  import type { ElMessageBox as ElMessageBoxType } from 'element-plus'
  import type { ElNotification as ElNotificationType } from 'element-plus'
  
  export const ElMessage: typeof ElMessageType
  export const ElMessageBox: typeof ElMessageBoxType
  export const ElNotification: typeof ElNotificationType
  
  // 导出所有其他类型
  export * from 'element-plus'
}