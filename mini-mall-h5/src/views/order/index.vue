<template>
  <div class="orders">
    <van-nav-bar title="我的订单" left-arrow @click-left="$router.back()" fixed placeholder />
    <van-tabs v-model:active="activeTab" sticky color="#e53e3e" title-active-color="#333" @change="onTabChange">
      <van-tab title="全部" name="all" />
      <van-tab title="待付款" name="0" />
      <van-tab title="已付款" name="1" />
      <van-tab title="已发货" name="2" />
      <van-tab title="已完成" name="3" />
    </van-tabs>

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-loading v-if="loading && !orders.length" type="spinner" size="24" class="spin" />
      <van-empty v-else-if="!orders.length && finished" description="暂无订单" />
      <van-list
        v-else
        v-model:loading="listLoading"
        :finished="finished"
        finished-text="没有更多了"
        @load="loadMore"
        :immediate-check="false"
      >
        <div v-for="o in orders" :key="o.id" class="order-card" @click="goDetail(o.id)">
          <div class="order-head">
            <span class="order-no">{{ o.orderNo }}</span>
            <van-tag :type="tagType(o.status)" size="medium">{{ label(o.status) }}</van-tag>
          </div>
          <div class="order-price">
            <span class="label">订单金额</span>
            <span class="amount">¥{{ o.payAmount }}</span>
          </div>
          <div class="order-time">{{ o.createTime }}</div>
          <div class="order-actions" @click.stop>
            <van-button size="small" type="danger" v-if="o.status === 0" @click="pay(o.id)">付款</van-button>
            <van-button size="small" plain v-if="o.status === 0" @click="cancel(o.id)">取消</van-button>
            <van-button size="small" type="danger" plain v-if="o.status === 1" @click="refund(o.id)">申请退款</van-button>
            <van-button size="small" type="primary" v-if="o.status === 2" @click="confirm(o.id)">确认收货</van-button>
            <van-button size="small" type="primary" v-if="o.status === 3" @click="goReview(o.id)">评价</van-button>
          </div>
        </div>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getOrders, payOrder, cancelOrder, refundOrder, confirmReceipt } from '../../api'
import { showToast } from 'vant'

const router = useRouter()
const orders = ref([])
const activeTab = ref('all')
const refreshing = ref(false)
const loading = ref(true)
const listLoading = ref(false)
const finished = ref(false)
const page = ref(1)
const pageSize = 10

const STATUS_MAP = {
  '-1': ['danger', '已取消'],
  '0': ['warning', '待付款'],
  '1': ['', '已付款'],
  '2': ['primary', '已发货'],
  '3': ['success', '已完成']
}
function tagType(s) { return (STATUS_MAP[String(s)] || ['', '未知'])[0] }
function label(s) { return (STATUS_MAP[String(s)] || ['', '未知'])[1] }

function buildParams() {
  const params = { page: page.value, size: pageSize }
  if (activeTab.value !== 'all') params.status = Number(activeTab.value)
  return params
}

async function loadMore() {
  listLoading.value = true
  try {
    const r = await getOrders(buildParams())
    const records = r.data?.records || []
    orders.value = orders.value.concat(records)
    finished.value = orders.value.length >= (r.data?.total || 0)
  } finally {
    listLoading.value = false
    loading.value = false
  }
}

async function reload() {
  page.value = 1
  orders.value = []
  finished.value = false
  loading.value = true
  await loadMore()
}

function onTabChange() { reload() }

async function onRefresh() {
  await reload()
  refreshing.value = false
}

async function pay(id) {
  await payOrder(id)
  showToast('支付成功')
  reload()
}

async function cancel(id) {
  await cancelOrder(id)
  showToast('已取消')
  reload()
}

async function refund(id) {
  await refundOrder(id)
  showToast('退款成功')
  reload()
}

async function confirm(id) {
  await confirmReceipt(id)
  showToast('已确认收货')
  reload()
}

function goDetail(id) { router.push(`/order/${id}`) }
function goReview(id) { router.push(`/review/${id}`) }

onMounted(() => reload())
</script>

<style scoped>
.orders { min-height: 100vh; background: #f7f7f7; }
.spin { display: block; margin: 60px auto; }

.order-card {
  background: #fff;
  margin: 10px 12px;
  border-radius: var(--card-radius);
  padding: 14px;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.15s;
}
.order-card:active { transform: scale(0.98); }
.order-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.order-no {
  font-size: 13px;
  color: #999;
  font-family: monospace;
}
.order-price {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}
.order-price .label {
  font-size: 13px;
  color: #666;
}
.amount {
  color: #e53e3e;
  font-size: 18px;
  font-weight: 700;
}
.order-time {
  font-size: 12px;
  color: #bbb;
  margin-bottom: 8px;
}
.order-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}
</style>
