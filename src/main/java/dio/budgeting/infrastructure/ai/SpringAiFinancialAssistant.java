package dio.budgeting.infrastructure.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import dio.budgeting.application.AiNotConfiguredException;
import dio.budgeting.application.AiProviderException;
import dio.budgeting.application.port.FinancialAssistant;
import reactor.core.publisher.Flux;

import org.springframework.ai.chat.model.ChatResponse;

/**
 * Adaptador do porto FinancialAssistant usando Spring AI.
 *
 * Toda a dependencia do provedor fica confinada aqui. Nem o dominio nem os
 * casos de uso conhecem ChatClient, Gemini, OpenAI ou Flux: se o provedor
 * mudar, so este arquivo muda.
 */
@Component
public class SpringAiFinancialAssistant implements FinancialAssistant {

    private static final Logger log = LoggerFactory.getLogger(SpringAiFinancialAssistant.class);

    private final ChatClient chatClient;
    private final Environment environment;
    private final FinancialTools financialTools;

    public SpringAiFinancialAssistant(ChatClient chatClient,
                                    Environment environment,
                                    FinancialTools financialTools) {
        this.chatClient = chatClient;
        this.environment = environment;
        this.financialTools = financialTools;
    }

    @Override
    public boolean isAvailable() {
        try {
            String apiKey = environment.getProperty("spring.ai.google.genai.api-key", "");
            return apiKey != null && !apiKey.isBlank() && !apiKey.startsWith("${");
        } catch (RuntimeException exception) {
            // Placeholder nao resolvido vira excecao no getProperty. Sem este
            // catch, a ausencia da variavel derruba a requisicao com 400 em
            // vez de responder "IA nao configurada".
            return false;
        }
    }

    @Override
    public String ask(String question) {
        if (!isAvailable()) {
            throw new AiNotConfiguredException("Provedor de IA nao configurado");
        }

        try {
            ChatResponse response = chatClient
                    .prompt()
                    .user(question)
                    .tools(financialTools)
                    .call()
                    .chatResponse();

            String finishReason = String.valueOf(
                    response.getResult().getMetadata().getFinishReason());
            String answer = response.getResult().getOutput().getText();

            log.info("finishReason={} tamanho={}", finishReason,
                    answer == null ? 0 : answer.length());

            if (answer == null || answer.isBlank()) {
                return "Nao consegui gerar uma resposta agora. Tente reformular a pergunta.";
            }
            if ("MAX_TOKENS".equalsIgnoreCase(finishReason)) {
                log.warn("Resposta cortada por limite de tokens: {}", answer);
                return "A resposta ficou incompleta por limite de tamanho. "
                        + "Reformule a pergunta ou peça o detalhe em partes.";
            }
            return answer;

        } catch (RuntimeException exception) {
            String cause = rootCauseMessage(exception);
            log.error("Falha ao chamar o provedor de IA: {}", cause, exception);
            throw new AiProviderException("Falha no provedor de IA: " + cause, exception);
        }
    }

    @Override
    public Flux<String> stream(String question) {
        if (!isAvailable()) {
            return Flux.just("Assistente de IA nao configurado. Defina a chave do provedor para usar este recurso.");
        }

        return chatClient
                .prompt()
                .user(question)
                .tools(financialTools)
                .stream()
                .content()
                .onErrorResume(exception -> {
                    String cause = rootCauseMessage(exception);
                    log.error("Falha no streaming do provedor de IA: {}", cause, exception);
                    return Flux.just("\n\n[Falha ao consultar a IA: " + cause + "]");
                });
    }

    /**
     * Extrai a mensagem da causa raiz. O Spring AI embrulha o erro do SDK em
     * duas ou tres camadas, e a mensagem util quase sempre esta na mais
     * interna. Sem isso, o log mostra "Request failed" e nao o erro real.
     */
    private String rootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank()
                ? current.getClass().getSimpleName()
                : message;
    }
}