import axios from 'axios'
import type { ApiError } from '../types'

export const TOKEN_KEY = 'taskflow.token'
export const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || (import.meta.env.DEV ? 'http://localhost:8080/api/v1' : undefined), timeout: 60000 })
api.interceptors.request.use(config => { const token = sessionStorage.getItem(TOKEN_KEY); if (token) config.headers.Authorization = `Bearer ${token}`; return config })
api.interceptors.response.use(response => response, error => {
  if (axios.isAxiosError(error) && error.response?.status === 401 && !error.config?.url?.match(/\/auth\/(login|register)$/)) { sessionStorage.removeItem(TOKEN_KEY); window.dispatchEvent(new Event('taskflow:unauthorized')) }
  return Promise.reject(error)
})
export function errorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiError>(error)) return error.response?.data?.message || (error.code === 'ECONNABORTED' ? 'The server is taking too long to respond. Please try again.' : 'Unable to reach the server. Please try again.')
  return 'Something went wrong. Please try again.'
}
