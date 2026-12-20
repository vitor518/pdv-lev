"use client"

import { useEffect, useState } from "react"
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog"
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import type { Venda } from "@/types/venda.types"
import { formatCurrency, formatDateTime } from "@/utils/formatters"
import { MEIO_PAGAMENTO_LABEL, VENDA_STATUS } from "@/utils/constants"
import { vendasService } from "@/services/vendas.service"
import { useAuth } from "@/contexts/auth-context"
import { useToast } from "@/hooks/use-toast"
import { getErrorMessage } from "@/lib/errors"
import { Loader2 } from "lucide-react"

interface VendaDetalhesDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  venda: Venda | null
  onChanged?: () => void
}

export function VendaDetalhesDialog({ open, onOpenChange, venda, onChanged }: VendaDetalhesDialogProps) {
  const { can } = useAuth()
  const { toast } = useToast()
  const [current, setCurrent] = useState<Venda | null>(venda)
  const [motivo, setMotivo] = useState("")
  const [confirming, setConfirming] = useState(false)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    setCurrent(venda)
    setMotivo("")
    setConfirming(false)
  }, [venda, open])

  if (!current) return null

  const handleCancel = async () => {
    if (motivo.trim().length < 3) {
      toast({ title: "Erro", description: "Informe o motivo do cancelamento", variant: "destructive" })
      return
    }
    setBusy(true)
    try {
      // Venda finalizada nunca e apagada: o cancelamento e registrado, devolve o estoque e fica na auditoria.
      const updated = await vendasService.cancelarVenda(current.id, motivo.trim())
      setCurrent(updated)
      setConfirming(false)
      toast({ title: "Venda cancelada", description: "O estoque foi devolvido." })
      onChanged?.()
    } catch (error) {
      toast({ title: "Erro", description: getErrorMessage(error, "Não foi possível cancelar"), variant: "destructive" })
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-3xl">
        <DialogHeader>
          <DialogTitle>Detalhes da Venda #{current.id.slice(-8)}</DialogTitle>
          <DialogDescription>Informações completas da venda</DialogDescription>
        </DialogHeader>

        <div className="space-y-6">
          <div className="grid gap-4 md:grid-cols-2">
            <div>
              <p className="text-sm text-gray-600">Data/Hora</p>
              <p className="font-medium">{formatDateTime(current.data)}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600">Cliente</p>
              <p className="font-medium">{current.clienteNome || "Venda Direta"}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600">Forma de Pagamento (informada)</p>
              <p className="font-medium">
                {current.meioPagamentoInformado ? MEIO_PAGAMENTO_LABEL[current.meioPagamentoInformado] : "—"}
              </p>
            </div>
            <div>
              <p className="text-sm text-gray-600">Status</p>
              <Badge variant={current.status === "FINALIZADA" ? "default" : "destructive"}>
                {VENDA_STATUS[current.status]}
              </Badge>
            </div>
            {current.status === "CANCELADA" && (
              <div className="md:col-span-2">
                <p className="text-sm text-gray-600">Motivo do cancelamento</p>
                <p className="font-medium">{current.motivoCancelamento}</p>
              </div>
            )}
          </div>

          <div>
            <h3 className="mb-2 font-semibold">Itens da Venda</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Produto</TableHead>
                  <TableHead className="text-right">Qtd</TableHead>
                  <TableHead className="text-right">Preço Unit.</TableHead>
                  <TableHead className="text-right">Subtotal</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {current.itens.map((item) => (
                  <TableRow key={item.produtoId}>
                    <TableCell className="font-medium">{item.produtoNome}</TableCell>
                    <TableCell className="text-right">{item.qtd}</TableCell>
                    <TableCell className="text-right">{formatCurrency(item.precoUnitario)}</TableCell>
                    <TableCell className="text-right">{formatCurrency(item.subtotal)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>

          <div className="flex items-end justify-between border-t pt-4">
            <div>
              {current.status === "FINALIZADA" && can("venda:cancelar_finalizada") && !confirming && (
                <Button variant="outline" className="text-red-600" onClick={() => setConfirming(true)}>
                  Cancelar venda
                </Button>
              )}
              {confirming && (
                <div className="w-80 space-y-2">
                  <Label htmlFor="motivo">Motivo do cancelamento</Label>
                  <Input id="motivo" value={motivo} onChange={(e) => setMotivo(e.target.value)} maxLength={300} disabled={busy} />
                  <div className="flex gap-2">
                    <Button variant="destructive" size="sm" onClick={handleCancel} disabled={busy}>
                      {busy && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
                      Confirmar cancelamento
                    </Button>
                    <Button variant="outline" size="sm" onClick={() => setConfirming(false)} disabled={busy}>
                      Voltar
                    </Button>
                  </div>
                </div>
              )}
            </div>
            <div className="text-right">
              <p className="text-sm text-gray-600">Total da Venda</p>
              <p className="text-3xl font-bold text-gray-900">{formatCurrency(current.total)}</p>
            </div>
          </div>
        </div>
      </DialogContent>
    </Dialog>
  )
}
