import axios from 'axios'

// In dev, Vite proxies /api to the backend. In production the nginx container proxies /api.
// VITE_API_URL can override with an absolute base if the API lives elsewhere.
const baseURL = import.meta.env.VITE_API_URL || '/api'

const http = axios.create({ baseURL })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('sajha_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (res) => res,
  (err) => {
    const message =
      err.response?.data?.message || err.message || 'Something went wrong'
    // Surface a clean message to callers.
    return Promise.reject(new Error(message))
  }
)

// Thin, typed-ish wrapper so components stay clean.
export const api = {
  // auth
  register: (body) => http.post('/auth/register', body).then((r) => r.data),
  login: (body) => http.post('/auth/login', body).then((r) => r.data),
  me: () => http.get('/auth/me').then((r) => r.data),

  // catalog
  products: () => http.get('/products').then((r) => r.data),
  wholesalers: () => http.get('/wholesalers').then((r) => r.data),

  // orders
  myOrders: () => http.get('/orders').then((r) => r.data),
  createTextOrder: (body) => http.post('/orders/text', body).then((r) => r.data),
  previewVoice: (body) => http.post('/orders/voice/preview', body).then((r) => r.data),
  createVoiceOrder: (body) => http.post('/orders/voice', body).then((r) => r.data),
  updateOrderQty: (id, quantity) =>
    http.patch(`/orders/${id}/quantity`, { quantity }).then((r) => r.data),
  cancelOrder: (id) => http.post(`/orders/${id}/cancel`).then((r) => r.data),
  templates: () => http.get('/orders/templates').then((r) => r.data),
  createTemplate: (body) => http.post('/orders/templates', body).then((r) => r.data),
  runTemplate: (id) => http.post(`/orders/templates/${id}/run`).then((r) => r.data),

  // pools & negotiation
  pools: () => http.get('/pools').then((r) => r.data),
  pool: (id) => http.get(`/pools/${id}`).then((r) => r.data),
  negotiations: (id) => http.get(`/pools/${id}/negotiations`).then((r) => r.data),
  negotiate: (id) => http.post(`/pools/${id}/negotiate`).then((r) => r.data),

  // trust
  myTrust: () => http.get('/trust/me').then((r) => r.data),
  shopTrust: (shopId) => http.get(`/trust/${shopId}`).then((r) => r.data),

  // payments & invoices
  invoiceForPool: (poolId) => http.get(`/payments/invoice/pool/${poolId}`).then((r) => r.data),
  checkout: (invoiceLineId) => http.post(`/payments/checkout/${invoiceLineId}`).then((r) => r.data),
  verifyPayment: (body) => http.post('/payments/verify', body).then((r) => r.data),
  simulatePayment: (paymentId) => http.post(`/payments/${paymentId}/simulate`).then((r) => r.data),
  myPayments: () => http.get('/payments/mine').then((r) => r.data),

  // deliveries
  scheduleDelivery: (poolId) => http.post(`/deliveries/pool/${poolId}/schedule`).then((r) => r.data),
  deliveryForPool: (poolId) => http.get(`/deliveries/pool/${poolId}`).then((r) => r.data),
  updateDelivery: (id, body) => http.patch(`/deliveries/${id}/status`, body).then((r) => r.data),
  myDeliveries: () => http.get('/deliveries/mine').then((r) => r.data),

  // notifications
  notifications: () => http.get('/notifications').then((r) => r.data),
  unreadCount: () => http.get('/notifications/unread-count').then((r) => r.data),
  markRead: (id) => http.post(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => http.post('/notifications/read-all').then((r) => r.data),

  // analytics
  platformAnalytics: () => http.get('/analytics/platform').then((r) => r.data),
  shopDashboard: () => http.get('/dashboard/shop').then((r) => r.data),
}

export default http
