import request from '@/utils/request'

// 2.1 登录（role 必须与用户实际角色一致）
export function login(data) {
  return request.post('/auth/login', data, { silent: true })
}

// 2.2 获取当前用户
export function getMe() {
  return request.get('/auth/me')
}

// 2.3 退出登录
export function logout() {
  return request.post('/auth/logout')
}

// 2.4 注册分享者
export function register(data) {
  return request.post('/auth/register', data, { silent: true })
}
