import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueJsx(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  // 👇 修改 server 部分
  server: {
    port: 5173, // 显式指定端口，确保和 CORS 报错中的来源一致
    proxy: {
      '/api': {
        target: 'http://localhost:8081', // 后端地址
        changeOrigin: true,              // 允许跨域
        secure: false,                   // 如果是 https 证书无效时需要忽略
        // rewrite: (path) => path.replace(/^\/api/, '/api'), // ❌ 删除这行，这是多余的
      },
    },
  },
})