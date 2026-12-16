package dio.budgeting.infrastructure.persistence.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import dio.budgeting.domain.InitialBalance;
import dio.budgeting.domain.InitialBalanceRepository;
import dio.budgeting.infrastructure.persistence.entity.InitialBalanceEntity;

/**
 * Adapter do saldo inicial.
 *
 * O id e fixo de proposito: existe um unico saldo, entao gravar duas vezes
 * atualiza a mesma linha em vez de acumular registros orfaos.
 */
@Repository
public class JpaInitialBalanceRepository implements InitialBalanceRepository {

    // UUID arbitrario e estavel: identifica "a" linha do saldo inicial.
    private static final UUID SINGLETON_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final InitialBalanceEntityRepository entityRepository;

    public JpaInitialBalanceRepository(InitialBalanceEntityRepository entityRepository) {
        this.entityRepository = entityRepository;
    }

    @Override
    public InitialBalance save(InitialBalance initialBalance) {
        InitialBalanceEntity entity = entityRepository
                .findById(SINGLETON_ID)
                .orElseGet(InitialBalanceEntity::new);

        entity.setId(SINGLETON_ID);
        entity.setAmount(initialBalance.amount());
        entity.setDefinedAt(initialBalance.definedAt());

        return toDomain(entityRepository.save(entity));
    }

    @Override
    public Optional<InitialBalance> findCurrent() {
        return entityRepository.findById(SINGLETON_ID).map(this::toDomain);
    }

    private InitialBalance toDomain(InitialBalanceEntity entity) {
        return InitialBalance.restore(entity.getAmount(), entity.getDefinedAt());
    }
}