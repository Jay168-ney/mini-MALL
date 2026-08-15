<template>
  <div>
    <h4>秒杀场次</h4>
    <el-button type="primary" @click="showSessionDialog()">添加场次</el-button>
    <el-table :data="sessions" border stripe style="margin-top:10px">
      <el-table-column prop="name" label="场次名称" />
      <el-table-column prop="startTime" label="开始时间" width="160" />
      <el-table-column prop="endTime" label="结束时间" width="160" />
      <el-table-column label="操作" width="250">
        <template #default="{row}">
          <el-button size="small" @click="showProducts(row)">商品</el-button>
          <el-button size="small" type="warning" @click="preWarm(row.id)">预热库存</el-button>
          <el-button size="small" @click="editSession(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="removeSession(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="sessionDialogVisible" title="场次" width="400px">
      <el-form :model="sessionForm" label-width="100px">
        <el-form-item label="名称"><el-input v-model="sessionForm.name" /></el-form-item>
        <el-form-item label="开始时间"><el-date-picker v-model="sessionForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-form-item label="结束时间"><el-date-picker v-model="sessionForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="sessionDialogVisible=false">取消</el-button><el-button type="primary" @click="saveSession">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="productsDialogVisible" title="秒杀商品" width="680px">
      <el-table :data="seckillProducts" border>
        <el-table-column prop="productName" label="商品" min-width="160" show-overflow-tooltip />
        <el-table-column prop="seckillPrice" label="秒杀价" width="90" />
        <el-table-column prop="stock" label="库存" width="70" />
        <el-table-column prop="limitPerUser" label="限购" width="70" />
        <el-table-column label="操作" width="130">
          <template #default="{row}">
            <el-button size="small" @click="showProductForm(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="removeProduct(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-button @click="showProductForm()" type="primary" style="margin-top:10px">添加商品</el-button>
    </el-dialog>

    <el-dialog v-model="productFormVisible" :title="productForm.id ? '编辑秒杀商品' : '添加秒杀商品'" width="400px">
      <el-form :model="productForm" label-width="120px">
        <el-form-item label="商品ID"><el-input-number v-model="productForm.productId" /></el-form-item>
        <el-form-item label="秒杀价"><el-input-number v-model="productForm.seckillPrice" :precision="2" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="productForm.stock" /></el-form-item>
        <el-form-item label="限购数量"><el-input-number v-model="productForm.limitPerUser" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="productFormVisible=false">取消</el-button><el-button type="primary" @click="saveProduct">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getSeckillSessions, createSeckillSession, updateSeckillSession, deleteSeckillSession,
         getSeckillProducts, createSeckillProduct, updateSeckillProduct, deleteSeckillProduct, preWarmSeckill } from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const sessions = ref([]); const seckillProducts = ref([])
const sessionDialogVisible = ref(false); const productsDialogVisible = ref(false); const productFormVisible = ref(false)
const currentSessionId = ref(null)
const sessionForm = reactive({ name:'',startTime:'',endTime:'' })
const productForm = reactive({ productId:0,seckillPrice:0,stock:0,limitPerUser:1,sessionId:null,status:1 })
const editingSessionId = ref(null)

async function loadSessions() { const r = await getSeckillSessions(); sessions.value = r.data || [] }
function showSessionDialog(row) {
  if (row) { editingSessionId.value = row.id; Object.assign(sessionForm, row) }
  else { editingSessionId.value = null; Object.assign(sessionForm, { id:null,name:'',startTime:'',endTime:'',status:1 }) }
  sessionDialogVisible.value = true
}
function editSession(row) { showSessionDialog(row) }
async function saveSession() {
  if (editingSessionId.value) await updateSeckillSession(editingSessionId.value, sessionForm)
  else await createSeckillSession(sessionForm)
  ElMessage.success('已保存'); sessionDialogVisible.value = false; loadSessions()
}
async function showProducts(session) {
  currentSessionId.value = session.id; const r = await getSeckillProducts(session.id)
  seckillProducts.value = r.data || []; productsDialogVisible.value = true
}
function showProductForm(row) {
  if (row) Object.assign(productForm, row)
  else Object.assign(productForm, { id:null,productId:0,seckillPrice:0,stock:0,limitPerUser:1,sessionId:currentSessionId.value,status:1 })
  productFormVisible.value = true
}
async function saveProduct() {
  productForm.sessionId = currentSessionId.value
  if (productForm.id) await updateSeckillProduct(productForm.id, productForm)
  else await createSeckillProduct(productForm)
  ElMessage.success('已保存'); productFormVisible.value = false; showProducts({ id: currentSessionId.value })
}
async function removeProduct(row) {
  await ElMessageBox.confirm(`确定删除该秒杀商品（商品ID ${row.productId}）？`, '提示', { type: 'warning' })
  await deleteSeckillProduct(row.id)
  ElMessage.success('已删除'); showProducts({ id: currentSessionId.value })
}
async function removeSession(row) {
  await ElMessageBox.confirm(`确定删除场次「${row.name}」？其下秒杀商品将一并失效。`, '提示', { type: 'warning' })
  await deleteSeckillSession(row.id)
  ElMessage.success('已删除'); loadSessions()
}
async function preWarm(sessionId) { await preWarmSeckill(sessionId); ElMessage.success('库存已预热到 Redis！') }
onMounted(() => loadSessions())
</script>
