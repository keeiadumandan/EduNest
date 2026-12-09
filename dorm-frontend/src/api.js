import axios from 'axios'

export const http = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('edunest.token')
  if (token && !config.url?.startsWith('/auth/')) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function saveAuthSession(auth) {
  localStorage.setItem('edunest.token', auth.token)
  localStorage.setItem('edunest.user', JSON.stringify(auth.user))
}

export function clearAuthSession() {
  localStorage.removeItem('edunest.token')
  localStorage.removeItem('edunest.user')
}

export const api = {
  list: async (resource) => (await http.get(`/${resource}`)).data,
  create: async (resource, body) => (await http.post(`/${resource}`, body)).data,
  update: async (resource, id, body) => (await http.put(`/${resource}/${id}`, body)).data,
  remove: async (resource, id) => {
    await http.delete(`/${resource}/${id}`)
    return null
  },
}

export const getMyMatches = async () => (await http.get('/matches/my')).data
export const getSavedDorms = async () => (await http.get('/saved-dorms')).data
export const saveDorm = async (dormId) => (await http.put(`/saved-dorms/${dormId}`)).data
export const removeSavedDorm = async (dormId) => {
  await http.delete(`/saved-dorms/${dormId}`)
}
export const getConversation = async (dormId, studentId) =>
  (await http.get('/messages', { params: { dormId, ...(studentId ? { studentId } : {}) } })).data
export const sendMessage = async (message) => (await http.post('/messages', message)).data
export const getOwnerInquiries = async () => (await http.get('/messages/inquiries')).data
export const getStudyLogs = async () => (await http.get('/study-logs')).data
export const createStudyLog = async (studyLog) => (await http.post('/study-logs', studyLog)).data

// Helpers for turning form strings into numbers (empty string -> null).
export const num = (v) => (v === '' || v === null || v === undefined ? null : Number(v))

// Nice-to-have features: AI, notifications, live chat.
export const getAiStatus = async () => (await http.get('/ai/status')).data
export const getAiRecommendations = async () => (await http.get('/ai/recommendations')).data
export const getReviewAnalysis = async (dormId) => (await http.get(`/ai/reviews/${dormId}/analysis`)).data
export const askChatbot = async (messages) => (await http.post('/ai/chat', { messages })).data
export const getNotifications = async () => (await http.get('/notifications')).data
export const getUnreadCount = async () => (await http.get('/notifications/unread-count')).data.count
export const markNotificationRead = async (id) => (await http.put(`/notifications/${id}/read`)).data
export const markAllNotificationsRead = async () => {
  await http.put('/notifications/read-all')
}
export const sendTyping = async (typing) => {
  await http.post('/live/typing', typing)
}
export const getPresence = async (dormId, studentId) =>
  (await http.get('/live/presence', { params: { dormId, ...(studentId ? { studentId } : {}) } })).data.online

export const errorMessage = (requestError, fallback) =>
  requestError?.response?.data?.detail || requestError?.response?.data?.message || fallback
export const getDormProfile = async (dormId) => (await http.get(`/dorms/${dormId}/profile`)).data
