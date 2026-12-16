package dio.budgeting.application.output;

/**
 * Resultado do caso de uso de audio.
 *
 * A transcricao aparece junto da resposta porque e ela que explica por que
 * a IA entendeu o que entendeu. Sem isso, um erro de reconhecimento vira
 * um erro silencioso do assistente.
 */
public record AudioAnswerOutput(
        String transcription,
        String answer,
        boolean providerConfigured) {
}