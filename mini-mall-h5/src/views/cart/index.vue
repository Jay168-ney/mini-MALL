<template>
  <div class="cart-page">
    <van-nav-bar title="购物车" left-arrow @click-left="$router.back()" fixed placeholder />

    <!-- Loading -->
    <van-loading v-if="loading" type="spinner" size="28" class="spin" />

    <!-- Empty -->
    <van-empty v-else-if="!items.length" description="购物车是空的">
      <van-button type="danger" round size="small" to="/">去逛逛</van-button>
    </van-empty>

    <!-- Cart list -->
    <template v-else>
      <van-swipe-cell v-for="item in items" :key="item.id" class="cart-item">
        <van-checkbox :model-value="item.checked === 1" @change="() => toggleCheck(item)" :checked-color="'#e53e3e'" class="cb" />
        <div class="item-body" @click="$router.push(`/product/${item.productId}`)">
          <div class="item-img-wrap">
            <img :src="item.productImage || getPlaceholder(80, 80, item.productName)" :alt="item.productName" />
          </div>
          <div class="item-info">
            <div class="item-name">{{ item.productName || '商品' }}</div>
            <div class="item-price">¥{{ (item.price || 0).toFixed(2) }}</div>
          </div>
        </div>
        <van-stepper v-model="item.quantity" min="1" max="99" @change="updateQty(item)" class="stepper" />
        <template #right>
          <van-button square type="danger" text="删除" @click="removeItem(item)" style="height:100%" />
        </template>
      </van-swipe-cell>

      <!-- Submit bar -->
      <van-submit-bar :price="totalPrice * 100" button-text="去结算" @submit="goCheckout" style="bottom:50px">
        <van-checkbox v-model="allChecked" @change="toggleAll" checked-color="#e53e3e">全选</van-checkbox>
      </van-submit-bar>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getCartList, updateCartQty, removeCartItem, toggleCartCheck } from '../../api'
import { showToast } from 'vant'

const router = useRouter()
const items = ref([])
const loading = ref(true)

const totalPrice = computed(() =>
  items.value.reduce((s, i) => s + (i.checked === 1 ? (i.price || 0) * i.quantity : 0), 0)
)
const allChecked = computed({
  get: () => items.value.length > 0 && items.value.every(i => i.checked === 1),
  set: (v) => toggleAll(v)
})

function getPlaceholder(w, h, text) {
  const c = ['e53e3e','dd6b20','38a169','3182ce','805ad5'][Math.abs((text||'').length || 0) % 5]
  return `https://placehold.co/${w}x${h}/${c}/white?text=${encodeURIComponent((text||'?').charAt(0))}`
}

async function load() {
  loading.value = true
  try {
    const r = await getCartList()
    items.value = r.data || []
  } finally {
    loading.value = false
  }
  if (window.__refreshCartBadge) window.__refreshCartBadge()
}

async function toggleCheck(item) {
  await toggleCartCheck(item.id)
  item.checked = item.checked === 1 ? 0 : 1
}
async function updateQty(item) {
  if (item.quantity <= 0) {
    await removeCartItem(item.id)
    items.value = items.value.filter(i => i.id !== item.id)
  } else {
    await updateCartQty(item.id, item.quantity)
  }
  if (window.__refreshCartBadge) window.__refreshCartBadge()
}
async function removeItem(item) {
  await removeCartItem(item.id)
  items.value = items.value.filter(i => i.id !== item.id)
  showToast('已删除')
  if (window.__refreshCartBadge) window.__refreshCartBadge()
}

function goCheckout() {
  const checked = items.value.filter(i => i.checked === 1)
  if (!checked.length) {
    showToast('请选择商品'); return
  }
  // 用 sessionStorage 传递结算清单，避免把整份 JSON 塞进 URL
  sessionStorage.setItem('checkoutItems', JSON.stringify(checked))
  router.push('/checkout')
}
async function toggleAll(v) {
  for (const item of items.value) {
    if ((item.checked === 1) !== !!v) {
      await toggleCartCheck(item.id)
      item.checked = v ? 1 : 0
    }
  }
}

onMounted(() => load())
</script>

<style scoped>
.cart-page { min-height: 100vh; background: #f7f7f7; }
.spin { display: block; margin: 80px auto; }

.cart-item {
  display: flex;
  align-items: center;
  background: #fff;
  margin: 8px 12px;
  padding: 12px 8px;
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-card);
}
.cb { margin: 0 8px; }
.item-body {
  display: flex;
  flex: 1;
  gap: 10px;
  cursor: pointer;
}
.item-img-wrap {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
  background: #f0f0f0;
  flex-shrink: 0;
}
.item-img-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.item-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 2px 0;
}
.item-name {
  font-size: 14px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  color: #333;
}
.item-price {
  color: var(--brand, #e53e3e);
  font-size: 16px;
  font-weight: 700;
}
.stepper { margin-right: 8px; }

/* Gradient checkout button */
:deep(.van-submit-bar__button) {
  background-image: var(--brand-grad, linear-gradient(135deg, #e53e3e, #c53030));
  border: none;
  box-shadow: var(--shadow-brand, 0 6px 20px rgba(229,62,62,.25));
}
:deep(.van-submit-bar) {
  border-radius: 16px 16px 0 0;
  box-shadow: 0 -4px 20px rgba(0,0,0,0.06);
}
</style>
