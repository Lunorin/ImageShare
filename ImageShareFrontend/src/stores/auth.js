import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi } from '@/api/auth'
import { getToken, setToken, removeToken } from '@/utils/auth'
import { useUserStore } from '@/stores/user'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getToken(),
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
  },
  actions: {
    setToken(token) {
      this.token = token || ''
      if (token) {
        setToken(token)
      } else {
        removeToken()
      }
    },
    async login(payload) {
      const data = await loginApi(payload)
      if (!data?.token) {
        throw new Error('登录响应缺少 token')
      }
      this.setToken(data.token)
      const userStore = useUserStore()
      userStore.setUser(data.user)
      try {
        // 补充 email / authorized 等完整用户信息
        await userStore.fetchMe()
      } catch (error) {
        // /auth/me 失败不阻断登录，继续使用登录接口返回的用户信息
      }
      return data
    },
    async logout() {
      try {
        await logoutApi()
      } catch (error) {
        // 退出接口失败时仍清理前端登录态
      }
      this.resetAuth()
    },
    resetAuth() {
      this.token = ''
      removeToken()
      const userStore = useUserStore()
      userStore.clearUser()
    },
  },
})
