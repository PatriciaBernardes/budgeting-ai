package dio.budgeting.application.input;

import java.math.BigDecimal;
import java.time.LocalDate;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;

/**
 * Entrada do caso de uso de gravar transacao.
 *
 * record e nao classe: e dado de transporte, nao tem identidade nem ciclo
 * de vida. Repare que nao ha validacao aqui. A validacao de negocio mora em
 * Transaction.create(), para valer em qualquer caminho de entrada, seja REST,
 * seja tool calling da IA na Etapa 7.
 */
public record PersistTransactionInput(
        String description,
        BigDecimal amount,
        TransactionType type,
        Category category,
        LocalDate occurredAt) {
}