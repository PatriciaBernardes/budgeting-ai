package dio.budgeting.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dio.budgeting.application.output.BalanceSummaryOutput;
import dio.budgeting.application.support.InMemoryInitialBalanceRepository;
import dio.budgeting.application.support.InMemoryTransactionRepository;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.InitialBalance;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionType;

/**
 * Cenario central do desafio: salario de 10.000, gastos ao longo do mes e a
 * pergunta "quanto ainda resta".
 *
 * Repare que este teste nao tem @SpringBootTest, nao usa banco e nao sabe
 * que JPA existe. Ainda assim exercita o calculo real que a API vai usar.
 */
class CalculateBalanceSummaryUseCaseTest {

    private InMemoryTransactionRepository transactionRepository;
    private InMemoryInitialBalanceRepository initialBalanceRepository;
    private CalculateBalanceSummaryUseCase useCase;

    @BeforeEach
    void setUp() {
        transactionRepository = new InMemoryTransactionRepository();
        initialBalanceRepository = new InMemoryInitialBalanceRepository();
        useCase = new CalculateBalanceSummaryUseCase(
                transactionRepository, initialBalanceRepository);
    }

    @Test
    @DisplayName("calcula saldo restante do salario apos despesas e receitas")
    void calculaSaldoRestante() {
        initialBalanceRepository.save(InitialBalance.define(new BigDecimal("10000.00"), null));

        transactionRepository.save(Transaction.register("Mercado", new BigDecimal("350.50"),
                TransactionType.EXPENSE, Category.ALIMENTACAO, LocalDate.of(2026, 12, 2)));
        transactionRepository.save(Transaction.register("Uber", new BigDecimal("32.00"),
                TransactionType.EXPENSE, Category.TRANSPORTE, LocalDate.of(2026, 12, 3)));
        transactionRepository.save(Transaction.register("Freelance", new BigDecimal("500.00"),
                TransactionType.INCOME, null, LocalDate.of(2026, 12, 4)));

        BalanceSummaryOutput resumo = useCase.execute();

        assertEquals(new BigDecimal("10000.00"), resumo.initialBalance());
        assertEquals(new BigDecimal("500.00"), resumo.totalIncome());
        assertEquals(new BigDecimal("382.50"), resumo.totalExpense());
        // 10000 + 500 - 382,50 = 10117,50
        assertEquals(new BigDecimal("10117.50"), resumo.currentBalance());
        assertEquals(new BigDecimal("350.50"), resumo.expensesByCategory().get(Category.ALIMENTACAO));
        assertEquals(new BigDecimal("32.00"), resumo.expensesByCategory().get(Category.TRANSPORTE));
    }

    @Test
    @DisplayName("sem saldo definido, parte de zero em vez de falhar")
    void semSaldoInicialParteDeZero() {
        transactionRepository.save(Transaction.register("Cafe", new BigDecimal("8.00"),
                TransactionType.EXPENSE, Category.ALIMENTACAO, LocalDate.of(2026, 12, 2)));

        BalanceSummaryOutput resumo = useCase.execute();

        assertEquals(0, new BigDecimal("0.00").compareTo(resumo.initialBalance()));
        assertEquals(new BigDecimal("-8.00"), resumo.currentBalance());
    }
}