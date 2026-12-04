const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '')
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

export async function apiRequest(path, { token, ...options } = {}) {
  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers: {
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...options.headers,
      },
    })
  } catch {
    throw new Error('Unable to reach AskDocs. Check the API URL and try again.')
  }

  const result = await response.json().catch(() => null)
  if (!response.ok || result?.success === false) {
    const error = new Error(result?.message || `Request failed (${response.status}). Please try again.`)
    error.status = response.status
    throw error
  }
  return result
}

export function getApiErrorMessage(error) {
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}
