package dio.budgeting.application.support;

import java.util.Optional;

import dio.budgeting.domain.InitialBalance;
import dio.budgeting.domain.InitialBalanceRepository;

/**
 * Saldo inicial em memoria. Guarda apenas o ultimo valor gravado, porque o
 * dominio define que existe um unico saldo inicial por orcamento: gravar
 * duas vezes atualiza, nao acumula.
 */
public class InMemoryInitialBalanceRepository implements InitialBalanceRepository {

    private InitialBalance current;

    @Override
    public InitialBalance save(InitialBalance initialBalance) {
        this.current = initialBalance;
        return initialBalance;
    }

    @Override
    public Optional<InitialBalance> findCurrent() {
        return Optional.ofNullable(current);
    }
}