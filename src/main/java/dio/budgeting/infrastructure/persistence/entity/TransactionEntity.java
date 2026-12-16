package dio.budgeting.infrastructure.persistence.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Representacao da tabela "transactions".
 *
 * Por que esta classe existe e Transaction nao pode ser a entidade:
 * Transaction tem construtor privado, campos finais e nenhum setter, e o
 * Hibernate exige construtor sem argumentos e setters para instanciar e
 * preencher o objeto por reflection. Forcar o Hibernate a usar a classe de
 * dominio obrigaria a abrir a imutabilidade. Separar custa uma classe e
 * preserva as duas regras.
 *
 * Os enums vem do dominio: infrastructure depende de domain, nunca o contrario.
 */
@Entity
@Table(name = "transactions")
public class TransactionEntity {

    // Sem @GeneratedValue: o id nasce no dominio, em TransactionId.newId().
    // O banco guarda a identidade, nao a decide.
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "description", nullable = false, length = 120)
    private String description;

    // precision 15 scale 2: ate 15 digitos com 2 casas decimais.
    // scale fixo garante leitura de 350.50 e nao 350.5.
    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    // EnumType.STRING grava "EXPENSE", nao o indice 1. Com ordinal, inserir
    // um valor no meio do enum corromperia todos os registros antigos.
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private TransactionType type;

    // Sem nullable = false porque receita pode nao ter categoria,
    // regra validada no dominio em Transaction.create().
    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 30)
    private Category category;

    @Column(name = "occurred_at", nullable = false)
    private LocalDate occurredAt;

    /** Construtor vazio exigido pela especificacao JPA. */
    public TransactionEntity() {
    }

    public TransactionEntity(UUID id,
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

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public LocalDate getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDate occurredAt) {
        this.occurredAt = occurredAt;
    }
}
