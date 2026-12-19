<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Plus, Upload, Timer, Picture } from '@element-plus/icons-vue'
import { uploadImages, getMyImages, getMyImageDetail } from '@/api/sharer'
import { toIsoWithOffset, formatDateTime } from '@/utils/format'
import ImageCard from '@/components/ImageCard.vue'

const MAX_FILES = 10
const MAX_FILE_SIZE = 10 * 1024 * 1024
const IMAGE_EXT_REGEX = /\.(jpe?g|png|gif|bmp|webp)$/i
const PAGE_SIZE = 5

const uploadRef = ref(null)
const fileList = ref([])
const uploading = ref(false)
const uploadMessage = ref('')

const form = reactive({
  description: '',
  paid: false,
  paidAnnotatorId: null,
  deadline: null,
})

// 付费加急设置弹窗
const paidDialogVisible = ref(false)
const paidForm = reactive({
  paidAnnotatorId: null,
  deadline: null,
})
const paidError = ref('')

// 我上传的图像列表
const images = ref([])
const total = ref(0)
const page = ref(1)
const loadingImages = ref(false)

const readyCount = computed(
  () => fileList.value.filter((item) => item.status === 'ready').length
)

const paidSummary = computed(() => {
  if (!form.paid) return ''
  return `付费加急已启用：指定标注者 ID ${form.paidAnnotatorId}，截止时间 ${formatDateTime(form.deadline)}`
})

function disabledDate(time) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return time.getTime() < today.getTime()
}

function removeUploadFile(uploadFile) {
  const result = uploadRef.value?.handleRemove(uploadFile)
  if (result && typeof result.catch === 'function') {
    result.catch(() => {})
  }
}

let exceedWarned = false

function handleFileChange(uploadFile, uploadFiles) {
  if (uploadFile.status !== 'ready' || !uploadFile.raw) return
  const raw = uploadFile.raw
  uploadMessage.value = ''

  const isImage = raw.type ? raw.type.startsWith('image/') : IMAGE_EXT_REGEX.test(raw.name || '')
  if (!isImage) {
    ElMessage.warning(`“${raw.name}”不是支持的图像格式`)
    removeUploadFile(uploadFile)
    return
  }
  if (raw.size > MAX_FILE_SIZE) {
    ElMessage.warning(`“${raw.name}”超过 10MB，已忽略`)
    removeUploadFile(uploadFile)
    return
  }

  const list = Array.isArray(uploadFiles) ? uploadFiles : fileList.value
  const index = list.findIndex((item) => item.uid === uploadFile.uid)
  if (index >= MAX_FILES) {
    if (!exceedWarned) {
      exceedWarned = true
      ElMessage.warning(`一次最多上传 ${MAX_FILES} 张图像，多余的文件已忽略`)
      setTimeout(() => {
        exceedWarned = false
      }, 0)
    }
    removeUploadFile(uploadFile)
  }
}

// 批量上传队列：el-upload 会为每个就绪文件调用一次 http-request，
// 这里收集同一轮提交的全部文件后合并为一次 POST /images/upload。
let pendingFiles = []
let pendingResolvers = []
let pendingMetadata = []
let uploadTimer = null
let resolveBatch = null
let uploadFailed = false

function handleHttpRequest(options) {
  return new Promise((resolve, reject) => {
    pendingFiles.push(options.file)
    pendingResolvers.push({ resolve, reject })
    if (!uploadTimer) {
      uploadTimer = setTimeout(flushUploadQueue, 0)
    }
  })
}

async function flushUploadQueue() {
  uploadTimer = null
  const files = pendingFiles
  const resolvers = pendingResolvers
  const metadata = pendingMetadata
  pendingFiles = []
  pendingResolvers = []
  pendingMetadata = []

  try {
    const data = await uploadImages(files, metadata)
    const uploaded = Array.isArray(data?.images) ? data.images : []
    resolvers.forEach((item, index) => item.resolve({ ...data, image: uploaded[index] }))
  } catch (error) {
    uploadFailed = true
    resolvers.forEach((item) => item.reject(error))
  } finally {
    if (typeof resolveBatch === 'function') {
      const callback = resolveBatch
      resolveBatch = null
      callback()
    }
  }
}
function openPaidDialog() {
  if (uploading.value) return
  paidError.value = ''
  paidForm.paidAnnotatorId = form.paidAnnotatorId
  paidForm.deadline = form.deadline
  paidDialogVisible.value = true
}

function confirmPaid() {
  paidError.value = ''
  const annotatorId = Number(paidForm.paidAnnotatorId)
  if (!Number.isInteger(annotatorId) || annotatorId <= 0) {
    paidError.value = '请输入有效的标注者用户 ID'
    return
  }
  if (!paidForm.deadline) {
    paidError.value = '请选择标注截止时间'
    return
  }
  const deadline = paidForm.deadline instanceof Date ? paidForm.deadline : new Date(paidForm.deadline)
  if (Number.isNaN(deadline.getTime()) || deadline.getTime() <= Date.now()) {
    paidError.value = '标注截止时间需晚于当前时间'
    return
  }
  form.paid = true
  form.paidAnnotatorId = annotatorId
  form.deadline = deadline
  paidDialogVisible.value = false
}

function cancelPaid() {
  form.paid = false
  form.paidAnnotatorId = null
  form.deadline = null
}

async function handleUpload() {
  if (uploading.value) return
  uploadMessage.value = ''

  const readyFiles = fileList.value.filter((item) => item.status === 'ready' && item.raw)
  if (!readyFiles.length) {
    ElMessage.warning('请先选择要上传的图像')
    return
  }

  const description = form.description.trim()
  if (!description) {
    ElMessage.warning('请填写图像基本情况')
    return
  }

  let paidPayload = null
  if (form.paid) {
    const annotatorId = Number(form.paidAnnotatorId)
    if (!Number.isInteger(annotatorId) || annotatorId <= 0) {
      ElMessage.warning('请重新设置付费加急的标注者 ID')
      openPaidDialog()
      return
    }
    const deadline = form.deadline instanceof Date ? form.deadline : new Date(form.deadline)
    if (!deadline || Number.isNaN(deadline.getTime()) || deadline.getTime() <= Date.now()) {
      ElMessage.warning('付费加急的截止时间需晚于当前时间，请重新设置')
      openPaidDialog()
      return
    }
    paidPayload = {
      paidAnnotatorId: annotatorId,
      deadline: toIsoWithOffset(deadline),
    }
  }

  const metadata = readyFiles.map(() => ({
    description,
    annotationMode: form.paid ? 'paid' : 'free',
    paidAnnotatorId: form.paid ? paidPayload.paidAnnotatorId : null,
    deadline: form.paid ? paidPayload.deadline : null,
  }))

  if (!uploadRef.value) {
    ElMessage.error('上传组件尚未就绪，请稍后重试')
    return
  }

  const count = readyFiles.length
  uploading.value = true
  uploadFailed = false
  pendingMetadata = metadata

  const batchComplete = new Promise((resolve) => {
    resolveBatch = resolve
  })

  try {
    uploadRef.value.submit()
    nextTick(() => {
      // 兜底：若 el-upload 未触发任何 http-request，避免上传状态一直挂起
      if (!uploadTimer && pendingFiles.length === 0 && typeof resolveBatch === 'function') {
        uploadFailed = true
        const callback = resolveBatch
        resolveBatch = null
        callback()
      }
    })
    await batchComplete
    await nextTick()
    if (uploadFailed) return

    uploadRef.value?.clearFiles()
    fileList.value = []
    form.description = ''
    cancelPaid()
    paidDialogVisible.value = false

    uploadMessage.value = `成功上传 ${count} 张图像`
    ElMessage.success(`成功上传 ${count} 张图像`)
    page.value = 1
    await loadImages()
  } catch (error) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

async function loadImages() {
  loadingImages.value = true
  try {
    const data = await getMyImages({ page: page.value, size: PAGE_SIZE })
    const list = Array.isArray(data?.list) ? data.list : []
    total.value = Number(data?.total) || 0

    // 4.2 列表接口未返回 imageUrl 时，静默补充详情中的缩略图地址
    const enriched = await Promise.all(
      list.map(async (item) => {
        if (item.imageUrl) return item
        try {
          const detail = await getMyImageDetail(item.id, { silent: true })
          return { ...item, imageUrl: detail?.imageUrl || detail?.url || '' }
        } catch (error) {
          return item
        }
      })
    )
    images.value = enriched

    const lastPage = Math.max(1, Math.ceil(total.value / PAGE_SIZE))
    if (!enriched.length && page.value > lastPage) {
      page.value = lastPage
      await loadImages()
    }
  } catch (error) {
    images.value = []
  } finally {
    loadingImages.value = false
  }
}

async function handlePageChange(newPage) {
  page.value = newPage
  await loadImages()
}

onMounted(() => {
  loadImages()
})

</script>

<template>
  <div class="panel">
    <div class="panel-header">
      <h2>上传图像</h2>
      <span class="badge">批量上传 · 最多 10 张</span>
    </div>

    <div class="upload-grid">
      <!-- 左侧：图像选择 / 拖拽预览 -->
      <div class="upload-preview-cell">
        <el-upload
          ref="uploadRef"
          v-model:file-list="fileList"
          class="upload-area"
          drag
          multiple
          accept="image/*"
          :auto-upload="false"
          :disabled="uploading"
          :http-request="handleHttpRequest"
          :on-change="handleFileChange"
        >
          <div class="upload-preview">
            <el-icon><UploadFilled /></el-icon>
            <p>点击或拖拽图像到此处</p>
            <span class="btn upload-pick-btn">
              <el-icon><Plus /></el-icon>
              选择文件
            </span>
            <span class="small-note" style="margin-top: 0">
              支持 JPG / PNG / GIF，单张不超过 10MB
            </span>
          </div>
        </el-upload>
        <p v-if="readyCount > 0" class="files-tip">
          已选择 {{ readyCount }} 张图像，将共用右侧同一份描述与标注设置
        </p>
      </div>

      <!-- 右侧：元数据表单 -->
      <div>
        <div class="form-group">
          <label for="uploadDescription">图像基本情况 <span class="required">*</span></label>
          <el-input
            id="uploadDescription"
            v-model="form.description"
            type="textarea"
            class="desc-textarea"
            :rows="5"
            maxlength="500"
            show-word-limit
            resize="vertical"
            placeholder="描述这张图像（拍摄时间、地点、内容等）"
            :disabled="uploading"
          />
        </div>

        <div class="upload-actions">
          <el-button type="primary" class="btn" :loading="uploading" @click="handleUpload">
            <el-icon v-if="!uploading"><Upload /></el-icon>
            {{ uploading ? '上传中...' : '上传' }}
          </el-button>
          <el-button class="btn btn-outline" :disabled="uploading" @click="openPaidDialog">
            <el-icon><Timer /></el-icon>
            {{ form.paid ? '修改付费加急标注' : '要求付费加急标注' }}
          </el-button>
        </div>

        <p v-if="form.paid" class="files-tip" style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
          <el-icon color="#b45309"><Timer /></el-icon>
          <span>{{ paidSummary }}</span>
          <el-button link type="danger" size="small" :disabled="uploading" @click="cancelPaid">取消</el-button>
        </p>

        <p class="small-note">
          上传后图像将进入待标注池：免费标注随机分配给标注者；付费标注指定已授权标注者并限时完成。
        </p>

        <div v-if="uploadMessage" class="error-msg success">{{ uploadMessage }}</div>
      </div>
    </div>

    <!-- 最近上传的图像 -->
    <h3 class="recent-title" style="margin-top: 28px">
      <el-icon><Picture /></el-icon>
      最近上传
    </h3>

    <div v-loading="loadingImages" class="image-list" style="min-height: 80px">
      <ImageCard v-for="image in images" :key="image.id" :image="image" />
      <div v-if="!loadingImages && images.length === 0" class="empty-state">
        还没有上传过图像，先选几张图像试试吧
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

    <!-- 付费加急标注设置弹窗 -->
    <el-dialog
      v-model="paidDialogVisible"
      title="要求付费加急标注"
      width="440px"
      :close-on-click-modal="false"
      :close-on-press-escape="!uploading"
      append-to-body
    >
      <div class="paid-dialog-body dialog-form">
        <p class="text-muted" style="font-size: 0.85rem; line-height: 1.5; margin-bottom: 16px">
          付费加急会将所选图像指定给该标注者并限时完成标注，请填写已授权标注者的用户 ID（可向管理员获取）。
        </p>
        <div class="form-group">
          <label for="paidAnnotatorId">指定标注者 ID <span class="required">*</span></label>
          <el-input-number
            id="paidAnnotatorId"
            v-model="paidForm.paidAnnotatorId"
            :min="1"
            :step="1"
            :precision="0"
            controls-position="right"
            placeholder="请输入已授权标注者的用户 ID"
            :disabled="uploading"
          />
        </div>
        <div class="form-group">
          <label for="paidDeadline">标注截止时间 <span class="required">*</span></label>
          <el-date-picker
            id="paidDeadline"
            v-model="paidForm.deadline"
            class="date-picker"
            type="datetime"
            placeholder="选择截止时间"
            format="YYYY-MM-DD HH:mm"
            :disabled-date="disabledDate"
            :disabled="uploading"
          />
        </div>
        <div v-if="paidError" class="error-msg dialog-error">{{ paidError }}</div>
      </div>
      <template #footer>
        <el-button class="btn btn-outline btn-sm" @click="paidDialogVisible = false">取消</el-button>
        <el-button class="btn btn-sm" :disabled="uploading" @click="confirmPaid">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

