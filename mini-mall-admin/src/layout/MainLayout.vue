<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo" @click="$router.push('/dashboard')">
        <div class="logo-icon">M</div>
        <span>Mini Mall</span>
      </div>
      <el-menu :default-active="route.path" router class="sidebar-menu">
        <el-menu-item index="/dashboard">
          <el-icon><Monitor /></el-icon><span>仪表盘</span>
        </el-menu-item>
        <el-menu-item index="/products">
          <el-icon><Goods /></el-icon><span>商品管理</span>
        </el-menu-item>
        <el-menu-item index="/orders">
          <el-icon><Document /></el-icon><span>订单管理</span>
        </el-menu-item>
        <el-menu-item index="/users">
          <el-icon><UserFilled /></el-icon><span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/coupons">
          <el-icon><Present /></el-icon><span>优惠券管理</span>
        </el-menu-item>
        <el-menu-item index="/seckill">
          <el-icon><Clock /></el-icon><span>秒杀管理</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <a href="http://localhost:3001" target="_blank" class="shop-link">
          <el-icon><ShoppingCart /></el-icon> 打开用户端
        </a>
      </div>
    </el-aside>
    <el-container class="main-area">
      <el-header class="header">
        <span class="breadcrumb">{{ pageTitle }}</span>
        <div class="header-right">
          <span class="welcome">欢迎，{{ store.username }}</span>
          <el-button text type="danger" size="small" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const pageTitle = computed(() => {
  const m = { dashboard: '仪表盘', products: '商品管理', orders: '订单管理', users: '用户管理', coupons: '优惠券管理', seckill: '秒杀管理' }
  const name = route.name?.toLowerCase()
  return m[name] || '控制台'
})

if (store.role !== 'ADMIN') router.replace('/login')

async function handleLogout() {
  await store.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }

/* Sidebar */
.aside {
  background: #1a1a2e;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 20px;
  color: #fff;
  cursor: pointer;
  border-bottom: 1px solid rgba(255,255,255,0.06);
}
.logo-icon {
  width: 36px; height: 36px;
  background: linear-gradient(135deg, #e53e3e, #c53030);
  border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  font-size: 17px; font-weight: 700; color: #fff;
}
.logo span { font-size: 15px; font-weight: 600; letter-spacing: 1px; }

.sidebar-menu {
  flex: 1;
  border-right: none;
  background: transparent;
  padding: 8px 0;
}
.sidebar-menu .el-menu-item {
  color: #a0a8b4;
  margin: 2px 10px;
  border-radius: 8px;
  height: 42px;
  line-height: 42px;
  font-size: 14px;
  transition: all 0.2s;
}
.sidebar-menu .el-menu-item:hover {
  background: rgba(255,255,255,0.06);
  color: #e2e8f0;
}
.sidebar-menu .el-menu-item.is-active {
  background: linear-gradient(135deg, #e53e3e, #c53030);
  color: #fff;
  font-weight: 600;
}

.aside-footer {
  padding: 16px;
  border-top: 1px solid rgba(255,255,255,0.06);
}
.shop-link {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #a0a8b4;
  text-decoration: none;
  font-size: 13px;
  padding: 10px 12px;
  border-radius: 8px;
  transition: all 0.2s;
}
.shop-link:hover {
  background: rgba(255,255,255,0.06);
  color: #fff;
}

/* Header */
.main-area { background: #f3f4f6; }
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  padding: 0 28px;
  height: 56px;
}
.breadcrumb { font-size: 14px; color: #6b7280; font-weight: 500; }
.header-right { display: flex; align-items: center; gap: 16px; }
.welcome { font-size: 13px; color: #9ca3af; }

/* Main content */
.main-content {
  padding: 24px 28px;
  min-height: calc(100vh - 56px);
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  box-sizing: border-box;
}
</style>
