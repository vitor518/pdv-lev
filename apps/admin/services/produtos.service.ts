import api from "@/lib/axios"
import type {
  AjusteEstoqueRequest,
  Categoria,
  CreateProdutoRequest,
  Produto,
  UpdateProdutoRequest,
} from "@/types/produto.types"
import type { PaginatedResponse } from "@/types/api.types"

export interface ProdutoFiltros {
  nome?: string
  categoriaId?: string
  status?: string
  estoqueBaixo?: boolean
  page?: number
  size?: number
  sort?: string
}

export const produtosService = {
  async getProdutos(filtros: ProdutoFiltros = {}): Promise<PaginatedResponse<Produto>> {
    const { data } = await api.get<PaginatedResponse<Produto>>("/produtos", { params: { size: 10, ...filtros } })
    return data
  },

  async getProdutoById(id: string): Promise<Produto> {
    const { data } = await api.get<Produto>(`/produtos/${id}`)
    return data
  },

  async createProduto(payload: CreateProdutoRequest): Promise<Produto> {
    const { data } = await api.post<Produto>("/produtos", payload)
    return data
  },

  async updateProduto(id: string, payload: UpdateProdutoRequest): Promise<Produto> {
    const { data } = await api.put<Produto>(`/produtos/${id}`, payload)
    return data
  },

  async ajustarEstoque(id: string, payload: AjusteEstoqueRequest): Promise<Produto> {
    const { data } = await api.post<Produto>(`/produtos/${id}/estoque/ajuste`, payload)
    return data
  },

  async deleteProduto(id: string): Promise<void> {
    await api.delete(`/produtos/${id}`)
  },

  async getCategorias(): Promise<Categoria[]> {
    const { data } = await api.get<Categoria[]>("/categorias")
    return data
  },
}
