<template>
  <div class="app-shell">
    <div class="page-wrap">
      <router-view />
    </div>
    <ChatBubble />
    <van-tabbar v-model="active" route active-color="#e53e3e" inactive-color="#999" fixed placeholder safe-area-inset-bottom>
      <van-tabbar-item icon="home-o" to="/home">首页</van-tabbar-item>
      <van-tabbar-item icon="apps-o" to="/category">分类</van-tabbar-item>
      <van-tabbar-item icon="cart-o" to="/cart" :badge="cartCount || ''">购物车</van-tabbar-item>
      <van-tabbar-item icon="user-o" to="/mine">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getCartList } from '../api'
import ChatBubble from '../components/ChatBubble.vue'

const active = ref(0)
const cartCount = ref(0)

async function refreshCartCount() {
  try {
    const r = await getCartList()
    cartCount.value = (r.data || []).length
  } catch {}
}

onMounted(() => refreshCartCount())
window.__refreshCartBadge = refreshCartCount
</script>

<style>
/* Global desktop container */
.app-shell {
  max-width: 480px;
  margin: 0 auto;
  min-height: 100vh;
  background: #f7f7f7;
  position: relative;
  box-shadow: 0 0 40px rgba(0,0,0,0.08);
}
@media (min-width: 769px) {
  body { background: #e8eaed; }
}
.page-wrap { padding-bottom: 50px; min-height: 100vh; }
</style>
