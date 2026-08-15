import axios from 'axios'
import { showToast } from 'vant'

const request = axios.create({ baseURL: '/api', timeout: 15000 })

let refreshing = null

async function doRefresh() {
  const refreshToken = localStorage.getItem('refreshToken')
  const userId = localStorage.getItem('userId')
  if (!refreshToken || !userId) return null
  const { data } = await axios.post(
    '/api/auth/refresh',
    null,
    { params: { refreshToken, userId } }
  )
  if (data && data.code === 200 && data.data) {
    const u = data.data
    localStorage.setItem('token', u.accessToken)
    if (u.refreshToken) localStorage.setItem('refreshToken', u.refreshToken)
    return u.accessToken
  }
  return null
}

function clearSession() {
  localStorage.clear()
  location.href = '#/login'
}

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      if (res.code === 401) {
        // Token expired — try one silent refresh + replay before kicking out.
        return refreshAndReplay(response.config)
      }
      showToast(res.message || '请求失败')
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  async error => {
    const status = error.response?.status
    const cfg = error.config
    if (status === 401 && cfg && !cfg._retried) {
      cfg._retried = true
      try {
        const newToken = await refreshAndReplay(cfg)
        return newToken
      } catch {
        clearSession()
      }
    }
    const msg = error.response?.data?.message || '网络异常，请稍后再试'
    showToast(msg)
    return Promise.reject(error)
  }
)

async function refreshAndReplay(cfg) {
  if (cfg._retried) {
    clearSession()
    return Promise.reject(new Error('登录已过期'))
  }
  cfg._retried = true
  if (refreshing) {
    try {
      await refreshing
      const token = localStorage.getItem('token')
      if (token) {
        cfg.headers = cfg.headers || {}
        cfg.headers.Authorization = `Bearer ${token}`
        return request(cfg)
      }
    } catch {}
    clearSession()
    return Promise.reject(new Error('登录已过期'))
  }
  refreshing = doRefresh().finally(() => { refreshing = null })
  const newToken = await refreshing
  if (!newToken) {
    clearSession()
    throw new Error('登录已过期')
  }
  cfg.headers = cfg.headers || {}
  cfg.headers.Authorization = `Bearer ${newToken}`
  return request(cfg)
}

export default request
