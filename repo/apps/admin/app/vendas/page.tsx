"use client"

import { useState, useEffect, useCallback } from "react"
import { DashboardLayout } from "@/components/layout/dashboard-layout"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table"
import { Badge } from "@/components/ui/badge"
import { VendaDetalhesDialog } from "@/components/vendas/venda-detalhes-dialog"
import { vendasService } from "@/services/vendas.service"
import type { Venda, VendaResumo } from "@/types/venda.types"
import { formatCurrency, formatDateTime } from "@/utils/formatters"
import { MEIO_PAGAMENTO_LABEL, VENDA_STATUS } from "@/utils/constants"
import { Plus, ShoppingCart, Eye, Download, ChevronLeft, ChevronRight } from "lucide-react"
import { useToast } from "@/hooks/use-toast"
import { useAuth } from "@/contexts/auth-context"
import { getErrorMessage } from "@/lib/errors"
import Link from "next/link"

export default function VendasPage() {
  const [vendas, setVendas] = useState<VendaResumo[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [selectedVenda, setSelectedVenda] = useState<Venda | null>(null)
  const [isDetailsOpen, setIsDetailsOpen] = useState(false)
  const [dataInicio, setDataInicio] = useState("")
  const [dataFim, setDataFim] = useState("")
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const { toast } = useToast()
  const { can } = useAuth()

  const loadVendas = useCallback(async () => {
    setIsLoading(true)
    try {
      const data = await vendasService.getVendas(dataInicio || undefined, dataFim || undefined, page)
      setVendas(data.content)
      setTotalPages(data.totalPages)
    } catch (error) {
      toast({
        title: "Erro",
        description: getErrorMessage(error, "Não foi possível carregar as vendas"),
        variant: "destructive",
      })
    } finally {
      setIsLoading(false)
    }
  }, [dataInicio, dataFim, page, toast])

  useEffect(() => {
    loadVendas()
  }, [loadVendas])

  useEffect(() => {
    setPage(0)
  }, [dataInicio, dataFim])

  const handleViewDetails = async (resumo: VendaResumo) => {
    try {
      setSelectedVenda(await vendasService.getVendaById(resumo.id))
      setIsDetailsOpen(true)
    } catch (error) {
      toast({ title: "Erro", description: getErrorMessage(error), variant: "destructive" })
    }
  }

  const handleExport = async () => {
    if (!dataInicio || !dataFim) {
      toast({ title: "Informe o período", description: "Selecione data inicial e final para exportar.", variant: "destructive" })
      return
    }
    try {
      const blob = await vendasService.exportarXlsx(dataInicio, dataFim)
      const url = URL.createObjectURL(blob)
      const a = document.createElement("a")
      a.href = url
      a.download = `vendas_${dataInicio}_${dataFim}.xlsx`
      a.click()
      URL.revokeObjectURL(url)
    } catch (error) {
      toast({ title: "Erro", description: getErrorMessage(error, "Não foi possível exportar"), variant: "destructive" })
    }
  }

  return (
    <DashboardLayout>
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold text-gray-900">Vendas</h1>
            <p className="mt-1 text-gray-600">Histórico de vendas</p>
          </div>
          {can("pedido:criar") && (
            <Link href="/vendas/nova">
              <Button className="bg-blue-600 hover:bg-blue-700">
                <Plus className="mr-2 h-4 w-4" />
                Nova Venda
              </Button>
            </Link>
          )}
        </div>

        <Card>
          <CardHeader>
            <CardTitle className="text-lg">Período</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex flex-wrap items-end gap-4">
              <div className="space-y-2">
                <Label htmlFor="dataInicio">De</Label>
                <Input id="dataInicio" type="date" value={dataInicio} onChange={(e) => setDataInicio(e.target.value)} />
              </div>
              <div className="space-y-2">
                <Label htmlFor="dataFim">Até</Label>
                <Input id="dataFim" type="date" value={dataFim} onChange={(e) => setDataFim(e.target.value)} />
              </div>
              {can("relatorio:exportar") && (
                <Button variant="outline" onClick={handleExport}>
                  <Download className="mr-2 h-4 w-4" />
                  Exportar Excel
                </Button>
              )}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-0">
            <div className="overflow-x-auto">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>ID</TableHead>
                    <TableHead>Data/Hora</TableHead>
                    <TableHead>Cliente</TableHead>
                    <TableHead>Total</TableHead>
                    <TableHead>Pagamento (informado)</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead className="w-[100px]">Ações</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {isLoading ? (
                    <TableRow>
                      <TableCell colSpan={7} className="text-center">
                        <div className="flex items-center justify-center py-8">
                          <div className="h-6 w-6 animate-spin rounded-full border-4 border-primary border-t-transparent" />
                        </div>
                      </TableCell>
                    </TableRow>
                  ) : vendas.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7} className="text-center">
                        <div className="flex flex-col items-center justify-center py-12">
                          <ShoppingCart className="mb-4 h-12 w-12 text-gray-300" />
                          <p className="text-gray-500">Nenhuma venda encontrada</p>
                        </div>
                      </TableCell>
                    </TableRow>
                  ) : (
                    vendas.map((venda) => (
                      <TableRow key={venda.id}>
                        <TableCell className="font-mono text-xs">#{venda.id.slice(-8)}</TableCell>
                        <TableCell>{formatDateTime(venda.data)}</TableCell>
                        <TableCell>{venda.clienteNome || "Venda Direta"}</TableCell>
                        <TableCell className="font-semibold">{formatCurrency(venda.total)}</TableCell>
                        <TableCell>
                          {venda.meioPagamentoInformado ? (
                            <Badge variant="outline">{MEIO_PAGAMENTO_LABEL[venda.meioPagamentoInformado]}</Badge>
                          ) : (
                            "—"
                          )}
                        </TableCell>
                        <TableCell>
                          <Badge variant={venda.status === "FINALIZADA" ? "default" : "destructive"}>
                            {VENDA_STATUS[venda.status]}
                          </Badge>
                        </TableCell>
                        <TableCell>
                          <Button variant="ghost" size="sm" onClick={() => handleViewDetails(venda)}>
                            <Eye className="mr-2 h-4 w-4" />
                            Ver
                          </Button>
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>
          </CardContent>
        </Card>

        {totalPages > 1 && (
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
              <ChevronLeft className="h-4 w-4" />
            </Button>
            <span className="text-sm text-gray-600">
              Página {page + 1} de {totalPages}
            </span>
            <Button variant="outline" size="sm" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>
              <ChevronRight className="h-4 w-4" />
            </Button>
          </div>
        )}
      </div>

      <VendaDetalhesDialog
        open={isDetailsOpen}
        onOpenChange={setIsDetailsOpen}
        venda={selectedVenda}
        onChanged={loadVendas}
      />
    </DashboardLayout>
  )
}
