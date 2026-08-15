<template>
  <div>
    <div class="order-toolbar">
      <el-radio-group v-model="statusFilter" @change="onFilterChange">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="0">待付款</el-radio-button>
        <el-radio-button value="1">已付款</el-radio-button>
        <el-radio-button value="2">已发货</el-radio-button>
        <el-radio-button value="3">已完成</el-radio-button>
        <el-radio-button value="-1">已取消</el-radio-button>
      </el-radio-group>
    </div>
    <el-table :data="orders" border stripe>
      <el-table-column prop="orderNo" label="订单号" width="180" show-overflow-tooltip />
      <el-table-column label="金额" width="110">
        <template #default="{ row }">¥{{ row.payAmount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="tagType(row.status)">{{ label(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="receiverName" label="收货人" width="90" />
      <el-table-column label="物流" min-width="180">
        <template #default="{ row }">
          <template v-if="row.trackingNo">
            <span class="lc">{{ row.logisticsCompany || '快递' }}</span>
            <span class="tn">{{ row.trackingNo }}</span>
          </template>
          <span v-else class="no-logistics">--</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="160" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="showDetail(row)">详情</el-button>
          <el-button size="small" v-if="row.status===1" type="primary" @click="showShipDialog(row)">发货</el-button>
          <el-button size="small" v-if="row.status===2" type="success" @click="completeOrder(row)">完成</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="order-pager" v-if="orderTotal > 0">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next"
        :total="orderTotal"
        :page-size="orderPageSize"
        :current-page="orderPage"
        :page-sizes="[10, 20, 50]"
        @current-change="onOrderPageChange"
        @size-change="onOrderSizeChange"
      />
    </div>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="订单详情" width="600px">
      <template v-if="detail.order">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="订单号">{{ detail.order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="tagType(detail.order.status)">{{ label(detail.order.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="收货人">{{ detail.order.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="电话">{{ detail.order.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="地址" :span="2">{{ detail.order.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="物流公司" v-if="detail.order.logisticsCompany">{{ detail.order.logisticsCompany }}</el-descriptions-item>
          <el-descriptions-item label="物流单号" v-if="detail.order.trackingNo">{{ detail.order.trackingNo }}</el-descriptions-item>
        </el-descriptions>
        <el-table :data="detail.items" border style="margin-top:12px" size="small">
          <el-table-column prop="productName" label="商品" />
          <el-table-column prop="price" label="单价" width="100" />
          <el-table-column prop="quantity" label="数量" width="60" />
          <el-table-column label="小计" width="100">
            <template #default="{ row }">¥{{ (row.price * row.quantity).toFixed(2) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-dialog>

    <!-- Ship Dialog -->
    <el-dialog v-model="shipVisible" title="发货" width="420px">
      <el-form :model="shipForm" label-width="90px">
        <el-form-item label="订单号">
          <span class="mono">{{ shipForm.orderNo }}</span>
        </el-form-item>
        <el-form-item label="物流公司">
          <el-select v-model="shipForm.logisticsCompany" placeholder="选择物流公司" style="width:100%">
            <el-option label="顺丰速运" value="顺丰速运" />
            <el-option label="中通快递" value="中通快递" />
            <el-option label="圆通速递" value="圆通速递" />
            <el-option label="韵达快递" value="韵达快递" />
            <el-option label="京东物流" value="京东物流" />
            <el-option label="EMS" value="EMS" />
          </el-select>
        </el-form-item>
        <el-form-item label="物流单号">
          <el-input v-model="shipForm.trackingNo" placeholder="输入快递单号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" @click="doShip" :loading="shipping">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getOrders, getOrderDetail, shipOrder, completeOrder as completeOrderApi } from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const orders = ref([])
const detailVisible = ref(false)
const shipVisible = ref(false)
const shipping = ref(false)
const detail = reactive({ order: null, items: [] })
const shipForm = reactive({ id: null, orderNo: '', trackingNo: '', logisticsCompany: '顺丰速运' })
const statusFilter = ref('')
const orderPage = ref(1)
const orderPageSize = ref(10)
const orderTotal = ref(0)

const STATUS = { '-1': ['danger','已取消'], '0': ['warning','待付款'], '1': ['','已付款'], '2': ['primary','已发货'], '3': ['success','已完成'] }
function tagType(s) { return (STATUS[String(s)] || ['','未知'])[0] }
function label(s) { return (STATUS[String(s)] || ['','未知'])[1] }

async function load() {
  const params = { page: orderPage.value, size: orderPageSize.value }
  if (statusFilter.value !== '') params.status = statusFilter.value
  const res = await getOrders(params)
  orders.value = res.data.records || []
  orderTotal.value = res.data.total || 0
}
function onFilterChange() { orderPage.value = 1; load() }
function onOrderPageChange(p) { orderPage.value = p; load() }
function onOrderSizeChange(s) { orderPageSize.value = s; orderPage.value = 1; load() }

async function completeOrder(row) {
  await ElMessageBox.confirm(`确认完成订单「${row.orderNo}」？完成后将无法再变更。`, '完成订单', { type: 'warning', confirmButtonText: '确认完成' })
  await completeOrderApi(row.id)
  ElMessage.success('订单已完成')
  load()
}
async function showDetail(row) {
  const res = await getOrderDetail(row.id)
  detail.order = res.data.order
  detail.items = res.data.items
  detailVisible.value = true
}
function showShipDialog(row) {
  shipForm.id = row.id
  shipForm.orderNo = row.orderNo
  shipForm.trackingNo = ''
  shipForm.logisticsCompany = '顺丰速运'
  shipVisible.value = true
}
async function doShip() {
  if (!shipForm.trackingNo.trim()) {
    ElMessage.warning('请输入物流单号')
    return
  }
  shipping.value = true
  try {
    await shipOrder(shipForm.id, {
      trackingNo: shipForm.trackingNo.trim(),
      logisticsCompany: shipForm.logisticsCompany
    })
    ElMessage.success('发货成功')
    shipVisible.value = false
    load()
  } catch {} finally { shipping.value = false }
}

onMounted(() => load())
</script>

<style scoped>
.order-toolbar { margin-bottom: 14px; }
.order-pager { display: flex; justify-content: flex-end; padding: 12px 0; }
.lc { color: var(--brand, #e53e3e); font-size: 12px; margin-right: 6px; }
.tn { font-family: monospace; font-size: 12px; color: #666; }
.no-logistics { color: #ccc; }
.mono { font-family: monospace; font-size: 13px; color: #666; }
</style>
