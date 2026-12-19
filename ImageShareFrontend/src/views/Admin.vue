<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CircleCheck, Download, UserFilled } from '@element-plus/icons-vue'
import { authorizeUser, createAnnotator, getBackups, getUsers, runBackup } from '@/api/admin'
import { formatDateTime } from '@/utils/format'
import { ROLES, roleBadgeClass, roleLabel } from '@/utils/permission'

const PAGE_SIZE = 10
const BACKUP_PAGE_SIZE = 5
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const roleFilterOptions = [
  { value: '', label: '全部角色' },
  { value: ROLES.SHARER, label: '分享者' },
  { value: ROLES.ANNOTATOR, label: '标注者' },
  { value: ROLES.ADMIN, label: '管理员' },
]

const users = ref([])
const total = ref(0)
const page = ref(1)
const roleFilter = ref('')
const loadingUsers = ref(false)
const togglingId = ref(null)

const backups = ref([])
const backupTotal = ref(0)
const backupPage = ref(1)
const loadingBackups = ref(false)
const backingUp = ref(false)
const latestBackup = ref(null)

const createDialogVisible = ref(false)
const creating = ref(false)
const createError = ref('')
const createForm = reactive({
  username: '',
  password: '',
  displayName: '',
  email: '',
})

const latestBackupInfo = computed(() => latestBackup.value || backups.value[0] || null)

function isUserDisabled(user) {
  return user.role === ROLES.ANNOTATOR && user.authorized === false
}

function userStatusText(user) {
  if (user.role !== ROLES.ANNOTATOR) return '已激活'
  return user.authorized === false ? '已停用' : '已授权'
}

function backupStatusText(status) {
  if (status === 'success') return '成功'
  if (status === 'failed' || status === 'fail') return '失败'
  if (status === 'running') return '备份中'
  return status || '--'
}

function backupStatusClass(status) {
  if (status === 'success') return 'success'
  if (status === 'failed' || status === 'fail') return 'failed'
  return 'running'
}

let usersRequestId = 0

async function loadUsers() {
  const requestId = ++usersRequestId
  loadingUsers.value = true
  try {
    const params = { page: page.value, size: PAGE_SIZE }
    if (roleFilter.value) params.role = roleFilter.value

    const data = await getUsers(params)
    if (requestId !== usersRequestId) return

    users.value = Array.isArray(data?.list) ? data.list : []
    total.value = Number(data?.total) || 0

    const lastPage = Math.max(1, Math.ceil(total.value / PAGE_SIZE))
    if (!users.value.length && page.value > lastPage) {
      page.value = lastPage
      await loadUsers()
    }
  } catch (error) {
    if (requestId === usersRequestId) {
      users.value = []
      total.value = 0
    }
  } finally {
    if (requestId === usersRequestId) loadingUsers.value = false
  }
}

function handleRoleFilterChange() {
  page.value = 1
  loadUsers()
}

async function handleUserPageChange(newPage) {
  page.value = newPage
  await loadUsers()
}
async function toggleAuthorize(user) {
  if (togglingId.value !== null) return
  const nextAuthorized = user.authorized === false

  if (!nextAuthorized) {
    try {
      await ElMessageBox.confirm(
        `停用后 ${user.displayName || user.username} 将无法访问标注任务，确定要停用该标注者吗？`,
        '停用标注者',
        {
          confirmButtonText: '确定停用',
          cancelButtonText: '取消',
          type: 'warning',
        }
      )
    } catch (error) {
      return
    }
  }

  togglingId.value = user.id
  try {
    await authorizeUser(user.id, nextAuthorized)
    user.authorized = nextAuthorized
    ElMessage.success(nextAuthorized ? '已授权该标注者' : '已停用该标注者')
  } catch (error) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    togglingId.value = null
  }
}

function openCreateDialog() {
  createForm.username = ''
  createForm.password = ''
  createForm.displayName = ''
  createForm.email = ''
  createError.value = ''
  createDialogVisible.value = true
}

function validateCreate() {
  const username = createForm.username.trim()
  const displayName = createForm.displayName.trim()
  const email = createForm.email.trim()

  if (!/^[a-zA-Z0-9_]{3,20}$/.test(username)) {
    return '用户名需为3-20位字母、数字或下划线'
  }
  if (createForm.password.length < 6) {
    return '密码至少6位'
  }
  if (!displayName) {
    return '请填写显示名称'
  }
  if (email && !EMAIL_REGEX.test(email)) {
    return '邮箱格式不正确'
  }
  return ''
}

async function submitCreate() {
  if (creating.value) return
  createError.value = ''

  const message = validateCreate()
  if (message) {
    createError.value = message
    return
  }

  creating.value = true
  try {
    const payload = {
      username: createForm.username.trim(),
      password: createForm.password,
      displayName: createForm.displayName.trim(),
    }
    const email = createForm.email.trim()
    if (email) payload.email = email

    await createAnnotator(payload)
    ElMessage.success('标注者账户创建成功，已默认授权')
    createDialogVisible.value = false
    await loadUsers()
  } catch (error) {
    createError.value = error?.message || '创建失败，请稍后重试'
  } finally {
    creating.value = false
  }
}
let backupsRequestId = 0

async function loadBackups() {
  const requestId = ++backupsRequestId
  loadingBackups.value = true
  try {
    const data = await getBackups({ page: backupPage.value, size: BACKUP_PAGE_SIZE })
    if (requestId !== backupsRequestId) return

    backups.value = Array.isArray(data?.list) ? data.list : []
    backupTotal.value = Number(data?.total) || 0
    if (backupPage.value === 1 && backups.value.length && !latestBackup.value) {
      latestBackup.value = backups.value[0]
    }

    const lastPage = Math.max(1, Math.ceil(backupTotal.value / BACKUP_PAGE_SIZE))
    if (!backups.value.length && backupPage.value > lastPage) {
      backupPage.value = lastPage
      await loadBackups()
    }
  } catch (error) {
    if (requestId === backupsRequestId) {
      backups.value = []
      backupTotal.value = 0
    }
  } finally {
    if (requestId === backupsRequestId) loadingBackups.value = false
  }
}

async function handleBackup() {
  if (backingUp.value) return
  backingUp.value = true
  try {
    const result = await runBackup()
    latestBackup.value = result || null
    ElMessage.success(result?.backupId ? `全量备份完成：${result.backupId}` : '全量备份已完成')
    backupPage.value = 1
    await loadBackups()
  } catch (error) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    backingUp.value = false
  }
}

async function handleBackupPageChange(newPage) {
  backupPage.value = newPage
  await loadBackups()
}

onMounted(() => {
  loadUsers()
  loadBackups()
})


</script>

<template>
  <div class="admin-grid">
    <!-- 用户权限管理 -->
    <div class="panel">
      <div class="panel-header">
        <h2>用户权限管理</h2>
        <span class="badge">{{ total }} 个账户</span>
      </div>

      <div class="query-filters" style="margin-bottom: 14px">
        <el-select
          v-model="roleFilter"
          placeholder="全部角色"
          style="width: 160px"
          :disabled="loadingUsers"
          @change="handleRoleFilterChange"
        >
          <el-option
            v-for="option in roleFilterOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
        <span class="small-note" style="margin-top: 0">
          标注者账户需授权后才能访问标注任务
        </span>
      </div>

      <div v-loading="loadingUsers" style="min-height: 120px">
        <el-table :data="users" style="width: 100%" empty-text="暂无用户">
          <el-table-column label="用户" min-width="150">
            <template #default="{ row }">
              <div class="user-name-cell">
                <strong>{{ row.displayName || row.username }}</strong>
                <span class="username-sub">@{{ row.username }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" min-width="100">
            <template #default="{ row }">
              <span :class="['role-badge', roleBadgeClass(row.role)]">
                {{ roleLabel(row.role) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" min-width="90">
            <template #default="{ row }">
              <el-tag
                :type="isUserDisabled(row) ? 'info' : 'success'"
                size="small"
                effect="light"
              >
                {{ userStatusText(row) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" min-width="90">
            <template #default="{ row }">
              <el-button
                v-if="row.role === ROLES.ANNOTATOR"
                link
                type="primary"
                :loading="togglingId === row.id"
                :disabled="togglingId !== null && togglingId !== row.id"
                @click="toggleAuthorize(row)"
              >
                {{ row.authorized === false ? '授权' : '停用' }}
              </el-button>
              <span v-else class="text-muted">—</span>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-if="total > PAGE_SIZE" class="list-pagination">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="PAGE_SIZE"
          :current-page="page"
          @current-change="handleUserPageChange"
        />
      </div>

      <div style="margin-top: 20px; display: flex; gap: 12px; flex-wrap: wrap">
        <el-button type="primary" class="btn btn-sm" @click="openCreateDialog">
          <el-icon><UserFilled /></el-icon>
          创建标注者账户
        </el-button>
      </div>
      <p class="small-note" style="margin-top: 14px">
        管理员可创建、授权标注者账户，并管理所有用户权限。
      </p>
    </div>
    <!-- 数据备份 -->
    <div class="panel">
      <div class="panel-header">
        <h2>数据备份</h2>
        <span
          v-if="latestBackupInfo"
          :class="['backup-status', backupStatusClass(latestBackupInfo.status)]"
        >
          {{ backupStatusText(latestBackupInfo.status) }}
        </span>
      </div>
      <p style="margin-bottom: 20px; color: #475569">
        备份系统中的所有图像、标注及用户数据。
      </p>
      <el-button class="backup-btn" :loading="backingUp" :disabled="backingUp" @click="handleBackup">
        <el-icon v-if="!backingUp"><Download /></el-icon>
        {{ backingUp ? '正在备份...' : '立即执行全量备份' }}
      </el-button>

      <div v-if="latestBackupInfo" class="backup-summary">
        <div class="summary-row">
          <span>上次备份</span>
          <span>{{ formatDateTime(latestBackupInfo.createdAt) }}</span>
        </div>
        <div class="summary-row">
          <span>备份大小</span>
          <span>{{ latestBackupInfo.size || '--' }}</span>
        </div>
        <div class="summary-row">
          <span>备份状态</span>
          <span :class="['backup-status', backupStatusClass(latestBackupInfo.status)]">
            {{ backupStatusText(latestBackupInfo.status) }}
          </span>
        </div>
      </div>
      <p v-else class="small-note" style="margin-top: 16px">
        暂无备份记录，点击上方按钮执行首次全量备份。
      </p>

      <h4 class="backup-records-title">备份记录</h4>
      <div v-loading="loadingBackups" class="backup-body">
        <div v-if="!loadingBackups && backups.length === 0" class="empty-state">
          暂无备份记录
        </div>
        <div v-else class="backup-list">
          <div
            v-for="record in backups"
            :key="record.backupId || record.id"
            class="backup-item"
          >
            <div class="backup-info">
              <h4>{{ record.backupId || '未知备份' }}</h4>
              <p>{{ formatDateTime(record.createdAt) }} · {{ record.size || '--' }}</p>
            </div>
            <span :class="['backup-status', backupStatusClass(record.status)]">
              {{ backupStatusText(record.status) }}
            </span>
          </div>
        </div>
      </div>

      <div v-if="backupTotal > BACKUP_PAGE_SIZE" class="list-pagination">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="backupTotal"
          :page-size="BACKUP_PAGE_SIZE"
          :current-page="backupPage"
          @current-change="handleBackupPageChange"
        />
      </div>

      <p class="small-note" style="margin-top: 16px">
        <el-icon style="color: #15803d; vertical-align: middle"><CircleCheck /></el-icon>
        备份任务每日自动执行
      </p>
    </div>
    <!-- 创建标注者弹窗 -->
    <el-dialog
      v-model="createDialogVisible"
      title="创建标注者账户"
      width="460px"
      :close-on-click-modal="false"
      :close-on-press-escape="!creating"
      append-to-body
    >
      <div class="dialog-form">
        <div class="form-group">
          <label for="newAnnotatorUsername">用户名 <span class="required">*</span></label>
          <el-input
            id="newAnnotatorUsername"
            v-model="createForm.username"
            placeholder="3-20位，字母数字下划线"
            autocomplete="off"
            :disabled="creating"
          />
        </div>
        <div class="form-group">
          <label for="newAnnotatorPassword">初始密码 <span class="required">*</span></label>
          <el-input
            id="newAnnotatorPassword"
            v-model="createForm.password"
            type="password"
            show-password
            placeholder="至少6位"
            autocomplete="new-password"
            :disabled="creating"
          />
        </div>
        <div class="form-group">
          <label for="newAnnotatorDisplayName">显示名称 <span class="required">*</span></label>
          <el-input
            id="newAnnotatorDisplayName"
            v-model="createForm.displayName"
            placeholder="对外显示的名字"
            autocomplete="off"
            :disabled="creating"
          />
        </div>
        <div class="form-group">
          <label for="newAnnotatorEmail">邮箱</label>
          <el-input
            id="newAnnotatorEmail"
            v-model="createForm.email"
            placeholder="选填"
            autocomplete="off"
            :disabled="creating"
          />
        </div>
        <div v-if="createError" class="error-msg dialog-error">{{ createError }}</div>
        <p class="small-note">新创建的标注者账户默认已授权，可立即登录并接取标注任务。</p>
      </div>
      <template #footer>
        <el-button
          class="btn btn-outline btn-sm"
          :disabled="creating"
          @click="createDialogVisible = false"
        >
          取消
        </el-button>
        <el-button
          type="primary"
          class="btn btn-sm"
          :loading="creating"
          @click="submitCreate"
        >
          {{ creating ? '创建中...' : '创建账户' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

