<template>
  <div class="detail">
    <van-nav-bar title="商品详情" left-arrow @click-left="$router.back()" fixed placeholder />

    <!-- Loading -->
    <van-skeleton :row="8" v-if="loading" style="margin:12px" />

    <!-- Error -->
    <van-empty v-else-if="error" description="加载失败">
      <van-button type="danger" size="small" round @click="load">重新加载</van-button>
    </van-empty>

    <!-- Content -->
    <template v-else>
      <!-- Carousel -->
      <van-swipe v-if="gallery.length" class="img-stage" :autoplay="3000" indicator-color="white">
        <van-swipe-item v-for="(img, i) in gallery" :key="i">
          <img :src="img" :alt="product.name" @click="previewImage(i)" />
        </van-swipe-item>
        <template #indicator="{ active, total }">
          <div class="swipe-indicator">{{ active + 1 }}/{{ total }}</div>
        </template>
      </van-swipe>
      <div class="img-stage" v-else>
        <img :src="product.mainImage || getPlaceholder(375, 375, product.name)" :alt="product.name" />
      </div>

      <!-- Price & Info -->
      <div class="info-card">
        <div class="price-row">
          <span class="price">¥{{ product.price }}</span>
          <span class="orig" v-if="product.originalPrice">¥{{ product.originalPrice }}</span>
        </div>
        <h1 class="name">{{ product.name }}</h1>
        <p class="sub" v-if="product.subTitle">{{ product.subTitle }}</p>
        <div class="meta">
          <span>已售 {{ product.sales || 0 }}</span>
          <span>库存 {{ product.stock || 0 }}</span>
        </div>
      </div>

      <!-- SKU -->
      <van-cell title="选择规格" is-link :value="selectedSkuName || '请选择'" @click="showSku = true" />

      <!-- Spec params -->
      <div class="section-title">规格参数</div>
      <div class="spec-card" v-if="Object.keys(specs).length">
        <div class="spec-row" v-for="(val, key) in specs" :key="key">
          <span class="spec-k">{{ key }}</span>
          <span class="spec-v">{{ val }}</span>
        </div>
      </div>
      <div class="spec-card empty" v-else>暂无规格信息</div>

      <!-- Reviews summary -->
      <div class="section-title">商品评价 <span class="count" v-if="reviewSummary.total > 0">({{ reviewSummary.total }})</span></div>
      <div class="summary-card" v-if="reviewSummary.total > 0">
        <div class="sum-left">
          <div class="sum-score">{{ reviewSummary.avgRating }}</div>
          <div class="sum-sub">综合评分</div>
        </div>
        <div class="sum-bars">
          <div class="bar-row" v-for="s in 5" :key="s">
            <span class="bar-label">{{ s }}星</span>
            <div class="bar-track">
              <div class="bar-fill" :style="{ width: barPct(s) }"></div>
            </div>
            <span class="bar-num">{{ reviewSummary.starCounts[s] || 0 }}</span>
          </div>
        </div>
      </div>
      <div v-if="reviews.length" class="review-list">
        <div v-for="rv in reviews" :key="rv.id" class="review-item">
          <div class="rv-head">
            <span class="rv-avatar">{{ (rv.nickname || ('用户' + rv.userId)).charAt(0) }}</span>
            <span class="rv-user">{{ rv.nickname || ('用户' + rv.userId) }}</span>
            <van-rate v-model="rv.rating" size="12" readonly color="var(--brand, #e53e3e)" />
            <span class="rv-time" v-if="rv.createTime">{{ (rv.createTime || '').slice(0, 10) }}</span>
          </div>
          <div class="rv-text">{{ rv.content || '好评' }}</div>
          <div class="rv-imgs" v-if="rvImages(rv).length">
            <img v-for="(img, j) in rvImages(rv)" :key="j" :src="img" class="rv-thumb" @click="previewReviewImage(rvImages(rv), j)" />
          </div>
        </div>
        <div class="load-more" v-if="reviews.length < reviewTotal" @click="loadMoreReviews">
          查看更多评价（{{ reviewTotal - reviews.length }}）
        </div>
      </div>
      <van-empty v-else description="暂无评价，快来抢沙发~" />

      <!-- Related -->
      <div class="section-title" v-if="extra.relatedProducts && extra.relatedProducts.length">相关推荐</div>
      <div class="related-scroll" v-if="extra.relatedProducts && extra.relatedProducts.length">
        <div v-for="rp in extra.relatedProducts" :key="rp.id" class="related-card" @click="$router.push(`/product/${rp.id}`)">
          <img :src="rp.mainImage || getPlaceholder(160, 160, rp.name)" :alt="rp.name" />
          <div class="rp-name">{{ rp.name }}</div>
          <div class="rp-price">¥{{ rp.price }}</div>
        </div>
      </div>

      <!-- Detail -->
      <div class="section-title">商品详情</div>
      <div class="detail-html" v-html="sanitizeHtml(product.detail || product.description || '')"></div>

      <!-- Action Bar -->
      <van-action-bar safe-area-inset-bottom>
        <van-action-bar-icon icon="cart-o" text="购物车" @click="$router.push('/cart')" />
        <van-action-bar-button type="warning" text="加入购物车" @click="addCart" />
        <van-action-bar-button type="danger" text="立即购买" @click="buyNow" />
      </van-action-bar>
    </template>

    <!-- SKU Popup -->
    <van-popup v-model:show="showSku" position="bottom" round>
      <div class="sku-box">
        <h4>选择规格</h4>
        <div class="sku-list">
          <div v-for="s in skus" :key="s.id" class="sku-opt" :class="{ active: selectedSku?.id === s.id }" @click="selectSku(s)">
            <div class="sku-name">{{ s.name }}</div>
            <div class="sku-price">¥{{ s.price }}</div>
          </div>
        </div>
        <van-stepper v-model="quantity" min="1" :max="selectedSku?.stock || product.stock || 1" class="sku-qty" />
        <van-button type="danger" round block @click="confirmSku" class="sku-btn">确定</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getProductDetail, getSkus, getProductReviews, getProductExtra, getReviewSummary, addToCart } from '../../api'
import { showToast, showImagePreview } from 'vant'

const route = useRoute()
const router = useRouter()

const product = ref({})
const skus = ref([])
const reviews = ref([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewSummary = ref({ total: 0, avgRating: '0', starCounts: {} })
const extra = ref({})
const loading = ref(true)
const error = ref(false)
const showSku = ref(false)
const selectedSku = ref(null)
const selectedSkuName = ref('')
const quantity = ref(1)

// images field is a JSON string (or array); always put mainImage first
const gallery = computed(() => {
  const images = product.value.images
  let arr = []
  if (typeof images === 'string') {
    try { arr = JSON.parse(images) || [] } catch { arr = [] }
  } else if (Array.isArray(images)) {
    arr = images
  }
  if (product.value.mainImage && !arr.includes(product.value.mainImage)) {
    arr.unshift(product.value.mainImage)
  }
  return arr.filter(Boolean)
})

// spec is a JSON object/string on each SKU
const specs = computed(() => {
  const src = selectedSku.value?.spec || skus.value[0]?.spec
  if (!src) return {}
  if (typeof src === 'string') {
    try { return JSON.parse(src) || {} } catch { return {} }
  }
  return src || {}
})

// 轻量 XSS 过滤：保留富文本标签，剔除脚本/内联事件/javascript: 协议
function sanitizeHtml(html) {
  if (!html) return ''
  return String(html)
    .replace(/<script[\s\S]*?<\/script>/gi, '')
    .replace(/<iframe[\s\S]*?<\/iframe>/gi, '')
    .replace(/<object[\s\S]*?<\/object>/gi, '')
    .replace(/<embed[\s\S]*?>/gi, '')
    .replace(/\son\w+\s*=\s*("[^"]*"|'[^']*'|[^\s>]+)/gi, '')
    .replace(/(href|src)\s*=\s*["']?\s*javascript:[^"'>\s]*/gi, '')
}

function barPct(star) {
  const total = reviewSummary.value.total || 0
  const n = reviewSummary.value.starCounts?.[star] || 0
  return total ? `${(n / total * 100).toFixed(1)}%` : '0%'
}

function rvImages(rv) {
  if (!rv.images) return []
  if (typeof rv.images === 'string') {
    try { return JSON.parse(rv.images) || [] } catch { return [] }
  }
  return rv.images || []
}

function getPlaceholder(w, h, text) {
  const c = ['e53e3e', 'dd6b20', '38a169', '3182ce', '805ad5'][Math.abs((text || '').length || 0) % 5]
  return `https://placehold.co/${w}x${h}/${c}/white?text=${encodeURIComponent((text || '?').charAt(0))}`
}

async function load() {
  loading.value = true
  error.value = false
  try {
    const id = route.params.id
    const [p, s, rv, ex, sm] = await Promise.all([
      getProductDetail(id), getSkus(id), getProductReviews(id),
      getProductExtra(id), getReviewSummary(id)
    ])
    product.value = p.data || {}
    skus.value = s.data || []
    reviews.value = rv.data?.records || []
    reviewTotal.value = rv.data?.total || reviews.value.length
    extra.value = ex.data || {}
    reviewSummary.value = sm.data || { total: 0, avgRating: '0', starCounts: {} }
  } catch {
    error.value = true
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => load())

function selectSku(s) { selectedSku.value = s; selectedSkuName.value = s.name }
function confirmSku() { showSku.value = false }

function previewImage(i) { showImagePreview({ images: gallery.value, startPosition: i }) }
function previewReviewImage(imgs, j) { showImagePreview({ images: imgs, startPosition: j }) }

async function loadMoreReviews() {
  reviewPage.value += 1
  try {
    const rv = await getProductReviews(route.params.id, { page: reviewPage.value, size: 10 })
    reviews.value = reviews.value.concat(rv.data?.records || [])
    reviewTotal.value = rv.data?.total || reviews.value.length
  } catch {
    reviewPage.value -= 1
  }
}

async function addCart() {
  if (skus.value.length && !selectedSku.value) { showSku.value = true; return }
  try {
    await addToCart({ productId: product.value.id, skuId: selectedSku.value?.id, quantity: quantity.value })
    showToast('已加入购物车')
    if (window.__refreshCartBadge) window.__refreshCartBadge()
  } catch { showToast('添加失败，请重试') }
}

async function buyNow() {
  if (skus.value.length && !selectedSku.value) { showSku.value = true; return }
  // 直达结算：单件商品写入 sessionStorage，不再先加购物车
  sessionStorage.setItem('checkoutItems', JSON.stringify([{
    productId: product.value.id,
    skuId: selectedSku.value?.id || null,
    quantity: quantity.value,
    productName: product.value.name,
    productImage: product.value.mainImage,
    price: selectedSku.value?.price ?? product.value.price
  }]))
  router.push('/checkout')
}
</script>

<style scoped>
.detail { background: #f7f7f7; padding-bottom: 50px; }

.img-stage {
  background: #fff;
  position: relative;
}
.img-stage img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
}
.swipe-indicator {
  position: absolute;
  right: 12px;
  bottom: 10px;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
}

.info-card {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}
.price-row { display: flex; align-items: baseline; gap: 8px; }
.price {
  color: var(--brand, #e53e3e);
  font-size: 26px;
  font-weight: 800;
}
.orig {
  color: #bbb;
  font-size: 14px;
  text-decoration: line-through;
}
.name {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
  margin: 8px 0 4px;
  line-height: 1.5;
}
.sub {
  color: var(--brand, #e53e3e);
  font-size: 13px;
  margin: 0 0 6px;
}
.meta {
  display: flex;
  gap: 16px;
  color: #aaa;
  font-size: 12px;
}

.section-title {
  font-size: 15px;
  font-weight: 700;
  padding: 14px 16px;
  background: #fff;
  margin: 8px 0 0;
  color: #1a1a1a;
}
.section-title .count { font-weight: 400; color: #999; font-size: 13px; }

.spec-card {
  background: #fff;
  padding: 4px 16px;
  border-top: 1px solid #f5f5f5;
}
.spec-card.empty { padding: 16px; color: #aaa; text-align: center; font-size: 13px; }
.spec-row {
  display: flex;
  padding: 10px 0;
  border-bottom: 1px solid #f7f7f7;
  font-size: 13px;
}
.spec-row:last-child { border-bottom: none; }
.spec-k { width: 90px; color: #999; flex-shrink: 0; }
.spec-v { flex: 1; color: #333; }

.summary-card {
  background: #fff;
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 16px;
  border-top: 1px solid #f5f5f5;
}
.sum-left { text-align: center; flex-shrink: 0; }
.sum-score { font-size: 34px; font-weight: 800; color: var(--brand, #e53e3e); line-height: 1; }
.sum-sub { font-size: 11px; color: #999; margin-top: 4px; }
.sum-bars { flex: 1; display: flex; flex-direction: column; gap: 5px; }
.bar-row { display: flex; align-items: center; gap: 8px; font-size: 11px; color: #999; }
.bar-label { width: 28px; }
.bar-track {
  flex: 1;
  height: 6px;
  background: #f0f0f0;
  border-radius: 3px;
  overflow: hidden;
}
.bar-fill { height: 100%; background: var(--brand, #e53e3e); border-radius: 3px; }
.bar-num { width: 24px; text-align: right; }

.review-list { background: #fff; }
.review-item { padding: 12px 16px; border-bottom: 1px solid #f5f5f5; }
.rv-head { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.rv-avatar {
  width: 24px; height: 24px; border-radius: 50%;
  background: linear-gradient(135deg, var(--brand, #e53e3e), #c53030);
  color: #fff; font-size: 11px;
  display: flex; align-items: center; justify-content: center;
  font-weight: 600;
}
.rv-user { font-size: 13px; color: #666; }
.rv-time { margin-left: auto; font-size: 11px; color: #bbb; }
.rv-text { font-size: 14px; color: #333; line-height: 1.6; }
.rv-imgs { display: flex; gap: 8px; margin-top: 8px; flex-wrap: wrap; }
.rv-thumb {
  width: 72px; height: 72px;
  object-fit: cover;
  border-radius: 8px;
  cursor: pointer;
}
.load-more {
  text-align: center;
  padding: 12px;
  color: var(--brand, #e53e3e);
  font-size: 13px;
  cursor: pointer;
}

.related-scroll {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  padding: 12px 16px;
  background: #fff;
}
.related-card {
  flex-shrink: 0;
  width: 120px;
}
.related-card img {
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 10px;
}
.rp-name {
  font-size: 12px;
  color: #333;
  margin: 6px 0 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rp-price { font-size: 14px; color: var(--brand, #e53e3e); font-weight: 700; }

.detail-html { background: #fff; padding: 16px; }
.detail-html :deep(img) { max-width: 100%; }

.sku-box { padding: 24px 20px; min-height: 200px; }
.sku-box h4 { text-align: center; margin: 0 0 16px; font-size: 16px; }
.sku-list { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 16px; }
.sku-opt {
  border: 1px solid #e0e0e0; border-radius: 8px;
  padding: 10px 18px; text-align: center; cursor: pointer; min-width: 80px;
  transition: all 0.15s;
}
.sku-opt.active { border-color: var(--brand, #e53e3e); background: #fff5f5; }
.sku-name { font-size: 14px; }
.sku-price { font-size: 12px; color: var(--brand, #e53e3e); margin-top: 2px; }
.sku-qty { margin-bottom: 8px; }
.sku-btn { margin-top: 12px; }

:deep(.van-action-bar) { box-shadow: 0 -1px 6px rgba(0,0,0,0.04); }
</style>
