export const dashboardByRole = {
  EMPLOYEE: '/employee/dashboard',
  SUPPORT_AGENT: '/agent/dashboard',
  ADMIN: '/admin/dashboard',
}

export function currentUser() {
  try {
    return JSON.parse(sessionStorage.getItem('user'))
  } catch {
    return null
  }
}

export function saveSession(data) {
  sessionStorage.setItem('accessToken', data.accessToken)
  sessionStorage.setItem('refreshToken', data.refreshToken)
  sessionStorage.setItem('user', JSON.stringify(data.user))
}

export function clearSession() {
  sessionStorage.removeItem('accessToken')
  sessionStorage.removeItem('refreshToken')
  sessionStorage.removeItem('user')
}

export function clearSessionAndShowLogin() {
  clearSession()
  window.location.replace('/login')
}
