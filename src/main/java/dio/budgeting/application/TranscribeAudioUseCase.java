package dio.budgeting.application;

import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import dio.budgeting.application.output.AudioAnswerOutput;
import dio.budgeting.application.port.AudioTranscriber;
import dio.budgeting.application.port.FinancialAssistant;

/**
 * Ouve o audio, transcreve e entrega o texto ao assistente.
 *
 * Nao duplica regra de negocio: depois da transcricao, o texto percorre o
 * mesmo caminho de uma pergunta digitada, com as mesmas tools e as mesmas
 * validacoes. Se "Gastei 350,50 no mercado" funciona por texto, funciona
 * por voz sem nenhuma alteracao.
 */
@Service
public class TranscribeAudioUseCase {

    private static final long TAMANHO_MAXIMO = 10L * 1024 * 1024;

    private static final Set<String> TIPOS_ACEITOS = Set.of(
            "audio/mpeg", "audio/mp3", "audio/wav", "audio/x-wav",
            "audio/ogg", "audio/webm", "audio/mp4", "audio/m4a",
            "audio/x-m4a", "audio/flac", "audio/aac");

    private final AudioTranscriber transcriber;
    private final FinancialAssistant assistant;

    public TranscribeAudioUseCase(AudioTranscriber transcriber,
                                  FinancialAssistant assistant) {
        this.transcriber = transcriber;
        this.assistant = assistant;
    }

    public AudioAnswerOutput execute(byte[] audio, String mimeType, String filename) {
        validar(audio, mimeType);

        String transcricao = transcriber.transcribe(audio, normalizar(mimeType), filename);
        String resposta = assistant.ask(transcricao);

        return new AudioAnswerOutput(transcricao, resposta, assistant.isAvailable());
    }

    private void validar(byte[] audio, String mimeType) {
        if (audio == null || audio.length == 0) {
            throw new IllegalArgumentException("Arquivo de audio vazio.");
        }
        if (audio.length > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("Audio maior que 10 MB.");
        }
        if (!TIPOS_ACEITOS.contains(normalizar(mimeType))) {
            throw new IllegalArgumentException(
                    "Formato de audio nao suportado: " + mimeType
                    + ". Use mp3, wav, ogg, m4a ou webm.");
        }
    }

    private String normalizar(String mimeType) {
        return mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT).trim();
    }
}