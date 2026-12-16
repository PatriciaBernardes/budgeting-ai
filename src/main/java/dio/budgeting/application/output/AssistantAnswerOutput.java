package dio.budgeting.application.output;

/**
 * Resposta do assistente.
 *
 * O campo providerConfigured deixa explicito para o cliente se a resposta
 * veio de um modelo real ou se a IA esta desligada. Sem isso, um texto
 * generico pode ser confundido com resposta gerada.
 */
public record AssistantAnswerOutput(String answer, boolean providerConfigured) {
}