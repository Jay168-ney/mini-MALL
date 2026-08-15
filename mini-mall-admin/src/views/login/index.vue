<template>
  <div class="login-page">
    <div class="login-bg"></div>
    <el-card class="login-card">
      <div class="login-header">
        <div class="login-icon">M</div>
        <h2>Mini Mall 管理后台</h2>
        <p>仅限管理员登录</p>
      </div>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="0" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="管理员账号" prefix-icon="User" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="管理员密码" prefix-icon="Lock" show-password size="large" />
        </el-form-item>
        <el-form-item prop="captcha">
          <el-row :gutter="12" style="width:100%">
            <el-col :span="14">
              <el-input v-model="form.captcha" placeholder="验证码" size="large" />
            </el-col>
            <el-col :span="10">
              <img :src="captchaImg" @click="refreshCaptcha" class="captcha-img" title="点击刷新" />
            </el-col>
          </el-row>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleLogin" :loading="loading" size="large" class="login-btn">管理员登录</el-button>
        </el-form-item>
      </el-form>
      <p class="login-tip">普通用户请访问 <a href="http://localhost:3001">商城端 →</a></p>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'
import { getCaptcha } from '../../api'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useUserStore()
const formRef = ref()
const loading = ref(false)
const captchaKey = ref('')
const captchaImg = ref('')
const form = reactive({ username: 'admin', password: 'admin123', captcha: '', captchaKey: '' })

const rules = {
  username: [{ required: true, message: '请输入管理员账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captcha: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

async function refreshCaptcha() {
  const res = await getCaptcha()
  captchaKey.value = res.data.key; captchaImg.value = res.data.image
}
async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    form.captchaKey = captchaKey.value
    await store.login({ ...form })
    if (store.role === 'ADMIN') {
      ElMessage.success('欢迎回来，管理员！')
      router.push('/')
    } else {
      ElMessage.warning('普通用户请使用商城端登录')
      store.logout()
      refreshCaptcha()
    }
  } catch { refreshCaptcha() } finally { loading.value = false }
}

onMounted(() => refreshCaptcha())
</script>

<style scoped>
.login-page { height: 100vh; display: flex; align-items: center; justify-content: center; position: relative; }
.login-bg { position: absolute; inset:0; background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%); }
.login-bg::before { content:''; position:absolute; inset:0; background: radial-gradient(circle at 20% 50%, rgba(255,71,87,0.15), transparent 50%), radial-gradient(circle at 80% 50%, rgba(64,158,255,0.15), transparent 50%); }
.login-card { width: 420px; z-index: 1; border-radius: 16px; border: none; box-shadow: 0 20px 60px rgba(0,0,0,0.3); }
.login-header { text-align: center; margin-bottom: 28px; }
.login-icon { width: 56px; height: 56px; background: linear-gradient(135deg, #FF4757, #FF6B81); border-radius: 14px; display: inline-flex; align-items: center; justify-content: center; font-size: 28px; font-weight: bold; color: #fff; margin-bottom: 16px; }
.login-header h2 { margin: 0; font-size: 22px; color: #333; }
.login-header p { margin: 6px 0 0; font-size: 13px; color: #999; }
.login-btn { width: 100%; background: linear-gradient(135deg, #FF4757, #FF6B81); border: none; height: 44px; font-size: 16px; letter-spacing: 4px; }
.login-btn:hover { opacity: 0.9; }
.captcha-img { height: 42px; cursor: pointer; border-radius: 6px; border: 1px solid #dcdfe6; }
.login-tip { text-align: center; margin-top: 16px; font-size: 13px; color: #999; }
.login-tip a { color: #FF4757; text-decoration: none; font-weight: 500; }
</style>
