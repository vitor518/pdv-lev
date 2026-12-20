/** Faturamento = soma das vendas finalizadas. Nao e saldo de caixa nem lucro. */
export interface DashboardResumo {
  vendasHoje: number
  faturamentoHoje: number
  faturamentoMes: number
  produtosAtivos: number
  produtosEstoqueBaixo: number
  totalClientes: number
}
