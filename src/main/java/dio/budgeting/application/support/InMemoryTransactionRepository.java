package dio.budgeting.application.support;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionId;
import dio.budgeting.domain.TransactionRepository;

/**
 * Implementacao em memoria do contrato de dominio, usada apenas em teste.
 *
 * Existe porque TransactionRepository e uma interface do dominio. Um
 * LinkedHashMap resolve, sem Mockito e sem banco. E a prova pratica de que
 * a camada de aplicacao nao depende de JPA.
 *
 * LinkedHashMap e nao HashMap: preserva a ordem de insercao, entao
 * findAll() devolve na mesma ordem em que as transacoes foram gravadas,
 * o que torna as assercoes de lista previsiveis.
 */
public class InMemoryTransactionRepository implements TransactionRepository {

    private final Map<TransactionId, Transaction> storage = new LinkedHashMap<>();

    @Override
    public Transaction save(Transaction transaction) {
        storage.put(transaction.id(), transaction);
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Transaction> findByCategory(Category category) {
        return storage.values().stream()
                .filter(transaction -> transaction.category() == category)
                .toList();
    }

    @Override
    public List<Transaction> findByPeriod(LocalDate startInclusive, LocalDate endInclusive) {
        return storage.values().stream()
                .filter(transaction -> !transaction.occurredAt().isBefore(startInclusive)
                        && !transaction.occurredAt().isAfter(endInclusive))
                .toList();
    }
}