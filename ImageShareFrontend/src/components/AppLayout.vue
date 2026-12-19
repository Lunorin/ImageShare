<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useUserStore } from '@/stores/user'
import { hasAnyRole, roleBadgeClass, roleLabel, ROLES } from '@/utils/permission'

const router = useRouter()
const authStore = useAuthStore()
const userStore = useUserStore()

const loggingOut = ref(false)

const role = computed(() => userStore.role)
const displayName = computed(() => userStore.displayName || '用户')
const userSummary = computed(() => `${displayName.value} · ${roleLabel(role.value)}`)
const canUpload = computed(() => role.value === ROLES.SHARER)
const canAnnotate = computed(() => role.value === ROLES.ANNOTATOR && userStore.isAuthorized)
const canAdmin = computed(() => role.value === ROLES.ADMIN)
const canQuery = computed(() => hasAnyRole(role.value, [ROLES.SHARER, ROLES.ANNOTATOR, ROLES.ADMIN]))

async function handleLogout() {
  if (loggingOut.value) return
  loggingOut.value = true
  try {
    await authStore.logout()
    await router.replace('/login')
  } finally {
    loggingOut.value = false
  }
}
</script>

<template>
  <div class="app-shell">
    <header class="header">
      <router-link class="logo" to="/" style="text-decoration: none">
        <h1>ImageShare <span>标注与分享</span></h1>
      </router-link>

      <nav class="main-nav" aria-label="主导航">
        <router-link v-if="canUpload" class="nav-link" to="/sharer/upload">
          <el-icon><UploadFilled /></el-icon>
          上传图像
        </router-link>
        <router-link v-if="canAnnotate" class="nav-link" to="/annotator">
          <el-icon><EditPen /></el-icon>
          标注任务
        </router-link>
        <router-link v-if="canAdmin" class="nav-link" to="/admin">
          <el-icon><Setting /></el-icon>
          管理后台
        </router-link>
        <router-link v-if="canQuery" class="nav-link" to="/query">
          <el-icon><Search /></el-icon>
          图像查询
        </router-link>
      </nav>

      <div class="user-badge">
        <el-icon><UserFilled /></el-icon>
        <span :class="['role-badge', roleBadgeClass(role)]">{{ userSummary }}</span>
        <button class="logout-btn" type="button" :disabled="loggingOut" @click="handleLogout">
          <el-icon><SwitchButton /></el-icon>
          {{ loggingOut ? '退出中...' : '退出' }}
        </button>
      </div>
    </header>

    <router-view />

    <p class="footer-note">ImageShare · 图像分享与标注系统</p>
  </div>
</template>
