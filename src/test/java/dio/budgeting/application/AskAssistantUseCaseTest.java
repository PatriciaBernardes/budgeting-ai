package dio.budgeting.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dio.budgeting.application.output.AssistantAnswerOutput;
import dio.budgeting.application.support.FakeFinancialAssistant;

class AskAssistantUseCaseTest {

    @Test
    @DisplayName("com provedor disponivel, devolve a resposta do assistente")
    void respondeQuandoDisponivel() {
        FakeFinancialAssistant assistant = new FakeFinancialAssistant(true, "Seu saldo esta em R$ 10.149,50.");
        AskAssistantUseCase useCase = new AskAssistantUseCase(assistant);

        AssistantAnswerOutput output = useCase.execute("Quanto eu ainda tenho?");

        assertTrue(output.providerConfigured());
        assertEquals("Seu saldo esta em R$ 10.149,50.", output.answer());
        assertEquals(1, assistant.callCount());
    }

    @Test
    @DisplayName("sem provedor, orienta a configurar e nao chama o modelo")
    void orientaSemProvedor() {
        FakeFinancialAssistant assistant = new FakeFinancialAssistant(false, "nunca deve ser chamado");
        AskAssistantUseCase useCase = new AskAssistantUseCase(assistant);

        AssistantAnswerOutput output = useCase.execute("Quanto eu ainda tenho?");

        assertFalse(output.providerConfigured());
        assertTrue(output.answer().contains("OPENAI_API_KEY"));
        // Prova que a chamada nao aconteceu: sem chave, sem custo.
        assertEquals(0, assistant.callCount());
    }

    @Test
    @DisplayName("recusa pergunta vazia antes de tocar no assistente")
    void recusaPerguntaVazia() {
        FakeFinancialAssistant assistant = new FakeFinancialAssistant(true, "x");
        AskAssistantUseCase useCase = new AskAssistantUseCase(assistant);

        assertThrows(IllegalArgumentException.class, () -> useCase.execute("   "));
        assertEquals(0, assistant.callCount());
    }
}