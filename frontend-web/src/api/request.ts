import axios, { type AxiosInstance, type AxiosRequestConfig, type InternalAxiosRequestConfig } from 'axios'
import { showToast } from 'vant'
import { getToken, removeToken } from '@/utils/storage'
import type { ApiResponse } from './types'

// 后端登录失效码
const CODE_AUTH_EXPIRED = 4010
// 登录失败（用户名或密码错误）
const CODE_BAD_CREDENTIALS = 4002

// 创建 axios 实例，baseURL 走 Vite 代理 /api -> http://localhost:8080
const service: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截：自动添加 Bearer token
service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 是否正在处理登录失效，避免重复弹窗/跳转
let isHandlingAuthExpired = false

// 响应拦截：解包 data，处理 4010
// 返回 any 以兼容解包后的 data（非标准 AxiosResponse），由 request<T> 再断言
service.interceptors.response.use(
  (response): any => {
    const body = response.data as ApiResponse<unknown>
    // 非后端统一结构（如文件下载），直接返回
    if (body === null || typeof body !== 'object' || body.code === undefined) {
      return response
    }
    if (body.code === 0) {
      // 成功：返回 data 部分
      return body.data
    }
    // 登录失效：清 token 跳登录
    if (body.code === CODE_AUTH_EXPIRED) {
      handleAuthExpired()
      return Promise.reject(new Error(body.message || '登录已失效'))
    }
    // 登录失败（密码错误等）：只 toast，不清 token
    if (body.code === CODE_BAD_CREDENTIALS) {
      showToast(body.message || '用户名或密码错误')
      return Promise.reject(new Error(body.message || '用户名或密码错误'))
    }
    // 其它业务错误：toast 提示
    showToast(body.message || '请求失败')
    return Promise.reject(new Error(body.message || '请求失败'))
  },
  (error): any => {
    // HTTP 层错误
    const msg = error?.response?.data?.message || error.message || '网络异常'
    // 后端可能在 401 响应体里返回 4010
    const code = error?.response?.data?.code
    if (code === CODE_AUTH_EXPIRED) {
      handleAuthExpired()
    } else if (code === CODE_BAD_CREDENTIALS) {
      showToast(msg)
    } else {
      showToast(msg)
    }
    return Promise.reject(error)
  }
)

// 处理登录失效：清 token，跳首页并触发登录弹窗
function handleAuthExpired() {
  if (isHandlingAuthExpired) return
  isHandlingAuthExpired = true
  removeToken()
  // 通过全局事件通知 Profile 页打开登录弹窗
  // （Toast 改为弹窗内提示，避免与登录 modal 重叠产生"白框"观感）
  window.dispatchEvent(new CustomEvent('auth-expired', {
    detail: { message: '登录已失效，请重新登录' }
  }))
  // 跳回首页
  if (location.hash.indexOf('#/') === 0) {
    location.hash = '#/'
  } else if (location.pathname !== '/') {
    location.href = '/'
  }
  setTimeout(() => {
    isHandlingAuthExpired = false
  }, 1500)
}

// 封装 request：返回解包后的 data（Promise<T>）
export function request<T = unknown>(config: AxiosRequestConfig): Promise<T> {
  return service(config) as unknown as Promise<T>
}

export default service
