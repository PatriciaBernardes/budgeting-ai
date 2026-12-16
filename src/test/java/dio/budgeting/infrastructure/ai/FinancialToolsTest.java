package dio.budgeting.infrastructure.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dio.budgeting.application.CalculateBalanceSummaryUseCase;
import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.support.InMemoryInitialBalanceRepository;
import dio.budgeting.application.support.InMemoryTransactionRepository;
import dio.budgeting.domain.InitialBalance;

/**
 * Testa as tools isoladamente, sem modelo e sem rede.
 *
 * Se a tool grava, o tool calling vai funcionar: o modelo so decide qual
 * chamar. Testar essa fronteira e mais valioso e muito mais barato do que
 * testar a conversa inteira.
 */
class FinancialToolsTest {

    private InMemoryTransactionRepository transactionRepository;
    private FinancialTools tools;

    @BeforeEach
    void setUp() {
        transactionRepository = new InMemoryTransactionRepository();
        InMemoryInitialBalanceRepository initialBalanceRepository = new InMemoryInitialBalanceRepository();

        tools = new FinancialTools(
                new PersistTransactionUseCase(transactionRepository),
                new ListTransactionsByCategoryUseCase(transactionRepository),
                new CalculateBalanceSummaryUseCase(transactionRepository, initialBalanceRepository));

        initialBalanceRepository.save(InitialBalance.define(
                new java.math.BigDecimal("10000.00"), LocalDate.of(2026, 12, 1)));
    }

    @Test
    @DisplayName("registra despesa com valor em formato brasileiro")
    void registraDespesaComVirgula() {
        String result = tools.registrarTransacao(
                "Mercado do mes", "350,50", "EXPENSE", "ALIMENTACAO", "2026-12-01");

        assertTrue(result.contains("Transacao registrada"));
        assertTrue(result.contains("R$ 350,50"));
        assertEquals(1, transactionRepository.findAll().size());
    }

    @Test
    @DisplayName("aceita valor com simbolo e separador de milhar")
    void aceitaValorFormatado() {
        tools.registrarTransacao("Aluguel", "R$ 1.234,56", "EXPENSE", "MORADIA", "2026-12-05");
        assertTrue(transactionRepository.findAll().get(0).amount().toPlainString().equals("1234.56"));
    }

    @Test
    @DisplayName("devolve erro em texto quando falta categoria, sem lancar excecao")
    void devolveErroDeDominioComoTexto() {
        String result = tools.registrarTransacao("Uber", "32,00", "EXPENSE", null, "2026-12-06");

        assertTrue(result.contains("Nao foi possivel registrar"));
        assertEquals(0, transactionRepository.findAll().size());
    }

    @Test
    @DisplayName("consulta saldo com valores formatados em real")
    void consultaSaldoFormatado() {
        tools.registrarTransacao("Mercado", "350,50", "EXPENSE", "ALIMENTACAO", "2026-12-01");
        tools.registrarTransacao("Freelance", "500,00", "INCOME", null, "2026-12-04");

        String result = tools.consultarSaldo();

        assertTrue(result.contains("Saldo inicial: R$ 10.000,00"));
        assertTrue(result.contains("Total de despesas: R$ 350,50"));
        assertTrue(result.contains("Saldo atual: R$ 10.149,50"));
        assertTrue(result.contains("alimentacao"));
    }

    @Test
    @DisplayName("lista vazio quando nao ha transacoes")
    void listaVazio() {
        assertEquals("Nenhuma transacao registrada ainda.", tools.listarTransacoes(null));
    }
}