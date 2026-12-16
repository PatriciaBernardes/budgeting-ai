package dio.budgeting.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.application.support.InMemoryTransactionRepository;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionType;

class PersistTransactionUseCaseTest {

    private InMemoryTransactionRepository repository;
    private PersistTransactionUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        useCase = new PersistTransactionUseCase(repository);
    }

    @Test
    @DisplayName("grava despesa, gera id e persiste uma unica transacao")
    void gravaDespesa() {
        TransactionOutput output = useCase.execute(new PersistTransactionInput(
                "Mercado do mes",
                new BigDecimal("350.50"),
                TransactionType.EXPENSE,
                Category.ALIMENTACAO,
                LocalDate.of(2026, 12, 1)));

        assertEquals(1, repository.findAll().size());
        assertEquals("Mercado do mes", output.description());
        assertEquals(new BigDecimal("350.50"), output.amount());
        assertEquals(TransactionType.EXPENSE, output.type());
        assertEquals(Category.ALIMENTACAO, output.category());
        // O id vem do dominio, nao do banco: nunca e nulo nem vazio.
        assertEquals(36, output.id().length());
    }

    @Test
    @DisplayName("deixa a validacao do dominio recusar despesa sem categoria")
    void propagaErroDeValidacaoDoDominio() {
        assertThrows(IllegalArgumentException.class, () -> useCase.execute(
                new PersistTransactionInput("Uber", new BigDecimal("32.00"),
                        TransactionType.EXPENSE, null, LocalDate.now())));
    }

    @Test
    @DisplayName("recusa valor negativo antes de tocar no repositorio")
    void recusaValorNegativo() {
        assertThrows(IllegalArgumentException.class, () -> useCase.execute(
                new PersistTransactionInput("Erro", new BigDecimal("-10.00"),
                        TransactionType.EXPENSE, Category.OUTROS, LocalDate.now())));

        assertEquals(0, repository.findAll().size());
    }
}