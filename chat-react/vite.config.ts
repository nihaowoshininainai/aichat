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
      // 统一代理配置：所有 /api 开头的请求都代理到后端
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        // 去掉 /api 前缀，还原为原始路径
        rewrite: (path) => path.replace(/^\/api/, ''),
        // SSE流式响应需要特殊配置
        configure: (proxy, _options) => {
          proxy.on('proxyRes', (proxyRes, req, res) => {
            // 确保SSE流式响应不被buffer
            if (proxyRes.headers['content-type']?.includes('text/event-stream')) {
              res.flushHeaders();
            }
          });
        },
      },
    },
  },
})
