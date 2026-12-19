<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Camera, EditPen, Setting, User, Lock, Right, InfoFilled, Loading } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useUserStore } from '@/stores/user'
import { roleHome } from '@/utils/permission'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const userStore = useUserStore()

const roleOptions = [
  { value: 'sharer', label: '分享者', icon: Camera },
  { value: 'annotator', label: '标注者', icon: EditPen },
  { value: 'admin', label: '管理员', icon: Setting },
]

const demoHints = [
  { role: 'sharer', label: '分享者', icon: Camera, username: 'sharer', password: '123456' },
  { role: 'annotator', label: '标注者', icon: EditPen, username: 'annotator', password: '123456' },
  { role: 'admin', label: '管理员', icon: Setting, username: 'admin', password: '123456' },
]

const loginForm = reactive({
  username: typeof route.query.username === 'string' ? route.query.username : '',
  password: '',
  role: 'sharer',
})

const errorMsg = ref('')
const successMsg = ref(route.query.registered === '1' ? '注册成功，请登录' : '')
const loading = ref(false)

function selectRole(role) {
  loginForm.role = role
  errorMsg.value = ''
}

function fillDemo(hint) {
  loginForm.username = hint.username
  loginForm.password = hint.password
  loginForm.role = hint.role
  errorMsg.value = ''
  successMsg.value = ''
}

async function handleLogin() {
  if (loading.value) return
  errorMsg.value = ''
  successMsg.value = ''

  const username = loginForm.username.trim()
  const password = loginForm.password.trim()
  if (!username || !password) {
    errorMsg.value = '请输入用户名和密码'
    return
  }
  if (!roleOptions.some((option) => option.value === loginForm.role)) {
    errorMsg.value = '角色错误，请重新选择'
    return
  }

  loading.value = true
  try {
    await authStore.login({ username, password, role: loginForm.role })
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const canUseRedirect =
      redirect &&
      redirect.startsWith('/') &&
      !redirect.startsWith('/login') &&
      !redirect.startsWith('/register')
    await router.replace(canUseRedirect ? redirect : roleHome(userStore.role))
  } catch (error) {
    errorMsg.value = error?.message || '登录失败，请检查用户名、密码与角色'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="login-container">
      <div class="login-header">
        <h1>ImageShare</h1>
        <p>登录你的账户，开始分享或标注图像</p>
      </div>

      <!-- 角色选择器 -->
      <div class="role-selector">
        <button
          v-for="option in roleOptions"
          :key="option.value"
          type="button"
          :class="['role-option', { active: loginForm.role === option.value }]"
          @click="selectRole(option.value)"
        >
          <el-icon><component :is="option.icon" /></el-icon>
          {{ option.label }}
        </button>
      </div>

      <!-- 登录表单 -->
      <form id="loginForm" @submit.prevent="handleLogin">
        <div class="form-group">
          <label for="loginUsername">用户名</label>
          <div class="input-wrapper">
            <el-icon><User /></el-icon>
            <el-input
              id="loginUsername"
              v-model="loginForm.username"
              placeholder="请输入用户名"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <div class="form-group">
          <label for="loginPassword">密码</label>
          <div class="input-wrapper">
            <el-icon><Lock /></el-icon>
            <el-input
              id="loginPassword"
              v-model="loginForm.password"
              type="password"
              show-password
              placeholder="请输入密码"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <button type="submit" class="login-btn" :disabled="loading">
          <el-icon v-if="loading" class="is-loading"><Loading /></el-icon>
          <el-icon v-else><Right /></el-icon>
          {{ loading ? '登录中...' : '登录' }}
        </button>
        <div class="error-msg" :class="{ success: !errorMsg && successMsg }">
          {{ errorMsg || successMsg }}
        </div>
      </form>

      <!-- 提示账号密码 -->
      <div class="demo-hints">
        <h4><el-icon><InfoFilled /></el-icon> 演示账号（点击自动填充）</h4>
        <div
          v-for="hint in demoHints"
          :key="hint.role"
          class="hint-row"
          style="cursor: pointer"
          @click="fillDemo(hint)"
        >
          <span class="hint-role">
            <el-icon><component :is="hint.icon" /></el-icon>
            {{ hint.label }}
          </span>
          <span class="hint-cred">{{ hint.username }} / {{ hint.password }}</span>
        </div>
      </div>

      <!-- 注册入口 -->
      <div class="register-entry">
        <span>还没有账户？</span>
        <router-link to="/register">注册成为分享者</router-link>
      </div>
    </div>
  </div>
</template>
