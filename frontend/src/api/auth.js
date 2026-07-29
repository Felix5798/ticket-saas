const TOKEN_KEY = 'ticket_token'
const USER_KEY = 'ticket_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function getUser() {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch (e) {
    return null
  }
}

export function setAuth(loginData) {
  localStorage.setItem(TOKEN_KEY, loginData.token || '')
  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      userId: loginData.userId,
      email: loginData.email,
      tenantId: loginData.tenantId,
      tenantName: loginData.tenantName,
      accountType: loginData.accountType,
      displayName: loginData.displayName,
    }),
  )
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function isLoggedIn() {
  return !!getToken()
}
