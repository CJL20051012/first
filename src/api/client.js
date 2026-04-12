import axios from 'axios'
import { getStoredToken } from '@/utils/auth-session.js'
import { triggerUnauthorized } from '@/services/auth-handler.js'

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10000
})

apiClient.interceptors.request.use(
  (config) => {
    const token = getStoredToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

apiClient.interceptors.response.use(
  (response) => {
    const result = response.data

    if (result && typeof result === 'object' && 'code' in result) {
      if (result.code !== 200) {
        const error = new Error(result.message || '请求失败')
        error.errorKey = result.errorKey || 'BUSINESS_ERROR'
        error.response = { data: result, status: response.status }
        return Promise.reject(error)
      }
      return result.data
    }

    return result
  },
  (error) => {
    if (error.response?.status === 401) {
      triggerUnauthorized(error)
    }
    return Promise.reject(error)
  }
)

export default apiClient
