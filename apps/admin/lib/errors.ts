import { isAxiosError } from "axios"
import type { ProblemDetail } from "@/types/api.types"

export function getProblem(error: unknown): ProblemDetail | undefined {
  if (isAxiosError(error) && error.response?.data && typeof error.response.data === "object") {
    return error.response.data as ProblemDetail
  }
  return undefined
}

/** Mensagem segura para o usuario final (nunca expoe detalhes internos). */
export function getErrorMessage(error: unknown, fallback = "Não foi possível concluir a operação."): string {
  const problem = getProblem(error)
  if (problem?.errors) {
    const first = Object.values(problem.errors)[0]
    if (first) return first
  }
  if (problem?.detail) return problem.detail
  if (isAxiosError(error) && !error.response) return "Sem conexão com o servidor."
  return fallback
}

export function getErrorCode(error: unknown): string | undefined {
  return getProblem(error)?.code
}
