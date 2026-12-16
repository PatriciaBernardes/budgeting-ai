package dio.budgeting.application.support;

import org.springframework.context.annotation.Profile;

import dio.budgeting.application.port.FinancialAssistant;
import reactor.core.publisher.Flux;

/**
 * Assistente falso para teste.
 *
 * Devolve texto fixo e permite ligar e desligar a disponibilidade, para
 * exercitar os dois caminhos do caso de uso sem rede e sem chave.
 *
 * O porto tem tres metodos, entao o fake precisa dos tres. stream devolve
 * a mesma resposta em um unico chunk: para testar o contrato do caso de uso,
 * a granularidade dos pedacos nao importa.
 */

@Profile("demo")
public class FakeFinancialAssistant implements FinancialAssistant {

    private final boolean available;
    private final String answer;
    private int calls;

    public FakeFinancialAssistant(boolean available, String answer) {
        this.available = available;
        this.answer = answer;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public String ask(String question) {
        calls++;
        return answer;
    }

    @Override
    public Flux<String> stream(String question) {
        calls++;
        return Flux.just(answer);
    }

    public int callCount() {
        return calls;
    }
}