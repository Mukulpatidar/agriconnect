export const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'
export const TOKEN_STORAGE_KEY = 'agriconnect.jwt'

export function resolveAssetUrl(url) {
  if (!url) return ''
  if (/^(https?:|data:|blob:)/i.test(url)) return url
  return `${API_BASE_URL}${url.startsWith('/') ? '' : '/'}${url}`
}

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
  },
  upload(path, file, onProgress) {
    return new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest()
      xhr.open('POST', `${API_BASE_URL}${path}`)
      const token = localStorage.getItem(TOKEN_STORAGE_KEY)
      if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`)
      if (onProgress && xhr.upload) {
        xhr.upload.onprogress = event => {
          if (event.lengthComputable) {
            onProgress(Math.round((event.loaded / event.total) * 100))
          }
        }
      }
      xhr.onload = () => {
        if (xhr.status === 401) {
          expireSession()
        }
        const text = xhr.responseText || ''
        if (xhr.status >= 200 && xhr.status < 300) {
          if (xhr.status === 204 || !text) {
            resolve(null)
            return
          }
          try {
            resolve(JSON.parse(text))
          } catch {
            resolve(null)
          }
          return
        }
        let message = text || `Request failed (${xhr.status})`
        if (text) {
          try {
            const body = JSON.parse(text)
            message = body.message || body.error || body.detail || body.title || message
          } catch {
            message = text
          }
        }
        reject(new ApiError(message, xhr.status))
      }
      xhr.onerror = () => {
        const isHi = (localStorage.getItem('agriconnect.language') || 'hi') === 'hi'
        reject(new ApiError(
          isHi ? 'अपलोड के दौरान नेटवर्क त्रुटि। कृपया फिर कोशिश करें।' : 'Network error during upload. Please try again.',
          0
        ))
      }
      const formData = new FormData()
      formData.append('file', file)
      xhr.send(formData)
    })
  }
}

export default client
