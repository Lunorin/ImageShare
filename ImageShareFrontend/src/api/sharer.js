import request from '@/utils/request'

// 4.1 上传图像（支持多张）
// files: File[]；metadata: 与 files 顺序一致的元数据数组
export function uploadImages(files, metadata) {
  const formData = new FormData()
  files.forEach((file) => {
    formData.append('files', file)
  })
  formData.append('metadata', JSON.stringify(metadata || []))
  return request.post('/images/upload', formData)
}

// 4.2 我上传的图像列表
export function getMyImages(params) {
  return request.get('/sharer/images', { params })
}

// 4.3 查看自己图像详情
export function getMyImageDetail(imageId, config) {
  return request.get(`/sharer/images/${imageId}`, config)
}
