import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../views/LayoutView.vue'),
    children: [
      { path: '', redirect: '/products' },
      {
        path: 'branches',
        name: 'branches',
        component: () => import('../views/BranchesView.vue'),
        meta: { hqOnly: true }
      },
      { path: 'products', name: 'products', component: () => import('../views/ProductsView.vue'), meta: { hqOnly: true } },
      {
        path: 'branch-products',
        name: 'branch-products',
        component: () => import('../views/BranchStockView.vue'),
        meta: { branchOnly: true }
      },
      { path: 'coupons', name: 'coupons', component: () => import('../views/CouponsView.vue'), meta: { hqOnly: true } },
      { path: 'orders', name: 'orders', component: () => import('../views/OrdersView.vue') },
      {
        path: 'branch-daily-top',
        name: 'branch-daily-top',
        component: () => import('../views/BranchDailyTopView.vue'),
        meta: { hqOnly: true }
      },
      {
        path: 'smart-order-stats',
        name: 'smart-order-stats',
        component: () => import('../views/SmartOrderStatsView.vue'),
        meta: { hqOnly: true }
      },
      {
        path: 'branch-sales-live',
        name: 'branch-sales-live',
        component: () => import('../views/BranchSalesLiveScreen.vue'),
        meta: { hqOnly: true, fullscreen: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (to.path === '/login' && auth.token) {
      next(auth.isBranchStaff ? '/branch-products' : '/products')
      return
    }
    next()
    return
  }
  if (!auth.token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  if (auth.isBranchStaff && to.path === '/') {
    next('/branch-products')
    return
  }
  if (auth.isHeadquarters && to.path === '/') {
    next('/products')
    return
  }
  if (auth.isBranchStaff && (to.path === '/products' || to.path === '/branches' || to.path === '/coupons' || to.path === '/smart-order-stats')) {
    next('/branch-products')
    return
  }
  if (auth.isHeadquarters && to.path === '/branch-products') {
    next('/products')
    return
  }
  if (to.meta.hqOnly && !auth.isHeadquarters) {
    next('/branch-products')
    return
  }
  if (to.meta.branchOnly && !auth.isBranchStaff) {
    next('/products')
    return
  }
  next()
})

export default router
