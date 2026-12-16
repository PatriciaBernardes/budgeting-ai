package dio.budgeting.domain;

import java.util.Optional;

/**
 * Contrato de persistencia do saldo inicial.
 *
 * Existe um unico saldo inicial por orcamento, entao nao ha findById nem
 * findAll: o conceito de "atual" e o proprio dominio. Se um dia o projeto
 * suportar varios orcamentos por usuario, este contrato ganha um
 * BudgetId e o resto do codigo continua igual.
 */
public interface InitialBalanceRepository {

    InitialBalance save(InitialBalance initialBalance);

    Optional<InitialBalance> findCurrent();
}