import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import client, { TOKEN_STORAGE_KEY } from '../api/client.js'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    setUser(null)
    setError('')
  }, [])
  const updateCurrentUser = useCallback(profile => {
    setUser(profile)
  }, [])

  useEffect(() => {
    const onUnauthorized = () => {
      setUser(null)
      const isHi = (localStorage.getItem('agriconnect.language') || 'hi') === 'hi'
      setError(isHi ? 'आपका सत्र समाप्त हो गया है। कृपया फिर लॉग इन करें।' : 'Your session expired. Please sign in again.')
    }
    window.addEventListener('agriconnect:unauthorized', onUnauthorized)
    return () => window.removeEventListener('agriconnect:unauthorized', onUnauthorized)
  }, [])

  useEffect(() => {
    let active = true
    const token = localStorage.getItem(TOKEN_STORAGE_KEY)
    if (!token) {
      setLoading(false)
      return () => { active = false }
    }

    client.get('/api/auth/me')
      .then(profile => {
        if (active) setUser(profile)
      })
      .catch(error => {
        if (active && error.status !== 401) setError(error.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => { active = false }
  }, [])

  const authenticate = useCallback(async (path, values) => {
    setError('')
    const result = await client.post(path, values)
    localStorage.setItem(TOKEN_STORAGE_KEY, result.token)
    try {
      const profile = await client.get('/api/auth/me')
      setUser(profile)
    } catch (error) {
      localStorage.removeItem(TOKEN_STORAGE_KEY)
      throw error
    }
    return result
  }, [])

  const login = useCallback(values => authenticate('/api/auth/login', values), [authenticate])
  const register = useCallback(values => authenticate('/api/auth/register', values), [authenticate])
  const value = useMemo(() => ({
    user, loading, error, setError, login, register, logout, updateCurrentUser
  }), [user, loading, error, login, register, logout, updateCurrentUser])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within AuthProvider')
  return context
}
