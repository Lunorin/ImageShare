<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock, UserFilled, Message, InfoFilled, CirclePlus, Loading } from '@element-plus/icons-vue'
import { register } from '@/api/auth'

const router = useRouter()

const form = reactive({
  username: '',
  password: '',
  password2: '',
  displayName: '',
  email: '',
  bio: '',
})

const errorMsg = ref('')
const loading = ref(false)

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function validate() {
  const username = form.username.trim()
  const displayName = form.displayName.trim()
  const email = form.email.trim()

  if (!/^[a-zA-Z0-9_]{3,20}$/.test(username)) {
    return '用户名需为3-20位字母、数字或下划线'
  }
  if (form.password.length < 6) {
    return '密码至少6位'
  }
  if (form.password !== form.password2) {
    return '两次输入的密码不一致'
  }
  if (!displayName) {
    return '请填写显示名称'
  }
  if (email && !EMAIL_REGEX.test(email)) {
    return '邮箱格式不正确'
  }
  return ''
}

async function handleRegister() {
  if (loading.value) return
  errorMsg.value = ''

  const message = validate()
  if (message) {
    errorMsg.value = message
    return
  }

  loading.value = true
  try {
    const payload = {
      username: form.username.trim(),
      password: form.password,
      displayName: form.displayName.trim(),
    }
    const email = form.email.trim()
    const bio = form.bio.trim()
    if (email) payload.email = email
    if (bio) payload.bio = bio

    await register(payload)
    // 注册成功：返回登录页并预填用户名
    await router.replace({
      path: '/login',
      query: { username: payload.username, registered: '1' },
    })
  } catch (error) {
    errorMsg.value = error?.message || '注册失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="login-container">
      <div class="login-header">
        <h1>注册分享者</h1>
        <p>填写个人信息，成为图像分享者</p>
      </div>

      <form id="registerForm" @submit.prevent="handleRegister">
        <div class="form-group">
          <label for="regUsername">用户名 <span class="required">*</span></label>
          <div class="input-wrapper">
            <el-icon><User /></el-icon>
            <el-input
              id="regUsername"
              v-model="form.username"
              placeholder="3-20位，字母数字下划线"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <div class="form-group">
          <label for="regPassword">密码 <span class="required">*</span></label>
          <div class="input-wrapper">
            <el-icon><Lock /></el-icon>
            <el-input
              id="regPassword"
              v-model="form.password"
              type="password"
              show-password
              placeholder="至少6位"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <div class="form-group">
          <label for="regPassword2">确认密码 <span class="required">*</span></label>
          <div class="input-wrapper">
            <el-icon><Lock /></el-icon>
            <el-input
              id="regPassword2"
              v-model="form.password2"
              type="password"
              show-password
              placeholder="再次输入密码"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <div class="form-group">
          <label for="regDisplayName">显示名称 <span class="required">*</span></label>
          <div class="input-wrapper">
            <el-icon><UserFilled /></el-icon>
            <el-input
              id="regDisplayName"
              v-model="form.displayName"
              placeholder="对外显示的名字"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <div class="form-group">
          <label for="regEmail">邮箱</label>
          <div class="input-wrapper">
            <el-icon><Message /></el-icon>
            <el-input
              id="regEmail"
              v-model="form.email"
              placeholder="选填"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <div class="form-group">
          <label for="regBio">个人简介</label>
          <div class="input-wrapper">
            <el-icon><InfoFilled /></el-icon>
            <el-input
              id="regBio"
              v-model="form.bio"
              placeholder="选填，如：摄影爱好者"
              autocomplete="off"
              :disabled="loading"
            />
          </div>
        </div>
        <button type="submit" class="login-btn" :disabled="loading">
          <el-icon v-if="loading" class="is-loading"><Loading /></el-icon>
          <el-icon v-else><CirclePlus /></el-icon>
          {{ loading ? '注册中...' : '注册' }}
        </button>
        <div class="error-msg">{{ errorMsg }}</div>
      </form>

      <div class="register-entry" style="margin-top: 20px">
        <span>已有账户？</span>
        <router-link to="/login">返回登录</router-link>
      </div>
    </div>
  </div>
</template>
