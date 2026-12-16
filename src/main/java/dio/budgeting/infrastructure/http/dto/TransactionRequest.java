package dio.budgeting.infrastructure.http.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Corpo do POST /api/transactions.
 *
 * Record separado do PersistTransactionInput de proposito: aqui vivem as
 * validacoes de formato (campo presente, texto nao vazio, valor positivo),
 * que sao responsabilidade do adaptador HTTP. As regras de negocio continuam
 * em Transaction.create(), no dominio. Separar permite que o tool calling da
 * IA na Etapa 7 chame o caso de uso sem passar por Bean Validation.
 *
 * O metodo toInput() faz a traducao de camada. O controller nao conhece
 * detalhe de montagem, apenas chama o caso de uso.
 */
public record TransactionRequest(
        @NotBlank(message = "descricao e obrigatoria")
        String description,

        @NotNull(message = "valor e obrigatorio")
        @Positive(message = "valor deve ser maior que zero")
        BigDecimal amount,

        @NotNull(message = "tipo e obrigatorio (INCOME ou EXPENSE)")
        TransactionType type,

        Category category,

        LocalDate occurredAt) {

    public PersistTransactionInput toInput() {
        return new PersistTransactionInput(description, amount, type, category, occurredAt);
    }
}