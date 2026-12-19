import request from '@/utils/request'

// 6.1 公共图像列表 / 搜索
export function getPublicImages(params) {
  return request.get('/public/images', { params })
}

// 6.2 公共图像详情
export function getPublicImageDetail(imageId) {
  return request.get(`/public/images/${imageId}`)
}
