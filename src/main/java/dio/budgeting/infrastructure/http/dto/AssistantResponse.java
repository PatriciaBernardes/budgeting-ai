package dio.budgeting.infrastructure.http.dto;

/**
 * Resposta do assistente.
 *
 * providerConfigured deixa o front distinguir "a IA respondeu" de
 * "a IA nao esta configurada" sem inspecionar o texto da resposta.
 */
public record AssistantResponse(String answer, boolean providerConfigured) {
}