package dio.budgeting.infrastructure.http.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Corpo do POST /api/assistant.
 *
 * maxLength nao existe como anotacao padrao. Para limitar o tamanho, use
 * @Size(max = 500) do jakarta.validation.constraints. O limite importa:
 * pergunta gigante custa token e nao melhora a resposta.
 */
public record AssistantRequest(
        @NotBlank(message = "pergunta e obrigatoria")
        String question) {
}