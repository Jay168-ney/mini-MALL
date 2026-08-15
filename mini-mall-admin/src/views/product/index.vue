<template>
  <div class="product-page">
    <!-- Stats Row -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <div class="stat-mini" style="background:linear-gradient(135deg,#667eea,#764ba2)">
          <div class="stat-val">{{ productTotal }}</div><div class="stat-lbl">全部商品</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-mini" style="background:linear-gradient(135deg,#38a169,#48bb78)">
          <div class="stat-val">{{ products.filter(p=>p.status===1).length }}</div><div class="stat-lbl">上架中</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-mini" style="background:linear-gradient(135deg,#dd6b20,#ed8936)">
          <div class="stat-val">{{ products.filter(p=>p.status===0).length }}</div><div class="stat-lbl">已下架</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-mini" style="background:linear-gradient(135deg,#3182ce,#63b3ed)">
          <div class="stat-val">{{ leafCategories.length }}</div><div class="stat-lbl">商品分类</div>
        </div>
      </el-col>
    </el-row>

    <!-- Toolbar -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="filterCategoryId" placeholder="全部分类" clearable @change="resetPageAndLoad" style="width:180px">
          <el-option-group v-for="parent in parentCategories" :key="parent.id" :label="parent.name">
            <el-option v-for="child in getLeafChildren(parent)" :key="child.id" :label="'  ' + child.name" :value="child.id" />
          </el-option-group>
        </el-select>
        <el-select v-model="filterStatus" placeholder="全部状态" clearable @change="resetPageAndLoad" style="width:130px">
          <el-option label="上架中" :value="1" />
          <el-option label="已下架" :value="0" />
        </el-select>
        <el-input v-model="filterKeyword" placeholder="搜索商品名称" clearable @input="onSearchInput" style="width:220px" />
      </div>
      <div class="toolbar-right">
        <el-button @click="categoryDialogVisible=true">分类管理</el-button>
        <el-button type="primary" @click="showProductDialog()">＋ 添加商品</el-button>
      </div>
    </div>

    <!-- Product Table -->
    <div class="table-wrap">
      <el-table :data="products" stripe style="width:100%" size="medium" row-key="id">
        <el-table-column label="商品" min-width="280">
          <template #default="{ row }">
            <div class="product-cell">
              <div class="cell-img">
                <el-image v-if="row.mainImage" :src="row.mainImage" fit="cover" style="width:56px;height:56px;border-radius:8px" />
                <div v-else class="cell-img-plain">?</div>
              </div>
              <div class="cell-info">
                <div class="cell-name">{{ row.name }}</div>
                <div class="cell-meta">
                  <span class="cell-cat">{{ getCatName(row.categoryId) }}</span>
                  <el-tag v-if="row.isHot" size="small" type="danger" effect="plain" class="cell-tag">热卖</el-tag>
                  <el-tag v-if="row.isNew" size="small" type="success" effect="plain" class="cell-tag">新品</el-tag>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="140" align="right">
          <template #default="{ row }">
            <div class="price-cell">
              <span class="price-now">¥{{ row.price }}</span>
              <span class="price-orig" v-if="row.originalPrice > row.price">¥{{ row.originalPrice }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="库存" width="80" align="center" prop="stock" />
        <el-table-column label="销量" width="80" align="center" prop="sales" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="showProductDialog(row)">编辑</el-button>
            <el-button text size="small" @click="showSkus(row)">规格</el-button>
            <el-button text type="danger" size="small" @click="offShelfProduct(row)">{{ row.status === 1 ? '下架' : '上架' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager" v-if="productTotal > 0">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="productTotal"
          :page-size="productPageSize"
          :current-page="productPage"
          :page-sizes="[10, 20, 50]"
          @current-change="onPageChange"
          @size-change="onPageSizeChange"
        />
      </div>
    </div>

    <!-- ==================== Product Dialog ==================== -->
    <el-dialog v-model="productDialogVisible" :title="editingProduct.id ? '编辑商品' : '添加商品'" width="720px" destroy-on-close>
      <el-form :model="productForm" label-width="90px" label-position="right">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="商品名称" required>
              <el-input v-model="productForm.name" placeholder="如：iPhone 16 Pro" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="副标题">
              <el-input v-model="productForm.subTitle" placeholder="如：A18 Pro芯片 | 钛金属" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="所属分类" required>
              <el-cascader v-model="selectedCatPath" :options="catTreeOptions" :props="{value:'id',label:'name',children:'children',emitPath:true}" placeholder="选择分类" style="width:100%" @change="onCatChange" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="价格">
              <el-input-number v-model="productForm.price" :precision="2" :min="0" :controls="false" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="原价">
              <el-input-number v-model="productForm.originalPrice" :precision="2" :min="0" :controls="false" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="库存">
              <el-input-number v-model="productForm.stock" :min="0" :controls="false" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="热卖">
              <el-switch v-model="productForm.isHot" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="新品">
              <el-switch v-model="productForm.isNew" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="简短描述">
          <el-input v-model="productForm.description" type="textarea" :rows="2" placeholder="一句话描述商品卖点" />
        </el-form-item>
        <el-form-item label="详情HTML">
          <el-input v-model="productForm.detail" type="textarea" :rows="5" placeholder="<p>商品详细介绍 HTML</p>" />
        </el-form-item>
        <el-form-item label="商品主图">
          <div class="upload-row">
            <el-input v-model="productForm.mainImage" placeholder="图片链接" style="flex:1" />
            <el-upload :show-file-list="false" :before-upload="(f)=>{handleUpload(f,'mainImage');return false}" accept="image/*">
              <el-button>本地上传</el-button>
            </el-upload>
          </div>
          <el-image v-if="productForm.mainImage" :src="productForm.mainImage" style="width:100px;height:100px;margin-top:8px;border-radius:8px" fit="cover" />
        </el-form-item>
        <el-form-item label="轮播图">
          <div class="carousel-upload">
            <el-upload
              v-model:file-list="imageFileList"
              list-type="picture-card"
              :before-upload="handleImagesUpload"
              :on-remove="onImageRemove"
              accept="image/*"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
            <div class="upload-tip">展示图（主图之外），最多 5 张，保存为 JSON</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="productDialogVisible=false">取消</el-button>
        <el-button type="primary" @click="saveProduct">保存商品</el-button>
      </template>
    </el-dialog>

    <!-- ==================== SKU Dialog ==================== -->
    <el-dialog v-model="skuDialogVisible" title="规格管理" width="550px">
      <div class="sku-header">
        <span>商品：{{ currentProductName }}</span>
        <el-button size="small" type="primary" @click="showSkuDialog()">＋ 添加规格</el-button>
      </div>
      <el-table :data="skus" border size="small" style="margin-top:10px">
        <el-table-column prop="name" label="规格名称" />
        <el-table-column prop="price" label="价格" width="100" />
        <el-table-column prop="stock" label="库存" width="80" />
        <el-table-column prop="spec" label="参数" width="180" />
        <el-table-column label="操作" width="80">
          <template #default="{ row }"><el-button text type="primary" size="small" @click="editSku(row)">编辑</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="skuFormVisible" :title="skuForm.id?'编辑规格':'添加规格'" width="400px" destroy-on-close>
      <el-form :model="skuForm" label-width="80px">
        <el-form-item label="名称"><el-input v-model="skuForm.name" placeholder="如：12+256GB 黑色" /></el-form-item>
        <el-form-item label="价格"><el-input-number v-model="skuForm.price" :precision="2" :min="0" style="width:100%" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="skuForm.stock" :min="0" style="width:100%" /></el-form-item>
        <el-form-item label="参数"><el-input v-model="skuForm.spec" placeholder='如：{"颜色":"黑色","内存":"256GB"}' /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="skuFormVisible=false">取消</el-button>
        <el-button type="primary" @click="saveSku">保存</el-button>
      </template>
    </el-dialog>

    <!-- ==================== Category Management Dialog ==================== -->
    <el-dialog v-model="categoryDialogVisible" title="分类管理" width="650px">
      <el-table :data="allCategories" border size="small" row-key="id">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="name" label="名称" width="150" />
        <el-table-column label="层级" width="60">
          <template #default="{row}">{{ row.parentId===0 ? '一级' : row.level===2 ? '二级' : '三级' }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="60" />
        <el-table-column label="操作" width="140">
          <template #default="{row}">
            <el-button text type="primary" size="small" @click="editCategory(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="deleteCategory(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-button type="primary" @click="showCategoryForm()" style="margin-top:12px">＋ 添加分类</el-button>
    </el-dialog>

    <el-dialog v-model="categoryFormVisible" :title="categoryForm.id?'编辑分类':'添加分类'" width="420px">
      <el-form :model="categoryForm" label-width="80px">
        <el-form-item label="名称"><el-input v-model="categoryForm.name" /></el-form-item>
        <el-form-item label="父级分类">
          <el-select v-model="categoryForm.parentId" placeholder="无（一级分类）" style="width:100%" clearable>
            <el-option :value="0" label="顶级分类" />
            <el-option v-for="c in parentCategories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="层级"><el-input-number v-model="categoryForm.level" :min="1" :max="3" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="categoryForm.sort" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryFormVisible=false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { getProducts, createProduct, updateProduct, toggleProductStatus, getSkus, createSku, updateSku, getCategories, createCategory, updateCategory, deleteCategory as deleteCategoryApi, uploadFile } from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'

// State
const products = ref([])
const skus = ref([])
const allCategories = ref([])
const productDialogVisible = ref(false)
const skuDialogVisible = ref(false)
const skuFormVisible = ref(false)
const categoryDialogVisible = ref(false)
const categoryFormVisible = ref(false)
const currentProductId = ref(null)
const currentProductName = ref('')
const editingProduct = reactive({})
const selectedCatPath = ref([])
const filterCategoryId = ref(null)
const filterStatus = ref(null)
const filterKeyword = ref('')
const productPage = ref(1)
const productPageSize = ref(10)
const productTotal = ref(0)
let searchTimer = null

const productForm = reactive({ id:null,name:'',subTitle:'',categoryId:1,price:0,originalPrice:0,stock:0,description:'',detail:'',mainImage:'',images:[],isHot:0,isNew:0,status:1 })
const imageFileList = ref([])
const skuForm = reactive({ id:null,name:'',price:0,stock:0,spec:'',productId:null })
const categoryForm = reactive({ id:null,name:'',parentId:0,level:1,sort:0,icon:'' })

// Computed
const parentCategories = computed(() => allCategories.value.filter(c => c.parentId === 0 && c.level === 1))
const leafCategories = computed(() => allCategories.value.filter(c => c.level >= 2))

const catTreeOptions = computed(() => {
  // Recursively rebuild a nested tree from the flattened list for the cascader
  const byParent = (pid) => allCategories.value
    .filter(c => c.parentId === pid)
    .map(c => {
      const children = byParent(c.id)
      return { ...c, ...(children.length ? { children } : {}) }
    })
  return byParent(0)
})

// Methods
function getCatName(catId) {
  const c = allCategories.value.find(x => x.id === catId)
  if (!c) return '?'
  const p = allCategories.value.find(x => x.id === c.parentId)
  return p ? p.name + ' / ' + c.name : c.name
}

function getLeafChildren(parent) {
  return allCategories.value.filter(c => c.parentId === parent.id)
}

// Server-side filtering: keyword / category / status are sent to the backend so the
// result reflects the FULL data set, not just the current page.
async function loadProducts() {
  const params = { page: productPage.value, size: productPageSize.value }
  if (filterKeyword.value) params.keyword = filterKeyword.value
  if (filterCategoryId.value) params.categoryId = filterCategoryId.value
  if (filterStatus.value !== null && filterStatus.value !== '') params.status = filterStatus.value
  const res = await getProducts(params)
  products.value = res.data.records || []
  productTotal.value = res.data.total || 0
}

function resetPageAndLoad() { productPage.value = 1; loadProducts() }
function onPageChange(p) { productPage.value = p; loadProducts() }
function onPageSizeChange(s) { productPageSize.value = s; productPage.value = 1; loadProducts() }

// The categories API returns a nested tree — flatten it so the page can treat it
// as a flat list (parentId/level filtering, name lookup) while the cascader still
// gets a tree via catTreeOptions.
function flattenTree(nodes, acc = []) {
  for (const n of nodes || []) {
    acc.push(n)
    flattenTree(n.children, acc)
  }
  return acc
}

async function loadCategories() {
  const res = await getCategories()
  allCategories.value = flattenTree(res.data || [])
}

function onSearchInput() {
  // Debounce: fire the server-side search 300ms after the user stops typing.
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    resetPageAndLoad()
  }, 300)
}

function parseImageList(str) {
  if (!str) return []
  let arr = str
  if (typeof str === 'string') {
    try { arr = JSON.parse(str) } catch { return [] }
  }
  return Array.isArray(arr) ? arr.map(u => ({ name: u, url: u })) : []
}

function showProductDialog(row) {
  loadCategories()
  const defaults = { id:null,name:'',subTitle:'',categoryId:1,price:0,originalPrice:0,stock:0,description:'',detail:'',mainImage:'',images:[],isHot:0,isNew:0,status:1 }
  Object.assign(productForm, row ? { ...row } : defaults)
  imageFileList.value = parseImageList(row ? row.images : '')
  productForm.images = imageFileList.value.map(f => f.url)
  Object.keys(editingProduct).forEach(k => delete editingProduct[k])
  Object.assign(editingProduct, row || {})
  // Setup cascader path
  if (row && row.categoryId) {
    const cat = allCategories.value.find(c => c.id === row.categoryId)
    selectedCatPath.value = cat ? [cat.parentId || 0, cat.id].filter(Boolean) : []
  } else {
    selectedCatPath.value = []
  }
  productDialogVisible.value = true
}

function onCatChange(path) {
  if (path && path.length > 0) {
    productForm.categoryId = path[path.length - 1]
  }
}

async function saveProduct() {
  if (!productForm.name) { ElMessage.warning('请输入商品名称'); return }
  if (!productForm.categoryId) { ElMessage.warning('请选择分类'); return }
  // images 以 JSON 字符串存储
  const payload = { ...productForm, images: JSON.stringify(imageFileList.value.map(f => f.url || f.response?.data?.url || '').filter(Boolean)) }
  if (editingProduct.id) {
    await updateProduct(editingProduct.id, payload)
  } else {
    await createProduct(payload)
  }
  ElMessage.success('已保存')
  productDialogVisible.value = false
  loadProducts()
}

async function handleUpload(file, field) {
  try {
    const res = await uploadFile(file)
    if (res.data?.url) {
      productForm[field] = res.data.url
      ElMessage.success('上传成功')
    }
  } catch { ElMessage.error('上传失败') }
}

async function handleImagesUpload(file) {
  try {
    const res = await uploadFile(file)
    if (res.data?.url) {
      imageFileList.value.push({ name: res.data.name || res.data.url, url: res.data.url })
      ElMessage.success('上传成功')
    }
  } catch { ElMessage.error('上传失败') }
  return false
}

function onImageRemove() {
  productForm.images = imageFileList.value.map(f => f.url).filter(Boolean)
}

async function toggleStatus(row) {
  await toggleProductStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success(row.status === 1 ? '已下架' : '已上架')
  loadProducts()
}

// "删除" in older UIs was really an off-shelf — make that honest: 下架 keeps the
// product data intact, it just stops being sellable.
async function offShelfProduct(row) {
  const toOnShelf = row.status === 0
  await ElMessageBox.confirm(
    toOnShelf ? `确定重新上架「${row.name}」？` : `确定下架「${row.name}」？下架后前端将不再展示该商品，数据不会删除。`,
    '提示',
    { type: toOnShelf ? 'success' : 'warning', confirmButtonText: toOnShelf ? '上架' : '下架' }
  )
  await toggleProductStatus(row.id, toOnShelf ? 1 : 0)
  ElMessage.success(toOnShelf ? '已上架' : '已下架')
  loadProducts()
}

function showSkus(row) {
  currentProductId.value = row.id
  currentProductName.value = row.name
  loadSkus(row.id)
  skuDialogVisible.value = true
}
async function loadSkus(id) {
  const res = await getSkus(id)
  skus.value = res.data || []
}
function showSkuDialog(row) {
  Object.assign(skuForm, { id:null,name:'',price:0,stock:0,spec:'',productId:currentProductId.value })
  if (row) Object.assign(skuForm, row)
  skuFormVisible.value = true
}
function editSku(row) { showSkuDialog(row) }
async function saveSku() {
  if (skuForm.id) { await updateSku(skuForm.id, skuForm) }
  else { await createSku(skuForm) }
  ElMessage.success('已保存')
  skuFormVisible.value = false
  loadSkus(currentProductId.value)
}

function showCategoryForm(row) {
  Object.assign(categoryForm, { id:null,name:'',parentId:0,level:1,sort:0,icon:'' })
  if (row) Object.assign(categoryForm, row)
  categoryFormVisible.value = true
}
function editCategory(row) { showCategoryForm(row) }
async function saveCategory() {
  if (categoryForm.id) { await updateCategory(categoryForm.id, categoryForm) }
  else { await createCategory(categoryForm) }
  ElMessage.success('已保存')
  categoryFormVisible.value = false
  loadCategories()
}
async function deleteCategory(id) {
  const cat = allCategories.value.find(c => c.id === id)
  await ElMessageBox.confirm(`确定删除分类「${cat ? cat.name : id}」？删除后不可恢复。`, '提示', { type: 'warning', confirmButtonText: '确定删除' })
  try {
    await deleteCategoryApi(id)
    ElMessage.success('已删除')
    loadCategories()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '删除失败（分类下可能存在子分类或商品）')
  }
}

onMounted(() => { loadProducts(); loadCategories() })
</script>

<style scoped>
.product-page { max-width: 1400px; }

/* Stats */
.stats-row { margin-bottom: 20px; }
.stat-mini { padding: 18px 20px; border-radius: 12px; color: #fff; display: flex; justify-content: space-between; align-items: baseline; box-shadow: 0 4px 12px rgba(0,0,0,0.08); }
.stat-val { font-size: 28px; font-weight: 800; }
.stat-lbl { font-size: 13px; opacity: 0.9; }

/* Toolbar */
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; flex-wrap: wrap; gap: 10px; }
.toolbar-left { display: flex; gap: 10px; align-items: center; }
.toolbar-right { display: flex; gap: 8px; }

/* Table */
.table-wrap { background: #fff; border-radius: 12px; padding: 4px; box-shadow: 0 2px 8px rgba(0,0,0,0.04); }
.product-cell { display: flex; gap: 12px; align-items: center; }
.cell-img-plain { width: 56px; height: 56px; border-radius: 8px; background: #f0f0f0; display: flex; align-items: center; justify-content: center; color: #ccc; font-size: 18px; }
.cell-info { flex: 1; }
.cell-name { font-size: 14px; font-weight: 600; color: #1a1a1a; margin-bottom: 4px; }
.cell-meta { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.cell-cat { font-size: 12px; color: #909399; background: #f5f5f5; padding: 1px 8px; border-radius: 3px; }
.cell-tag { height: 20px; font-size: 11px; }

.price-cell { text-align: right; }
.price-now { font-size: 15px; font-weight: 700; color: #e53e3e; }
.price-orig { font-size: 12px; color: #ccc; text-decoration: line-through; margin-left: 6px; }

.upload-row { display: flex; gap: 8px; align-items: center; }

.carousel-upload :deep(.el-upload--picture-card) {
  width: 100px; height: 100px;
  border-radius: 10px;
  border: 1px dashed #d9d9d9;
}
.carousel-upload :deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 100px; height: 100px;
  border-radius: 10px;
}
.upload-tip { color: #999; font-size: 12px; margin-top: 6px; }

.sku-header { display: flex; justify-content: space-between; align-items: center; }
.pager { display: flex; justify-content: flex-end; padding: 12px; }

:deep(.el-table) { border-radius: 8px; }
:deep(.el-table th) { background: #fafafa; color: #606266; font-weight: 600; }
</style>
