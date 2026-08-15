<template>
  <div class="coupon-page">
    <van-nav-bar title="优惠券" left-arrow @click-left="$router.back()" fixed placeholder />
    <van-tabs v-model:active="tab" color="#e53e3e" title-active-color="#333" sticky>
      <van-tab title="领券中心" />
      <van-tab title="我的优惠券" />
    </van-tabs>

    <!-- Available coupons -->
    <div v-if="tab === 0">
      <van-loading v-if="loading" type="spinner" size="20" class="spin" />
      <template v-else>
        <div v-for="c in coupons" :key="c.id" class="coupon" @click="doReceive(c.id)">
          <div class="c-body">
            <div class="c-value">
              <template v-if="c.type === 1">
                <span class="c-symbol">¥</span><span class="c-num">{{ c.value }}</span>
              </template>
              <template v-else>
                <span class="c-num">{{ (c.value * 10).toFixed(1) }}</span><span class="c-symbol">折</span>
              </template>
            </div>
            <div class="c-info">
              <div class="c-name">{{ c.name }}</div>
              <div class="c-cond">满{{ c.minAmount }}可用</div>
              <div class="c-time">{{ c.startTime }} ~ {{ c.endTime }}</div>
            </div>
          </div>
          <van-button size="small" type="danger" round class="c-btn">领取</van-button>
        </div>
        <van-empty v-if="!coupons.length" description="暂无可领优惠券" />
      </template>
    </div>

    <!-- My coupons -->
    <div v-if="tab === 1">
      <van-loading v-if="loading" type="spinner" size="20" class="spin" />
      <template v-else>
        <div v-for="c in myCoupons" :key="c.id" class="coupon" :class="{ used: c.status !== 0 }">
          <div class="c-body">
            <div class="c-value">
              <span class="c-name">{{ c.couponName }}</span>
            </div>
            <div class="c-info">
              <div class="c-cond">
                满{{ c.minAmount }}{{ c.type === 1 ? '减' + c.value + '元' : '打' + (c.value * 10).toFixed(1) + '折' }}
              </div>
              <div class="c-time" v-if="c.createTime">领取时间: {{ c.createTime }}</div>
            </div>
          </div>
          <van-tag :type="c.status === 0 ? 'danger' : c.status === 1 ? '' : 'default'" size="medium">
            {{ c.status === 0 ? '可用' : c.status === 1 ? '已用' : '过期' }}
          </van-tag>
        </div>
        <van-empty v-if="!myCoupons.length" description="暂无优惠券" />
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getCoupons, receiveCoupon as receiveApi, getMyCoupons } from '../../api'
import { showToast } from 'vant'

const tab = ref(0)
const coupons = ref([])
const myCoupons = ref([])
const loading = ref(true)

async function load() {
  loading.value = true
  try {
    const [a, m] = await Promise.all([getCoupons(), getMyCoupons()])
    coupons.value = a.data || []
    myCoupons.value = m.data || []
  } finally {
    loading.value = false
  }
}

async function doReceive(id) {
  try {
    await receiveApi(id)
    showToast('领取成功')
    load()
  } catch {
    showToast('领取失败')
  }
}

onMounted(() => load())
</script>

<style scoped>
.coupon-page { min-height: 100vh; background: #f7f7f7; }
.spin { display: block; margin: 60px auto; }

.coupon {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  margin: 10px 12px;
  border-radius: var(--card-radius);
  padding: 16px;
  box-shadow: var(--shadow-card);
  border-left: 4px solid var(--brand, #e53e3e);
  position: relative;
  overflow: hidden;
}
.coupon::after {
  content: '';
  position: absolute;
  right: -24px;
  top: -24px;
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(229,62,62,0.06), transparent 70%);
}
.coupon.used { opacity: 0.55; border-left-color: #d0d0d0; }

.c-body { display: flex; gap: 14px; align-items: center; }
.c-value {
  min-width: 70px;
  text-align: center;
}
.c-symbol { font-size: 14px; color: var(--brand, #e53e3e); font-weight: 600; }
.c-num { font-size: 30px; color: var(--brand, #e53e3e); font-weight: 800; }
.c-name { font-size: 15px; font-weight: 600; color: #333; }
.c-cond { font-size: 12px; color: #999; margin-top: 2px; }
.c-time { font-size: 11px; color: #ccc; margin-top: 2px; }
.c-btn {
  flex-shrink: 0;
  background-image: var(--brand-grad, linear-gradient(135deg, #e53e3e, #c53030));
  border: none;
  box-shadow: var(--shadow-brand, 0 6px 20px rgba(229,62,62,.25));
}
</style>
