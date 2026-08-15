import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/login/index.vue')
  },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/dashboard/index.vue') },
      { path: 'products', name: 'Products', component: () => import('../views/product/index.vue') },
      { path: 'orders', name: 'Orders', component: () => import('../views/order/index.vue') },
      { path: 'users', name: 'Users', component: () => import('../views/user/index.vue') },
      { path: 'coupons', name: 'Coupons', component: () => import('../views/coupon/index.vue') },
      { path: 'seckill', name: 'Seckill', component: () => import('../views/seckill/index.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('accessToken')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router
