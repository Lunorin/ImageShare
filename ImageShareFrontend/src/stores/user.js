import { defineStore } from 'pinia'
import { getMe } from '@/api/auth'
import { getStoredUser, setStoredUser, removeStoredUser } from '@/utils/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: getStoredUser(),
  }),
  getters: {
    role: (state) => state.user?.role || '',
    displayName: (state) => state.user?.displayName || state.user?.username || '',
    // 仅当后端明确返回 authorized === false 时视为未授权
    isAuthorized: (state) => state.user?.authorized !== false,
  },
  actions: {
    setUser(user) {
      this.user = user || null
      if (user) {
        setStoredUser(user)
      } else {
        removeStoredUser()
      }
    },
    async fetchMe() {
      const data = await getMe()
      this.setUser(data)
      return data
    },
    clearUser() {
      this.user = null
      removeStoredUser()
    },
  },
})
