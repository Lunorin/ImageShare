<script setup>
import { formatDate, formatDateTime } from '@/utils/format'

defineProps({
  annotations: {
    type: Array,
    default: () => [],
  },
  emptyText: {
    type: String,
    default: '暂无解释性标注',
  },
})
</script>

<template>
  <div class="annotation-list">
    <div v-if="!annotations || annotations.length === 0" class="timeline-empty">
      {{ emptyText }}
    </div>
    <div
      v-for="(item, index) in annotations"
      :key="item.id ?? `${item.createdAt || 'annotation'}-${index}`"
      class="annotation-item"
    >
      <div class="date">{{ formatDate(item.createdAt) }}</div>
      <div class="annotation-content">
        <span v-if="item.angle" class="angle-tag">{{ item.angle }}</span>
        <p>{{ item.content }}</p>
        <span class="annotation-meta">
          {{ item.annotatorDisplayName || '匿名标注者' }} · {{ formatDateTime(item.createdAt) }}
        </span>
      </div>
    </div>
  </div>
</template>
