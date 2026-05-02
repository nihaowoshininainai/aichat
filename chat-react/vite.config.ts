import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

/**
 * Vite配置文件
 * 配置代理解决跨域问题，将API请求代理到后端服务器
 */
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      // 代理所有 /auth 和 /chat 开头的请求到后端
      '/auth': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/chat': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/secured': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
