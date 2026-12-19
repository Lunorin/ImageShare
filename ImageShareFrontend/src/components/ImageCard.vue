<script setup>
import { computed } from 'vue'
import { resolveFileUrl, formatDate, imageStatusText } from '@/utils/format'

const props = defineProps({
  image: {
    type: Object,
    required: true,
  },
})

const imageUrl = computed(() => {
  const image = props.image || {}
  return resolveFileUrl(image.imageUrl || image.url || image.thumbnailUrl || '')
})

const title = computed(() => {
  const image = props.image || {}
  return image.description || image.title || `图像 #${image.id ?? '--'}`
})

const isPaid = computed(() => props.image?.annotationMode === 'paid')

const tagText = computed(() =>
  isPaid.value ? '付费标注 · 指定标注者限时' : '免费标注 · 随机分配'
)

const metaText = computed(() => {
  const image = props.image || {}
  const parts = []
  if (image.createdAt) parts.push(formatDate(image.createdAt))
  if (image.status) parts.push(imageStatusText(image.status))
  if (image.annotationCount !== undefined && image.annotationCount !== null) {
    parts.push(`${image.annotationCount} 条标注`)
  }
  return parts.join(' · ')
})
</script>

<template>
  <div class="image-card">
    <div class="image-thumb">
      <el-image v-if="imageUrl" class="thumb-img" :src="imageUrl" fit="cover" lazy>
        <template #error>
          <el-icon><Picture /></el-icon>
        </template>
      </el-image>
      <el-icon v-else><Picture /></el-icon>
    </div>
    <div class="image-info">
      <h4 :title="title">{{ title }}</h4>
      <p v-if="metaText">{{ metaText }}</p>
      <span class="tag" :class="{ paid: isPaid }">{{ tagText }}</span>
    </div>
  </div>
</template>
