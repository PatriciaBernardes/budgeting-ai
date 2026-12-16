package dio.budgeting.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Uma transacao financeira. E o coracao do projeto.
 *
 * Decisoes de modelagem, cada uma com motivo:
 *
 * 1. Classe final e imutavel, nao record. Imutabilidade evita que um
 *    adapter HTTP ou um tool de IA altere um valor ja validado. Se um dado
 *    precisa mudar, cria-se outra transacao. Classe porque no record o
 *    construtor canonico e publico, e aqui o construtor e privado: toda
 *    instancia nasce por register() ou restore(), garantindo validacao.
 *
 * 2. Valor sempre positivo. O sinal vem do TransactionType, nunca de um
 *    BigDecimal negativo. Isso elimina a classe de bug em que uma despesa
 *    entra como "-50" uma vez e "50" em outro lugar e o saldo dobra.
 *
 * 3. Valor em BigDecimal com duas casas. double nao representa centavos com
 *    exatidao e em dinheiro o erro aparece no relatorio.
 *
 * 4. Despesa exige categoria; receita pode nao ter. Um salario nao precisa
 *    de classificacao de gasto, mas "uber 32 reais" sem categoria estraga
 *    qualquer agrupamento futuro.
 */
public final class Transaction {

    private static final int MAX_DESCRIPTION_LENGTH = 120;

    private final TransactionId id;
    private final String description;
    private final BigDecimal amount;
    private final TransactionType type;
    private final Category category;
    private final LocalDate occurredAt;

    // Construtor privado: a unica porta de entrada e a fabrica abaixo.
    private Transaction(TransactionId id,
                        String description,
                        BigDecimal amount,
                        TransactionType type,
                        Category category,
                        LocalDate occurredAt) {
        this.id = id;
        this.description = description;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.occurredAt = occurredAt;
    }

    /**
     * Cria uma transacao nova, gerando o identificador.
     * Usado pelos casos de uso quando o usuario informa um gasto ou receita.
     */
    public static Transaction register(String description,
                                       BigDecimal amount,
                                       TransactionType type,
                                       Category category,
                                       LocalDate occurredAt) {
        return create(TransactionId.newId(), description, amount, type, category, occurredAt);
    }

    /**
     * Reconstroi uma transacao que ja existia, preservando o identificador.
     * Usado pelo adapter de persistencia ao ler do banco. A validacao roda
     * de novo de proposito: dado corrompido no banco deve falhar alto.
     */
    public static Transaction restore(TransactionId id,
                                      String description,
                                      BigDecimal amount,
                                      TransactionType type,
                                      Category category,
                                      LocalDate occurredAt) {
        Objects.requireNonNull(id, "Identificador e obrigatorio");
        return create(id, description, amount, type, category, occurredAt);
    }

    // Toda a validacao em um lugar so. Se a regra mudar, muda aqui e nenhum
    // outro ponto do projeto precisa saber.
    private static Transaction create(TransactionId id,
                                      String description,
                                      BigDecimal amount,
                                      TransactionType type,
                                      Category category,
                                      LocalDate occurredAt) {

        Objects.requireNonNull(type, "Tipo da transacao e obrigatorio");

        String cleanDescription = description == null ? "" : description.trim();
        if (cleanDescription.isEmpty()) {
            throw new IllegalArgumentException("Descricao e obrigatoria");
        }
        if (cleanDescription.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Descricao deve ter no maximo " + MAX_DESCRIPTION_LENGTH + " caracteres");
        }

        Objects.requireNonNull(amount, "Valor e obrigatorio");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Valor deve ser maior que zero");
        }
        // stripTrailingZeros evita rejeitar 10.500 por causa de zeros a direita.
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Valor nao pode ter mais de duas casas decimais");
        }
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.UNNECESSARY);

        if (type == TransactionType.EXPENSE && category == null) {
            throw new IllegalArgumentException("Despesa exige categoria");
        }

        LocalDate effectiveDate = occurredAt == null ? LocalDate.now() : occurredAt;

        return new Transaction(id, cleanDescription, normalizedAmount, type, category, effectiveDate);
    }

    /**
     * Valor com sinal, para calculo de saldo.
     * Receita soma, despesa subtrai. O sinal e derivado, nunca armazenado.
     */
    public BigDecimal signedAmount() {
        return type == TransactionType.EXPENSE ? amount.negate() : amount;
    }

    public boolean isExpense() {
        return type == TransactionType.EXPENSE;
    }

    // Apenas getters. Nenhum setter: objeto imutavel nao tem estado mutavel
    // para um adapter alterar por acidente.
    public TransactionId id() {
        return id;
    }

    public String description() {
        return description;
    }

    public BigDecimal amount() {
        return amount;
    }

    public TransactionType type() {
        return type;
    }

    public Category category() {
        return category;
    }

    public LocalDate occurredAt() {
        return occurredAt;
    }

    // equals e hashCode por id: duas transacoes sao a mesma se tem o mesmo
    // identificador, mesmo que os outros campos sejam iguais.
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Transaction transaction)) {
            return false;
        }
        return id.equals(transaction.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Transaction[id=" + id
                + ", description=" + description
                + ", amount=" + amount
                + ", type=" + type
                + ", category=" + category
                + ", occurredAt=" + occurredAt + "]";
    }
}