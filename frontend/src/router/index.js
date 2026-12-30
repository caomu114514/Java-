import { createRouter, createWebHistory } from 'vue-router'

/**
 * 前端 Vue Router 路由配置文件
 *
 * 【文件作用与页面层级关系】：
 * 1. 独立全屏路由 '/login' -> LoginView.vue（用户登录 / 注册页，不含侧边导航栏）；
 * 2. 外层主布局路由 '/' -> MainLayout.vue（包含左侧黑色导航栏 + 顶部快捷记账栏），内嵌三个业务子路由：
 *    - '/dashboard'    -> DashboardView.vue   （收支统计汇总页）
 *    - '/transactions' -> TransactionView.vue （收支账单明细管理页）
 *    - '/categories'   -> CategoryView.vue    （收支分类管理页）
 */
const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '用户登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '收支统计汇总' }
      },
      {
        path: 'transactions',
        name: 'Transactions',
        component: () => import('@/views/TransactionView.vue'),
        meta: { title: '收支账单明细' }
      },
      {
        path: 'categories',
        name: 'Categories',
        component: () => import('@/views/CategoryView.vue'),
        meta: { title: '收支分类管理' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 全局前置路由守卫：
 * 当前仅动态设置浏览器标签页标题；
 * TODO: 等后端登录与 Token 验证逻辑完成后，在此处开启未登录自动跳转 '/login' 的路由拦截。
 */
router.beforeEach((to, _from, next) => {
  document.title = to.meta.title
    ? `${to.meta.title} - 个人收支记账系统`
    : '个人收支记账系统'
  next()
})

export default router
