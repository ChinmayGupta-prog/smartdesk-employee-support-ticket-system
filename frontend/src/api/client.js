import axios from 'axios'
import { clearSession, saveSession } from '../auth/session'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1',
})

// Authentication is tab-scoped so different roles can be demonstrated in separate tabs.
for (const key of ['accessToken', 'refreshToken', 'user']) {
  localStorage.removeItem(key)
}

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('accessToken')

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})
let refreshing
api.interceptors.response.use(
  (r) => r,
  async (error) => {
    const request = error.config

    if (
      error.response?.status === 401 &&
      !request?._retry &&
      sessionStorage.getItem('refreshToken')
    ) {
      request._retry = true
      refreshing ??= axios
        .post(`${api.defaults.baseURL}/auth/refresh`, {
          refreshToken: sessionStorage.getItem('refreshToken'),
        })
        .then(({ data }) => {
          saveSession(data)
          return data.accessToken
        })
        .finally(() => {
          refreshing = null
        })

      try {
        request.headers.Authorization = `Bearer ${await refreshing}`
        return api(request)
      } catch (refreshError) {
        // Only sign out when the server refused the session. If it is restarting or offline, the session may still be good.
        if (!(refreshError.response?.status < 500)) {
          return Promise.reject(refreshError)
        }

        clearSession()
        window.location.assign('/login')
      }
    }

    return Promise.reject(error)
  },
)
export { errorMessage } from './errorMessage'
export default api
