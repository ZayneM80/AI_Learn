import { createRouter, createWebHashHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

// 6 个路由：首页 / 闯关 / 闯关详情(历史) / 报告 / 我的 / 知识库
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Index',
    component: () => import('@/views/Index.vue'),
    meta: { title: '首页', tab: true }
  },
  {
    path: '/quiz',
    name: 'Quiz',
    component: () => import('@/views/Quiz.vue'),
    meta: { title: '闯关', requiresAuth: true }
  },
  {
    path: '/quiz-detail',
    name: 'QuizDetail',
    component: () => import('@/views/QuizDetail.vue'),
    meta: { title: '闯关详情', requiresAuth: true }
  },
  {
    path: '/report',
    name: 'Report',
    component: () => import('@/views/Report.vue'),
    meta: { title: '报告', requiresAuth: true }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/Profile.vue'),
    meta: { title: '我的', tab: true }
  },
  {
    path: '/knowledge',
    name: 'Knowledge',
    component: () => import('@/views/Knowledge.vue'),
    meta: { title: '知识库', requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 路由守卫：需要登录的页面强制跳转首页
router.beforeEach((to) => {
  if (to.meta.requiresAuth) {
    const userStore = useUserStore()
    if (!userStore.isLogin) {
      // 通过全局事件通知首页弹出登录框
      window.dispatchEvent(new CustomEvent('open-login'))
      return { path: '/' }
    }
  }
})

// 设置页面标题
router.afterEach((to) => {
  const title = (to.meta.title as string) || 'Zayne AI'
  document.title = `${title} - Zayne AI 闯关学习`
})

export default router