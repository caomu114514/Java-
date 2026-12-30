import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

/**
 * Vite 前端工程构建与本地开发服务器配置文件
 *
 * 【文件作用与前后端连接桥梁】：
 * 1. 加载 @vitejs/plugin-vue 插件以编译 .vue 单文件组件。
 * 2. 配置 '@' 路径别名指向 'src/' 目录（例如 import request from '@/utils/request'）。
 * 3. 配置前端开发服务器监听端口（5375），以及核心的 '/api' 反向代理：
 *    当浏览器在 http://localhost:5375 发起 '/api/stats/dashboard' 请求时，
 *    Vite 开发服务器会自动把请求转发给后端 Spring Boot 服务 http://localhost:8081/api/stats/dashboard，
 *    从而完美对接后端的 application.yml (server.port: 8081)。
 */
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5375,
    open: false,
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true
      }
    }
  }
})
