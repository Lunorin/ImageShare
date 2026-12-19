<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { WarningFilled, Right, SwitchButton } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useUserStore } from '@/stores/user'
import { roleHome, roleLabel, ROLES } from '@/utils/permission'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const userStore = useUserStore()

const isLoggedIn = computed(() => Boolean(authStore.token))
const isUnauthorized = computed(() => route.query.reason === 'unauthorized')
const isUnauthorizedAnnotator = computed(
  () => userStore.role === ROLES.ANNOTATOR && !userStore.isAuthorized
)
const currentUserName = computed(
  () => userStore.displayName || userStore.user?.username || '未知用户'
)

const message = computed(() =>
  isUnauthorized.value
    ? '你的标注者账户尚未授权，请联系管理员开通标注权限。'
    : '当前账户无权访问该页面，请返回你的工作台。'
)

const homePath = computed(() => {
  if (!isLoggedIn.value) return '/login'
  if (isUnauthorizedAnnotator.value) return '/query'
  return roleHome(userStore.role)
})

const homeText = computed(() => {
  if (!isLoggedIn.value) return '前往登录'
  if (isUnauthorizedAnnotator.value) return '前往公共查询'
  return '返回工作台'
})

function goHome() {
  router.replace(homePath.value)
}

async function handleSwitchAccount() {
  if (isLoggedIn.value) {
    await authStore.logout()
  }
  router.replace('/login')
}
</script>

<template>
  <div class="auth-page">
    <div class="login-container" style="text-align: center">
      <div class="forbidden-icon">
        <el-icon><WarningFilled /></el-icon>
      </div>
      <div class="login-header">
        <h1>403 · 无权限访问</h1>
        <p>{{ message }}</p>
      </div>

      <p v-if="isLoggedIn" class="small-note" style="margin-bottom: 20px">
        当前账户：{{ currentUserName }}（{{ roleLabel(userStore.role) }}）
      </p>

      <div class="forbidden-actions">
        <button type="button" class="login-btn" @click="goHome">
          <el-icon><Right /></el-icon>
          {{ homeText }}
        </button>
        <button type="button" class="btn btn-outline" style="justify-content: center" @click="handleSwitchAccount">
          <el-icon><SwitchButton /></el-icon>
          {{ isLoggedIn ? '切换账号' : '返回登录' }}
        </button>
      </div>
    </div>
  </div>
</template>
