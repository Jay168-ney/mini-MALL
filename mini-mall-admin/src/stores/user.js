import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as loginApi, logout as logoutApi } from '../api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('accessToken') || '')
  const username = ref(localStorage.getItem('username') || '')
  const role = ref(localStorage.getItem('role') || '')

  async function login(loginData) {
    const res = await loginApi(loginData)
    token.value = res.data.accessToken
    username.value = res.data.username
    role.value = res.data.role
    localStorage.setItem('accessToken', res.data.accessToken)
    // Keep the refresh token + userId so request.js can silently renew expired tokens
    localStorage.setItem('refreshToken', res.data.refreshToken)
    localStorage.setItem('userId', res.data.userId)
    localStorage.setItem('username', res.data.username)
    localStorage.setItem('role', res.data.role)
  }

  async function logout() {
    try { await logoutApi() } catch {}
    token.value = ''
    username.value = ''
    role.value = ''
    localStorage.clear()
  }

  return { token, username, role, login, logout }
})
