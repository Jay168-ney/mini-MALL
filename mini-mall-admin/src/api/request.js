import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

let refreshing = null

request.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

function clearSession() {
  localStorage.clear()
  router.push('/login')
}

// Exchange the 7-day refresh token for a fresh access token (access tokens expire in 30min).
async function doRefresh() {
  const refreshToken = localStorage.getItem('refreshToken')
  const userId = localStorage.getItem('userId')
  if (!refreshToken || !userId) throw new Error('no refresh token')
  const res = await axios.post(
    `/api/auth/refresh?refreshToken=${encodeURIComponent(refreshToken)}&userId=${userId}`
  )
  const data = res.data
  if (data.code !== 200 || !data.data?.accessToken) throw new Error(data.message || 'refresh failed')
  localStorage.setItem('accessToken', data.data.accessToken)
  localStorage.setItem('refreshToken', data.data.refreshToken)
  localStorage.setItem('userId', data.data.userId)
  return data.data.accessToken
}

request.interceptors.response.use(
  async response => {
    const res = response.data
    if (res.code !== 200) {
      // Token expired: try to refresh once and replay the original request.
      if (res.code === 401 && !response.config._retried) {
        response.config._retried = true
        try {
          refreshing = refreshing || doRefresh().finally(() => { refreshing = null })
          await refreshing
          response.config.headers.Authorization = `Bearer ${localStorage.getItem('accessToken')}`
          return request(response.config)
        } catch (e) {
          ElMessage.error('登录已过期，请重新登录')
          clearSession()
          return Promise.reject(new Error(res.message))
        }
      }
      ElMessage.error(res.message || 'Request failed')
      if (res.code === 401) clearSession()
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  error => {
    const msg = error.response?.data?.message || error.response?.data?.error || '网络错误'
    if (error.response?.status === 401) {
      clearSession()
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default request
