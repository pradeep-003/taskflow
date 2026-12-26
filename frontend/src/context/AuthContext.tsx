import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { authService } from '../services/authService'
import { TOKEN_KEY } from '../services/api'
import type { AuthResponse, User } from '../types'

interface AuthContextValue { user: User | null; loading: boolean; restoreError: boolean; retryRestore: () => void; accept: (response: AuthResponse) => void; logout: () => void }
const AuthContext = createContext<AuthContextValue | null>(null)
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(!!sessionStorage.getItem(TOKEN_KEY))
  const [restoreError, setRestoreError] = useState(false)
  const [attempt, setAttempt] = useState(0)
  const client = useQueryClient()
  const logout = useCallback(() => { sessionStorage.removeItem(TOKEN_KEY); setUser(null); setRestoreError(false); client.clear() }, [client])
  const accept = useCallback((response: AuthResponse) => { client.clear(); sessionStorage.setItem(TOKEN_KEY, response.accessToken); setUser(response.user) }, [client])
  useEffect(() => { window.addEventListener('taskflow:unauthorized', logout); return () => window.removeEventListener('taskflow:unauthorized', logout) }, [logout])
  useEffect(() => { if (!sessionStorage.getItem(TOKEN_KEY)) return; let active = true; authService.me().then(value => { if (active) { setUser(value); setRestoreError(false) } }).catch(() => { if (active && sessionStorage.getItem(TOKEN_KEY)) setRestoreError(true) }).finally(() => { if (active) setLoading(false) }); return () => { active = false } }, [attempt])
  const retryRestore = () => { setLoading(true); setRestoreError(false); setAttempt(value => value + 1) }
  return <AuthContext.Provider value={{ user, loading, restoreError, retryRestore, accept, logout }}>{children}</AuthContext.Provider>
}
// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() { const value = useContext(AuthContext); if (!value) throw new Error('AuthProvider missing'); return value }
