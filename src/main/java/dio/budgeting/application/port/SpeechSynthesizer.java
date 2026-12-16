package dio.budgeting.application.port;

/**
 * Converte texto em audio falado.
 *
 * Separado de FinancialAssistant e de AudioTranscriber: falar, ouvir e
 * pensar sao tres capacidades independentes. Um adaptador pode cobrir as
 * tres, mas o dominio nao deve depender de uma interface que faz tudo.
 */
public interface SpeechSynthesizer {

    /**
     * Sintetiza o texto e devolve os bytes de um arquivo WAV.
     */
    byte[] synthesize(String text);
}