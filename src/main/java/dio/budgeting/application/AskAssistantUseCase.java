package dio.budgeting.application;

import org.springframework.stereotype.Service;

import dio.budgeting.application.output.AssistantAnswerOutput;
import dio.budgeting.application.port.FinancialAssistant;

/**
 * Converte uma pergunta em linguagem natural em resposta.
 *
 * Nesta etapa a IA ainda NAO consulta os dados financeiros: ela apenas
 * responde com o papel de assistente financeiro definido no prompt de
 * sistema. Na Etapa 7 o tool calling conecta este mesmo caso de uso aos
 * casos de uso de transacao e de saldo, e ai a resposta passa a usar
 * os numeros reais do orcamento.
 *
 * A validacao de entrada fica aqui, e nao no controller, para valer em
 * qualquer caminho: HTTP hoje, tool calling amanha.
 */
@Service
public class AskAssistantUseCase {

    private final FinancialAssistant financialAssistant;

    public AskAssistantUseCase(FinancialAssistant financialAssistant) {
        this.financialAssistant = financialAssistant;
    }

    public AssistantAnswerOutput execute(String question) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Pergunta e obrigatoria");
        }

        if (!financialAssistant.isAvailable()) {
            return new AssistantAnswerOutput(
                    "A IA nao esta configurada. Defina a variavel de ambiente OPENAI_API_KEY "
                            + "e reinicie a aplicacao para conversar com o assistente.",
                    false);
        }

        String answer = financialAssistant.ask(question.trim());
        return new AssistantAnswerOutput(answer, true);
    }

    public boolean isAvailable() {
        return financialAssistant.isAvailable();
    }
}