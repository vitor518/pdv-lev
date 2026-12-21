import api from "@/lib/axios"
import type { DashboardResumo } from "@/types/dashboard.types"

export const dashboardService = {
  async getResumo(): Promise<DashboardResumo> {
    const { data } = await api.get<DashboardResumo>("/dashboard/resumo")
    return data
  },
}
