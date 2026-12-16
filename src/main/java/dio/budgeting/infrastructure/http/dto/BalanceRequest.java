package dio.budgeting.infrastructure.http.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Corpo do PUT /api/balance. Valor do saldo inicial.
 *
 * PositiveOrZero e nao Positive: saldo inicial zero e valido, significa
 * comecar o orcamento sem dinheiro. Negativo nao e valido e o dominio
 * tambem recusa, em InitialBalance.define.
 */
public record BalanceRequest(
        @NotNull(message = "valor do saldo inicial e obrigatorio")
        @PositiveOrZero(message = "saldo inicial nao pode ser negativo")
        BigDecimal amount) {
}