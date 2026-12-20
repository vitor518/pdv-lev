/** Formato de erro da API (RFC 7807 / ProblemDetail). */
export interface ProblemDetail {
  status: number
  title?: string
  detail?: string
  code?: string
  requestId?: string
  errors?: Record<string, string>
}

export interface PaginatedResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}
