<template>
  <div class="dashboard">
    <div class="page-header">
      <h2>数据概览</h2>
      <span class="update-time" v-if="lastUpdate">{{ lastUpdate }}</span>
    </div>

    <!-- Loading -->
    <el-skeleton :rows="4" animated v-if="loading" />

    <template v-else>
      <!-- Stat Cards -->
      <el-row :gutter="24" class="stat-row">
        <el-col :xs="12" :sm="12" :md="6" v-for="card in statCards" :key="card.label">
          <div class="stat-card" :style="{ background: card.bg }" @click="$router.push(card.link)">
            <div class="stat-top">
              <span class="stat-icon">{{ card.icon }}</span>
              <span class="stat-trend" v-if="card.trend">→</span>
            </div>
            <div class="stat-num">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="24" class="content-row">
        <!-- Recent Orders -->
        <el-col :span="16">
          <div class="panel">
            <div class="panel-header">
              <span>最近订单</span>
              <el-button text type="primary" @click="$router.push('/orders')">全部订单 →</el-button>
            </div>
            <el-table :data="recentOrders" stripe style="width:100%" size="medium" empty-text="暂无订单">
              <el-table-column prop="orderNo" label="订单号" width="180" show-overflow-tooltip />
              <el-table-column label="金额" width="100">
                <template #default="{ row }">¥{{ row.payAmount }}</template>
              </el-table-column>
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  <el-tag :type="orderStatusType(row.status)" size="small">{{ orderStatusLabel(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="时间" width="170">
                <template #default="{ row }">{{ row.createTime }}</template>
              </el-table-column>
              <el-table-column label="操作" width="80">
                <template #default="{ row }">
                  <el-button text type="primary" size="small" @click="$router.push('/orders')">详情</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!recentOrders.length" description="暂无订单" />
          </div>
        </el-col>

        <!-- Quick Actions -->
        <el-col :span="8">
          <div class="panel">
            <div class="panel-header"><span>快捷操作</span></div>
            <div class="quick-grid">
              <div class="quick-item" @click="$router.push('/products')">
                <span class="qi-icon">＋</span>
                <span>添加商品</span>
              </div>
              <div class="quick-item" @click="$router.push('/coupons')">
                <span class="qi-icon">🎫</span>
                <span>新建优惠券</span>
              </div>
              <div class="quick-item" @click="$router.push('/seckill')">
                <span class="qi-icon">⚡</span>
                <span>秒杀活动</span>
              </div>
              <div class="quick-item" @click="$router.push('/orders')">
                <span class="qi-icon">📋</span>
                <span>处理订单</span>
              </div>
              <div class="quick-item" @click="$router.push('/users')">
                <span class="qi-icon">👤</span>
                <span>用户管理</span>
              </div>
              <div class="quick-item" @click="openShop">
                <span class="qi-icon">🏪</span>
                <span>打开商城</span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getDashboardStats } from '../../api'

const loading = ref(true)
const lastUpdate = ref('')
const stats = ref({})

const O_STATUS = { '-1': ['danger','已取消'], '0': ['warning','待付款'], '1': ['','已付款'], '2': ['primary','已发货'], '3': ['success','已完成'] }
const orderStatusType = (s) => (O_STATUS[String(s)] || ['','未知'])[0]
const orderStatusLabel = (s) => (O_STATUS[String(s)] || ['','未知'])[1]

const statCards = computed(() => [
  {
    icon: '📦', label: '商品总数',
    value: stats.value.productCount ?? 0,
    bg: 'linear-gradient(135deg, #667eea, #764ba2)',
    link: '/products', trend: true
  },
  {
    icon: '📋', label: '累计订单',
    value: stats.value.orderCount ?? 0,
    bg: 'linear-gradient(135deg, #f093fb, #f5576c)',
    link: '/orders', trend: true
  },
  {
    icon: '👥', label: '注册用户',
    value: stats.value.userCount ?? 0,
    bg: 'linear-gradient(135deg, #4facfe, #00f2fe)',
    link: '/users', trend: true
  },
  {
    icon: '💰', label: '今日交易额',
    value: '¥' + (stats.value.todayRevenue || 0).toFixed(2),
    bg: 'linear-gradient(135deg, #43e97b, #38f9d7)',
    link: '/orders', trend: false
  }
])

const recentOrders = computed(() => stats.value.recentOrders || [])

function openShop() {
  window.open('http://localhost:3001', '_blank')
}

onMounted(async () => {
  try {
    const res = await getDashboardStats()
    stats.value = res.data || {}
    lastUpdate.value = '更新于 ' + new Date().toLocaleTimeString()
  } catch { /* handled by interceptor */ }
  finally { loading.value = false }
})
</script>

<style scoped>
.dashboard { max-width: 1400px; }

.page-header {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 24px;
}
.page-header h2 {
  margin: 0;
  font-size: 22px;
  color: #1a1a2e;
  font-weight: 700;
}
.update-time {
  font-size: 12px;
  color: #bbb;
}

/* Stat cards */
.stat-row { margin-bottom: 8px; }
.stat-card {
  padding: 24px;
  border-radius: 14px;
  color: #fff;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  margin-bottom: 16px;
  box-shadow: 0 4px 15px rgba(0,0,0,0.1);
}
.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 25px rgba(0,0,0,0.15);
}
.stat-top {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}
.stat-icon { font-size: 20px; }
.stat-trend { font-size: 14px; opacity: 0.8; }
.stat-num { font-size: 30px; font-weight: 800; margin-bottom: 4px; }
.stat-label { font-size: 14px; opacity: 0.85; }

/* Panel */
.content-row { margin-top: 8px; }
.panel {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 10px rgba(0,0,0,0.04);
  margin-bottom: 20px;
}
.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

/* Quick actions */
.quick-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 12px;
}
.quick-item {
  background: #f8f9fb;
  border: 1px solid #eef0f4;
  border-radius: 10px;
  padding: 20px 12px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  color: #555;
  font-size: 13px;
}
.quick-item:hover {
  background: #fff;
  border-color: #e53e3e;
  color: #e53e3e;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(229,62,62,0.1);
}
.qi-icon {
  display: block;
  font-size: 22px;
  margin-bottom: 6px;
}

/* Responsive */
@media (max-width: 768px) {
  .stat-row .el-col { margin-bottom: 12px; }
  .stat-num { font-size: 22px; }
}
</style>
