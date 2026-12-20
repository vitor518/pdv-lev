package app.plataforma.venda;

/**
 * Meio de pagamento INFORMADO pelo operador. Na Fase 0 nenhum pagamento e processado pelo sistema
 * (cartao/Pix reais chegam com os adaptadores: BACKLOG G-01..G-03); este campo e apenas um registro manual.
 */
public enum MeioPagamento { DINHEIRO, PIX, CARTAO_CREDITO, CARTAO_DEBITO, OUTRO }
