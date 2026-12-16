package dio.budgeting.infrastructure.ai;

import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;

import dio.budgeting.application.AiProviderException;
import dio.budgeting.application.port.AudioTranscriber;

/**
 * Transcricao usando o mesmo provedor do chat.
 *
 * Usa ChatModel direto, e nao o ChatClient da aplicacao: aquele client tem
 * FinancialTools e prompt de sistema. Transcrever com ele faria o modelo
 * tentar registrar transacao no meio da transcricao.
 */
@Component
public class SpringAiAudioTranscriber implements AudioTranscriber {

    private static final String INSTRUCAO = """
            Transcreva o audio em portugues do Brasil, palavra por palavra.
            Devolva apenas a transcricao, sem comentarios, sem titulo e sem traducao.
            Preserve valores, datas e nomes exatamente como foram falados.
            Se o audio estiver inaudivel, responda apenas: [inaudivel]
            """;

    private final ChatModel chatModel;

    public SpringAiAudioTranscriber(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public String transcribe(byte[] audio, String mimeType, String filename) {
        try {
            Media media = new Media(MimeTypeUtils.parseMimeType(mimeType),
                    new ByteArrayResource(audio));
            UserMessage mensagem = UserMessage.builder()
                                    .text(INSTRUCAO)
                                    .media(media)
                                    .build();

            String texto = chatModel.call(new Prompt(mensagem))
                    .getResult()
                    .getOutput()
                    .getText();

            return texto == null ? "" : texto.trim();
        } catch (Exception e) {
            throw new AiProviderException("Falha ao transcrever audio", e);
        }
    }
}