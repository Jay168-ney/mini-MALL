<template>
  <div class="category-page">
    <!-- Header with search -->
    <div class="header">
      <van-search v-model="keyword" shape="round" placeholder="搜索商品" @search="doSearch" />
    </div>

    <!-- Loading -->
    <van-loading v-if="loading" type="spinner" size="28" class="spin" />

    <!-- Main Category View -->
    <template v-else-if="!activeCat">
      <!-- Banner -->
      <div class="cat-banner">
        <van-swipe :autoplay="3000" indicator-color="#e53e3e" class="banner-swipe">
          <van-swipe-item v-for="(b, i) in banners" :key="i">
            <div class="banner-slide" :style="{ background: b.bg }">
              <span class="banner-text">{{ b.text }}</span>
              <span class="banner-sub">{{ b.sub }}</span>
            </div>
          </van-swipe-item>
        </van-swipe>
      </div>

      <!-- Category sections -->
      <div class="cat-section" v-for="parent in parentCategories" :key="parent.id">
        <div class="section-header">
          <span class="section-icon">{{ CAT_ICONS[parent.id] || '📦' }}</span>
          <span class="section-title">{{ parent.name }}</span>
          <span class="section-more" @click="expandParent(parent)">全部 →</span>
        </div>
        <div class="child-grid">
          <div
            v-for="child in getChildren(parent.id)"
            :key="child.id"
            class="child-card"
            @click="selectCat(child)"
          >
            <div class="child-icon">{{ CAT_ICONS[child.id] || '📦' }}</div>
            <div class="child-name">{{ child.name }}</div>
          </div>
        </div>
      </div>
    </template>

    <!-- Sub-category Product View -->
    <template v-else>
      <div class="sub-header">
        <van-icon name="arrow-left" size="20" @click="backToMain" />
        <span class="sub-title">{{ activeCat.name }}</span>
        <span></span>
      </div>

      <!-- Sub-category filter bar -->
      <div class="filter-bar">
        <span
          v-for="s in sortOptions" :key="s.key"
          class="filter-item"
          :class="{ active: sortBy === s.key }"
          @click="sortProducts(s.key)"
        >{{ s.label }}</span>
      </div>

      <!-- Products -->
      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <van-list v-if="sortedProducts.length" v-model:loading="listLoading" :finished="finished"
                  finished-text="没有更多了" :immediate-check="false" @load="loadMore">
          <div class="grid">
            <div class="card" v-for="p in sortedProducts" :key="p.id" @click="$router.push(`/product/${p.id}`)">
              <div class="card-img">
                <img :src="p.mainImage || placeholder(p.name)" :alt="p.name" loading="lazy" />
                <span class="badge hot" v-if="p.isHot">热卖</span>
              </div>
              <div class="card-body">
                <div class="card-name">{{ p.name }}</div>
                <div class="card-price-row">
                  <span class="card-price">¥{{ p.price }}</span>
                  <span class="card-orig" v-if="p.originalPrice > p.price">¥{{ p.originalPrice }}</span>
                </div>
                <div class="card-meta">
                  <span>已售 {{ p.sales || 0 }}</span>
                  <van-icon name="cart-o" size="16" color="#e53e3e" @click.stop="quickAddCart(p)" />
                </div>
              </div>
            </div>
          </div>
        </van-list>
        <van-empty v-else description="暂无商品">
          <van-button type="danger" size="small" round @click="backToMain">返回分类</van-button>
        </van-empty>
      </van-pull-refresh>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getCategoryTree, getProducts, addToCart } from '../../api'
import { showToast } from 'vant'

const route = useRoute()
const keyword = ref(route.query.keyword || '')
const allCategories = ref([])
const activeCat = ref(null)
const products = ref([])
const loading = ref(true)
const refreshing = ref(false)
const sortBy = ref('default')
const isImageSearch = ref(false)
const page = ref(1)
const pageSize = 20
const finished = ref(false)
const listLoading = ref(false)
const currentQuery = ref({})

const CAT_ICONS = { 1:'📱', 2:'👔', 3:'🥤', 4:'📱', 5:'💻', 6:'🎧', 7:'👔', 8:'👗', 9:'🍪', 10:'🥤' }
const COLORS = ['2d3436','636e72','0984e3','6c5ce7','e84393','d63031','00b894','e17055']

const banners = [
  { bg: 'linear-gradient(135deg, #e53e3e, #f56565)', text: '手机数码', sub: '爆款直降500元' },
  { bg: 'linear-gradient(135deg, #6c5ce7, #a29bfe)', text: '男装女装', sub: '新品限时特惠' },
  { bg: 'linear-gradient(135deg, #38a169, #68d391)', text: '零食饮料', sub: '满199减50' }
]

const sortOptions = [
  { key: 'default', label: '综合' },
  { key: 'sales', label: '销量' },
  { key: 'price_asc', label: '价格↑' },
  { key: 'price_desc', label: '价格↓' }
]

const parentCategories = computed(() => allCategories.value.filter(c => c.parentId === 0))
const sortedProducts = computed(() => {
  const arr = [...products.value]
  switch (sortBy.value) {
    case 'sales': return arr.sort((a, b) => (b.sales || 0) - (a.sales || 0))
    case 'price_asc': return arr.sort((a, b) => (a.price || 0) - (b.price || 0))
    case 'price_desc': return arr.sort((a, b) => (b.price || 0) - (a.price || 0))
    default: return arr
  }
})

function placeholder(text) {
  const c = COLORS[Math.abs((text || '').length) % COLORS.length]
  return `https://placehold.co/200x200/${c}/white?text=${encodeURIComponent((text||'?').slice(0,4))}`
}

function getChildren(parentId) {
  const parent = allCategories.value.find(c => c.id === parentId)
  return parent?.children || []
}

function expandParent(parent) {
  // "全部" → 展示该父分类下所有商品（后端会把父分类扩展为全部子分类）
  selectCat(parent)
}

async function loadCategories() {
  const r = await getCategoryTree()
  allCategories.value = r.data || []
  loading.value = false
}

async function selectCat(cat) {
  activeCat.value = cat
  isImageSearch.value = false
  products.value = []
  sortBy.value = 'default'
  await fetchProducts(cat.id)
}

async function fetchProducts(catId) {
  currentQuery.value = { categoryId: catId }
  loading.value = true
  page.value = 1
  finished.value = false
  try {
    const r = await getProducts({ ...currentQuery.value, page: page.value, size: pageSize })
    products.value = r.data?.records || []
    finished.value = products.value.length >= (r.data?.total || 0)
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (isImageSearch.value || finished.value) return
  page.value += 1
  try {
    const r = await getProducts({ ...currentQuery.value, page: page.value, size: pageSize })
    products.value = products.value.concat(r.data?.records || [])
    finished.value = products.value.length >= (r.data?.total || 0)
  } catch {
    page.value -= 1
  }
}

function sortProducts(key) { sortBy.value = key }

function backToMain() {
  activeCat.value = null
  products.value = []
  isImageSearch.value = false
}

function loadImageSearchResults() {
  const raw = sessionStorage.getItem('imageSearchResults')
  sessionStorage.removeItem('imageSearchResults')   // consume once, avoid stale results on refresh
  if (raw) {
    try {
      const list = JSON.parse(raw)
      if (Array.isArray(list) && list.length) {
        activeCat.value = { id: 0, name: '相似商品' }
        products.value = list
        isImageSearch.value = true
        finished.value = true
        return
      }
    } catch {}
  }
  showToast('未找到匹配商品')
}

async function onRefresh() {
  if (isImageSearch.value) {
    refreshing.value = false
    return
  }
  if (activeCat.value) {
    // 重载当前查询（分类浏览或关键字搜索）
    page.value = 1
    finished.value = false
    const r = await getProducts({ ...currentQuery.value, page: 1, size: pageSize })
    products.value = r.data?.records || []
    finished.value = products.value.length >= (r.data?.total || 0)
  }
  refreshing.value = false
}

function doSearch(val) {
  if (!val) return
  location.hash = `/category?keyword=${encodeURIComponent(val)}`
  keyword.value = val
  currentQuery.value = { keyword: val }
  activeCat.value = { id: null, name: '搜索结果' }
  isImageSearch.value = false
  products.value = []
  page.value = 1
  finished.value = false
  loading.value = true
  getProducts({ ...currentQuery.value, page: 1, size: pageSize }).then(r => {
    products.value = r.data?.records || []
    finished.value = products.value.length >= (r.data?.total || 0)
  }).finally(() => loading.value = false)
}

async function quickAddCart(p) {
  try {
    await addToCart({ productId: p.id, quantity: 1 })
    showToast('已加入购物车')
    if (window.__refreshCartBadge) window.__refreshCartBadge()
  } catch { showToast('添加失败') }
}

onMounted(() => {
  loadCategories()
  if (route.query.imageSearch === 'true') {
    loading.value = false
    loadImageSearchResults()
    return
  }
  if (route.query.keyword) doSearch(route.query.keyword)
})
</script>

<style scoped>
.category-page { background: #f7f7f7; min-height: 100vh; }
.header { position: sticky; top: 0; z-index: 10; background: #fff; }
.spin { display: block; margin: 100px auto; }

/* Banner */
.cat-banner { margin: 10px 12px; }
.banner-swipe { border-radius: 12px; overflow: hidden; box-shadow: 0 2px 10px rgba(0,0,0,0.06); }
.banner-slide {
  height: 120px; display: flex; flex-direction: column;
  align-items: center; justify-content: center;
}
.banner-text { color: #fff; font-size: 22px; font-weight: 700; }
.banner-sub { color: rgba(255,255,255,0.85); font-size: 13px; margin-top: 4px; }

/* Category sections */
.cat-section { background: #fff; margin: 10px 12px; padding: 12px 0; border-radius: var(--card-radius); box-shadow: var(--shadow-card); }
.section-header {
  display: flex; align-items: center; gap: 8px;
  padding: 0 14px 10px;
}
.section-icon {
  font-size: 18px;
  width: 34px; height: 34px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 10px;
  background: linear-gradient(135deg, #fff5f5, #ffe4e6);
}
.section-title { font-size: 16px; font-weight: 700; color: #1a1a1a; flex: 1; }
.section-more { font-size: 12px; color: #999; cursor: pointer; }

.child-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 2px;
  padding: 0 8px;
}
.child-card {
  display: flex; flex-direction: column;
  align-items: center; gap: 6px;
  padding: 14px 4px; cursor: pointer; border-radius: 12px;
  transition: transform 0.15s, background 0.15s;
}
.child-card:active { transform: scale(0.94); }
.child-icon {
  font-size: 24px;
  width: 52px; height: 52px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 16px;
  background: linear-gradient(135deg, #fff5f5, #ffe4e6);
  box-shadow: inset 0 1px 2px rgba(229,62,62,0.06);
}
.child-name { font-size: 12px; color: #333; text-align: center; }

/* Sub-header */
.sub-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 12px 14px; background: #fff;
  border-bottom: 1px solid #f0f0f0;
}
.sub-title { font-size: 16px; font-weight: 700; }

/* Filter bar */
.filter-bar {
  display: flex; background: #fff;
  border-bottom: 1px solid #f0f0f0;
  position: sticky; top: 0; z-index: 5;
}
.filter-item {
  flex: 1; text-align: center; padding: 10px 0;
  font-size: 13px; color: #666; cursor: pointer;
}
.filter-item.active { color: #e53e3e; font-weight: 600; }

/* Grid */
.grid {
  display: grid; grid-template-columns: repeat(2, 1fr);
  gap: 10px; padding: 10px;
}
@media (min-width: 768px) { .grid { grid-template-columns: repeat(3, 1fr); } }

.card {
  background: #fff; border-radius: 10px; overflow: hidden;
  cursor: pointer; box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}
.card:active { transform: scale(0.97); }
.card-img {
  position: relative; aspect-ratio: 1;
  background: #f0f0f0; overflow: hidden;
}
.card-img img { width: 100%; height: 100%; object-fit: cover; }
.badge {
  position: absolute; top: 6px; left: 6px;
  padding: 2px 8px; border-radius: 4px;
  font-size: 10px; color: #fff; font-weight: 600;
  background: linear-gradient(135deg, #e53e3e, #f56565);
}
.card-body { padding: 10px; }
.card-name {
  font-size: 13px; line-height: 1.4; color: #333;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.card-price-row { display: flex; align-items: baseline; gap: 4px; margin-top: 4px; }
.card-price { color: #e53e3e; font-size: 16px; font-weight: 700; }
.card-orig { color: #ccc; font-size: 11px; text-decoration: line-through; }
.card-meta {
  display: flex; align-items: center; justify-content: space-between;
  margin-top: 4px; font-size: 11px; color: #bbb;
}
</style>
