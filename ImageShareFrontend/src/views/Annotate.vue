<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Picture, Promotion } from '@element-plus/icons-vue'
import { getTasks, getTaskDetail, addAnnotation } from '@/api/annotator'
import {
  formatDateTime,
  formatMonth,
  imageStatusText,
  resolveFileUrl,
} from '@/utils/format'
import AnnotateTimeline from '@/components/AnnotateTimeline.vue'

const PAGE_SIZE = 10

const filterOptions = [
  { value: 'pending', label: '待标注' },
  { value: 'done', label: '已完成' },
  { value: 'all', label: '全部' },
]

const filter = ref('pending')
const tasks = ref([])
const total = ref(0)
const page = ref(1)
const loadingTasks = ref(false)
const pendingCount = ref(0)
const selectedId = ref(null)
const detail = ref(null)
const loadingDetail = ref(false)
const submitting = ref(false)

const angleOptions = ['构图', '色彩', '情感', '主题', '光影', '技术']
const annotationForm = reactive({
  angle: '',
  content: '',
})

const annotations = computed(() =>
  Array.isArray(detail.value?.annotations) ? detail.value.annotations : []
)
const imageUrl = computed(() => resolveFileUrl(detail.value?.imageUrl || ''))
const sharer = computed(() => detail.value?.sharer || {})
const avatarText = computed(() => {
  const name = sharer.value.displayName || sharer.value.username || '分'
  return String(name).trim().charAt(0).toUpperCase() || '分'
})
const sharerSubtitle = computed(() => {
  const info = sharer.value
  const parts = [info.bio || '暂无简介']
  if (info.registeredAt) parts.push(`注册于 ${formatMonth(info.registeredAt)}`)
  return parts.join(' · ')
})

async function loadPendingCount() {
  try {
    const data = await getTasks({ status: 'pending', page: 1, size: 1 })
    pendingCount.value = Number(data?.total) || 0
  } catch (error) {
    // 错误提示已由请求拦截器统一处理
  }
}

async function loadDetail(imageId) {
  if (!imageId) {
    detail.value = null
    return
  }
  loadingDetail.value = true
  try {
    const data = await getTaskDetail(imageId)
    if (selectedId.value === imageId) {
      detail.value = data || null
    }
  } catch (error) {
    if (selectedId.value === imageId) {
      detail.value = null
    }
  } finally {
    if (selectedId.value === imageId) {
      loadingDetail.value = false
    }
  }
}

let tasksRequestId = 0

async function loadTasks() {
  const requestId = ++tasksRequestId
  loadingTasks.value = true
  try {
    const params = { page: page.value, size: PAGE_SIZE }
    if (filter.value !== 'all') params.status = filter.value

    const data = await getTasks(params)
    if (requestId !== tasksRequestId) return

    const list = Array.isArray(data?.list) ? data.list : []
    tasks.value = list
    total.value = Number(data?.total) || 0

    const lastPage = Math.max(1, Math.ceil(total.value / PAGE_SIZE))
    if (!list.length && page.value > lastPage) {
      page.value = lastPage
      await loadTasks()
      return
    }

    if (!list.length) {
      selectedId.value = null
      detail.value = null
      loadingDetail.value = false
      return
    }

    const targetId = list.some((task) => task.imageId === selectedId.value)
      ? selectedId.value
      : list[0].imageId
    if (selectedId.value !== targetId) {
      detail.value = null
    }
    selectedId.value = targetId
    await loadDetail(targetId)
  } catch (error) {
    if (requestId === tasksRequestId) {
      tasks.value = []
      total.value = 0
      selectedId.value = null
      detail.value = null
    }
  } finally {
    if (requestId === tasksRequestId) loadingTasks.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadPendingCount(), loadTasks()])
}

async function selectTask(task) {
  if (!task || task.imageId === selectedId.value) return
  selectedId.value = task.imageId
  detail.value = null
  annotationForm.angle = ''
  annotationForm.content = ''
  await loadDetail(task.imageId)
}

function handleFilterChange() {
  page.value = 1
  loadTasks()
}

async function handlePageChange(newPage) {
  page.value = newPage
  await loadTasks()
}
async function submitAnnotation() {
  if (submitting.value) return
  const imageId = selectedId.value
  if (!imageId) {
    ElMessage.warning('请先选择一张图像')
    return
  }
  const content = annotationForm.content.trim()
  if (!content) {
    ElMessage.warning('请填写解释性标注内容')
    return
  }
  const angle = typeof annotationForm.angle === 'string' ? annotationForm.angle.trim() : ''
  const payload = { content }
  if (angle) payload.angle = angle

  submitting.value = true
  try {
    await addAnnotation(imageId, payload)
    ElMessage.success('标注添加成功')
    annotationForm.content = ''
    annotationForm.angle = ''
    // 刷新待标注数量与任务列表；选中项仍存在时会自动重新拉取任务详情
    await refreshAll()
  } catch (error) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  refreshAll()
})

</script>

<template>
  <div class="panel">
    <div class="panel-header">
      <h2>标注工作台</h2>
      <span class="badge">你当前有 {{ pendingCount }} 个待标注任务</span>
    </div>

    <div class="annotation-layout">
      <!-- 左侧：待标注图像列表 -->
      <aside v-loading="loadingTasks" class="image-selector">
        <div class="selector-filter">
          <el-radio-group v-model="filter" @change="handleFilterChange">
            <el-radio-button
              v-for="option in filterOptions"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </el-radio-button>
          </el-radio-group>
        </div>

        <div
          v-for="task in tasks"
          :key="task.imageId"
          :class="['selector-item', { active: task.imageId === selectedId }]"
          @click="selectTask(task)"
        >
          <div class="thumb">
            <el-image
              v-if="resolveFileUrl(task.imageUrl)"
              class="thumb-img"
              :src="resolveFileUrl(task.imageUrl)"
              fit="cover"
              lazy
            />
            <el-icon v-else><Picture /></el-icon>
          </div>
          <div class="meta">
            <h4 :title="task.description || `任务 #${task.imageId}`">
              {{ task.description || `任务 #${task.imageId}` }}
            </h4>
            <p>
              {{ task.sharer?.displayName ? `分享者: ${task.sharer.displayName}` : '匿名分享者' }}
              · {{ imageStatusText(task.status) }}
            </p>
            <p>
              标注 {{ task.annotationCount ?? 0 }} 条
              <template v-if="task.deadline"> · 截止 {{ formatDateTime(task.deadline) }}</template>
            </p>
          </div>
        </div>

        <div v-if="!loadingTasks && tasks.length === 0" class="empty-state">
          暂无任务，可切换上方状态查看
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
      </aside>

      <!-- 右侧：图像详情与标注 -->
      <section v-loading="loadingDetail" class="annotation-detail">
        <template v-if="detail">
          <div class="detail-header">
            <div class="detail-image">
              <el-image
                v-if="imageUrl"
                :src="imageUrl"
                :preview-src-list="[imageUrl]"
                fit="contain"
                preview-teleported
                hide-on-click-modal
              >
                <template #error>
                  <el-icon><Picture /></el-icon>
                </template>
              </el-image>
              <el-icon v-else><Picture /></el-icon>
            </div>

            <div class="sharer-meta">
              <div class="sharer-info">
                <div class="avatar">{{ avatarText }}</div>
                <div>
                  <h4>{{ sharer.displayName || '匿名分享者' }}</h4>
                  <p>{{ sharerSubtitle }}</p>
                  <p v-if="sharer.email">邮箱: {{ sharer.email }}</p>
                </div>
              </div>

              <div class="desc-box">
                <h5>图像基本情况</h5>
                <p>{{ detail.description || '暂无描述' }}</p>
              </div>
            </div>
          </div>

          <h5 class="annotation-section-title">
            <el-icon><ChatDotRound /></el-icon>
            已有解释性标注（{{ annotations.length }}）
          </h5>

          <AnnotateTimeline
            :annotations="annotations"
            empty-text="暂无解释性标注，快来添加第一条吧"
          />

          <div class="annotation-input">
            <div class="annotation-input-row">
              <div class="annotation-angle">
                <el-select
                  v-model="annotationForm.angle"
                  placeholder="标注角度（可选）"
                  filterable
                  allow-create
                  default-first-option
                  clearable
                  :disabled="submitting"
                >
                  <el-option
                    v-for="angle in angleOptions"
                    :key="angle"
                    :label="angle"
                    :value="angle"
                  />
                </el-select>
              </div>
              <div class="annotation-date-hint">标注日期将由系统自动记录为提交当天</div>
            </div>

            <el-input
              v-model="annotationForm.content"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              resize="vertical"
              placeholder="添加新的解释性标注：从构图、色彩、情感等角度描述这张图像..."
              :disabled="submitting"
            />

            <div class="annotation-submit-row">
              <el-button
                type="primary"
                class="btn"
                :loading="submitting"
                @click="submitAnnotation"
              >
                <el-icon v-if="!submitting"><Promotion /></el-icon>
                {{ submitting ? '提交中...' : '提交标注' }}
              </el-button>
            </div>
          </div>
        </template>

        <div v-else-if="!loadingDetail" class="empty-state">
          暂无任务或请选择左侧图像查看详情
        </div>
      </section>
    </div>
  </div>
</template>

