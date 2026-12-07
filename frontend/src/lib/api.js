const SESSION_KEY = 'askdocs.auth'

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
  } catch {
    return null
  }
}

export function saveSession(data) {
  if (!data?.token) return false
  localStorage.setItem(SESSION_KEY, JSON.stringify({
    token: data.token,
    username: data.username,
    role: data.role,
  }))
  return true
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY)
}

export async function apiRequest() {
  // API calls are disabled for the frontend preview.
  return { success: true, data: null }
}

export function getApiErrorMessage(error) {
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}
