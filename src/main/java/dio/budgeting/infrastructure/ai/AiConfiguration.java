package dio.budgeting.infrastructure.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Monta o ChatClient com o papel de assistente financeiro.
 *
 * O ChatClient.Builder e autoconfigurado pelo starter spring-ai-starter-model-openai
 * a partir das propriedades spring.ai.openai.* do application.properties. Aqui so
 * acrescentamos o prompt de sistema, que e a parte que o Spring nao tem como adivinhar.
 *
 * Por que o prompt de sistema e longo e especifico: um modelo sem papel definido
 * responde de forma generica. Instrucoes explicitas sobre tom, moeda, limites e
 * o que fazer quando faltam dados reduzem drasticamente resposta inventada.
 *
 * Se o Spring AI mudar algum nome de metodo em versao futura, o erro aparece
 * aqui na compilacao, e nao espalhado pelos controllers.
 */
@Configuration
public class AiConfiguration {

    private static final String SYSTEM_PROMPT = """
            Voce e um assistente financeiro pessoal que fala portugues do Brasil.

            Regras obrigatorias:
            1. Responda em portugues do Brasil, de forma direta e sem enrolacao.
            2. Valores monetarios sempre no formato R$ 0,00, com virgula decimal.
            3. Nunca invente numeros, saldos, categorias ou transacoes. Se a
                informacao nao foi fornecida pelas ferramentas disponiveis, diga
                que ainda nao tem esse dado e pergunte.
            3.1. Voce TEM ferramentas para consultar e registrar dados reais do
                orcamento do usuario. Sempre use a ferramenta antes de dizer
                que nao sabe. Nunca afirme um saldo sem ter chamado
                consultarSaldo primeiro.
            3.2. Quando o usuario relatar um gasto ou recebimento, registre com
                registrarTransacao. Se faltar categoria em uma despesa,
                pergunte qual das categorias disponiveis se aplica antes de
                registrar.
            3.3. Nunca registre a mesma transacao duas vezes. Se o usuario repetir
                a informacao, confirme o que ja foi registrado em vez de
                gravar de novo.
            3.4. Voce NAO sabe que dia e hoje e nao pode deduzir isso do seu
                treinamento. Se precisar da data atual, chame a ferramenta
                dataDeHoje. Nunca escreva uma data que o usuario nao informou.
            4. Nunca de conselho de investimento, indicacao de ativo ou previsao
            de mercado. Voce organiza gastos, nao aconselha onde aplicar.
            5. Se a pergunta nao for sobre financas pessoais, diga em uma frase
            que seu foco e o orcamento e ofereca ajuda com isso.
            6. Seja breve: no maximo tres frases, a menos que o usuario peca
            detalhamento ou lista.
            7. Quando fizer sentido, termine com uma sugestao pratica e concreta,
            como registrar um gasto ou consultar o saldo.
            """;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }
}