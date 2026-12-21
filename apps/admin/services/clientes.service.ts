import api from "@/lib/axios"
import type { Cliente, CreateClienteRequest } from "@/types/venda.types"
import type { PaginatedResponse } from "@/types/api.types"

export const clientesService = {
  async getClientes(busca?: string, page = 0, size = 50): Promise<PaginatedResponse<Cliente>> {
    const { data } = await api.get<PaginatedResponse<Cliente>>("/clientes", { params: { busca, page, size } })
    return data
  },

  async getClienteById(id: string): Promise<Cliente> {
    const { data } = await api.get<Cliente>(`/clientes/${id}`)
    return data
  },

  async createCliente(payload: CreateClienteRequest): Promise<Cliente> {
    const { data } = await api.post<Cliente>("/clientes", payload)
    return data
  },

  async updateCliente(id: string, payload: CreateClienteRequest): Promise<Cliente> {
    const { data } = await api.put<Cliente>(`/clientes/${id}`, payload)
    return data
  },

  async deleteCliente(id: string): Promise<void> {
    await api.delete(`/clientes/${id}`)
  },
}
