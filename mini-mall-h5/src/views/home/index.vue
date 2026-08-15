<template>
  <div class="home">
    <!-- Header -->
    <div class="header">
      <div class="header-row">
        <span class="brand">Mini Mall</span>
        <van-tag round type="danger" size="medium" @click="$router.push('/seckill')">秒杀</van-tag>
      </div>
      <van-search v-model="keyword" shape="round" placeholder="搜索商品" @search="onSearch" @update:model-value="onSuggest" background="transparent">
        <template #right-icon>
          <van-icon name="photograph" size="20" color="#fff" @click="triggerImageSearch" style="cursor:pointer" />
        </template>
      </van-search>
      <!-- Search suggestions -->
      <div class="suggestions" v-if="suggestions.length && keyword.length >= 2">
        <div v-for="s in suggestions" :key="s" class="sug-item" @click="onSearch(s)">{{ s }}</div>
      </div>
    </div>

    <!-- Banner -->
    <van-swipe :autoplay="3500" indicator-color="#e53e3e" class="banner" lazy-render>
      <van-swipe-item v-for="(b, i) in banners" :key="i">
        <div class="banner-slide" :style="{ background: b.bg }">
          <div class="banner-content">
            <span class="banner-title">{{ b.title }}</span>
            <span class="banner-sub">{{ b.sub }}</span>
          </div>
        </div>
      </van-swipe-item>
    </van-swipe>

    <!-- Quick Nav -->
    <div class="quick-bar">
      <div class="quick-item" v-for="q in quickLinks" :key="q.text" @click="$router.push(q.to)">
        <span class="q-icon">{{ q.icon }}</span>
        <span class="q-label">{{ q.text }}</span>
      </div>
    </div>

    <!-- Image Search Result -->
    <div class="img-search-result" v-if="imageSearching">
      <van-loading size="20" /> AI 识别中...
    </div>

    <!-- AI Recommendations (logged-in users) -->
    <div class="section" v-if="recommendProducts.length">
      <div class="section-head">
        <span class="section-title">🤖 猜你喜欢</span>
        <span class="ai-badge">AI</span>
      </div>
      <div class="product-grid">
        <div class="product-card" v-for="p in recommendProducts" :key="p.id" @click="$router.push(`/product/${p.id}`)">
          <div class="card-img-wrap">
            <img :src="p.mainImage || getPlaceholder(200, 200, p.name)" :alt="p.name" />
          </div>
          <div class="card-info">
            <div class="card-name">{{ p.name }}</div>
            <div class="card-price">¥{{ p.price }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- Loading -->
    <van-skeleton title :row="3" v-if="loading" style="margin:12px" />

    <!-- Error -->
    <van-empty v-else-if="error" description="加载失败">
      <van-button type="danger" size="small" round @click="load">重新加载</van-button>
    </van-empty>

    <!-- Content -->
    <template v-else>
      <!-- Hot -->
      <div class="section">
        <div class="section-head">
          <span class="section-title">热卖推荐</span>
          <span class="section-more" @click="$router.push('/category')">更多 →</span>
        </div>
        <div class="product-grid">
          <div class="product-card" v-for="p in hotProducts" :key="p.id" @click="$router.push(`/product/${p.id}`)">
            <div class="card-img-wrap">
              <img :src="p.mainImage || getPlaceholder(200, 200, p.name)" :alt="p.name" />
              <span class="card-badge" v-if="p.isHot">热卖</span>
            </div>
            <div class="card-info">
              <div class="card-name">{{ p.name }}</div>
              <div class="card-price">¥{{ p.price }}</div>
            </div>
          </div>
        </div>
        <van-empty v-if="!hotProducts.length" description="暂无热卖商品" />
      </div>

      <!-- New -->
      <div class="section">
        <div class="section-head">
          <span class="section-title">新品上市</span>
          <span class="section-more" @click="$router.push('/category')">更多 →</span>
        </div>
        <div class="product-grid">
          <div class="product-card" v-for="p in newProducts" :key="p.id" @click="$router.push(`/product/${p.id}`)">
            <div class="card-img-wrap">
              <img :src="p.mainImage || getPlaceholder(200, 200, p.name)" :alt="p.name" />
              <span class="card-badge new" v-if="p.isNew">新品</span>
            </div>
            <div class="card-info">
              <div class="card-name">{{ p.name }}</div>
              <div class="card-price">¥{{ p.price }}</div>
            </div>
          </div>
        </div>
        <van-empty v-if="!newProducts.length" description="暂无新品" />
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getHotProducts, getNewProducts, aiSuggestions, aiRecommend, aiImageSearch } from '../../api'
import { showToast } from 'vant'

const keyword = ref('')
const hotProducts = ref([])
const newProducts = ref([])
const recommendProducts = ref([])
const suggestions = ref([])
const imageSearching = ref(false)
const loading = ref(true)
const error = ref(false)

let suggestTimer = null

const banners = [
  { bg: 'linear-gradient(135deg, #2d3436, #636e72)', title: '新品首发', sub: '限时特惠 低至5折' },
  { bg: 'linear-gradient(135deg, #6c5ce7, #a29bfe)', title: '数码狂欢', sub: '爆款直降500元' },
  { bg: 'linear-gradient(135deg, #e17055, #fab1a0)', title: '周末闪购', sub: '满200减30' }
]

const quickLinks = [
  { icon: '⚡', text: '限时秒杀', to: '/seckill' },
  { icon: '🎫', text: '领券中心', to: '/coupons' },
  { icon: '📦', text: '我的订单', to: '/orders' },
  { icon: '🛒', text: '购物车', to: '/cart' }
]

function getPlaceholder(w, h, text) {
  const colors = ['e53e3e', 'dd6b20', '38a169', '3182ce', '805ad5']
  const c = colors[Math.abs(text?.length || 0) % colors.length]
  return `https://placehold.co/${w}x${h}/${c}/white?text=${encodeURIComponent((text || '?').charAt(0))}`
}

function onSuggest(val) {
  clearTimeout(suggestTimer)
  if (!val || val.length < 2) { suggestions.value = []; return }
  suggestTimer = setTimeout(async () => {
    try { const r = await aiSuggestions(val); suggestions.value = r.data || [] }
    catch { suggestions.value = [] }
  }, 400)
}

function onSearch(val) {
  suggestions.value = []
  keyword.value = val || keyword.value
  if (keyword.value) location.hash = `/category?keyword=${encodeURIComponent(keyword.value)}`
}

function triggerImageSearch() {
  const input = document.createElement('input')
  input.type = 'file'; input.accept = 'image/*'
  input.onchange = async (e) => {
    const file = e.target.files[0]
    if (!file) return
    imageSearching.value = true
    try {
      const r = await aiImageSearch(file)
      if (r.data && r.data.length) {
        location.hash = `/category?imageSearch=true`
        sessionStorage.setItem('imageSearchResults', JSON.stringify(r.data))
        window.location.reload()
      } else {
        showToast('未找到匹配商品')
      }
    } catch { showToast('识别失败')
    } finally { imageSearching.value = false }
  }
  input.click()
}

async function loadRecommend() {
  try {
    const token = localStorage.getItem('token')
    if (!token) return
    const r = await aiRecommend()
    if (r.data && r.data.length) recommendProducts.value = r.data.slice(0, 6)
  } catch {}
}

async function load() {
  loading.value = true
  error.value = false
  try {
    const [h, n] = await Promise.all([getHotProducts(6), getNewProducts(6)])
    hotProducts.value = h.data || []
    newProducts.value = n.data || []
  } catch {
    error.value = true
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => { load(); loadRecommend() })
</script>

<style scoped>
.home { background: #f7f7f7; min-height: 100vh; }

/* Header */
.header {
  background: linear-gradient(160deg, #e53e3e, #c53030);
  padding: 8px 16px 0;
}
.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 0;
}
.brand {
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 2px;
}

/* Banner */
.banner {
  margin: 12px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
}
.banner-slide {
  height: 150px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.banner-content {
  text-align: center;
}
.banner-title {
  display: block;
  color: #fff;
  font-size: 24px;
  font-weight: 700;
  text-shadow: 0 2px 6px rgba(0,0,0,0.2);
}
.banner-sub {
  display: block;
  color: rgba(255,255,255,0.9);
  font-size: 14px;
  margin-top: 4px;
}

/* Quick Nav */
.quick-bar {
  display: flex;
  background: #fff;
  margin: 0 12px;
  padding: 16px 0;
  border-radius: 12px;
  box-shadow: 0 1px 6px rgba(0,0,0,0.04);
}
.quick-item {
  flex: 1;
  text-align: center;
  cursor: pointer;
}
.q-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  margin: 0 auto 4px;
  font-size: 22px;
  border-radius: 14px;
  background: linear-gradient(135deg, #fff5f5, #ffe4e6);
  box-shadow: inset 0 1px 2px rgba(229,62,62,0.06);
}
.q-label {
  font-size: 12px;
  color: #555;
}

/* Section */
.section {
  margin-top: 14px;
}
.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16px 10px;
}
.section-title {
  font-size: 17px;
  font-weight: 700;
  color: #1a1a1a;
}
.section-more {
  font-size: 13px;
  color: #999;
  cursor: pointer;
}

/* Product Grid */
.product-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  padding: 0 12px 12px;
}
.product-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  box-shadow: 0 2px 10px rgba(0,0,0,0.04);
  transition: transform 0.15s;
}
.product-card:active {
  transform: scale(0.97);
}
.card-img-wrap {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  overflow: hidden;
  background: #f0f0f0;
}
.card-img-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.card-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  background: #e53e3e;
  color: #fff;
  font-size: 10px;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 600;
}
.card-badge.new {
  background: #38a169;
}
.card-info {
  padding: 10px;
}
.card-name {
  font-size: 13px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  color: #333;
}
.card-price {
  color: #e53e3e;
  font-size: 17px;
  font-weight: 700;
  margin-top: 4px;
}

/* AI */
.ai-badge {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  font-size: 10px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
}
.suggestions {
  background: #fff;
  margin: -8px 0 0;
  padding: 0 16px 8px;
  border-radius: 0 0 12px 12px;
}
.sug-item {
  padding: 8px 0;
  font-size: 13px;
  color: #333;
  cursor: pointer;
  border-bottom: 1px solid #f5f5f5;
}
.sug-item:last-child { border-bottom: none; }
.sug-item:active { color: #e53e3e; }
.img-search-result {
  text-align: center;
  padding: 20px;
  color: #667eea;
  font-size: 14px;
}
</style>
