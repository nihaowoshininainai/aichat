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
      // 代理所有后端API请求到后端
      '/auth': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/chat': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        // SSE流式响应需要特殊配置
        ws: true,
        configure: (proxy, _options) => {
          proxy.on('proxyRes', (proxyRes, req, res) => {
            // 确保SSE流式响应不被buffer
            if (proxyRes.headers['content-type']?.includes('text/event-stream')) {
              res.flushHeaders();
            }
          });
        },
      },
      '/conversations': {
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
