export type StatusProduto = "ATIVO" | "INATIVO" | "DESCONTINUADO"

export interface Categoria {
  id: string
  nome: string
  descricao?: string | null
  icone?: string | null
}

export interface Produto {
  id: string
  nome: string
  descricao?: string | null
  preco: number
  quantidadeEstoque: number
  categoriaId: string
  categoria?: { id: string; nome: string }
  status: StatusProduto
  createdAt?: string
  updatedAt?: string
}

/** Criacao: informa o estoque inicial. */
export interface CreateProdutoRequest {
  nome: string
  descricao?: string
  preco: number
  quantidadeEstoque: number
  categoriaId: string
  status?: StatusProduto
}

/** Edicao: o saldo NAO e editado aqui; use o ajuste de estoque. */
export interface UpdateProdutoRequest {
  nome: string
  descricao?: string
  preco: number
  categoriaId: string
  status: StatusProduto
}

export interface AjusteEstoqueRequest {
  delta: number
  motivo: string
}
