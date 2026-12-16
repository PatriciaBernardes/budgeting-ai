package dio.budgeting.application.output;

import java.math.BigDecimal;
import java.time.LocalDate;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionType;

/**
 * Saida de qualquer caso de uso que devolva UMA transacao.
 *
 * Existe para que application nao exponha a entidade de dominio para fora.
 * Na Etapa 5 este record vira o corpo do JSON, e na Etapa 7 o texto que o
 * modelo de IA le. Um unico formato para os dois.
 */
public record TransactionOutput(
        String id,
        String description,
        BigDecimal amount,
        TransactionType type,
        Category category,
        LocalDate occurredAt) {

    public static TransactionOutput from(Transaction transaction) {
        return new TransactionOutput(
                transaction.id().toString(),
                transaction.description(),
                transaction.amount(),
                transaction.type(),
                transaction.category(),
                transaction.occurredAt());
    }
}