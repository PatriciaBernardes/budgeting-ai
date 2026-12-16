package dio.budgeting.infrastructure.ai;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import dio.budgeting.application.AiNotConfiguredException;
import dio.budgeting.application.AiProviderException;
import dio.budgeting.application.port.SpeechSynthesizer;


/**
 * Sintese de voz usando o modelo TTS do Gemini.
 *
 * Nao leva @Component de proposito: quem instancia e o SpeechConfiguration.
 * Os dois juntos criariam dois beans do mesmo tipo e o controller falharia
 * por ambiguidade.
 */
public class GeminiSpeechSynthesizer implements SpeechSynthesizer {

    private static final Logger log = LoggerFactory.getLogger(GeminiSpeechSynthesizer.class);

    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    /** Vozes disponiveis: Kore, Puck, Charon, Fenrir, Aoede, Leda, Orus, Zephyr. */
    private static final String VOZ = "Kore";

    private final String apiKey;
    private final String modelo;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;


    public GeminiSpeechSynthesizer(String apiKey, String modelo,
                                RestClient restClient, ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.modelo = modelo;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

        /** Trechos maiores que isso estouram o limite de audio de uma chamada. */
    private static final int LIMITE_TRECHO = 400;

    @Override
    public byte[] synthesize(String texto) {
        if (apiKey == null || apiKey.isBlank() || apiKey.startsWith("${")) {
            throw new AiNotConfiguredException("Provedor de IA nao configurado");
        }
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Texto vazio para sintese de voz");
        }

        try {
            List<String> trechos = dividir(texto);

            ByteArrayOutputStream pcm = new ByteArrayOutputStream();
            for (int i = 0; i < trechos.size(); i++) {
                byte[] parte = sintetizarTrecho(trechos.get(i));
                pcm.writeBytes(parte);
                log.info("trecho {}/{} chars={} pcmBytes={}",
                        i + 1, trechos.size(), trechos.get(i).length(), parte.length);
                if (i < trechos.size() - 1) {
                    pcm.writeBytes(silencio(250)); // pausa entre frases
                }
            }

            byte[] bruto = pcm.toByteArray();
            byte[] wav = ehWav(bruto) ? bruto : empacotarWav(bruto);
            log.info("audio final: {} bytes, {} s",
                    wav.length, (wav.length - 44) / 48000.0);
            return wav;

        } catch (AiNotConfiguredException e) {
            throw e;
        } catch (Exception e) {
            log.error("Falha ao sintetizar voz", e);
            throw new AiProviderException("Falha ao sintetizar voz: " + e.getMessage(), e);
        }
    }

    /** Quebra por sentenca, agrupando ate o limite. */
    private List<String> dividir(String texto) {
        List<String> trechos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();

        for (String frase : texto.split("(?<=[.!?])\\s+")) {
            if (frase.isBlank()) {
                continue;
            }
            if (atual.length() + frase.length() > LIMITE_TRECHO && atual.length() > 0) {
                trechos.add(atual.toString().trim());
                atual.setLength(0);
            }
            atual.append(frase).append(' ');
        }
        if (atual.length() > 0) {
            trechos.add(atual.toString().trim());
        }
        return trechos;
    }

    private byte[] sintetizarTrecho(String trecho) throws Exception {
        Map<String, Object> corpo = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", trecho)))),
                "generationConfig", Map.of(
                        "responseModalities", List.of("AUDIO"),
                        "speechConfig", Map.of(
                                "voiceConfig", Map.of(
                                        "prebuiltVoiceConfig", Map.of("voiceName", VOZ)))));

        String resposta = restClient.post()
                .uri(URL + modelo + ":generateContent?key=" + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(corpo)
                .retrieve()
                .body(String.class);

        JsonNode raiz = objectMapper.readTree(resposta);
        JsonNode inline = raiz.path("candidates").path(0)
                .path("content").path("parts").path(0).path("inlineData");

        String base64 = inline.path("data").asText("");
        if (base64.isBlank()) {
            throw new IllegalStateException("Resposta do TTS sem audio: " + resposta);
        }

        byte[] bruto = Base64.getDecoder().decode(base64);
        return ehWav(bruto) ? extrairPcm(bruto) : bruto;
    }

    /** Remove o cabecalho RIFF para concatenar apenas amostras. */
    private byte[] extrairPcm(byte[] wav) {
        for (int i = 12; i < wav.length - 8; i++) {
            if (wav[i] == 'd' && wav[i + 1] == 'a'
                    && wav[i + 2] == 't' && wav[i + 3] == 'a') {
                int inicio = i + 8;
                return java.util.Arrays.copyOfRange(wav, inicio, wav.length);
            }
        }
        return wav;
    }

    /** Pausa curta em PCM 24 kHz mono 16 bits. */
    private byte[] silencio(int milissegundos) {
        return new byte[24000 * 2 * milissegundos / 1000];
    }
    private boolean ehWav(byte[] bytes) {
        return bytes.length > 4
                && bytes[0] == 'R' && bytes[1] == 'I'
                && bytes[2] == 'F' && bytes[3] == 'F';
    }

    /**
     * O TTS pode devolver PCM cru (audio/L16, 24 kHz, mono, 16 bits) em vez
     * de WAV. Sem o cabecalho RIFF o navegador e o aplay nao tocam o arquivo.
     */
    private byte[] empacotarWav(byte[] pcm) {
        int canais = 1;
        int taxa = 24000;
        int bits = 16;
        int byteRate = taxa * canais * bits / 8;
        int blockAlign = canais * bits / 8;

        ByteBuffer cabecalho = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        cabecalho.put("RIFF".getBytes());
        cabecalho.putInt(36 + pcm.length);
        cabecalho.put("WAVE".getBytes());
        cabecalho.put("fmt ".getBytes());
        cabecalho.putInt(16);
        cabecalho.putShort((short) 1);
        cabecalho.putShort((short) canais);
        cabecalho.putInt(taxa);
        cabecalho.putInt(byteRate);
        cabecalho.putShort((short) blockAlign);
        cabecalho.putShort((short) bits);
        cabecalho.put("data".getBytes());
        cabecalho.putInt(pcm.length);

        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        saida.writeBytes(cabecalho.array());
        saida.writeBytes(pcm);
        return saida.toByteArray();
    }
}