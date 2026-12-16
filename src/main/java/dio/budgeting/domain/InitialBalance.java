package dio.budgeting.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Ponto de partida do orcamento: quanto a pessoa tinha antes de comecar
 * a registrar movimentos.
 *
 * Por que nao e uma Transaction do tipo INCOME:
 *   - receita e movimento, saldo inicial e estado. Misturar os dois faz o
 *     salario aparecer na lista de gastos e infla o total de receitas quando
 *     existe um segundo pagamento no mesmo mes;
 *   - o resumo precisa distinguir as duas coisas para responder
 *     "quanto do meu salario ainda resta" com correcao.
 *
 * Regra de sinal: aqui o valor e sempre positivo. O sinal aparece so no
 * calculo do resumo, onde despesa subtrai.
 */
public final class InitialBalance {

    private final BigDecimal amount;
    private final LocalDate definedAt;

    private InitialBalance(BigDecimal amount, LocalDate definedAt) {
        this.amount = amount;
        this.definedAt = definedAt;
    }

    public static InitialBalance define(BigDecimal amount, LocalDate definedAt) {
        Objects.requireNonNull(amount, "Valor do saldo inicial e obrigatorio");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Saldo inicial nao pode ser negativo");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Saldo inicial nao pode ter mais de duas casas decimais");
        }
        return new InitialBalance(
                amount.setScale(2, RoundingMode.UNNECESSARY),
                definedAt == null ? LocalDate.now() : definedAt);
    }

    public static InitialBalance restore(BigDecimal amount, LocalDate definedAt) {
        return define(amount, definedAt);
    }

    public BigDecimal amount() {
        return amount;
    }

    public LocalDate definedAt() {
        return definedAt;
    }
}