package dio.budgeting.application;

/**
 * Lancada quando o assistente nao tem provedor configurado.
 *
 * E uma excecao de aplicacao, nao de dominio: nao existe regra de negocio
 * dizendo que a IA precisa estar pronta. O adaptador HTTP traduz esta excecao
 * em 503 Service Unavailable, que e o codigo correto para "recurso existe,
 * mas nao esta disponivel agora".
 *
 * Esta classe NAO tem handler. O tratamento mora em ApiExceptionHandler.
 */
public class AiNotConfiguredException extends RuntimeException {

    public AiNotConfiguredException(String message) {
        super(message);
    }
}