const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'
export const TOKEN_STORAGE_KEY = 'agriconnect.jwt'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

function expireSession() {
  localStorage.removeItem(TOKEN_STORAGE_KEY)
  window.dispatchEvent(new Event('agriconnect:unauthorized'))
}

async function request(path, options = {}) {
  const headers = new Headers(options.headers || {})
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers })
  if (response.status === 401) {
    expireSession()
  }

  if (!response.ok) {
    const text = await response.text()
    let message = text || `Request failed (${response.status})`
    if (text) {
      try {
        const body = JSON.parse(text)
        message = body.message || body.error || body.detail || body.title || message
      } catch {
        message = text
      }
    }
    throw new ApiError(message, response.status)
  }

  if (response.status === 204) return null
  return response.json()
}

const client = {
  get(path) {
    return request(path)
  },
  post(path, body) {
    return request(path, { method: 'POST', body: JSON.stringify(body) })
  },
  put(path, body) {
    return request(path, { method: 'PUT', body: JSON.stringify(body) })
  },
  patch(path, body) {
    return request(path, { method: 'PATCH', body: JSON.stringify(body) })
  },
  delete(path) {
    return request(path, { method: 'DELETE' })
  }
}

export default client
