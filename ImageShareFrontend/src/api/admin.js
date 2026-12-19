import request from '@/utils/request'

// 3.1 用户列表
export function getUsers(params) {
  return request.get('/admin/users', { params })
}

// 3.2 创建标注者账户
export function createAnnotator(data) {
  return request.post('/admin/users/annotator', data)
}

// 3.3 授权 / 停用用户
export function authorizeUser(id, authorized) {
  return request.put(`/admin/users/${id}/authorize`, { authorized })
}

// 3.4 执行全量备份
export function runBackup() {
  return request.post('/admin/backup')
}

// 3.5 备份记录
export function getBackups(params) {
  return request.get('/admin/backups', { params })
}
