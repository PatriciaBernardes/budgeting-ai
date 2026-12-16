package dio.budgeting.application;

/**
 * Falha ao chamar o provedor de IA: chave recusada, sem credito, limite
 * atingido ou indisponibilidade.
 *
 * Separada de AiNotConfiguredException: "nao configurado" e estado permanente
 * ate alguem agir; "falha do provedor" pode ser temporario e merece 502.
 */
public class AiProviderException extends RuntimeException {

    public AiProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}