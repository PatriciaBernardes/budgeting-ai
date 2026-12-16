package dio.budgeting.infrastructure.persistence.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import dio.budgeting.domain.Category;
import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;

/**
 * Interface tecnica do Spring Data. O Spring gera a implementacao em tempo
 * de execucao a partir dos nomes dos metodos (query methods).
 *
 * Nao e o contrato do dominio: esse e TransactionRepository, em domain.
 * Esta aqui e detalhe de JPA, por isso mora em infrastructure.
 */
public interface TransactionEntityRepository extends JpaRepository<TransactionEntity, UUID> {

    List<TransactionEntity> findByCategory(Category category);

    List<TransactionEntity> findByOccurredAtBetween(LocalDate startInclusive, LocalDate endInclusive);
}
