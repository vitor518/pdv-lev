export interface Usuario {
  id: string
  nome: string
  email: string
  empresa: string
  papeis: string[]
  permissoes: string[]
}

export interface LoginRequest {
  email: string
  senha: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  usuario: Usuario
}

export interface ChangePasswordRequest {
  senhaAtual: string
  novaSenha: string
}
