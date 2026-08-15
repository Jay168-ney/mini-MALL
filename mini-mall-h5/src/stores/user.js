import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as loginApi } from '../api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))

  async function doLogin(data) {
    const res = await loginApi(data)
    const u = res.data
    token.value = u.accessToken
    userInfo.value = { id: u.userId, username: u.username, nickname: u.nickname, phone: u.phone, role: u.role }
    localStorage.setItem('token', u.accessToken)
    if (u.refreshToken) localStorage.setItem('refreshToken', u.refreshToken)
    localStorage.setItem('userId', String(u.userId))
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    userInfo.value = {}
    localStorage.clear()
  }

  return { token, userInfo, doLogin, logout }
})
