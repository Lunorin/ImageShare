import request from '@/utils/request'

// 5.1 我的标注任务列表
export function getTasks(params) {
  return request.get('/annotator/tasks', { params })
}

// 5.2 任务详情
export function getTaskDetail(imageId) {
  return request.get(`/annotator/tasks/${imageId}`)
}

// 5.3 添加解释性标注（同一图像可多次调用）
export function addAnnotation(imageId, data) {
  return request.post(`/images/${imageId}/annotations`, data)
}

// 5.4 获取某图像标注列表
export function getAnnotations(imageId) {
  return request.get(`/images/${imageId}/annotations`)
}
