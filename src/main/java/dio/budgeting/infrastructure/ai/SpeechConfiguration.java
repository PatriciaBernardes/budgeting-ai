package dio.budgeting.infrastructure.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.ObjectMapper;

import dio.budgeting.application.port.SpeechSynthesizer;

/**
 * Monta o sintetizador explicitamente.
 *
 * Evita depender de autoconfiguracao do RestClient.Builder e do ObjectMapper:
 * como este projeto usa apenas o que precisa, um @Bean aqui torna a
 * dependencia visivel e o contexto sobe mesmo se o starter mudar.
 */
@Configuration
public class SpeechConfiguration {

    @Bean
    public SpeechSynthesizer speechSynthesizer(
            @Value("${spring.ai.google.genai.api-key:}") String apiKey,
            @Value("${app.tts.model:gemini-2.5-flash-preview-tts}") String modelo) {
        return new GeminiSpeechSynthesizer(
                apiKey, modelo, RestClient.create(), new ObjectMapper());
    }
}