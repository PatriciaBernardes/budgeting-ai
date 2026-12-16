package dio.budgeting.infrastructure.http;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dio.budgeting.application.CalculateBalanceSummaryUseCase;
import dio.budgeting.application.DefineInitialBalanceUseCase;
import dio.budgeting.application.output.BalanceSummaryOutput;
import dio.budgeting.domain.InitialBalance;
import dio.budgeting.infrastructure.http.dto.BalanceRequest;
import jakarta.validation.Valid;

/**
 * Adaptador HTTP do saldo. E o endpoint que responde "quanto ainda resta".
 *
 * PUT e nao POST: definir o saldo inicial e idempotente, chamar duas vezes
 * com o mesmo valor deixa o orcamento no mesmo estado. POST sugeriria criar
 * um recurso novo a cada chamada, e o dominio define saldo unico.
 */
@RestController
@RequestMapping("/api/balance")
public class BalanceController {

    private final DefineInitialBalanceUseCase defineInitialBalanceUseCase;
    private final CalculateBalanceSummaryUseCase calculateBalanceSummaryUseCase;

    public BalanceController(DefineInitialBalanceUseCase defineInitialBalanceUseCase,
                            CalculateBalanceSummaryUseCase calculateBalanceSummaryUseCase) {
        this.defineInitialBalanceUseCase = defineInitialBalanceUseCase;
        this.calculateBalanceSummaryUseCase = calculateBalanceSummaryUseCase;
    }

    @PutMapping
    public BalanceSummaryOutput define(@Valid @RequestBody BalanceRequest request) {
        InitialBalance initialBalance = defineInitialBalanceUseCase.execute(request.amount());
        return calculateBalanceSummaryUseCase.execute();
    }

    @GetMapping
    public BalanceSummaryOutput summary() {
        return calculateBalanceSummaryUseCase.execute();
    }
}