import request from './request'

export const getCaptcha = () => request.get('/auth/captcha')
export const login = (d) => request.post('/auth/login', d)
export const register = (d) => request.post('/auth/register', d)
export const refreshToken = (refreshToken, userId) =>
  request.post('/auth/refresh', null, { params: { refreshToken, userId } })

export const getCategoryTree = () => request.get('/categories/tree')
export const getProducts = (p) => request.get('/products/search', { params: p })
export const getProductDetail = (id) => request.get(`/products/${id}`)
export const getSkus = (id) => request.get(`/products/${id}/skus`)
export const getHotProducts = (limit = 8) => request.get('/products/hot', { params: { limit } })
export const getNewProducts = (limit = 8) => request.get('/products/new', { params: { limit } })

export const getCartList = () => request.get('/cart')
export const addToCart = (d) => request.post('/cart', d)
export const updateCartQty = (id, q) => request.put(`/cart/${id}`, { quantity: q })
export const toggleCartCheck = (id) => request.put(`/cart/${id}/check`)
export const removeCartItem = (id) => request.delete(`/cart/${id}`)

export const checkout = (d) => request.post('/orders/checkout', d)
export const getOrders = (p) => request.get('/orders', { params: p })
export const getOrderDetail = (id) => request.get(`/orders/${id}`)
export const payOrder = (id) => request.post(`/orders/${id}/pay`)
export const cancelOrder = (id) => request.post(`/orders/${id}/cancel`)
export const refundOrder = (id) => request.post(`/orders/${id}/refund`)
export const confirmReceipt = (id) => request.post(`/orders/${id}/confirm`)

export const getCoupons = () => request.get('/coupons')
export const receiveCoupon = (id) => request.post(`/coupons/${id}/receive`)
export const getMyCoupons = (status) => request.get('/coupons/my', { params: { status } })

export const getSeckillSessions = () => request.get('/seckill/sessions')
export const getSeckillProducts = (sid) => request.get(`/seckill/sessions/${sid}/products`)
export const executeSeckill = (d) => request.post('/seckill/execute', d)

export const createReview = (d) => request.post('/reviews', d)
export const getProductReviews = (pid, p = { page: 1, size: 10 }) => request.get(`/reviews/product/${pid}`, { params: p })
export const getReviewSummary = (pid) => request.get(`/reviews/summary/${pid}`)
export const getProductExtra = (id) => request.get(`/products/${id}/extra`)

export const upload = (file) => {
  const fd = new FormData()
  fd.append('file', file)
  return request.post('/upload', fd)
}

// AI
export const aiSearch = (q) => request.get('/ai/search', { params: { q } })
export const aiSuggestions = (q) => request.get('/ai/suggestions', { params: { q } })
export const aiRecommend = () => request.get('/ai/recommend')
export const aiImageSearch = (file) => {
  const fd = new FormData(); fd.append('image', file)
  return request.post('/ai/image-search', fd)
}
