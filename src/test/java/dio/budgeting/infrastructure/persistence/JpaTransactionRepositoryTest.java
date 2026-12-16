package dio.budgeting.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionType;
import dio.budgeting.infrastructure.persistence.repository.JpaTransactionRepository;

/**
 * @DataJpaTest sobe apenas a fatia de JPA: banco em memoria, entidades e
 * repositorios. Nao sobe Tomcat nem os beans de IA, entao roda em segundos.
 *
 * @Import traz o adapter, que o @DataJpaTest nao detecta sozinho porque ele
 * varre apenas interfaces de repositorio Spring Data.
 */
@DataJpaTest
@Import(JpaTransactionRepository.class)
class JpaTransactionRepositoryTest {

@Autowired
private JpaTransactionRepository repository;

@Test
@DisplayName("salva despesa e le de volta preservando todos os campos")
void salvaELeDespesa() {
        Transaction despesa = Transaction.register(
                "Mercado do mes",
                new BigDecimal("350.50"),
                TransactionType.EXPENSE,
                Category.ALIMENTACAO,
                LocalDate.of(2026, 12, 1));

        repository.save(despesa);

        Transaction encontrada = repository.findById(despesa.id()).orElseThrow();

        assertEquals(despesa.id(), encontrada.id());
        assertEquals("Mercado do mes", encontrada.description());
        assertEquals(new BigDecimal("350.50"), encontrada.amount());
        assertEquals(TransactionType.EXPENSE, encontrada.type());
        assertEquals(Category.ALIMENTACAO, encontrada.category());
        assertEquals(LocalDate.of(2026, 12, 1), encontrada.occurredAt());
}

@Test
@DisplayName("filtra por categoria e por periodo")
void filtraPorCategoriaEPeriodo() {
        repository.save(Transaction.register("Salario", new BigDecimal("10000.00"),
                TransactionType.INCOME, Category.SALARIO, LocalDate.of(2026, 12, 5)));
        repository.save(Transaction.register("Uber", new BigDecimal("32.00"),
                TransactionType.EXPENSE, Category.TRANSPORTE, LocalDate.of(2026, 12, 6)));

        List<Transaction> transporte = repository.findByCategory(Category.TRANSPORTE);
        assertEquals(1, transporte.size());

        List<Transaction> dezembro = repository.findByPeriod(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertEquals(2, dezembro.size());

        assertTrue(repository.findAll().stream().anyMatch(Transaction::isExpense));
        }
}
