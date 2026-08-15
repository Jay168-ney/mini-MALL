<template>
  <div class="review">
    <van-nav-bar title="商品评价" left-arrow @click-left="$router.back()" fixed placeholder />
    <div class="form-card">
      <div class="rate-row">
        <span class="rate-label">评分</span>
        <van-rate v-model="rating" size="24" color="#e53e3e" />
      </div>
      <van-field v-model="content" type="textarea" rows="4" placeholder="分享你的使用感受..." maxlength="500" show-word-limit />
      <div class="upload-row">
        <span class="upload-label">晒图（最多3张）</span>
        <van-uploader v-model="images" :max-count="3" :after-read="afterRead" accept="image/*" />
      </div>
      <van-button type="danger" round block class="grad-btn submit-btn" @click="submit" :loading="submitting" :disabled="uploadingImg">提交评价</van-button>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderDetail, createReview, upload } from '../../api'
import { showToast } from 'vant'

const route = useRoute()
const router = useRouter()
const rating = ref(5)
const content = ref('')
const images = ref([])
const uploadingImg = ref(false)
const submitting = ref(false)

async function afterRead(file) {
  uploadingImg.value = true
  try {
    const r = await upload(file.file)
    file.url = r.data.url
    file.status = 'done'
    file.message = ''
  } catch {
    file.status = 'failed'
    file.message = '上传失败'
  } finally {
    uploadingImg.value = false
  }
}

async function submit() {
  submitting.value = true
  try {
    const imgUrls = images.value.filter(f => f.status === 'done' && f.url).map(f => f.url)
    const r = await getOrderDetail(route.params.orderId)
    const items = r.data?.items || []
    // Submit per-item so one failure doesn't block the rest; backend is idempotent
    // on already-reviewed items, so retry after a partial failure is safe.
    let ok = 0, fail = 0
    for (const item of items) {
      try {
        await createReview({
          orderId: Number(route.params.orderId),
          productId: item.productId,
          rating: rating.value,
          content: content.value,
          images: imgUrls.length ? JSON.stringify(imgUrls) : null
        })
        ok++
      } catch {
        fail++
      }
    }
    if (fail === 0) {
      showToast('评价成功')
      router.back()
    } else if (ok > 0) {
      showToast(`部分评价失败（${ok}条成功），请重试`)
    } else {
      showToast('评价失败')
    }
  } catch {
    showToast('评价失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.review { min-height: 100vh; background: #f7f7f7; }

.form-card {
  background: #fff;
  margin: 8px 12px;
  padding: 16px;
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-card);
}
.upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0 0;
}
.upload-label {
  font-size: 13px;
  color: #666;
  flex-shrink: 0;
}
.upload-row :deep(.van-uploader__preview-image) { border-radius: 8px; }
.rate-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.rate-label {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.submit-btn { margin-top: 20px; }
</style>
