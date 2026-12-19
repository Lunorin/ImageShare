import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useUserStore } from '@/stores/user'
import { roleHome } from '@/utils/permission'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false, guestOnly: true, title: '登录' },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { requiresAuth: false, guestOnly: true, title: '注册' },
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/Forbidden.vue'),
    meta: { requiresAuth: false, title: '无权限' },
  },
  {
    path: '/',
    component: () => import('@/components/AppLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'Home',
        redirect: () => roleHome(useUserStore().role),
      },
      {
        path: 'sharer/upload',
        name: 'Upload',
        component: () => import('@/views/Upload.vue'),
        meta: { roles: ['sharer'], title: '上传图像' },
      },
      {
        path: 'annotator',
        name: 'Annotate',
        component: () => import('@/views/Annotate.vue'),
        meta: { roles: ['annotator'], requireAuthorized: true, title: '标注任务' },
      },
      {
        path: 'admin',
        name: 'Admin',
        component: () => import('@/views/Admin.vue'),
        meta: { roles: ['admin'], title: '管理后台' },
      },
      {
        path: 'query',
        name: 'Query',
        component: () => import('@/views/Query.vue'),
        meta: { roles: ['sharer', 'annotator', 'admin'], title: '图像查询' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(async (to) => {
  if (to.meta.title) {
    document.title = `${to.meta.title} · ImageShare`
  }

  const authStore = useAuthStore()
  const userStore = useUserStore()
  const requiresAuth = to.meta.requiresAuth !== false

  // 未登录：受保护页面跳转登录页，并记录来源地址
  if (!authStore.isLoggedIn) {
    if (requiresAuth) {
      return {
        path: '/login',
        query: to.fullPath && to.fullPath !== '/' ? { redirect: to.fullPath } : {},
      }
    }
    return true
  }

  // 已登录但本地没有用户信息时，拉取 /auth/me 校验登录态
  if (!userStore.user) {
    try {
      await userStore.fetchMe()
    } catch (error) {
      authStore.resetAuth()
      return {
        path: '/login',
        query: to.fullPath && to.fullPath !== '/' ? { redirect: to.fullPath } : {},
      }
    }
  }

  // 已登录访问登录 / 注册页：回到角色首页
  if (to.meta.guestOnly) {
    return { path: roleHome(userStore.role) }
  }

  // 角色不匹配：跳转 403
  if (to.meta.roles && !to.meta.roles.includes(userStore.role)) {
    return { path: '/403' }
  }

  // 标注者账户未授权：跳转 403
  if (to.meta.requireAuthorized && userStore.role === 'annotator' && !userStore.isAuthorized) {
    return { path: '/403', query: { reason: 'unauthorized' } }
  }

  return true
})

export default router
