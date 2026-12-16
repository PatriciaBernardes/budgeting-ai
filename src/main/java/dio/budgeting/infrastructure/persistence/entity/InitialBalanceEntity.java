package dio.budgeting.infrastructure.persistence.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tabela "initial_balance". Uma linha so, com id fixo, porque existe
 * um unico saldo inicial. Modelar como colecao seria mentir sobre o dominio.
 */
@Entity
@Table(name = "initial_balance")
public class InitialBalanceEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "defined_at", nullable = false)
    private LocalDate definedAt;

    public InitialBalanceEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getDefinedAt() {
        return definedAt;
    }

    public void setDefinedAt(LocalDate definedAt) {
        this.definedAt = definedAt;
    }
}