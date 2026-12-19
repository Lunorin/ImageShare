export const ROLES = {
  SHARER: 'sharer',
  ANNOTATOR: 'annotator',
  ADMIN: 'admin',
}

export const ROLE_LABELS = {
  sharer: '分享者',
  annotator: '标注者',
  admin: '管理员',
}

export const ROLE_HOME = {
  sharer: '/sharer/upload',
  annotator: '/annotator',
  admin: '/admin',
}

export function roleLabel(role) {
  return ROLE_LABELS[role] || '未知角色'
}

export function roleHome(role) {
  return ROLE_HOME[role] || '/query'
}

export function roleBadgeClass(role) {
  if (role === ROLES.SHARER) return 'sharer'
  if (role === ROLES.ANNOTATOR) return 'annotator'
  if (role === ROLES.ADMIN) return 'admin'
  return ''
}

export function hasAnyRole(userRole, roles = []) {
  return roles.includes(userRole)
}
