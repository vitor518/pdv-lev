import api from "@/lib/axios"
import type { CreateVendaRequest, Venda, VendaResumo } from "@/types/venda.types"
import type { PaginatedResponse } from "@/types/api.types"

export const vendasService = {
  async getVendas(dataInicio?: string, dataFim?: string, page = 0, size = 20): Promise<PaginatedResponse<VendaResumo>> {
    const { data } = await api.get<PaginatedResponse<VendaResumo>>("/vendas", {
      params: { dataInicio, dataFim, page, size },
    })
    return data
  },

  async getVendaById(id: string): Promise<Venda> {
    const { data } = await api.get<Venda>(`/vendas/${id}`)
    return data
  },

  async createVenda(payload: CreateVendaRequest): Promise<Venda> {
    const { data } = await api.post<Venda>("/vendas", payload)
    return data
  },

  async cancelarVenda(id: string, motivo: string): Promise<Venda> {
    const { data } = await api.post<Venda>(`/vendas/${id}/cancelar`, { motivo })
    return data
  },

  async exportarXlsx(dataInicio: string, dataFim: string): Promise<Blob> {
    const { data } = await api.get<Blob>("/relatorios/vendas.xlsx", {
      params: { dataInicio, dataFim },
      responseType: "blob",
    })
    return data
  },
}
