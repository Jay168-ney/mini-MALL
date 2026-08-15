<template>
  <div class="seckill">
    <van-nav-bar title="限时秒杀" left-arrow @click-left="$router.back()" fixed placeholder />

    <!-- Gradient banner -->
    <div class="sec-banner">
      <div class="sec-banner-title">⚡ 限时秒杀</div>
      <div class="sec-banner-sub">整点开抢 · 手慢无 · 抢到即送秒杀券</div>
    </div>

    <!-- Session tabs -->
    <van-tabs v-model:active="activeTabIndex" v-if="sessions.length" color="#e53e3e" sticky>
      <van-tab v-for="(s, idx) in sessions" :key="s.id" :title="s.name" :name="idx" />
    </van-tabs>

    <!-- Products -->
    <van-loading v-if="loading" type="spinner" size="24" class="spin" />
    <template v-else-if="currentProducts.length">
      <div class="prod-list">
        <div v-for="sp in currentProducts" :key="sp.id" class="prod-card">
          <div class="prod-img-wrap">
            <img :src="sp.productImage || getPlaceholder(120, 120, sp.productName || '秒杀')" :alt="sp.productName || '秒杀商品'" />
            <span class="stock-tag" v-if="sp.stock <= 10">仅剩{{ sp.stock }}件</span>
          </div>
          <div class="prod-info">
            <div class="prod-name">{{ sp.productName || '秒杀商品' }}</div>
            <div class="prod-price">
              <span class="sec-price">¥{{ sp.seckillPrice }}</span>
              <span class="limit">限购{{ sp.limitPerUser }}件</span>
            </div>
            <div class="prod-stock">
              <van-progress :percentage="Math.max(sp.stock / (sp.stock + 20) * 100, 5)" stroke-color="#e53e3e" track-color="#f0f0f0" />
            </div>
            <van-button size="small" type="danger" round @click="doSeckill(sp)">立即抢购</van-button>
          </div>
        </div>
      </div>
    </template>
    <van-empty v-else description="暂无秒杀商品" />

    <!-- Success + coupon dialog -->
    <van-dialog v-model:show="successVisible" title="抢购成功 🎉" :show-confirm-button="false" close-on-click-overlay>
      <div class="success-body">
        <div class="ticket">
          <div class="ticket-main">
            <span class="ticket-value">¥{{ seckillResult.couponValue }}</span>
            <span class="ticket-label">{{ seckillResult.couponName }}</span>
          </div>
          <div class="ticket-sub">无门槛 · 下单立减</div>
        </div>
        <div class="order-no" v-if="seckillResult.orderNo">订单号：{{ seckillResult.orderNo }}</div>
        <div class="dialog-actions">
          <van-button size="small" round plain @click="successVisible = false">继续逛逛</van-button>
          <van-button size="small" round type="danger" @click="goCoupons">查看我的优惠券</van-button>
        </div>
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getSeckillSessions, getSeckillProducts, executeSeckill } from '../../api'

const router = useRouter()
const sessions = ref([])
const activeTabIndex = ref(0)
const allProducts = ref({})
const loading = ref(true)
const successVisible = ref(false)
const seckillResult = ref({})

function getPlaceholder(w, h) {
  return `https://placehold.co/${w}x${h}/e53e3e/white?text=⚡`
}

const currentProducts = computed(() => {
  const s = sessions.value[activeTabIndex.value]
  return s ? (allProducts.value[s.id] || []) : []
})

onMounted(async () => {
  try {
    const ss = await getSeckillSessions()
    sessions.value = ss.data || []
    for (const s of sessions.value) {
      const r = await getSeckillProducts(s.id)
      allProducts.value[s.id] = r.data || []
    }
  } finally {
    loading.value = false
  }
})

async function doSeckill(sp) {
  try {
    const r = await executeSeckill({ seckillProductId: sp.id })
    seckillResult.value = r.data || {}
    successVisible.value = true
  } catch {
    // interceptor already toasts the specific failure reason (已参与/已结束/未开始/库存不足)
  }
}

function goCoupons() {
  successVisible.value = false
  router.push('/coupons')
}
</script>

<style scoped>
.seckill { min-height: 100vh; background: #f7f7f7; }
.spin { display: block; margin: 60px auto; }

.sec-banner {
  background-image: var(--brand-grad, linear-gradient(135deg, #e53e3e, #c53030));
  margin: 10px 12px;
  border-radius: var(--card-radius);
  padding: 18px 20px;
  color: #fff;
  box-shadow: var(--shadow-brand, 0 6px 20px rgba(229,62,62,.25));
}
.sec-banner-title { font-size: 20px; font-weight: 800; letter-spacing: 1px; }
.sec-banner-sub { font-size: 12px; opacity: 0.85; margin-top: 4px; }

.prod-list { padding: 10px 12px; }
.prod-card {
  display: flex;
  gap: 12px;
  background: #fff;
  border-radius: var(--card-radius);
  padding: 12px;
  margin-bottom: 10px;
  box-shadow: var(--shadow-card);
}
.prod-img-wrap {
  position: relative;
  width: 120px; height: 120px;
  border-radius: 10px; overflow: hidden;
  background: #f0f0f0;
}
.prod-img-wrap img { width: 100%; height: 100%; object-fit: cover; }
.stock-tag {
  position: absolute; bottom: 6px; left: 6px;
  background: rgba(0,0,0,0.6); color: #fff;
  font-size: 10px; padding: 2px 6px; border-radius: 3px;
}
.prod-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.prod-name {
  font-size: 14px;
  color: #333;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.prod-price { display: flex; align-items: baseline; gap: 8px; }
.sec-price {
  color: #e53e3e;
  font-size: 22px;
  font-weight: 800;
}
.limit { color: #bbb; font-size: 11px; }
.prod-stock { margin: 4px 0; }

.success-body { padding: 12px 20px 20px; }
.ticket {
  background: linear-gradient(135deg, #fff7ed, #fff);
  border: 1px solid #fed7aa;
  border-radius: 12px;
  padding: 16px;
  text-align: center;
  margin-bottom: 12px;
}
.ticket-main { display: flex; align-items: baseline; justify-content: center; gap: 8px; }
.ticket-value { font-size: 30px; font-weight: 800; color: var(--brand, #e53e3e); }
.ticket-label { font-size: 15px; font-weight: 600; color: #1a1a1a; }
.ticket-sub { font-size: 12px; color: #b45309; margin-top: 6px; }
.order-no { text-align: center; font-size: 11px; color: #bbb; margin-bottom: 14px; }
.dialog-actions { display: flex; justify-content: center; gap: 12px; }
</style>
