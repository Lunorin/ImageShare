<script setup>
import { onMounted, ref } from 'vue'
import { Search, Picture } from '@element-plus/icons-vue'
import { getPublicImages } from '@/api/public'
import { resolveFileUrl, formatDate } from '@/utils/format'

const PAGE_SIZE = 9
const PREVIEW_LIMIT = 2

const keyword = ref('')
const appliedKeyword = ref('')
const images = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
let imagesRequestId = 0

async function loadImages() {
  const requestId = ++imagesRequestId
  loading.value = true
  try {
    const params = { page: page.value, size: PAGE_SIZE }
    if (appliedKeyword.value) params.keyword = appliedKeyword.value

    const data = await getPublicImages(params)
    if (requestId !== imagesRequestId) return

    images.value = Array.isArray(data?.list) ? data.list : []
    total.value = Number(data?.total) || 0

    const lastPage = Math.max(1, Math.ceil(total.value / PAGE_SIZE))
    if (!images.value.length && page.value > lastPage) {
      page.value = lastPage
      await loadImages()
    }
  } catch (error) {
    if (requestId === imagesRequestId) {
      images.value = []
      total.value = 0
    }
  } finally {
    if (requestId === imagesRequestId) loading.value = false
  }
}

function handleSearch() {
  appliedKeyword.value = keyword.value.trim()
  page.value = 1
  loadImages()
}

function handleClear() {
  appliedKeyword.value = ''
  page.value = 1
  loadImages()
}

async function handlePageChange(newPage) {
  page.value = newPage
  await loadImages()
}

function getAnnotationList(image) {
  return Array.isArray(image?.annotations) ? image.annotations : []
}

function getPreviewAnnotations(image) {
  return getAnnotationList(image).slice(0, PREVIEW_LIMIT)
}

function getAnnotationTotal(image) {
  return getAnnotationList(image).length
}

onMounted(() => {
  loadImages()
})
</script>

<template>
  <div class="panel">
    <div class="panel-header">
      <h2>图像查询</h2>
      <span class="badge">公共浏览 · 已去除分享者个人信息</span>
    </div>

    <div class="query-filters">
      <el-input
        v-model="keyword"
        placeholder="搜索图像描述或标注内容..."
        clearable
        :disabled="loading"
        @keyup.enter="handleSearch"
        @clear="handleClear"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button type="primary" class="btn btn-sm" :loading="loading" @click="handleSearch">
        <el-icon v-if="!loading"><Search /></el-icon>
        筛选
      </el-button>
      <span class="small-note" style="margin-top: 0">共 {{ total }} 张符合条件的图像</span>
    </div>

    <div v-loading="loading" class="gallery-wrap" style="min-height: 120px">
      <div v-if="!loading && images.length === 0" class="empty-state">
        <el-empty description="未找到相关图像，换个关键词试试" :image-size="90" />
      </div>

      <div v-else class="gallery">
        <article v-for="image in images" :key="image.id" class="gallery-card">
          <div class="card-img">
            <el-image
              v-if="resolveFileUrl(image.imageUrl)"
              :src="resolveFileUrl(image.imageUrl)"
              :preview-src-list="[resolveFileUrl(image.imageUrl)]"
              fit="cover"
              lazy
              preview-teleported
              hide-on-click-modal
            >
              <template #error>
                <el-icon><Picture /></el-icon>
              </template>
            </el-image>
            <el-icon v-else><Picture /></el-icon>
          </div>

          <div class="card-body">
            <h3 :title="image.description || `图像 #${image.id}`">
              {{ image.description || `图像 #${image.id}` }}
            </h3>
            <p class="meta-text">
              图像 #{{ image.id }} · 共 {{ getAnnotationTotal(image) }} 条解释性标注
            </p>

            <div v-if="getPreviewAnnotations(image).length" class="annotation-preview">
              <p
                v-for="(annotation, index) in getPreviewAnnotations(image)"
                :key="annotation.id ?? `${image.id}-${index}`"
              >
                <span v-if="annotation.angle" class="preview-label">{{ annotation.angle }}</span>
                {{ annotation.content }}
                <span v-if="annotation.createdAt" class="preview-date">
                  {{ formatDate(annotation.createdAt) }}
                </span>
              </p>
            </div>
            <p v-else class="more-note">暂无解释性标注</p>

            <p v-if="getAnnotationTotal(image) > PREVIEW_LIMIT" class="more-note">
              共 {{ getAnnotationTotal(image) }} 条标注，仅展示前 {{ PREVIEW_LIMIT }} 条
            </p>
          </div>
        </article>
      </div>
    </div>

    <div v-if="total > PAGE_SIZE" class="list-pagination">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="PAGE_SIZE"
        :current-page="page"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

