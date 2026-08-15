<template>
  <div class="login-page">
    <div class="hero">
      <div class="hero-icon">
        <svg width="48" height="48" viewBox="0 0 48 48" fill="none">
          <rect width="48" height="48" rx="14" fill="rgba(255,255,255,0.18)"/>
          <path d="M24 12L28 20L36 22L29 28L31 36L24 32L17 36L19 28L12 22L20 20L24 12Z" fill="white" opacity="0.9"/>
        </svg>
      </div>
      <h1>Mini Mall</h1>
    </div>

    <div class="card">
      <van-tabs v-model:active="tab" color="#e53e3e" title-active-color="#333" title-inactive-color="#999" sticky>
        <van-tab title="登录" />
        <van-tab title="注册" />
      </van-tabs>

      <div class="form-wrap">
        <van-form v-if="tab === 0" @submit="handleLogin">
          <van-field v-model="form.username" label="用户名" placeholder="请输入用户名" left-icon="user-o" :rules="[{ required: true, message: '请输入用户名' }]" />
          <van-field v-model="form.password" type="password" label="密码" placeholder="请输入密码" left-icon="lock" :rules="[{ required: true, message: '请输入密码' }]" />
          <van-field v-model="form.captcha" label="验证码" placeholder="验证码" :rules="[{ required: true, message: '请输入验证码' }]">
            <template #button>
              <img :src="captchaImg" @click="refreshCaptcha" class="cap-img" alt="验证码" />
            </template>
          </van-field>
          <van-button round block type="danger" native-type="submit" :loading="loading" class="btn">登 录</van-button>
        </van-form>

        <van-form v-if="tab === 1" @submit="handleRegister">
          <van-field v-model="regForm.username" label="用户名" placeholder="3-32位字母或数字" :rules="[{ required: true, min: 3 }]" />
          <van-field v-model="regForm.password" type="password" label="密码" placeholder="至少6位" :rules="[{ required: true, min: 6 }]" />
          <van-field v-model="regForm.phone" label="手机号" placeholder="选填" />
          <van-field v-model="regForm.nickname" label="昵称" placeholder="选填" />
          <van-field v-model="regForm.captcha" label="验证码" :rules="[{ required: true }]">
            <template #button>
              <img :src="regCaptchaImg" @click="refreshRegCaptcha" class="cap-img" alt="验证码" />
            </template>
          </van-field>
          <van-button round block type="danger" native-type="submit" class="btn">注 册</van-button>
          <p class="switch-hint">已有账号？<span @click="tab = 0">去登录</span></p>
        </van-form>
      </div>
    </div>

    <p class="admin-link" v-if="tab === 0">
      <a href="http://localhost:3000">后台管理入口</a>
    </p>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'
import { getCaptcha, register } from '../../api'
import { showToast } from 'vant'

const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const tab = ref(0)

const captchaKey = ref('')
const captchaImg = ref('')
const regCaptchaKey = ref('')
const regCaptchaImg = ref('')

const form = reactive({ username: '', password: '', captcha: '', captchaKey: '' })
const regForm = reactive({ username: '', password: '', phone: '', nickname: '', captcha: '', captchaKey: '' })

async function refreshCaptcha() {
  const r = await getCaptcha()
  captchaKey.value = r.data.key
  captchaImg.value = r.data.image
}
async function refreshRegCaptcha() {
  const r = await getCaptcha()
  regCaptchaKey.value = r.data.key
  regCaptchaImg.value = r.data.image
}

async function handleLogin() {
  loading.value = true
  form.captchaKey = captchaKey.value
  try {
    await store.doLogin({ ...form })
    if (store.userInfo.role === 'ADMIN') {
      showToast('欢迎回来，管理员')
      // 管理员登录后进入后台管理端
      window.location.href = 'http://localhost:3000'
      return
    }
    showToast('登录成功')
    router.push('/home')
  } catch {
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  try {
    regForm.captchaKey = regCaptchaKey.value
    await register({ ...regForm })
    showToast('注册成功，请登录')
    form.username = regForm.username
    tab.value = 0
  } catch {
    refreshRegCaptcha()
  }
}

refreshCaptcha()
refreshRegCaptcha()
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(160deg, #e53e3e 0%, #c53030 50%, #f7f7f7 50%);
  display: flex;
  flex-direction: column;
}
.hero {
  text-align: center;
  padding: 60px 0 30px;
}
.hero-icon {
  margin-bottom: 14px;
}
.hero h1 {
  color: #fff;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 3px;
  margin: 0;
}
.card {
  background: #fff;
  border-radius: 16px 16px 0 0;
  flex: 1;
  box-shadow: 0 -2px 20px rgba(0,0,0,0.06);
}
.form-wrap {
  padding: 16px;
}
.btn {
  background: linear-gradient(135deg, #e53e3e, #c53030);
  border: none;
  height: 46px;
  font-size: 16px;
  letter-spacing: 8px;
  margin-top: 20px;
}
.cap-img {
  height: 42px;
  cursor: pointer;
  border-radius: 6px;
  border: 1px solid #e8e8e8;
}
.switch-hint {
  text-align: center;
  color: #999;
  font-size: 13px;
  margin-top: 14px;
}
.switch-hint span {
  color: #e53e3e;
  cursor: pointer;
}
.admin-link {
  text-align: center;
  padding: 12px;
  background: #f7f7f7;
}
.admin-link a {
  color: #999;
  font-size: 12px;
  text-decoration: none;
}
</style>
