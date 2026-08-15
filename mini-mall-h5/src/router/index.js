import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/login/index.vue')
  },
  {
    path: '/',
    redirect: '/home'
  },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    children: [
      { path: 'home', name: 'Home', component: () => import('../views/home/index.vue') },
      { path: 'category', name: 'Category', component: () => import('../views/category/index.vue') },
      { path: 'cart', name: 'Cart', component: () => import('../views/cart/index.vue') },
      { path: 'mine', name: 'Mine', component: () => import('../views/mine/index.vue') }
    ]
  },
  { path: '/product/:id', name: 'ProductDetail', component: () => import('../views/product/index.vue') },
  { path: '/checkout', name: 'Checkout', component: () => import('../views/checkout/index.vue') },
  { path: '/orders', name: 'Orders', component: () => import('../views/order/index.vue') },
  { path: '/order/:id', name: 'OrderDetail', component: () => import('../views/order/detail.vue') },
  { path: '/coupons', name: 'Coupons', component: () => import('../views/coupon/index.vue') },
  { path: '/seckill', name: 'Seckill', component: () => import('../views/seckill/index.vue') },
  { path: '/review/:orderId', name: 'Review', component: () => import('../views/review/index.vue') }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach((to, from) => {
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) {
    return '/login'
  }
})

export default router
