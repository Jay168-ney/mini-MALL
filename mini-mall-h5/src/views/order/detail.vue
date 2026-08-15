<template>
  <div class="detail">
    <van-nav-bar title="订单详情" left-arrow @click-left="$router.back()" fixed placeholder />

    <van-loading v-if="loading" type="spinner" size="24" class="spin" />

    <template v-else-if="detail.order">
      <!-- Status -->
      <div class="status-card">
        <van-tag :type="tagType(detail.order.status)" size="large">{{ label(detail.order.status) }}</van-tag>
        <div class="status-hint" v-if="detail.order.status === 0">请在30分钟内完成支付</div>
      </div>

      <!-- Receiver -->
      <div class="card">
        <div class="card-title">收货信息</div>
        <div class="card-row">{{ detail.order.receiverName }} {{ detail.order.receiverPhone }}</div>
        <div class="card-sub">{{ detail.order.receiverAddress }}</div>
      </div>

      <!-- Items -->
      <div class="card">
        <div class="card-title">商品信息</div>
        <div v-for="item in detail.items" :key="item.id" class="item-row">
          <img :src="item.productImage || getPlaceholder(48, 48, item.productName)" class="item-img" :alt="item.productName" />
          <div class="item-info">
            <span class="item-name">{{ item.productName }}</span>
            <span class="item-spec">¥{{ item.price }} × {{ item.quantity }}</span>
          </div>
        </div>
      </div>

      <!-- Summary -->
      <div class="card">
        <div class="card-row between">
          <span>订单号</span><span class="mono">{{ detail.order.orderNo }}</span>
        </div>
        <div class="card-row between">
          <span>实付金额</span><span class="price">¥{{ detail.order.payAmount }}</span>
        </div>
      </div>

      <!-- Logistics (shipped/completed only) -->
      <div class="card" v-if="detail.order.trackingNo">
        <div class="card-title">物流信息</div>
        <div class="logistics-box">
          <div class="logistics-header">
            <span class="lc-name">{{ detail.order.logisticsCompany || '快递' }}</span>
            <span class="lc-tn">{{ detail.order.trackingNo }}</span>
          </div>
          <div class="logistics-timeline">
            <div class="lt-item active">
              <div class="lt-dot"></div>
              <div class="lt-content">
                <div class="lt-text">包裹已发出</div>
                <div class="lt-time">{{ detail.order.deliveryTime || detail.order.updateTime }}</div>
              </div>
            </div>
            <div class="lt-item">
              <div class="lt-dot"></div>
              <div class="lt-content">
                <div class="lt-text">运输中</div>
                <div class="lt-time">预计送达 1-3 天</div>
              </div>
            </div>
            <div class="lt-item">
              <div class="lt-dot"></div>
              <div class="lt-content">
                <div class="lt-text">派送中 / 已签收</div>
                <div class="lt-time"></div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Actions -->
      <div class="actions" v-if="detail.order.status === 0">
        <van-button type="danger" round block @click="cancel" style="margin-bottom:8px">取消订单</van-button>
        <van-button type="primary" round block @click="pay">立即付款</van-button>
      </div>
      <div class="actions" v-if="detail.order.status === 1">
        <van-button type="danger" plain round block @click="refund">申请退款</van-button>
      </div>
      <div class="actions" v-if="detail.order.status === 2">
        <van-button type="primary" round block @click="confirm">确认收货</van-button>
      </div>
      <div class="actions" v-if="detail.order.status === 3">
        <van-button type="primary" round block @click="goReview">去评价</van-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderDetail, payOrder, cancelOrder, refundOrder, confirmReceipt } from '../../api'
import { showToast } from 'vant'

const route = useRoute()
const router = useRouter()
const detail = reactive({ order: null, items: [] })
const loading = ref(true)

const STATUS_MAP = {
  '-1': ['danger', '已取消'],
  '0': ['warning', '待付款'],
  '1': ['', '已付款'],
  '2': ['primary', '已发货'],
  '3': ['success', '已完成']
}
function tagType(s) { return (STATUS_MAP[String(s)] || ['', '未知'])[0] }
function label(s) { return (STATUS_MAP[String(s)] || ['', '未知'])[1] }

function getPlaceholder(w, h, text) {
  const c = ['e53e3e','dd6b20','38a169','3182ce','805ad5'][Math.abs((text||'').length || 0) % 5]
  return `https://placehold.co/${w}x${h}/${c}/white?text=${encodeURIComponent((text||'?').charAt(0))}`
}

async function load() {
  loading.value = true
  try {
    const r = await getOrderDetail(route.params.id)
    if (r.data) { detail.order = r.data.order; detail.items = r.data.items }
  } finally {
    loading.value = false
  }
}

async function pay() { await payOrder(detail.order.id); showToast('支付成功'); router.back() }
async function cancel() { await cancelOrder(detail.order.id); showToast('已取消'); router.back() }
async function refund() { await refundOrder(detail.order.id); showToast('退款成功'); router.back() }
async function confirm() { await confirmReceipt(detail.order.id); showToast('已确认收货'); router.back() }
function goReview() { router.push(`/review/${detail.order.id}`) }

onMounted(() => load())
</script>

<style scoped>
.detail { min-height: 100vh; background: #f7f7f7; }
.spin { display: block; margin: 80px auto; }

.status-card {
  background-image: var(--brand-grad, linear-gradient(135deg, #e53e3e, #c53030));
  padding: 24px 20px;
  text-align: center;
  color: #fff;
}
.status-card :deep(.van-tag) {
  background: rgba(255,255,255,0.2);
  color: #fff;
  border: none;
}
.status-hint {
  color: #fff;
  font-size: 13px;
  margin-top: 8px;
  opacity: 0.9;
}

.card {
  background: #fff;
  margin: 8px 12px;
  padding: 14px 16px;
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-card);
}
.card-title {
  font-size: 14px;
  font-weight: 600;
  color: #999;
  margin-bottom: 10px;
}
.card-row {
  display: flex;
  padding: 4px 0;
  font-size: 14px;
}
.card-row.between { justify-content: space-between; }
.card-sub { font-size: 13px; color: #666; }
.mono { font-family: monospace; font-size: 13px; color: #666; }
.price { color: #e53e3e; font-weight: 700; font-size: 16px; }

.item-row {
  display: flex;
  gap: 10px;
  padding: 8px 0;
}
.item-row + .item-row { border-top: 1px solid #f5f5f5; }
.item-img {
  width: 48px; height: 48px; border-radius: 6px;
  object-fit: cover; background: #f0f0f0;
}
.item-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 2px;
}
.item-name { font-size: 14px; color: #333; }
.item-spec { font-size: 12px; color: #999; }

.actions { margin: 20px 16px; }

/* Logistics */
.logistics-box { padding: 4px 0; }
.logistics-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 10px 12px;
  background: #f8f9fb;
  border-radius: 8px;
}
.lc-name { font-size: 14px; font-weight: 600; color: #333; }
.lc-tn { font-family: monospace; font-size: 13px; color: var(--brand, #e53e3e); }
.logistics-timeline { padding-left: 8px; }
.lt-item {
  display: flex;
  gap: 12px;
  padding-bottom: 16px;
  position: relative;
}
.lt-item::before {
  content: '';
  position: absolute;
  left: 12px;
  top: 18px;
  bottom: 0;
  width: 1px;
  background: #e8e8e8;
}
.lt-item:last-child::before { display: none; }
.lt-dot {
  width: 10px; height: 10px;
  border-radius: 50%;
  background: #e8e8e8;
  margin-top: 4px;
  flex-shrink: 0;
  position: relative;
  z-index: 1;
}
.lt-item.active .lt-dot {
  background: #e53e3e;
  box-shadow: 0 0 0 4px rgba(229,62,62,0.15);
}
.lt-content { flex: 1; }
.lt-text { font-size: 14px; color: #333; }
.lt-item.active .lt-text { font-weight: 600; }
.lt-time { font-size: 11px; color: #bbb; margin-top: 2px; }
</style>
