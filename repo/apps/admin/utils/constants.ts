import { brand } from "@plataforma/config"

export const APP_NAME = brand.name

export const MEIO_PAGAMENTO_LABEL = {
  DINHEIRO: "Dinheiro",
  PIX: "PIX",
  CARTAO_CREDITO: "Cartão de crédito",
  CARTAO_DEBITO: "Cartão de débito",
  OUTRO: "Outro",
} as const

export const PRODUCT_STATUS = {
  ATIVO: "Ativo",
  INATIVO: "Inativo",
  DESCONTINUADO: "Descontinuado",
} as const

export const VENDA_STATUS = {
  FINALIZADA: "Finalizada",
  CANCELADA: "Cancelada",
} as const

/** Mesmo valor padrao do backend (app.estoque.limite-baixo). */
export const LOW_STOCK_THRESHOLD = 10
