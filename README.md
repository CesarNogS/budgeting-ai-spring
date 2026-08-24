# Budgeting AI — assistente financeiro por voz

API de orçamento pessoal que entende comandos falados, executa funções reais da
aplicação e responde em áudio. Projeto do desafio final da trilha **Spring Boot** da
[DIO](https://www.dio.me/), evoluído a partir do
[projeto do expert](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/tree/main/05-spring-ai).

**Java 17 · Spring Boot 4.1.1 · Spring AI 2.0.1 · JPA/H2 · Maven**

---

## O que o projeto faz

A pessoa fala "gastei quarenta e cinco reais no mercado hoje". O áudio é transcrito,
o modelo entende a intenção, **chama uma função real da aplicação** que grava a
transação no banco, e a confirmação volta em texto e em áudio.

A mesma base responde a perguntas: "quanto eu gastei este mês?", "com o que eu mais
gastei?", "quais foram meus gastos com transporte?".

O ponto central não é a IA em si — é que ela **não tem um caminho próprio** para
mexer nos dados. Ela chama os mesmos casos de uso que o REST chama, passa pelas
mesmas validações e é auditada em cada interação.

## Fluxo principal

```mermaid
sequenceDiagram
    participant U as Pessoa usuária
    participant C as AssistantController
    participant S as AssistantService
    participant W as Whisper (transcrição)
    participant M as GPT (ChatClient)
    participant T as BudgetingTools
    participant UC as Casos de uso + domínio
    participant DB as Banco
    participant V as TTS (voz)

    U->>C: POST /api/assistant/voice (arquivo de áudio)
    C->>S: handleVoice(audio)
    S->>W: transcribe(audio)
    W-->>S: "gastei 45 reais no mercado hoje"
    S->>M: prompt().user(texto)
    M->>T: tool call: registrarTransacao(...)
    T->>UC: PersistTransactionUseCase.execute(...)
    UC->>UC: valida (valor, data, descrição, categoria)
    UC->>DB: salva a transação
    DB-->>M: resultado da ferramenta
    M-->>S: "Registrei quarenta e cinco reais em alimentação."
    S->>V: call(resposta)
    V-->>S: MP3
    S->>DB: grava a auditoria da interação
    S-->>U: transcrição + resposta + áudio + ferramentas usadas
```

## Arquitetura

A separação em camadas do projeto base foi mantida — é o que sustenta a disciplina
de não deixar a IA furar o domínio:

| Camada | Pasta | Responsabilidade |
|---|---|---|
| Domínio | `domain/` | `Transaction`, `Category`, `TransactionId` e o contrato `TransactionRepository`. Não conhece Spring, JPA nem IA. |
| Aplicação | `application/` | Casos de uso usados **tanto** pelo REST **quanto** pelo tool calling. |
| Infraestrutura | `infrastructure/ai` | `ChatClient`, ferramentas `@Tool`, transcrição, síntese de voz. |
| | `infrastructure/http` | Controllers REST e tratamento de erro. |
| | `infrastructure/persistence` | Entidades JPA e o adaptador que implementa a porta do domínio. |
| | `infrastructure/audit` | Registro das interações com a IA. |

```
src/main/java/dio/budgeting/
├── BudgetingApplication.java
├── domain/                          Transaction, Category, TransactionId,
│                                    TransactionRepository, InvalidTransactionException
├── application/                     PersistTransactionUseCase
│   │                                ListTransactionsByCategoryUseCase
│   │                                SummarizeByCategoryUseCase        (novo)
│   │                                TotalSpentInPeriodUseCase         (novo)
│   ├── input/                       PersistTransactionInput
│   └── output/                      TransactionOutput, CategorySummaryOutput,
│                                    PeriodTotalOutput
└── infrastructure/
    ├── ai/                          ChatClientConfig, BudgetingTools, AssistantService,
    │                                ToolInvocationTracker              (novo)
    ├── audit/                       AiInteractionEntity, AuditRecorder (novo)
    ├── http/                        TransactionController, AssistantController,
    │                                AuditController, ApiExceptionHandler
    └── persistence/                 TransactionEntity, JpaTransactionRepository
```

## Melhorias que implementei

Partindo do projeto apresentado em aula, evoluí em seis pontos:

### 1. Duas novas consultas financeiras

O projeto base listava transações de uma categoria. Acrescentei os casos de uso
`SummarizeByCategoryUseCase` (resumo com total, quantidade e **percentual** por
categoria, ordenado por maior gasto) e `TotalSpentInPeriodUseCase` (total, contagem e
média no período). Ambos ficaram disponíveis nas duas portas: REST e ferramentas de IA.

O cálculo mora no caso de uso, não no prompt — **somar valores é exatamente onde um
LLM erra**, então o modelo recebe o número pronto.

### 2. Validação de domínio, com erro que a IA sabe explicar

As regras estão no construtor de `Transaction`: valor positivo, teto de sanidade de
R$ 1.000.000, descrição obrigatória de até 120 caracteres, data não futura e não
anterior a 5 anos. Não existe caminho — REST ou tool calling — que grave uma transação
inválida.

E as ferramentas não deixam a exceção estourar no meio da conversa:

```java
try {
    return persistTransaction.execute(...);
} catch (InvalidTransactionException e) {
    return Map.of("erro", e.getMessage());
}
```

O modelo recebe `{"erro": "..."}`, e o prompt o instrui a explicar o problema em vez de
tentar de novo com outros valores. Sem isso, um valor mal transcrito viraria HTTP 500.

### 3. Auditoria das interações

Nova tabela `ai_interactions`: canal (voz ou texto), transcrição, resposta,
**ferramentas realmente acionadas**, status, mensagem de erro e duração.

Descobrir quais ferramentas o modelo chamou não é direto — o `ChatClient` devolve só
o texto final. Resolvi com um `ToolInvocationTracker` baseado em `ThreadLocal`: as
ferramentas rodam na mesma thread da requisição, então cada uma anota seu nome e o
serviço lê a lista ao final. O histórico fica em `GET /api/audit`.

### 4. Canal de texto

`POST /api/assistant/text` percorre exatamente o mesmo caminho do áudio, pulando
transcrição e síntese. Serve para testar e demonstrar o tool calling sem gravar áudio
e sem gastar duas chamadas extras de API.

### 5. Ferramenta `dataDeHoje`

Comandos como "gastei ontem" precisam da data corrente, e o modelo não a conhece de
forma confiável. Em vez de injetar a data no prompt, virou uma quinta ferramenta que
o modelo chama quando precisa.

### 6. Roda sem Docker e sem chave de API

- **H2 em memória** por padrão, no lugar do MySQL com Docker Compose. Perfil `mysql`
  continua disponível.
- A aplicação **sobe sem `OPENAI_API_KEY`**: os endpoints REST funcionam normalmente
  e só as chamadas de IA falham, com 502 e mensagem clara. Quem clona o repositório
  consegue explorar o projeto antes de ter uma chave.
- **25 testes** que rodam offline, incluindo o fluxo completo do assistente com os
  modelos de IA dublados.

## Como executar

Requisitos: **JDK 17+** e **Maven**. Nada além disso.

```bash
mvn spring-boot:run
```

A API sobe em `http://localhost:8080` com banco H2 em memória.

Para habilitar a IA, defina a chave antes de subir:

```bash
export OPENAI_API_KEY="sua-chave-aqui"
```

No PowerShell:

```bash
$env:OPENAI_API_KEY = "sua-chave-aqui"; mvn spring-boot:run
```

Para usar MySQL, como no projeto base:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Endpoints

| Método | Rota | O que faz | Precisa de IA |
|---|---|---|---|
| `POST` | `/api/transactions` | Registra uma transação | não |
| `GET` | `/api/transactions?category=` | Lista por categoria | não |
| `GET` | `/api/transactions/summary?start=&end=` | Resumo por categoria (novo) | não |
| `GET` | `/api/transactions/total?start=&end=` | Total do período (novo) | não |
| `POST` | `/api/assistant/text` | Comando escrito (novo) | sim |
| `POST` | `/api/assistant/voice` | Comando falado → JSON com MP3 em base64 | sim |
| `POST` | `/api/assistant/voice/mp3` | Comando falado → MP3 direto | sim |
| `GET` | `/api/audit?limit=` | Histórico das interações (novo) | não |

Exemplos prontos em [`requests.http`](requests.http).

## Como testar o fluxo principal

> **No PowerShell do Windows**, `curl` é apelido de `Invoke-WebRequest` e não entende
> `-X`, `-H` e `-d`. Use `curl.exe --%` (o `--%` faz o PowerShell parar de interpretar
> a linha) ou o equivalente nativo:
>
> ```powershell
> Invoke-RestMethod -Method POST -Uri http://localhost:8080/api/transactions `
>   -ContentType "application/json" `
>   -Body '{"description":"mercado","amount":145.90,"category":"ALIMENTACAO"}'
> ```

### Sem chave de API — o núcleo da aplicação

```bash
curl -X POST http://localhost:8080/api/transactions -H "Content-Type: application/json" -d "{\"description\":\"mercado\",\"amount\":145.90,\"category\":\"ALIMENTACAO\",\"occurredOn\":\"2026-08-20\"}"
```

```
201 {"id":"6f37eff8-...","description":"mercado","amount":145.90,"category":"ALIMENTACAO","occurredOn":"2026-08-20"}
```

Resumo por categoria, depois de três gastos registrados:

```bash
curl "http://localhost:8080/api/transactions/summary?start=2026-08-01&end=2026-08-31"
```

```json
[
  {"category":"TRANSPORTE","total":200.00,"transactions":1,"percentageOfPeriod":50.00},
  {"category":"ALIMENTACAO","total":200.00,"transactions":2,"percentageOfPeriod":50.00}
]
```

Total do período:

```json
{"start":"2026-08-01","end":"2026-08-31","total":400.00,"transactions":3,"average":133.33}
```

As validações respondem com mensagem legível, não com stack trace:

```json
// 400 — validação de entrada, por campo
{"status":400,"error":"Bad Request","message":"amount: O valor precisa ser maior que zero; description: A descrição é obrigatória"}

// 422 — regra de domínio
{"status":422,"error":"Unprocessable Entity","message":"Não é possível registrar uma transação com data futura."}
```

### Com chave de API — o assistente

```bash
curl -X POST http://localhost:8080/api/assistant/text -H "Content-Type: application/json" -d "{\"message\":\"gastei 45 reais e noventa centavos no mercado hoje\",\"withAudio\":false}"
```

A resposta mostra a ferramenta que o modelo acionou:

```json
{
  "userMessage": "gastei 45 reais e noventa centavos no mercado hoje",
  "answer": "Registrei quarenta e cinco reais e noventa centavos em alimentação, hoje.",
  "toolsUsed": ["registrarTransacao"],
  "durationMs": 2140
}
```

> **O JSON acima é o formato da resposta, não uma execução capturada.** Não tenho
> chave da OpenAI com crédito, então o caminho que depende do provedor foi validado
> até a borda — veja [Estado da verificação](#estado-da-verificação). Todos os outros
> exemplos deste README são saídas reais.

Com áudio (os arquivos `.m4a` de exemplo estão no
[repositório do expert](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/tree/main/05-spring-ai/src/test/resources/audio)):

```bash
curl -X POST http://localhost:8080/api/assistant/voice -F "file=@recording-1.m4a"
```

E a auditoria da interação:

```bash
curl "http://localhost:8080/api/audit?limit=5"
```

Sem chave configurada, o erro é tratado e **fica registrado** — o que já demonstra a
auditoria funcionando:

```json
{
  "channel": "TEXT",
  "userMessage": "gastei 45 reais no mercado",
  "status": "ERROR",
  "errorMessage": "401: Incorrect API key provided...",
  "durationMs": 4384
}
```

## Estado da verificação

Prefiro deixar explícito o que foi executado e o que não foi:

| Parte | Verificado? | Como |
|---|---|---|
| Domínio, casos de uso e validações | sim | 25 testes automatizados, todos passando |
| Endpoints REST (registro, lista, resumo, total) | sim | Aplicação no ar, respostas reais reproduzidas acima |
| Tratamento de erro (400 / 422 / 502) | sim | Idem — os JSONs de erro deste README são capturas |
| Contexto Spring sobe sem credencial | sim | `BudgetingApplicationTests` |
| Orquestração transcrição → chat → voz → auditoria | sim, com modelos dublados | `AssistantServiceTest`, com Mockito |
| Auditoria gravando a interação | sim | Registro real, capturado no caso de falha do provedor |
| Chamada de fato à OpenAI (transcrição, tool calling, TTS) | **não** | Sem chave com crédito. A requisição chega ao provedor e volta `401`, o que confirma a montagem da chamada, mas a resposta do modelo em si não foi exercitada. |

O `401` registrado na auditoria é o que delimita a fronteira: tudo que é código
próprio está verificado; o que falta é credencial, não implementação. Quem clonar o
repositório com uma chave válida fecha o fluxo sem alterar nada.

## Testes

```bash
mvn test
```

```
Tests run: 6, Failures: 0 — BudgetingUseCasesTest
Tests run: 7, Failures: 0 — TransactionTest
Tests run: 7, Failures: 0 — BudgetingToolsTest
Tests run: 4, Failures: 0 — AssistantServiceTest
Tests run: 1, Failures: 0 — BudgetingApplicationTests
Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Todos rodam **sem chave de API e sem banco externo**:

- `TransactionTest` — as regras de validação do domínio, uma a uma.
- `BudgetingUseCasesTest` — casos de uso contra um repositório em memória, o que só é
  possível porque o domínio depende de uma interface, não do JPA.
- `BudgetingToolsTest` — o contrato das ferramentas: o que a IA recebe quando dá certo
  e quando o valor é inválido.
- `AssistantServiceTest` — o fluxo completo (transcrição → chat → voz → auditoria) com
  os modelos de IA dublados com Mockito.
- `BudgetingApplicationTests` — o contexto Spring inteiro sobe com H2 e sem credencial.

## Diferenças em relação ao projeto base

| | Projeto do expert | Este projeto | Por quê |
|---|---|---|---|
| Build | Gradle | Maven | Reprodutível com JDK 17; o Gradle do base exige toolchain JDK 25. |
| Spring Boot | 4.0.5 | 4.1.1 | Versão estável mais recente da linha 4. |
| Spring AI | 2.0.0-M4 | 2.0.1 | Versão final, mesma API de `TextToSpeechModel` e `TranscriptionModel`. |
| Banco | MySQL + Docker Compose | H2 em memória (perfil `mysql` opcional) | Roda sem Docker instalado. |
| IA nos testes | Testes de integração com credencial | Modelos dublados + ITs opcionais | `mvn test` passa offline. |

## O que aprendi

**Tool calling é um contrato, não um prompt.** O que faz o modelo acertar a chamada é
a qualidade das descrições em `@Tool` e `@ToolParam` — nome da ferramenta, quando usar,
formato de cada parâmetro. Descrição vaga gera chamada errada, e nenhum ajuste de
temperatura conserta isso.

**A IA precisa de uma fronteira, não de uma exceção.** A tentação é deixar o modelo
gravar direto. Passando pelos mesmos casos de uso do REST, o comando de voz herda de
graça todas as validações — e a regra fica em um lugar só.

**Erro de negócio não é erro técnico.** Uma exceção de validação lançada dentro de uma
ferramenta interrompe a conversa. Devolvida como dado (`{"erro": "..."}`), vira uma frase
útil para quem está falando. Foi a mudança que mais melhorou a experiência.

**Cálculo é trabalho do código.** Deixar o modelo somar valores é convite a erro. As
ferramentas devolvem o número pronto; o modelo só verbaliza.

**Observabilidade não é opcional quando há IA no meio.** Sem a auditoria, uma resposta
errada é impossível de investigar: existe a transação gravada, mas não o comando que a
originou nem a função que foi executada.

## Referências

- [Trilha Spring Boot da DIO](https://github.com/digitalinnovationone/dio-spring-boot-learning-track)
- [Projeto base — 05-spring-ai](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/tree/main/05-spring-ai)
- [Spring AI Reference](https://docs.spring.io/spring-ai/reference/index.html)
- [Spring AI — Tools API](https://docs.spring.io/spring-ai/reference/api/tools.html)
- [Spring AI — Audio Transcription](https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html)
- [Spring AI — Text to Speech](https://docs.spring.io/spring-ai/reference/api/audio/speech.html)
