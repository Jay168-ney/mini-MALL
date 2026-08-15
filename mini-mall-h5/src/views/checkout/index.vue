<template>
  <div class="checkout">
    <van-nav-bar title="确认订单" left-arrow @click-left="$router.back()" fixed placeholder />

    <!-- Receiver -->
    <div class="card">
      <div class="card-label">收货信息</div>
      <van-field v-model="receiver.name" label="收货人" placeholder="姓名" />
      <van-field v-model="receiver.phone" label="手机号" placeholder="手机号" />
      <van-field v-model="receiver.address" label="地址" placeholder="详细地址" />
    </div>

    <!-- Items -->
    <div class="card">
      <div class="card-label">商品清单</div>
      <div v-for="item in items" :key="item.id" class="order-item">
        <img :src="item.productImage || getPlaceholder(40, 40, item.productName)" class="item-img" />
        <span class="item-name">{{ item.productName || '商品' }}</span>
        <span class="item-qty">×{{ item.quantity }}</span>
        <span class="item-sub">¥{{ ((item.price || 0) * item.quantity).toFixed(2) }}</span>
      </div>
    </div>

    <!-- Coupon -->
    <div class="card">
      <div class="card-label">优惠券</div>
      <van-cell v-if="selectedCoupon" :title="selectedCouponName" :label="couponDesc" is-link @click="showCouponPicker = true" />
      <van-cell v-else title="不使用优惠券" is-link @click="showCouponPicker = true" />
    </div>

    <!-- Total -->
    <div class="total-bar">
      <div class="total-row">
        <span>商品金额</span><span>¥{{ totalPrice.toFixed(2) }}</span>
      </div>
      <div class="total-row discount" v-if="discountAmount > 0">
        <span>优惠减免</span><span>-¥{{ discountAmount.toFixed(2) }}</span>
      </div>
      <div class="total-row final">
        <span>应付</span><span>¥{{ finalPrice.toFixed(2) }}</span>
      </div>
    </div>

    <div class="submit-wrap">
      <van-button type="danger" round block class="grad-btn" @click="submitOrder" :loading="submitting" size="large">
        提交订单 ¥{{ finalPrice.toFixed(2) }}
      </van-button>
    </div>

    <!-- Coupon Picker -->
    <van-popup v-model:show="showCouponPicker" position="bottom" round>
      <div class="picker">
        <h4>选择优惠券</h4>
        <van-radio-group v-model="selectedCouponId">
          <van-cell v-for="c in myCoupons" :key="c.id" @click="selectedCouponId = selectedCouponId === c.id ? null : c.id">
            <template #title>
              <span :style="{ color: c.status === 0 ? '#333' : '#ccc' }">{{ c.couponName }}</span>
            </template>
            <template #label>
              <span class="c-label">
                满{{ c.minAmount }}{{ c.type === 1 ? '减' + c.value + '元' : '打' + (c.value * 10).toFixed(1) + '折' }}
              </span>
            </template>
            <template #right-icon><van-radio :name="c.id" /></template>
          </van-cell>
        </van-radio-group>
        <van-button type="primary" round block @click="showCouponPicker = false" class="picker-btn">确定</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { checkout, getMyCoupons } from '../../api'
import { showToast } from 'vant'

const route = useRoute()
const router = useRouter()
const items = ref([])

// 结算清单来自 sessionStorage（购物车写入），URL 参数仅作向后兼容
function loadItems() {
  const raw = sessionStorage.getItem('checkoutItems')
  let list = []
  if (raw) {
    try { list = JSON.parse(raw) || [] } catch { list = [] }
  }
  if (!list.length && route.query.items) {
    try { list = JSON.parse(route.query.items) || [] } catch { list = [] }
  }
  items.value = list
}
loadItems()
const receiver = ref({ name: '', phone: '', address: '' })
const myCoupons = ref([])
const selectedCouponId = ref(null)
const showCouponPicker = ref(false)
const submitting = ref(false)

function getPlaceholder(w, h, text) {
  const c = ['e53e3e','dd6b20','38a169','3182ce','805ad5'][Math.abs((text||'').length || 0) % 5]
  return `https://placehold.co/${w}x${h}/${c}/white?text=${encodeURIComponent((text||'?').charAt(0))}`
}

const totalPrice = computed(() => items.value.reduce((s, i) => s + (i.price || 0) * i.quantity, 0))

const selectedCoupon = computed(() => myCoupons.value.find(c => c.id === selectedCouponId.value))

const selectedCouponName = computed(() => selectedCoupon.value?.couponName || '')
const couponDesc = computed(() => {
  if (!selectedCoupon.value) return ''
  const c = selectedCoupon.value
  return `满${c.minAmount}${c.type === 1 ? '减' + c.value + '元' : '打' + (c.value * 10).toFixed(1) + '折'}`
})

const discountAmount = computed(() => {
  if (!selectedCoupon.value || selectedCoupon.value.status !== 0) return 0
  const c = selectedCoupon.value
  if (totalPrice.value < (c.minAmount || 0)) return 0
  if (c.type === 1) return Math.min(c.value || 0, totalPrice.value)
  if (c.type === 2) {
    const rate = c.value || 0
    if (rate <= 0 || rate >= 1) return 0
    return totalPrice.value * (1 - rate)
  }
  return 0
})

const finalPrice = computed(() => Math.max(totalPrice.value - discountAmount.value, 0))

onMounted(async () => {
  try {
    const r = await getMyCoupons(0)
    myCoupons.value = r.data || []
  } catch {}
})

async function submitOrder() {
  if (!receiver.value.name || !receiver.value.phone || !receiver.value.address) {
    showToast('请填写完整收货信息')
    return
  }
  submitting.value = true
  try {
    const payload = { receiverInfo: { ...receiver.value }, userCouponId: selectedCouponId.value }
    if (items.value.length) {
      payload.items = items.value.map(i => ({
        id: i.id || null,
        productId: i.productId,
        skuId: i.skuId || null,
        quantity: i.quantity
      }))
    }
    await checkout(payload)
    sessionStorage.removeItem('checkoutItems')
    showToast('下单成功')
    router.push('/orders')
  } catch {
    showToast('下单失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.checkout { min-height: 100vh; background: #f7f7f7; padding-bottom: 30px; }

.card {
  background: #fff;
  margin: 8px 12px;
  padding: 4px 0;
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-card);
}
.card-label {
  font-size: 13px;
  font-weight: 600;
  color: #999;
  padding: 12px 16px 4px;
}

.order-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
}
.order-item + .order-item { border-top: 1px solid #f5f5f5; }
.item-img {
  width: 40px; height: 40px; border-radius: 6px;
  object-fit: cover; background: #f0f0f0;
}
.item-name { flex: 1; font-size: 14px; color: #333; }
.item-qty { color: #999; font-size: 13px; }
.item-sub { color: #e53e3e; font-weight: 600; }

.total-bar {
  background: #fff;
  margin: 8px 12px;
  padding: 14px 16px;
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-card);
}
.total-row {
  display: flex;
  justify-content: space-between;
  padding: 3px 0;
  font-size: 14px;
  color: #666;
}
.total-row.discount { color: #38a169; }
.total-row.final {
  margin-top: 8px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
  font-size: 16px;
  font-weight: 700;
  color: #1a1a1a;
}
.total-row.final span:last-child { color: #e53e3e; font-size: 20px; }

.submit-wrap { margin: 20px 16px; }

.picker { padding: 20px; }
.picker h4 { text-align: center; margin: 0 0 12px; font-size: 16px; }
.picker-btn { margin-top: 14px; }
.c-label { font-size: 11px; color: #999; }
</style>
