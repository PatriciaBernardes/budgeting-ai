package dio.budgeting.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import dio.budgeting.application.output.BalanceSummaryOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.InitialBalanceRepository;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;

/**
 * Calcula o resumo do orcamento: saldo inicial, receitas, despesas, saldo
 * atual e gasto por categoria.
 *
 * Regra central do desafio:
 *     saldo atual = saldo inicial + receitas - despesas
 *
 * O calculo fica aqui, em Java, e nao como SUM no banco. Motivo: a regra do
 * sinal e de negocio (vem de Transaction.signedAmount) e precisa ser testada
 * sem banco. Se virasse SQL, a mesma regra existiria em dois lugares e uma
 * das duas versoes envelheceria errado.
 */
@Service
public class CalculateBalanceSummaryUseCase {

    private final TransactionRepository transactionRepository;
    private final InitialBalanceRepository initialBalanceRepository;

    public CalculateBalanceSummaryUseCase(TransactionRepository transactionRepository,
                                        InitialBalanceRepository initialBalanceRepository) {
        this.transactionRepository = transactionRepository;
        this.initialBalanceRepository = initialBalanceRepository;
    }

    public BalanceSummaryOutput execute() {
        BigDecimal initialBalance = initialBalanceRepository.findCurrent()
                .map(balance -> balance.amount())
                // Sem saldo definido, o orcamento parte de zero em vez de
                // estourar erro. O usuario pode registrar gastos antes de
                // informar quanto tem.
                .orElse(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        List<Transaction> transactions = transactionRepository.findAll();

        BigDecimal totalIncome = sumBySign(transactions, false);
        BigDecimal totalExpense = sumBySign(transactions, true);

        BigDecimal currentBalance = initialBalance.add(totalIncome).subtract(totalExpense);

        return new BalanceSummaryOutput(
                initialBalance,
                totalIncome,
                totalExpense,
                currentBalance.setScale(2, RoundingMode.HALF_UP),
                expensesByCategory(transactions));
    }

    // Somatorio de um dos lados do orcamento. signedAmount nao serve aqui
    // porque ele devolve o valor com o sinal ja aplicado; para relatorio
    // precisamos de receita e despesa em positivo, cada uma no seu campo.
    private BigDecimal sumBySign(List<Transaction> transactions, boolean expense) {
        return transactions.stream()
                .filter(transaction -> transaction.isExpense() == expense)
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), BigDecimal::add);
    }

    private Map<Category, BigDecimal> expensesByCategory(List<Transaction> transactions) {
        // TreeMap para a ordem alfabetica das categorias ser estavel no JSON
        // e no grafico. Map comum pode variar entre execucoes.
        Map<Category, BigDecimal> result = new TreeMap<>();

        transactions.stream()
                .filter(Transaction::isExpense)
                .filter(transaction -> transaction.category() != null)
                .forEach(transaction -> result.merge(
                        transaction.category(),
                        transaction.amount(),
                        BigDecimal::add));

        return result;
    }
}