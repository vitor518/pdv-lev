import api, { refreshSession } from "@/lib/axios"
import { tokenStore } from "@/lib/token-store"
import type { AuthResponse, ChangePasswordRequest, LoginRequest, Usuario } from "@/types/usuario.types"

export const authService = {
  async login(credentials: LoginRequest): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>("/auth/login", credentials)
    tokenStore.set(data.accessToken)
    return data
  },

  /** Restaura a sessao (apos recarregar a pagina) usando o cookie de refresh. */
  restore: refreshSession,

  async logout(): Promise<void> {
    try {
      await api.post("/auth/logout")
    } finally {
      tokenStore.set(null)
    }
  },

  async updateProfile(nome: string): Promise<Usuario> {
    const { data } = await api.put<Usuario>("/usuario/perfil", { nome })
    return data
  },

  async changePassword(payload: ChangePasswordRequest): Promise<void> {
    await api.post("/usuario/senha", payload)
  },
}
