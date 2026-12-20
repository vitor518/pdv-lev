"use client"

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react"
import { useRouter } from "next/navigation"
import { authService } from "@/services/auth.service"
import type { LoginRequest, Usuario } from "@/types/usuario.types"

interface AuthContextType {
  user: Usuario | null
  isAuthenticated: boolean
  isLoading: boolean
  login: (credentials: LoginRequest) => Promise<void>
  logout: () => Promise<void>
  setUser: (user: Usuario | null) => void
  /** Apenas para esconder/mostrar interface. A autorizacao real e sempre feita no backend. */
  can: (permission: string) => boolean
}

const AuthContext = createContext<AuthContextType | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Usuario | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const router = useRouter()

  useEffect(() => {
    let active = true
    authService.restore().then((session) => {
      if (!active) return
      setUser(session?.usuario ?? null)
      setIsLoading(false)
    })
    return () => {
      active = false
    }
  }, [])

  const login = useCallback(
    async (credentials: LoginRequest) => {
      const data = await authService.login(credentials)
      setUser(data.usuario)
      router.push("/dashboard")
    },
    [router],
  )

  const logout = useCallback(async () => {
    await authService.logout().catch(() => undefined)
    setUser(null)
    router.push("/login")
  }, [router])

  const can = useCallback((permission: string) => !!user?.permissoes.includes(permission), [user])

  const value = useMemo(
    () => ({ user, isAuthenticated: !!user, isLoading, login, logout, setUser, can }),
    [user, isLoading, login, logout, can],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (context === undefined) {
    throw new Error("useAuth must be used within an AuthProvider")
  }
  return context
}
