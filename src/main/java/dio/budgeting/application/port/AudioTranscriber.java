package dio.budgeting.application.port;

/**
 * Porto de transcricao de audio.
 *
 * Separado de FinancialAssistant de proposito: transcrever e registrar
 * despesa sao responsabilidades diferentes, com prompts diferentes. O
 * adaptador do provedor pode implementar as duas, mas o dominio nao deve
 * depender de uma interface que faz as duas coisas.
 */
public interface AudioTranscriber {

    /**
     * Devolve o texto falado no audio.
     *
     * @param audio    conteudo do arquivo, ja lido
     * @param mimeType tipo declarado, ex.: audio/wav
     * @param filename nome original, usado so em log
     */
    String transcribe(byte[] audio, String mimeType, String filename);
}