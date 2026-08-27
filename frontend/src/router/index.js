import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'questionnaire',
        name: 'Questionnaire',
        component: () => import('@/views/QuestionnaireView.vue'),
        meta: { title: '智能问诊' }
      },
      {
        path: 'chat',
        name: 'Chat',
        component: () => import('@/views/ChatView.vue'),
        meta: { title: '在线咨询' }
      },
      {
        path: 'reports',
        name: 'ReportList',
        component: () => import('@/views/ReportListView.vue'),
        meta: { title: '问诊记录' }
      },
      {
        path: 'report/:id',
        name: 'Report',
        component: () => import('@/views/ReportView.vue'),
        meta: { title: '问诊报告' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/home'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 登录守卫
router.beforeEach((to) => {
  const store = useUserStore()
  if (!to.meta.public && !store.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 智能健康咨询平台` : '智能健康咨询平台'
})

export default router
