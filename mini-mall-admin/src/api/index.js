import request from './request'

// Dashboard
export const getDashboardStats = () => request.get('/admin/dashboard/stats')

// Auth
export const getCaptcha = () => request.get('/auth/captcha')
export const login = (data) => request.post('/auth/login', data)
export const logout = () => request.post('/auth/logout')

// Products
export const getProducts = (params) => request.get('/admin/products', { params })
export const createProduct = (data) => request.post('/admin/products', data)
export const updateProduct = (id, data) => request.put(`/admin/products/${id}`, data)
export const toggleProductStatus = (id, status) => request.put(`/admin/products/${id}/status`, { status })
export const getCategories = () => request.get('/admin/products/categories')
export const createCategory = (data) => request.post('/admin/products/categories', data)
export const updateCategory = (id, data) => request.put(`/admin/products/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/admin/products/categories/${id}`)
export const getSkus = (productId) => request.get(`/admin/products/${productId}/skus`)
export const createSku = (data) => request.post('/admin/products/skus', data)
export const updateSku = (id, data) => request.put(`/admin/products/skus/${id}`, data)

// Orders
export const getOrders = (params) => request.get('/admin/orders', { params })
export const getOrderDetail = (id) => request.get(`/admin/orders/${id}`)
export const shipOrder = (id, data) => request.post(`/admin/orders/${id}/ship`, data)
export const completeOrder = (id) => request.post(`/admin/orders/${id}/complete`)

// Coupons
export const getCoupons = (params) => request.get('/admin/coupons', { params })
export const createCoupon = (data) => request.post('/admin/coupons', data)
export const updateCoupon = (id, data) => request.put(`/admin/coupons/${id}`, data)
export const toggleCouponStatus = (id, status) => request.put(`/admin/coupons/${id}/status`, { status })

// Seckill
export const getSeckillSessions = () => request.get('/admin/seckill/sessions')
export const createSeckillSession = (data) => request.post('/admin/seckill/sessions', data)
export const updateSeckillSession = (id, data) => request.put(`/admin/seckill/sessions/${id}`, data)
export const deleteSeckillSession = (id) => request.delete(`/admin/seckill/sessions/${id}`)
export const getSeckillProducts = (sessionId) => request.get(`/admin/seckill/sessions/${sessionId}/products`)
export const createSeckillProduct = (data) => request.post('/admin/seckill/products', data)
export const updateSeckillProduct = (id, data) => request.put(`/admin/seckill/products/${id}`, data)
export const deleteSeckillProduct = (id) => request.delete(`/admin/seckill/products/${id}`)
export const preWarmSeckill = (sessionId) => request.post(`/admin/seckill/sessions/${sessionId}/prewarm`)

// Users
export const getUsers = (params) => request.get('/admin/users', { params })
export const updateUserStatus = (id, status) => request.put(`/admin/users/${id}/status`, { status })

// File
export const uploadFile = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/admin/upload', formData)
}
export const deleteFile = (url) => request.delete('/admin/upload', { params: { url } })
