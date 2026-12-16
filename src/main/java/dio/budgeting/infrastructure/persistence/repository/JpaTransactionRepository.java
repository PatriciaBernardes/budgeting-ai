package dio.budgeting.infrastructure.persistence.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionId;
import dio.budgeting.domain.TransactionRepository;
import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;

/**
 * Adapter: liga o contrato do dominio (TransactionRepository) a tecnologia
 * de persistencia (Spring Data + JPA).
 *
 * Implementa uma interface de domain. Essa e a inversao de dependencia
 * funcionando: infrastructure conhece domain, e domain nao sabe que
 * infrastructure existe. Trocar H2 por MySQL amanha nao toca em regra.
 */
@Repository
public class JpaTransactionRepository implements TransactionRepository {

    private final TransactionEntityRepository entityRepository;

    public JpaTransactionRepository(TransactionEntityRepository entityRepository) {
        this.entityRepository = entityRepository;
    }

    @Override
    public Transaction save(Transaction transaction) {
        // findById antes de salvar trata insercao e atualizacao no mesmo
        // caminho, sem depender do comportamento de merge do Hibernate.
        TransactionEntity entity = entityRepository
                .findById(transaction.id().value())
                .orElseGet(TransactionEntity::new);

        entity.setId(transaction.id().value());
        entity.setDescription(transaction.description());
        entity.setAmount(transaction.amount());
        entity.setType(transaction.type());
        entity.setCategory(transaction.category());
        entity.setOccurredAt(transaction.occurredAt());

        // O retorno vem do banco, nao do objeto enviado: devolvemos o que
        // foi realmente persistido.
        return toDomain(entityRepository.save(entity));
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        return entityRepository.findById(id.value()).map(this::toDomain);
    }

    @Override
    public List<Transaction> findAll() {
        return entityRepository.findAll().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Transaction> findByCategory(Category category) {
        return entityRepository.findByCategory(category).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Transaction> findByPeriod(LocalDate startInclusive, LocalDate endInclusive) {
        return entityRepository.findByOccurredAtBetween(startInclusive, endInclusive).stream()
                .map(this::toDomain)
                .toList();
    }

    /**
     * Entidade de tabela para objeto de dominio.
     *
     * Usa restore e nao register: o id ja existe e nao pode ser regenerado.
     * restore valida de novo de proposito, para que dado corrompido no banco
     * falhe na leitura e nao silenciosamente num relatorio dias depois.
     */
    private Transaction toDomain(TransactionEntity entity) {
        return Transaction.restore(
                new TransactionId(entity.getId()),
                entity.getDescription(),
                entity.getAmount(),
                entity.getType(),
                entity.getCategory(),
                entity.getOccurredAt());
    }
}
