package dio.budgeting.application.input;

import java.math.BigDecimal;
import java.time.LocalDate;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;

public record PersistTransactionInput( //permitir que o usuário possa persistir uma transação
        String description,
        BigDecimal amount,
        TransactionType type,
        Category category,
        LocalDate occurredAt) {
}