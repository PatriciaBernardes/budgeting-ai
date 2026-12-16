package dio.budgeting.application.output;

import java.math.BigDecimal;
import java.util.Map;

import dio.budgeting.domain.Category;

/**
 * Resumo do orcamento. E a resposta para "quanto ainda resta".
 *
 * Campos separados de proposito: totalIncome e totalExpense existem para o
 * usuario entender de onde veio o saldo, e nao apenas ver um numero final.
 * expensesByCategory alimenta o grafico do dashboard na Etapa 11.
 */
public record BalanceSummaryOutput(
        BigDecimal initialBalance,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal currentBalance,
        Map<Category, BigDecimal> expensesByCategory) {
}