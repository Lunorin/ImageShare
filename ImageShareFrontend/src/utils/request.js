import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearAuthStorage } from '@/utils/auth'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 20000,
})

// 请求拦截：统一注入 JWT Token
service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

function createError(message, code) {
  const error = new Error(message || '请求失败')
  error.code = code
  return error
}

let redirectingToLogin = false

async function handleUnauthorized() {
  if (redirectingToLogin) return
  redirectingToLogin = true
  clearAuthStorage()
  try {
    const [{ useAuthStore }, { default: router }] = await Promise.all([
      import('@/stores/auth'),
      import('@/router'),
    ])
    const authStore = useAuthStore()
    authStore.resetAuth()

    const current = router.currentRoute.value
    if (current.path !== '/login') {
      const needsRedirect = current.fullPath && current.fullPath !== '/' && current.meta.requiresAuth !== false
      await router.replace({
        path: '/login',
        query: needsRedirect ? { redirect: current.fullPath } : {},
      })
    }
  } catch (error) {
    // 路由尚未就绪时忽略跳转异常
  } finally {
    redirectingToLogin = false
  }
}

function handleBusinessError(payload, config = {}) {
  const code = payload?.code
  const message = payload?.message || '请求失败'

  if (code === 40101) {
    if (!config.silent) ElMessage.error(message)
    handleUnauthorized()
  } else if (code === 40301) {
    if (!config.silent) ElMessage.error(message || '无权限访问')
  } else if (!config.silent) {
    ElMessage.error(message)
  }

  return Promise.reject(createError(message, code))
}

// 响应拦截：统一解包 { code, message, data } 并处理错误
service.interceptors.response.use(
  (response) => {
    const res = response.data
    // 非统一响应结构时直接返回
    if (res === null || typeof res !== 'object' || typeof res.code === 'undefined') {
      return res
    }
    if (res.code === 0) {
      return res.data
    }
    return handleBusinessError(res, response.config)
  },
  (error) => {
    const response = error.response
    const payload = response?.data
    const code = payload?.code
    const config = error.config || {}
    let message = payload?.message
    if (!message) {
      message = error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络异常，请稍后重试'
    }

    if (response?.status === 401 || code === 40101) {
      if (!config.silent) ElMessage.error(message || '未登录或 Token 无效')
      handleUnauthorized()
    } else if (response?.status === 403 || code === 40301) {
      if (!config.silent) ElMessage.error(message || '无权限访问')
    } else if (!config.silent) {
      ElMessage.error(message)
    }

    return Promise.reject(createError(message, code))
  }
)

export default service
