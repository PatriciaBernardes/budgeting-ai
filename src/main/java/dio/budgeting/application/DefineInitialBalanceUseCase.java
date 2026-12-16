package dio.budgeting.application;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import dio.budgeting.domain.InitialBalance;
import dio.budgeting.domain.InitialBalanceRepository;

/**
 * Define o ponto de partida do orcamento. E o "lancar o salario" do desafio.
 *
 * Chamar duas vezes atualiza o mesmo saldo, nao cria um segundo. E o
 * comportamento correto: o orcamento tem um ponto de partida so.
 */
@Service
public class DefineInitialBalanceUseCase {

    private final InitialBalanceRepository initialBalanceRepository;

    public DefineInitialBalanceUseCase(InitialBalanceRepository initialBalanceRepository) {
        this.initialBalanceRepository = initialBalanceRepository;
    }

    public InitialBalance execute(BigDecimal amount) {
        InitialBalance initialBalance = InitialBalance.define(amount, null);
        return initialBalanceRepository.save(initialBalance);
    }
}