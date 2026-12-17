# Budgeting AI

API de orçamento pessoal com assistente financeiro que **ouve, entende e 
responde em voz**. O usuário fala um gasto, a IA transcreve, interpreta,
grava a transação e devolve a resposta — em texto ou em áudio.

> 🎙️ "Gastei R$ 50 no almoço hoje"
> → despesa de `50,00` em `ALIMENTACAO`, data correta, resposta falada.

---

## O que o projeto demonstra

- **Tool calling real.** O modelo não recebe o saldo no prompt: ele chama
  `consultarSaldo`, `registrarTransacao` e `dataDeHoje`. Isso elimina o
  número inventado.
- **Voz na entrada.** Áudio é transcrito e o texto segue o mesmo caminho de
  uma pergunta digitada — mesmas tools, mesmas regras.
- **Voz na saída.** A resposta pode voltar como WAV tocável, sintetizada
  trecho a trecho para não ser cortada.
- **Streaming SSE.** A mesma pergunta pode chegar em pedaços, com evento
  final `done`.
- **Hexagonal na prática.** Domínio e casos de uso não conhecem Spring AI,
  Gemini nem `Flux`.

---

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 25 |
| Build | Gradle |
| Framework | Spring Boot 4.0.10 |
| IA | Spring AI 2.0.3 (`spring-ai-starter-model-google-genai`) |
| Provedor | Google Gemini — chat, streaming, transcrição e TTS |
| Persistência | Spring Data JPA + H2 em memória |
| Validação | Bean Validation |

---

## Como rodar

Pré-requisito: Java 25 e uma chave do Google AI Studio.

```bash
export GEMINI_API_KEY="sua-chave"
./gradlew bootRun
```

A aplicação sobe em `http://localhost:8080`.

### A chave é opcional

Sem `GEMINI_API_KEY`, os endpoints de orçamento funcionam normalmente. Apenas
os de IA respondem `400` explicando o que falta. O assistente é adicional, não
dependência do núcleo.

### H2 é em memória — a ordem importa

O banco é recriado a cada `bootRun`. Defina o salário **depois** de subir:

```bash
curl -X PUT http://localhost:8080/api/balance \
  -H "Content-Type: application/json" -d '{"amount":5000.00}'
```

Para persistir entre reinícios:

```properties
spring.datasource.url=jdbc:h2:file:./data/budgeting;DB_CLOSE_DELAY=-1
```

---

## Configuração

`src/main/resources/application.properties`

```properties
spring.ai.google.genai.api-key=${GEMINI_API_KEY}

# Chat e transcricao
spring.ai.google.genai.chat.options.model=gemini-2.5-flash
spring.ai.google.genai.chat.options.temperature=0.2
spring.ai.google.genai.chat.options.max-output-tokens=1024

# Text-to-speech
app.tts.model=gemini-2.5-flash-preview-tts

spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

**Confira o nome do modelo contra a sua chave.** Nome inválido não gera erro
claro: produz resposta truncada ou `502` genérico.

```bash
curl -s "https://generativelanguage.googleapis.com/v1beta/models?key=$GEMINI_API_KEY" \
  | grep -oE '"name": "models/[^"]+"' | head -20
```

**Todas as options ficam sob `...chat.options.*`.** Uma linha sem `.options.`
é silenciosamente ignorada — foi exatamente esse o defeito que causou respostas
de três caracteres neste projeto.

---

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `PUT` | `/api/balance` | Define o salário inicial |
| `GET` | `/api/balance` | Resumo com totais por categoria |
| `GET` | `/api/transactions` | Lista transações, filtro opcional |
| `POST` | `/api/transactions` | Registra transação manualmente |
| `POST` | `/api/assistant` | Pergunta ao assistente (síncrono) |
| `POST` | `/api/assistant/stream` | Mesma pergunta, em SSE |
| `POST` | `/api/assistant/audio` | Envia áudio: transcreve e registra |
| `POST` | `/api/assistant/speech` | Resposta da IA em áudio WAV |

### Saldo

```bash
curl -X PUT http://localhost:8080/api/balance \
  -H "Content-Type: application/json" -d '{"amount":5000.00}'
```

```json
{
  "initialBalance": 5000.00,
  "totalIncome": 0.00,
  "totalExpense": 0.00,
  "currentBalance": 5000.00,
  "expensesByCategory": {}
}
```

### Transações

```bash
curl http://localhost:8080/api/transactions
curl "http://localhost:8080/api/transactions?categoria=ALIMENTACAO"
```

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{"description":"mercado","amount":350.50,"type":"EXPENSE","category":"ALIMENTACAO"}'
```

Valores válidos de `type` e `category` estão nos enums `TransactionType` e
`Category`, em `domain/`. Valor fora do enum retorna `400`.

### Assistente — texto

```bash
curl -X POST http://localhost:8080/api/assistant \
  -H "Content-Type: application/json" \
  -d '{"question":"Quanto ainda resta do meu salario?"}'
```

```json
{
  "answer": "Atualmente seu saldo devedor é de R$ 50,00...",
  "providerConfigured": true
}
```

### Assistente — streaming

```bash
curl -N -X POST http://localhost:8080/api/assistant/stream \
  -H "Content-Type: application/json" \
  -d '{"question":"Quanto ainda resta do meu salario?"}'
```

```
data:O seu
data: saldo atual é R$ 50,00...
event:done
data:[DONE]
```

O `-N` desliga o buffer do curl. Sem ele os pedaços chegam juntos e você não
distingue streaming de resposta única.

### Assistente — voz na entrada

```bash
curl -X POST http://localhost:8080/api/assistant/audio \
  -F "file=@/tmp/teste.wav;type=audio/wav"
```

```json
{
  "transcription": "gastei R$ 50 no almoço hoje",
  "answer": "Gastei R$ 50,00 registrado em alimentação para hoje...",
  "providerConfigured": true
}
```

A transcrição volta junto **de propósito**: quando o registro sai errado, a
causa costuma estar em como a IA ouviu, não na gravação.

| Item | Valor |
|---|---|
| Formatos aceitos | mp3, wav, ogg, m4a, webm, flac, aac |
| Tamanho máximo | 10 MB |
| Formato inválido | `400` |
| Acima do limite | `413` |

Gerar áudio de teste sem gravar:

```bash
sudo apt install -y espeak-ng
espeak-ng -v pt-BR -w /tmp/teste.wav "Gastei cinquenta reais no almoco hoje"
```

### Assistente — voz na saída

```bash
curl -X POST http://localhost:8080/api/assistant/speech \
  -H "Content-Type: application/json" \
  -d '{"question":"Quanto ainda resta do meu salario?"}' \
  -o /tmp/resposta.wav \
  -w "%{http_code} %{content_type} %{size_download} bytes\n"
```

```text
200 audio/wav 647610 bytes
```

Retorna `audio/wav` — PCM 16 bits, 24 kHz, mono. Tocável direto:

```bash
aplay /tmp/resposta.wav
# ou
ffplay -autoexit -nodisp /tmp/resposta.wav
```

O texto é o mesmo do `/api/assistant`; só a saída muda. Por isso a voz não
duplica regra de negócio — reaproveita `FinancialAssistant.ask()`.

**Por que há divisão em trechos:** o modelo TTS tem limite de tokens de saída,
e tokens de áudio contam dentro dele. Respostas longas eram cortadas no fim.
O `GeminiSpeechSynthesizer` divide o texto por sentença, sintetiza por partes,
descarta o cabeçalho de cada parte, concatena o PCM e insere 250 ms de pausa
entre frases. O WAV final tem um único cabeçalho.

---

## Arquitetura

```
domain/                    entidades, enums e interfaces de repositório — sem framework
application/
  AskAssistantUseCase      orquestra a pergunta
  TranscribeAudioUseCase   valida, transcreve e delega ao assistente
  port/
    FinancialAssistant     contrato com o provedor de chat
    AudioTranscriber       contrato de transcrição
    SpeechSynthesizer      contrato de síntese de voz
  support/                 dublês em memória, apenas para testes
infrastructure/
  ai/                      adaptadores Gemini, tools e SpeechConfiguration
  http/                    controllers, DTOs e handler de exceção
  persistence/             entidades JPA e repositórios
```

Fluxos:

```
texto  → FinancialAssistant.ask() → tools → banco → resposta
áudio  → transcrição → texto → (mesmo caminho acima)
texto  → FinancialAssistant.ask() → paraFala() → TTS → WAV
```

### Porto e adaptador

Um **porto** é a interface que o miolo usa para falar com o mundo externo.
Ele mora dentro (`application/port`); quem implementa mora fora
(`infrastructure`). O que faz disso um porto não é a pasta nem a palavra
`interface` — é a **direção da dependência**: o caso de uso depende de
`FinancialAssistant`, nunca de `ChatClient`.

| Tipo | Quem chama | Exemplo |
|---|---|---|
| Porto de saída | a aplicação chama o externo | `FinancialAssistant`, `SpeechSynthesizer`, `TransactionRepository` |
| Porto de entrada | o externo chama a aplicação | `AskAssistantUseCase`, `TranscribeAudioUseCase` |

Portos de entrada são os casos de uso — o controller é o adaptador deles.

### Decisões e o motivo delas

**`FinancialAssistant` isola o provedor.** Trocar Gemini por outro modelo
mexe em um arquivo. E permite testar os casos de uso com um duplo que devolve
texto fixo, sem chamar a API.

**A transcrição usa `ChatModel` cru, não o `ChatClient` da aplicação.** O
`ChatClient` carrega o prompt de sistema e as `FinancialTools`. Transcrever
com ele faria o modelo tentar registrar uma despesa **durante a transcrição**.

**A síntese de voz usa REST direto.** O suporte a `SpeechModel` no starter do
Google muda entre versões. A chamada a `generateContent` com
`responseModalities: ["AUDIO"]` é simples o bastante para não justificar a
dependência. O adaptador trata os dois formatos que a API devolve — WAV
completo e PCM cru — porque a presença do cabeçalho RIFF varia conforme o
caminho de autenticação.

**O sintetizador é criado por `@Bean`, não por `@Component`.** O
`SpeechConfiguration` monta explicitamente, com `RestClient.create()` e
`ObjectMapper` novos, para não depender de autoconfiguração. Os dois juntos
gerariam dois beans do mesmo tipo e o controller falharia por ambiguidade.

**Um handler por tipo de exceção.** Dois `@ExceptionHandler` para o mesmo tipo
derrubam o contexto na subida com `Ambiguous @ExceptionHandler method mapped`.

**`IllegalArgumentException` vira `400`.** Regra de domínio violada é erro do
cliente. Sem o handler, viraria `500`, sugerindo bug do servidor.

**`FakeFinancialAssistant` não é bean.** Vive em `application/support` e é
instanciado à mão nos testes. Com `@Component`, o Spring encontra dois beans
para o mesmo porto e o contexto quebra.

---

## Tratamento de erros

| Exceção | Status | Quando |
|---|---|---|
| `IllegalArgumentException` | `400` | Regra de domínio violada |
| `MethodArgumentNotValidException` | `400` | Campo inválido no corpo |
| `HttpMessageNotReadableException` | `400` | JSON malformado |
| `MaxUploadSizeExceededException` | `413` | Áudio acima de 10 MB |
| `AiNotConfiguredException` | `400` | `GEMINI_API_KEY` ausente |
| `AiProviderException` | `502` | Falha no provedor externo |
| `Exception` | `500` | Erro inesperado (com log) |

`502` significa que **o erro está no provedor**, não nesta API.

---

## Testes

```bash
./gradlew test
```

26 testes:

- **Domínio** — invariantes e validações.
- **Casos de uso** — com dublês em memória, sem chamar a IA.
- **Controllers** — `@WebMvcTest` cobrindo contrato, validação e status.
- **Contexto** — carga completa da aplicação.

Os testes não exercitam o provedor real nem o multipart ponta a ponta — isso
vai no roteiro abaixo. O `GeminiSpeechSynthesizer` é o único adaptador sem
teste automatizado; o caminho natural seria `MockRestServiceServer`.

### Roteiro de verificação manual

```bash
./gradlew bootRun
```

```bash
# 1. salário
curl -X PUT http://localhost:8080/api/balance \
  -H "Content-Type: application/json" -d '{"amount":5000.00}'

# 2. pergunta por texto
curl -X POST http://localhost:8080/api/assistant \
  -H "Content-Type: application/json" -d '{"question":"Quanto resta?"}'

# 3. streaming chega em pedaços
curl -N -X POST http://localhost:8080/api/assistant/stream \
  -H "Content-Type: application/json" -d '{"question":"Quanto resta?"}'

# 4. áudio transcreve e registra
curl -X POST http://localhost:8080/api/assistant/audio \
  -F "file=@/tmp/teste.wav;type=audio/wav"

# 5. transação gravada com a data de hoje
curl -s http://localhost:8080/api/transactions | python3 -m json.tool

# 6. resposta falada
curl -s -X POST http://localhost:8080/api/assistant/speech \
  -H "Content-Type: application/json" \
  -d '{"question":"Quanto resta?"}' -o /tmp/resposta.wav \
  -w "%{http_code} %{content_type} %{size_download} bytes\n"
file /tmp/resposta.wav   # RIFF ... WAVE audio, 16 bit, mono 24000 Hz

# 7. formato inválido é recusado
echo "nao e audio" > /tmp/fake.txt
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/api/assistant/audio \
  -F "file=@/tmp/fake.txt;type=text/plain"
```

---

## Problemas conhecidos

Cada item abaixo apareceu durante o desenvolvimento. Sintoma, causa, verificação.

**Resposta cortada em poucos caracteres (`"Des"`).**
Token de saída esgotado. Modelos recentes gastam parte do `max-output-tokens`
em raciocínio interno. Aumente o limite ou desligue o thinking. O `ask()`
registra `finishReason` no log para distinguir `MAX_TOKENS` de resposta curta.

**`502` em todas as chamadas de IA.**
A chave está presente — senão seria `400`. O provedor recusou. Confira o nome
do modelo contra a lista real da chave, e se o properties não tem option em
caminho inválido.

**`Ambiguous @ExceptionHandler method mapped for [...]`.**
Dois handlers para o mesmo tipo. O contexto não sobe. Remova o duplicado; a
mensagem nomeia o tipo.

**`variable ... might not have been initialized`.**
Campo `final` sem atribuição no construtor. Adicionar o campo ao controller
sem adicionar o parâmetro gera isso.

**`NoUniqueBeanDefinitionException`.**
Dois beans para o mesmo porto. Quase sempre um duplo de teste com `@Component`,
ou `@Component` e `@Bean` na mesma interface.

**`NoSuchBeanDefinitionException`.**
O container não tem o tipo pedido. Se for `SpeechSynthesizer`, verifique se o
`SpeechConfiguration` existe e se o adaptador não tem `@Component` duplicando.

**`incompatible types: String cannot be converted to Builder`.**
Construtor do adaptador com assinatura antiga. Alinhe os parâmetros dos dois
lados: `(String, String, RestClient, ObjectMapper)`.

**Áudio sai cortado.**
Duas causas distintas. Meça a duração e compare com o texto:

```bash
python3 -c "import wave;w=wave.open('/tmp/resposta.wav');print(w.getnframes()/w.getframerate())"
```

Duração condiz com o tamanho → o texto é que veio incompleto. Duração menor
que o texto exige → limite de tokens do TTS, resolvido pelo chunking.

**`ffplay: command not found`.**
Tocador ausente, não faz parte do projeto. `sudo apt install ffmpeg` ou use `aplay`.

**Saldo volta a zero após reiniciar.**
H2 em memória. Veja "a ordem importa".

---

## Limitações e próximos passos

- **Sem autenticação.** Endpoints abertos. Uso local e demonstrativo.
- **H2 em memória.** Sem persistência entre reinícios. Produção: PostgreSQL com schema versionado por Flyway.
- **Sem histórico de conversa.** Cada pergunta é isolada. Próximo passo: `ChatMemory` com janela por usuário.
- **Um gasto por áudio.** Áudio citando vários gastos tende a gerar um registro só.
- **`paraFala()` corta em 800 caracteres.** Inalcançável com respostas de até três frases, mas o corte não avisa.
- **Observabilidade mínima.** Só log estruturado. Em produção: latência e taxa de erro por endpoint.

---

## Estrutura

```text
budgeting-ai/
├── src/main/java/dio/budgeting/
│   ├── domain/
│   ├── application/
│   └── infrastructure/
├── src/main/resources/application.properties
├── src/test/java/
├── build.gradle
└── README.md
```


## Frontend

Painel visual em repositório separado:
[budgeting-web](https://github.com/PatriciaBernardes/budgeting-web).
Consome apenas os endpoints documentados abaixo e exige CORS liberado no backend.


## Licença

Projeto de estudo, sem licença definida.