package dio.budgeting.infrastructure.http;

import java.io.IOException;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import dio.budgeting.application.TranscribeAudioUseCase;
import dio.budgeting.application.output.AudioAnswerOutput;
import dio.budgeting.application.port.FinancialAssistant;
import dio.budgeting.application.port.SpeechSynthesizer;
import dio.budgeting.infrastructure.http.dto.AssistantRequest;
import dio.budgeting.infrastructure.http.dto.AssistantResponse;
import dio.budgeting.infrastructure.http.dto.AudioResponse;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final FinancialAssistant assistant;
    private final TranscribeAudioUseCase transcribeAudioUseCase;
    private final SpeechSynthesizer speechSynthesizer;

    public AssistantController(FinancialAssistant assistant,
                            TranscribeAudioUseCase transcribeAudioUseCase,
                            SpeechSynthesizer speechSynthesizer) {
        this.assistant = assistant;
        this.transcribeAudioUseCase = transcribeAudioUseCase;
        this.speechSynthesizer = speechSynthesizer;
    }

    @PostMapping
    public AssistantResponse ask(@RequestBody @Valid AssistantRequest request) {
        String answer = assistant.ask(request.question());
        return new AssistantResponse(answer, assistant.isAvailable());
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestBody @Valid AssistantRequest request) {
        return assistant.stream(request.question())
                .map(chunk -> ServerSentEvent.builder(chunk).build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder("[DONE]").event("done").build()));
    }

    @PostMapping(value = "/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AudioResponse audio(@RequestParam("file") MultipartFile file) throws IOException {
        AudioAnswerOutput saida = transcribeAudioUseCase.execute(
                file.getBytes(), file.getContentType(), file.getOriginalFilename());

        return new AudioResponse(
                saida.transcription(), saida.answer(), saida.providerConfigured());
    }

    /**
     * Responde a pergunta em audio WAV.
     *
     * O texto vem do mesmo assistant.ask() dos outros endpoints: a voz e
     * apenas uma saida diferente para a mesma resposta. Nenhuma regra de
     * negocio e duplicada aqui.
     */
    @PostMapping(value = "/speech", produces = "audio/wav")
    public ResponseEntity<byte[]> speech(@RequestBody @Valid AssistantRequest request) {
        String resposta = assistant.ask(request.question());
        byte[] audio = speechSynthesizer.synthesize(paraFala(resposta));

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/wav"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resposta.wav\"")
                .body(audio);
    }

       /**
     * Prepara o texto para fala.
     *
     * Objetivo e o TTS nao ler marcacao, nao soletrar simbolo de moeda e nao
     * ler "50,00" como "cinquenta virgula zero zero". O limite de tamanho
     * evita audio longo demais quando o modelo resolve detalhar a resposta.
     */
    private String paraFala(String texto) {
        if (texto == null) {
            return "";
        }

        String limpo = texto
                .replaceAll("```[\\s\\S]*?```", " ")
                .replaceAll("[*_#>`|]", "")
                .replaceAll("(?m)^\\s*[-\\d.]+\\s+", " ")
                .replaceAll("\\s{2,}", " ")
                .trim();

        limpo = limpo.replaceAll("R\\$\\s?", "");
        limpo = limpo.replaceAll("(\\d+),(\\d{2})", "$1 reais e $2 centavos");
        limpo = limpo.replaceAll("(\\d+),(\\d{2})", "$1 reais e $2 centavos");

        if (limpo.length() > 800) {
            limpo = limpo.substring(0, 800);
            int fim = Math.max(limpo.lastIndexOf('.'), limpo.lastIndexOf('!'));
            limpo = fim > 200 ? limpo.substring(0, fim + 1) : limpo;
        }

        return limpo.isBlank() ? "Pronto." : limpo;
    }
}