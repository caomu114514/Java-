import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * Axios HTTP 请求统一封装与响应拦截器
 *
 * 【文件定位与前后端对接关系】：
 * 整个前端所有接口请求（src/api/finance.js）的底层通道，直接对接后端的统一响应类 Result.java
 * 和全局异常处理器 GlobalExceptionHandler.java。
 *
 * 1. baseURL: '/api' —— 所有请求自动加上 '/api' 前缀，在开发环境下由 vite.config.js 代理转发到后端 http://localhost:8081/api。
 * 2. 响应拦截器（request.interceptors.response.use）：
 *    后端所有 Controller 返回的 JSON 结构都是 { code: 200/400/500, message: "...", data: ... }：
 *    - 当 res.code === 200 时：代表业务成功，直接把 res（含 data）返回给调用它的 Vue 页面；
 *    - 当 res.code !== 200 时（例如后端 BusinessException 或数据库异常返回 400/500）：
 *      自动调用 Element Plus 的 ElMessage.error(msg) 在页面顶部弹出红色错误提示，并 reject 中断后续代码，
 *      这样各个 Vue 页面里就不需要重复写 if (res.code !== 200) 判断错误了！
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 12000
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    // 对应后端 Result.success(...) 返回的 code = 200
    if (res && res.code === 200) {
      return res
    }
    // 对应后端 GlobalExceptionHandler 捕获业务异常/参数校验异常返回的 code = 400 或 500
    const msg = (res && res.message) || '请求处理失败'
    ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  },
  (error) => {
    // 网络层错误（如后端 Spring Boot 未启动、请求超时等）
    const msg = error.response?.data?.message || '网络连接异常，请确认后端服务已启动'
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default request
