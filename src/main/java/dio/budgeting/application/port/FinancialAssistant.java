package dio.budgeting.application.port;

import reactor.core.publisher.Flux;

/**
 * Porto do assistente financeiro.
 *
 * Dois metodos porque os dois casos de uso sao reais: o sincrono responde
 * um POST comum, o streaming alimenta SSE. O adaptador Spring AI implementa
 * ambos; trocar de provedor nao muda esta interface.
 */
public interface FinancialAssistant {

    String ask(String question);

    /**
     * Devolve a resposta em pedacos, conforme o modelo gera.
     *
     * Flux e o tipo reativo do Reactor, que o Spring AI ja usa por baixo.
     * A interface expoe Flux e nao Stream porque precisamos de cancelamento:
     * se o cliente fecha a conexao, o Flux e cancelado e a chamada ao
     * provedor para de consumir tokens.
     */
    Flux<String> stream(String question);

    boolean isAvailable();
}