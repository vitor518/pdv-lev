import axios, { type AxiosError, type InternalAxiosRequestConfig } from "axios"
import { tokenStore } from "./token-store"
import type { AuthResponse } from "@/types/usuario.types"

export const API_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api/v1"

const api = axios.create({
  baseURL: API_URL,
  withCredentials: true, // envia o cookie HttpOnly do refresh token
  headers: { "Content-Type": "application/json" },
})

// Chamada sem interceptors para evitar laco ao renovar a sessao.
const bare = axios.create({ baseURL: API_URL, withCredentials: true })

let refreshing: Promise<AuthResponse | null> | null = null

/** Renova a sessao uma unica vez, mesmo com varias requisicoes simultaneas (single-flight). */
export function refreshSession(): Promise<AuthResponse | null> {
  if (!refreshing) {
    refreshing = bare
      .post<AuthResponse>("/auth/refresh")
      .then((r) => {
        tokenStore.set(r.data.accessToken)
        return r.data
      })
      .catch(() => {
        tokenStore.set(null)
        return null
      })
      .finally(() => {
        refreshing = null
      })
  }
  return refreshing
}

api.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

type Retryable = InternalAxiosRequestConfig & { _retried?: boolean }

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as Retryable | undefined
    const isAuthCall = original?.url?.startsWith("/auth/")
    if (error.response?.status === 401 && original && !original._retried && !isAuthCall) {
      original._retried = true
      const session = await refreshSession()
      if (session) {
        original.headers.Authorization = `Bearer ${session.accessToken}`
        return api(original)
      }
      if (typeof window !== "undefined" && window.location.pathname !== "/login") {
        window.location.href = "/login"
      }
    }
    return Promise.reject(error)
  },
)

export default api
