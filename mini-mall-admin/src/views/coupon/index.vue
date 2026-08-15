<template>
  <div>
    <el-table :data="coupons" border stripe>
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="type" label="类型" width="100">
        <template #default="{row}">{{ row.type===1?'满减券':'折扣券' }}</template>
      </el-table-column>
      <el-table-column prop="value" label="面值" width="100" />
      <el-table-column prop="minAmount" label="最低消费" width="120" />
      <el-table-column label="领取/总量" width="120">
        <template #default="{row}">{{ row.receivedCount }} / {{ row.totalCount }}</template>
      </el-table-column>
      <el-table-column prop="startTime" label="开始时间" width="160" />
      <el-table-column prop="endTime" label="结束时间" width="160" />
      <el-table-column label="操作" width="150">
        <template #default="{row}">
          <el-button size="small" @click="editCoupon(row)">编辑</el-button>
          <el-button size="small" @click="toggleStatus(row)">{{ row.status===1?'禁用':'启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-button type="primary" @click="showDialog()" style="margin-top:20px">添加优惠券</el-button>

    <el-dialog v-model="dialogVisible" title="优惠券" width="500px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="类型"><el-radio-group v-model="form.type"><el-radio :value="1">满减券</el-radio><el-radio :value="2">折扣券</el-radio></el-radio-group></el-form-item>
        <el-form-item label="面值"><el-input-number v-model="form.value" :precision="2" /></el-form-item>
        <el-form-item label="最低消费"><el-input-number v-model="form.minAmount" :precision="2" /></el-form-item>
        <el-form-item label="发放总量"><el-input-number v-model="form.totalCount" /></el-form-item>
        <el-form-item label="开始时间"><el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-form-item label="结束时间"><el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getCoupons, createCoupon, updateCoupon, toggleCouponStatus } from '../../api'
import { ElMessage } from 'element-plus'

const coupons = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const form = reactive({ name:'',type:1,value:0,minAmount:0,totalCount:100,startTime:'',endTime:'' })

async function load() { const r = await getCoupons({ page: 1, size: 50 }); coupons.value = r.data.records || [] }
function showDialog(row) {
  if (row) { editingId.value = row.id; Object.assign(form, row) }
  else { editingId.value = null; Object.assign(form, { id:null,name:'',type:1,value:0,minAmount:0,totalCount:100,receivedCount:0,usedCount:0,startTime:'',endTime:'' }) }
  dialogVisible.value = true
}
function editCoupon(row) { showDialog(row) }
async function save() {
  if (editingId.value) await updateCoupon(editingId.value, form)
  else await createCoupon(form)
  ElMessage.success('已保存'); dialogVisible.value = false; load()
}
async function toggleStatus(row) {
  // Dedicated status endpoint — a full PUT would clobber untouched fields.
  await toggleCouponStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('操作成功'); load()
}
onMounted(() => load())
</script>
