package dio.budgeting.infrastructure.http.handler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import dio.budgeting.application.AiNotConfiguredException;
import dio.budgeting.application.AiProviderException;

/**
 * Traduz excecao em resposta HTTP.
 *
 * Regra deste arquivo: cada tipo de excecao tem no maximo UM handler.
 * Dois @ExceptionHandler para o mesmo tipo derrubam o contexto na subida,
 * com Ambiguous @ExceptionHandler method mapped for [...]. Foi o que
 * aconteceu quando IllegalArgumentException foi tratado duas vezes.
 *
 * Tambem nao existe handler para Exception e Throwable ao mesmo tempo:
 * Exception ja cobre tudo que interessa, e Throwable capturaria erros de
 * maquina virtual que nao devem virar 500 silencioso.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Regra de dominio violada: valor negativo, categoria nula, data futura.
     * O dominio lanca IllegalArgumentException, e isso e erro do cliente,
     * nao do servidor. Sem este handler, viraria 500.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> regraDeDominio(IllegalArgumentException e) {
        return corpo(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    /**
     * Corpo invalido ou ausente: JSON malformado, campo obrigatorio faltando.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        erro -> erro.getDefaultMessage() == null
                                ? "invalido"
                                : erro.getDefaultMessage(),
                        (a, b) -> a,
                        LinkedHashMap::new));

        return corpo(HttpStatus.BAD_REQUEST,
                "Um ou mais campos estao invalidos.", campos);
    }

    /**
     * JSON ilegivel: sintaxe quebrada ou tipo incompativel com o record.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> corpoIlegivel(HttpMessageNotReadableException e) {
        return corpo(HttpStatus.BAD_REQUEST,
                "Corpo da requisicao invalido ou malformado.", null);
    }

    /**
     * Audio acima do limite do multipart.
     * 413 e o status correto: o conteudo e valido, so grande demais.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> arquivoGrande(MaxUploadSizeExceededException e) {
        return corpo(HttpStatus.PAYLOAD_TOO_LARGE,
                "Arquivo maior que o limite permitido (10 MB).", null);
    }

    /**
     * Chave ausente ou invalida: a IA nao esta configurada.
     * 400 e nao 500 porque depende de configuracao de ambiente, e a
     * mensagem precisa dizer isso a quem opera a aplicacao.
     */
    @ExceptionHandler(AiNotConfiguredException.class)
    public ResponseEntity<Map<String, Object>> iaNaoConfigurada(AiNotConfiguredException e) {
        return corpo(HttpStatus.BAD_REQUEST,
                "Assistente de IA nao configurado. Defina GEMINI_API_KEY.", null);
    }

    /**
     * Falha ao chamar o provedor: quota, timeout, resposta invalida.
     * 502 Bad Gateway: o erro esta no servico externo, nao nesta API.
     */
    @ExceptionHandler(AiProviderException.class)
    public ResponseEntity<Map<String, Object>> provedorFora(AiProviderException e) {
        return corpo(HttpStatus.BAD_GATEWAY,
                "Falha ao consultar o provedor de IA. Tente novamente.", null);
    }

    /**
     * Rede de seguranca. Ultimo handler da cadeia, e o unico que loga
     * a excecao completa: qualquer coisa que chegue aqui e bug, nao uso
     * incorreto da API.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception e) {
        return corpo(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro inesperado ao processar a requisicao.", null);
    }

    private ResponseEntity<Map<String, Object>> corpo(HttpStatus status,
                                                    String mensagem,
                                                    Map<String, String> campos) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", mensagem);
        if (campos != null && !campos.isEmpty()) {
            body.put("fields", campos);
        }
        return ResponseEntity.status(status).body(body);
    }
}