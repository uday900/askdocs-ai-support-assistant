const SESSION_KEY = 'askdocs.auth'
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')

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
    email: data.email,
    username: data.username,
    role: data.role,
  }))
  return true
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY)
}

export async function apiRequest(path, { method = 'GET', body, headers = {} } = {}) {
  const requestHeaders = new Headers(headers)
  const session = getSession()

  if (session?.token && !path.startsWith('/auth/')) {
    requestHeaders.set('Authorization', `Bearer ${session.token}`)
  }
  if (body && !(body instanceof FormData)) requestHeaders.set('Content-Type', 'application/json')

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: requestHeaders,
    body: body instanceof FormData ? body : body === undefined ? undefined : JSON.stringify(body),
  })

  let result
  try {
    result = await response.json()
  } catch {
    if (!response.ok) throw new Error(`Request failed with status ${response.status}.`)
    throw new Error('The server returned an invalid response.')
  }

  if (!response.ok || result?.success === false) {
    const message = result?.error?.messageDetail || result?.error?.message || result?.message || `Request failed with status ${response.status}.`
    if (response.status === 401) clearSession()
    throw new Error(message)
  }

  return result?.data
}

export function getApiErrorMessage(error) {
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}
