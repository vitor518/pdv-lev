export type MeioPagamento = "DINHEIRO" | "PIX" | "CARTAO_CREDITO" | "CARTAO_DEBITO" | "OUTRO"
export type StatusVenda = "FINALIZADA" | "CANCELADA"

export interface ItemVenda {
  produtoId: string
  produtoNome: string
  qtd: number
  precoUnitario: number
  subtotal: number
}

export interface VendaResumo {
  id: string
  data: string
  status: StatusVenda
  total: number
  clienteId?: string | null
  clienteNome?: string | null
  meioPagamentoInformado?: MeioPagamento
  quantidadeItens: number
}

export interface Venda extends Omit<VendaResumo, "quantidadeItens"> {
  itens: ItemVenda[]
  canceladaEm?: string | null
  motivoCancelamento?: string | null
}

export interface CreateVendaRequest {
  /** Gerado no cliente: repetir o envio nunca duplica a venda. */
  operationId: string
  clienteId?: string
  meioPagamentoInformado?: MeioPagamento
  itens: { produtoId: string; qtd: number }[]
}

export interface Cliente {
  id: string
  nome: string
  email?: string | null
  telefone?: string | null
  cpfCnpj?: string | null
  endereco?: string | null
}

export interface CreateClienteRequest {
  nome: string
  email?: string
  telefone?: string
  cpfCnpj?: string
  endereco?: string
}
