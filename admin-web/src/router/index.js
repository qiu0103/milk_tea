import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../views/LayoutView.vue'),
    children: [
      { path: '', redirect: '/products' },
      { path: 'products', name: 'products', component: () => import('../views/ProductsView.vue') },
      { path: 'coupons', name: 'coupons', component: () => import('../views/CouponsView.vue') },
      { path: 'orders', name: 'orders', component: () => import('../views/OrdersView.vue') }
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
      next('/products')
      return
    }
    next()
    return
  }
  if (!auth.token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  next()
})

export default router
