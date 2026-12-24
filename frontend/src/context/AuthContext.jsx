import { createContext, useContext, useState } from 'react'
import apiClient from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('pulseurl_user')
      return saved ? JSON.parse(saved) : null
    } catch {
      return null
    }
  })

  const saveSession = (data) => {
    localStorage.setItem('pulseurl_token', data.token)
    const profile = { userId: data.userId, name: data.name, email: data.email }
    localStorage.setItem('pulseurl_user', JSON.stringify(profile))
    setUser(profile)
  }

  const login = async (email, password) => {
    const { data } = await apiClient.post('/api/auth/login', { email, password })
    saveSession(data)
    return data
  }

  const register = async (name, email, password) => {
    const { data } = await apiClient.post('/api/auth/register', { name, email, password })
    saveSession(data)
    return data
  }

  const logout = () => {
    localStorage.removeItem('pulseurl_token')
    localStorage.removeItem('pulseurl_user')
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
