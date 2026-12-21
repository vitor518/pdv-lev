/**
 * Verificacao em tempo de compilacao: os tipos usados pelo frontend precisam ser compativeis com o contrato
 * (packages/api/openapi.yaml). Se a API mudar e o frontend nao acompanhar, `tsc` falha no CI.
 */
import type { components } from "@plataforma/api"
import type { AuthResponse, Usuario } from "./usuario.types"
import type { CreateProdutoRequest, Produto, UpdateProdutoRequest } from "./produto.types"
import type { Cliente, CreateVendaRequest, Venda, VendaResumo } from "./venda.types"
import type { DashboardResumo } from "./dashboard.types"

type Schemas = components["schemas"]

// Respostas: o que o backend devolve deve ser atribuivel ao tipo que a tela espera.
export const _usuario = (x: Schemas["UsuarioResumo"]): Usuario => x
export const _auth = (x: Schemas["AuthResponse"]): AuthResponse => x
export const _produto = (x: Schemas["ProdutoResponse"]): Produto => x
export const _cliente = (x: Schemas["ClienteResponse"]): Cliente => x
export const _venda = (x: Schemas["VendaResponse"]): Venda => x
export const _vendaResumo = (x: Schemas["VendaResumo"]): VendaResumo => x
export const _resumo = (x: Schemas["Resumo"]): DashboardResumo => x

// Requisicoes: o que a tela envia deve ser atribuivel ao que a API aceita.
export const _createProduto = (x: CreateProdutoRequest): Schemas["ProdutoCreateRequest"] => x
export const _updateProduto = (x: UpdateProdutoRequest): Schemas["ProdutoUpdateRequest"] => x
export const _createVenda = (x: CreateVendaRequest): Schemas["VendaRequest"] => x
