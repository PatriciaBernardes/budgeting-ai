package dio.budgeting.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testes das invariantes de Transaction.
 * Nao tem @SpringBootTest: dominio puro nao precisa de contexto, e isso
 * e a prova de que a separacao de camadas funciona.
 */
class TransactionTest {

    @Test
    @DisplayName("cria despesa com categoria e calcula valor assinado negativo")
    void criaDespesa() {
        Transaction despesa = Transaction.register(
                "Mercado do mes",
                new BigDecimal("350.50"),
                TransactionType.EXPENSE,
                Category.ALIMENTACAO,
                LocalDate.of(2026, 12, 1));

        assertEquals(new BigDecimal("350.50"), despesa.amount());
        assertEquals(new BigDecimal("-350.50"), despesa.signedAmount());
        assertTrue(despesa.isExpense());
    }

    @Test
    @DisplayName("rejeita valor zero ou negativo")
    void rejeitaValorInvalido() {
        assertThrows(IllegalArgumentException.class, () -> Transaction.register(
                "Erro", BigDecimal.ZERO, TransactionType.EXPENSE, Category.OUTROS, LocalDate.now()));

        assertThrows(IllegalArgumentException.class, () -> Transaction.register(
                "Erro", new BigDecimal("-10"), TransactionType.EXPENSE, Category.OUTROS, LocalDate.now()));
    }

    @Test
    @DisplayName("rejeita despesa sem categoria")
    void rejeitaDespesaSemCategoria() {
        assertThrows(IllegalArgumentException.class, () -> Transaction.register(
                "Uber", new BigDecimal("32.00"), TransactionType.EXPENSE, null, LocalDate.now()));
    }

    @Test
    @DisplayName("aceita receita sem categoria e usa a data de hoje quando omitida")
    void aceitaReceitaSemCategoria() {
        Transaction receita = Transaction.register(
                "Salario de dezembro",
                new BigDecimal("10000.00"),
                TransactionType.INCOME,
                null,
                null);

        assertNull(receita.category());
        assertEquals(new BigDecimal("10000.00"), receita.signedAmount());
        assertEquals(LocalDate.now(), receita.occurredAt());
    }

    @Test
    @DisplayName("rejeita descricao vazia")
    void rejeitaDescricaoVazia() {
        assertThrows(IllegalArgumentException.class, () -> Transaction.register(
                "   ", new BigDecimal("10.00"), TransactionType.EXPENSE, Category.OUTROS, LocalDate.now()));
    }
}