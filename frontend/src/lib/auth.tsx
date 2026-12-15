import { useQueryClient } from '@tanstack/react-query'
import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { api, setUnauthenticatedHandler } from './api'

export const AUTH_ENABLED = import.meta.env.VITE_AUTH_ENABLED === 'true'

export interface Me {
  email: string
  permissions: string[]
  mustChangePassword?: boolean
}

interface AuthState {
  me: Me | null
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  logout: () => Promise<void>
  can: (permission: string) => boolean
}

const Ctx = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const qc = useQueryClient()
  const [me, setMe] = useState<Me | null>(null)
  const [loading, setLoading] = useState(AUTH_ENABLED)

  useEffect(() => {
    if (!AUTH_ENABLED) return
    setUnauthenticatedHandler(() => setMe(null))
    api<unknown>('/api/auth/csrf')
      .catch(() => {})
      .then(() => api<Me>('/api/auth/me'))
      .then(setMe)
      .catch(() => setMe(null))
      .finally(() => setLoading(false))
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    await api('/api/auth/csrf').catch(() => {})
    await api('/api/auth/login', { method: 'POST', body: { email, password } })
    setMe(await api<Me>('/api/auth/me'))
  }, [])

  const logout = useCallback(async () => {
    await api('/api/auth/logout', { method: 'POST' }).catch(() => {})
    qc.clear()
    setMe(null)
  }, [qc])

  // Solo decide qué se muestra; el acceso real lo controla el backend.
  const can = useCallback(
    (permission: string) => !AUTH_ENABLED || (me?.permissions.includes(permission) ?? false),
    [me],
  )

  return <Ctx.Provider value={{ me, loading, login, logout, can }}>{children}</Ctx.Provider>
}

export function useAuth() {
  const ctx = useContext(Ctx)
  if (!ctx) throw new Error('useAuth fuera de AuthProvider')
  return ctx
}
