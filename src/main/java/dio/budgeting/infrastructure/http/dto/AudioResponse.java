package dio.budgeting.infrastructure.http.dto;

/**
 * Resposta do endpoint de audio.
 *
 * transcription e a prova de como a IA ouviu. Quando a despesa sai errada,
 * a causa quase sempre esta aqui, nao no registro.
 */
public record AudioResponse(
        String transcription,
        String answer,
        boolean providerConfigured) {
}