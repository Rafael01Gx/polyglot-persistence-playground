# PolyAnalyzer — Visão Geral do Projeto (Versão Agnóstica)

## O que é

O **PolyAnalyzer** é uma aplicação **Spring Boot (Java 21)** que realiza **ingestão, análise e classificação de feedbacks** de usuários.  
Ela identifica **tópicos e sentimentos** a partir de textos livres e envia os resultados em tempo quase real via **Server-Sent Events (SSE)** para um **dashboard analítico**.

A arquitetura utiliza **mensageria assíncrona com RabbitMQ** e implementa o **padrão Outbox** para garantir consistência transacional e entrega confiável de eventos entre os componentes do sistema.

> O projeto é **agnóstico de domínio**: ele não depende de informações como localização ou tipo de serviço.  
> Seu foco é compreender **como as pessoas percebem uma experiência** — seja em um aplicativo, site, produto digital ou serviço.

---

## Tecnologias Utilizadas

| Categoria | Tecnologias |
|------------|--------------|
| **Linguagem / Framework** | Java 21 + Spring Boot 3.5.7 |
| **Módulos Spring** | Web, Data JPA, Validation, Actuator, Springdoc OpenAPI, AMQP, Scheduling, DevTools |
| **Mensageria** | RabbitMQ 4.2.0 |
| **Banco de Dados** | MySQL 8.4 (via Docker Compose) |
| **Migrations** | Flyway (com flyway-mysql) |
| **Pool de Conexões** | HikariCP (max-pool-size: 600) |
| **Padrões Arquiteturais** | Hexagonal Architecture, Outbox Pattern, Event-Driven Architecture |
| **Testes** | JUnit 5 + Testcontainers (MySQL + RabbitMQ) + Awaitility |
| **Frontend** | HTML + JavaScript (puro, SSE) + Chart.js |
| **Virtual Threads** | Habilitado (Spring 21 + Virtual Threads) |
| **Infraestrutura** | Docker Compose |

---

## Estrutura resumida do projeto

Abaixo está a estrutura do projeto **PolyAnalyzer**, refletindo a organização dos pacotes, classes e responsabilidades.  
A arquitetura segue o padrão **Ports and Adapters (Hexagonal Architecture)**, com separação clara entre **domínio**, **aplicação** e **infraestrutura**.

```text
src/
  main/
    java/
      br/com/polyanalyzer/
        PolyAnalyzerApplication.java                              # Entry point da aplicação Spring Boot
        domain/
          model/
            Feedback.java                                         # Representa o feedback puro submetido pelo usuário
            FeedbackWithComment.java                              # Agregado com feedback e comentário
            FeedbackWithSentiments.java                           # Agregado com feedback e scores de sentimento
            FeedbackWithTopics.java                               # Agregado com feedback e tópicos
            FeedbackWithSentimentsAndTopics.java                  # Agregado completo com sentimentos e tópicos
            SentimentScore.java                                   # Value object para pontuação de sentimento
            SentimentTrends.java                                  # Value object para tendências temporais de sentimentos
            TopicCount.java                                       # Value object para contagem de tópicos
          counter/
            FeedbackCounter.java                                  # Interface para contagem de feedbacks (port)
            SentimentScoreCounter.java                            # Interface para cálculo de scores médios (port)
            DistinctTopicsCounter.java                            # Interface para contagem de tópicos distintos (port)
          resolver/
            RecentFeedbacksResolver.java                          # Interface para resolver feedbacks recentes (port)
            SentimentDistributionResolver.java                    # Interface para resolver distribuição de sentimentos (port)
            SentimentTrendsResolver.java                          # Interface para resolver tendências temporais (port)
            TopicCountsResolver.java                              # Interface para resolver contagens de tópicos (port)
          service/
            FeedbackStore.java                                    # Interface do repositório de feedback (port)
            FeedbackEventPublisher.java                           # Interface para publicação de eventos (port)
            FeedbackRegistration.java                             # Serviço de domínio: persiste feedback e publica evento
            FeedbackSentimentsRegistration.java                   # Serviço: processa feedback recebido e registra sentimentos
            FeedbackTopicsRegistration.java                       # Serviço: processa sentimentos analisados e registra tópicos
            FeedbackSentimentScoreAnalyzer.java                   # Interface para analisador de sentimentos (port)
            FeedbackTopicClassifier.java                          # Interface para classificador de tópicos (port)
        infrastructure/
          adapter/
            web/
              ingestion/
                FeedbackController.java                           # Controller REST: expõe POST /feedbacks
                dto/
                  FeedbackRequest.java                            # DTO de entrada (comentário)
                  FeedbackResponse.java                           # DTO de saída (id do feedback criado)
              dashboard/
                DashboardController.java                          # Controller REST: expõe endpoints de agregação e SSE
                SseClientRegistry.java                            # Gerencia instâncias SseEmitter (clientes SSE)
                dto/
                  DashboardMetricsResponse.java                   # DTO de métricas gerais do dashboard
                  SentimentDistributionResponse.java              # DTO de distribuição de sentimentos
                  TopicCountResponse.java                         # DTO de contagens de tópicos
                  RecentFeedbackResponse.java                     # DTO de feedbacks recentes
                  TrendResponse.java                              # DTO de tendências temporais
                  FeedbackProcessed.java                          # DTO do evento SSE de feedback processado
                  TimeFilterParams.java                           # DTO para parâmetros de filtro temporal
            event/
              SpringFeedbackEventHandler.java                     # Listeners Spring que gravam eventos na outbox
              SpringFeedbackEventPublisher.java                   # Publicador de eventos via ApplicationEventPublisher
            messaging/
              FeedbackReceivedEventConsumer.java                  # Consumer RabbitMQ para eventos de feedback recebido
              FeedbackSentimentsAnalyzedEventConsumer.java        # Consumer RabbitMQ para sentimentos analisados
              FeedbackWithSentimentsAndTopicsEventConsumer.java   # Consumer RabbitMQ para eventos completos
            counter/
              jpa/
                FeedbackCounterJpaAdapter.java                    # Adaptador JPA para contagem de feedbacks
                SentimentScoreCounterJpaAdapter.java              # Adaptador JPA para scores de sentimento
                DistinctTopicsCounterJpaAdapter.java              # Adaptador JPA para tópicos distintos
            resolver/
              jpa/
                RecentFeedbacksResolverJpaAdapter.java            # Adaptador JPA para feedbacks recentes
                SentimentDistributionResolverJpaAdapter.java      # Adaptador JPA para distribuição de sentimentos
                SentimentTrendsResolverJpaAdapter.java            # Adaptador JPA para tendências temporais
                TopicCountsResolverJpaAdapter.java                # Adaptador JPA para contagens de tópicos
            persistence/
              jpa/
                FeedbackJpaEntity.java                            # Entidade JPA mapeando tabela feedbacks
                FeedbackSentimentScoreJpaEntity.java              # Entidade JPA para feedbacks_sentiments_scores
                FeedbackTopicJpaEntity.java                       # Entidade JPA para feedbacks_topics
                OutboxEvent.java                                  # Entidade JPA para tabela outbox (padrão Outbox)
                OutboxEventRepository.java                        # Repositório Spring Data para eventos outbox
                SpringDataFeedbackRepository.java                 # Repositório Spring Data para feedbacks
                SpringDataFeedbackSentimentScoreRepository.java   # Repositório Spring Data para scores
                SpringDataFeedbackTopicRepository.java            # Repositório Spring Data para tópicos
            service/
              SimpleFeedbackSentimentScoreAnalyzer.java           # Implementação do analisador de sentimentos (sentiment-rules.json)
              SimpleFeedbackTopicClassifier.java                  # Implementação do classificador de tópicos (topics.json)
              OutboxEventService.java                             # Scheduler que drena eventos da outbox para RabbitMQ
          config/
            DomainConfig.java                                     # Configuração de beans de domínio
            RabbitTopologyConfig.java                             # Configuração de exchanges, queues e bindings
            GlobalExceptionHandler.java                           # Tratamento global de exceções
            OpenApiConfig.java                                    # Configuração do Springdoc OpenAPI
    resources/
      application.yml                                             # Configurações de datasource, logs, RabbitMQ e mensageria
      db/migration/
        V1__initial_schema.sql                                    # Script Flyway criando tabelas feedbacks, feedbacks_sentiments_scores, feedbacks_topics
        V2__add_indices.sql                                       # Script Flyway adicionando índices nas tabelas
        V3__add_timestamps_feedbacks.sql                          # Script Flyway adicionando timestamps nas tabelas de feedbacks
        V4__add_outbox_table.sql                                  # Script Flyway criando tabela outbox para padrão Outbox
      static/
        index.html                                                # Dashboard estático (frontend SSE)
        dashboard.js                                              # Lógica JavaScript do dashboard
      sentiment-rules.json                                        # Regras de análise de sentimentos
      topics.json                                                 # Definições de tópicos e palavras-chave para classificação
```

---

## Modelo Relacional e Fluxo de Processamento

O PolyAnalyzer armazena informações de **feedbacks**, suas **pontuações de sentimento** e **tópicos identificados**, além de utilizar uma **tabela outbox** para garantir consistência transacional na publicação de eventos.  
O relacionamento entre as tabelas é 1:N — um feedback pode ter múltiplos sentimentos calculados e múltiplos tópicos classificados.

### Diagrama ER (Entidade-Relacionamento)

```mermaid
erDiagram
    feedbacks {
        id BINARY16 PK
        comment VARCHAR4000 "NOT NULL"
        submitted_at TIMESTAMP6 "NOT NULL"
        sentiments_analyzed_at TIMESTAMP6 "NULL"
        topics_classified_at TIMESTAMP6 "NULL"
        processed_at TIMESTAMP6 "NULL"
    }
    feedbacks_sentiments_scores {
        id BINARY16 PK
        feedback_id BINARY16 FK "NOT NULL"
        sentiment VARCHAR64 "NOT NULL"
        percentage DECIMAL5_2 "NOT NULL"
        processed_at TIMESTAMP6 "NOT NULL"
    }
    feedbacks_topics {
        id BINARY16 PK
        feedback_id BINARY16 FK "NOT NULL"
        topic VARCHAR64 "NOT NULL"
        processed_at TIMESTAMP6 "NOT NULL"
    }
    feedbacks ||--o{ feedbacks_sentiments_scores : has
    feedbacks ||--o{ feedbacks_topics : has
    
    outbox {
        id BINARY16 PK
        event_type VARCHAR255 "NOT NULL"
        payload LONGTEXT "NOT NULL"
        occurred_at TIMESTAMP6 "NOT NULL"
        published_at TIMESTAMP6 "NULL"
    }
```

**Resumo:**
- `feedbacks`: armazena o texto original submetido.  
- `feedbacks_sentiments_scores`: contém o **percentual de cada sentimento identificado dinamicamente** segundo as regras em `sentiment-rules.json`.  
- `feedbacks_topics`: registra os tópicos classificados para cada feedback.  
- `outbox`: implementa o **padrão Outbox** para garantir publicação confiável de eventos no RabbitMQ com consistência transacional.
  - `event_type`: tipo do evento (FEEDBACK_RECEIVED, SENTIMENTS_ANALYZED)
  - `payload`: dados serializados do evento em JSON (LONGTEXT)
  - `published_at`: timestamp de quando foi publicado no RabbitMQ
- Cada *feedback* gera um ou mais *scores* e *tópicos*, refletindo o resultado do pipeline de processamento.

---

## Padrão Outbox e Garantias de Entrega

O PolyAnalyzer implementa o **padrão Outbox** para garantir que eventos sejam publicados de forma confiável no RabbitMQ, mesmo em caso de falhas.

### Como funciona:

1. **Escrita Transacional**: Quando um agregado é modificado (ex: feedback criado), o evento é salvo na tabela `outbox` **na mesma transação** da entidade de negócio (via `@TransactionalEventListener(BEFORE_COMMIT)`).
2. **Publicação Assíncrona**: Um scheduler (`OutboxEventPublisher`) periodicamente:
   - Reivindica um lote de eventos não publicados
   - Publica cada evento no RabbitMQ
   - Marca como publicado após confirmação
3. **Processamento Garantido**: Consumers RabbitMQ processam os eventos e marcam como processados na tabela `outbox`.
4. **Retry Automático**: Eventos com falha são automaticamente reprocessados em tentativas subsequentes.

**Configurações:**
- Batch size: 100 eventos por vez (`app.messaging.outbox-batch-size`)
- Threshold para publicação: 50 eventos (`app.messaging.outbox-threshold-to-publish`)
- Delay entre execuções: 1000ms (`app.messaging.outbox-publisher-delay-ms`)
- ACK automático no RabbitMQ com concorrência controlada

---

## Arquitetura de Mensageria com RabbitMQ

O sistema utiliza **RabbitMQ** como message broker para comunicação assíncrona entre componentes.

### Topologia:

- **Exchange**: `poly.feedback` (tipo: Direct)
- **Filas**:
  - `feedback.received.queue`: eventos de feedback recebido
  - `sentiments.analyzed.queue`: eventos de sentimentos analisados
  - `sentiments.analyzed.and.topics.classified.queue`: eventos de processamento completo
- **Routing Keys**:
  - `feedback.received.routing.key`
  - `sentiments.analyzed.routing.key`
  - `sentiments.analyzed.and.topics.classified.routing.key`

### Consumers:

- **FeedbackReceivedEventConsumer**: Processa feedbacks recebidos e aciona análise de sentimentos
- **FeedbackSentimentsAnalyzedEventConsumer**: Processa sentimentos analisados e aciona classificação de tópicos
- **FeedbackWithSentimentsAndTopicsEventConsumer**: Processa eventos de feedback com análise completa

### Garantias:

- **ACK Automático**: Mensagens são confirmadas automaticamente após processamento
- **Concorrência**: 3-8 consumers paralelos por fila
- **Prefetch**: 1 mensagem por consumer para controle granular

---

## Diagrama de Sequência — Fluxo de Processamento com Outbox e RabbitMQ

O diagrama abaixo representa o **fluxo completo de processamento** de um feedback, desde a submissão HTTP até a emissão do evento SSE que atualiza o dashboard, incluindo o padrão Outbox e mensageria RabbitMQ.

```mermaid
sequenceDiagram
    box "Ingestão e Processamento de Feedbacks"
    participant Client as Usuário
    participant FeedbackController
    participant FeedbackRegistration
    participant OutboxPublisher as OutboxEventService
    participant MySQL as MySQL
    participant RabbitMQ
    participant FeedbackConsumer as FeedbackReceivedEventConsumer
    participant SentimentsService as FeedbackSentimentsRegistration
    participant SentimentsConsumer as FeedbackSentimentsAnalyzedEventConsumer
    participant TopicsService as FeedbackTopicsRegistration
    participant DashboardSSE as DashboardStreamController
    end

    box "Acompanhamento pelo Analista de Dados"
    participant Dashboard as DashboardController
    participant Analista as Analista de Dados
    end 

    Client->>FeedbackController: POST /feedbacks
    FeedbackController->>FeedbackRegistration: registerFeedback

    Note over FeedbackRegistration,MySQL: Transação 1 início
    FeedbackRegistration->>MySQL: save feedback
    FeedbackRegistration->>MySQL: save event FEEDBACK_RECEIVED (BEFORE_COMMIT)
    Note over FeedbackRegistration,MySQL: Transação 1 commit

    OutboxPublisher->>MySQL: claim batch
    OutboxPublisher->>RabbitMQ: publish FEEDBACK_RECEIVED

    RabbitMQ->>FeedbackConsumer: deliver FEEDBACK_RECEIVED

    Note over FeedbackConsumer,MySQL: Transação 2 início
    FeedbackConsumer->>SentimentsService: analyzeAndRegister
    FeedbackConsumer->>MySQL: mark FEEDBACK_RECEIVED as processed
    Note over FeedbackConsumer,MySQL: Transação 2 commit
    FeedbackConsumer->>RabbitMQ: ACK message

    OutboxPublisher->>MySQL: claim batch
    OutboxPublisher->>RabbitMQ: publish SENTIMENTS_ANALYZED

    RabbitMQ->>SentimentsConsumer: deliver SENTIMENTS_ANALYZED

    Note over SentimentsConsumer,TopicsService: Transação 3 início
    SentimentsConsumer->>TopicsService: classifyAndRegister
    TopicsService->>DashboardSSE: publish domain event
    SentimentsConsumer->>MySQL: mark SENTIMENTS_ANALYZED as processed
    Note over SentimentsConsumer,TopicsService: Transação 3 commit
    SentimentsConsumer->>RabbitMQ: ACK message
    DashboardSSE->>Dashboard: SSE event feedback-processed
    Dashboard-->>Analista: SSE event feedback-processed
```

### Etapas resumidas (versão revisada e agnóstica de sentimentos)

1. O **cliente envia um feedback** (`POST /feedbacks`).  
2. O feedback é **persistido** e um **evento de domínio** (`FEEDBACK_RECEIVED`) é gravado na **tabela outbox** na mesma transação.  
3. O **scheduler** (`OutboxEventService`) publica os eventos no **RabbitMQ** (fila `feedback.received.queue`).  
4. O **consumer** `FeedbackReceivedEventConsumer` recebe a mensagem e:
   - Aciona o `FeedbackSentimentsRegistration` para **analisar sentimentos** e **persistir os scores**  
   - Grava um novo evento `SENTIMENTS_ANALYZED` na tabela outbox  
   - Marca o evento original como **processado** e envia **ACK**  
5. O **scheduler** publica o evento `SENTIMENTS_ANALYZED` (fila `sentiments.analyzed.queue`).  
6. O **consumer** `FeedbackSentimentsAnalyzedEventConsumer` recebe a mensagem e:
   - Aciona o `FeedbackTopicsRegistration` para **classificar tópicos** e **persisti-los**  
   - Marca o evento como **processado** e envia **ACK**  
7. O **Dashboard SSE** recebe o evento final de domínio e o **SseClientRegistry** o transmite a todos os clientes.

---

## Dashboard Interativo em Tempo Real

O PolyAnalyzer disponibiliza um **dashboard web interativo** acessível em `http://localhost:8080/` que oferece visualização em tempo real dos feedbacks processados.

### Características do Dashboard

**KPIs em Destaque:**
- Total de feedbacks recebidos
- Número de tópicos distintos identificados
- Média percentual de sentimentos
- Status da conexão SSE (online/offline)

**Visualizações Gráficas (Chart.js):**
- **Distribuição de Sentimentos**: Gráfico de pizza (Pie) mostrando a média percentual por tipo de sentimento
- **Tópicos Mais Mencionados**: Gráfico de barras
- **Tendência Temporal**: Gráfico de linha mostrando a evolução diária dos sentimentos ao longo do tempo
- **Feed de Feedbacks Recentes**: Lista atualizada em tempo real dos últimos feedbacks processados

**Funcionalidades Extras:**
- Alternância de tema (claro/escuro) com persistência local
- Seleção de fonte de dados (API real ou mock para demonstração)
- Botão de atualização manual para recarregar todos os dados
- Atualização automática via SSE quando novos feedbacks são processados

### Arquitetura do Dashboard

```mermaid
graph 
  A[ Dashboard HTML/JS ] -->|1. Carrega dados iniciais| B[ Endpoints REST ]
  A -->|2. Conecta via SSE| C[ /dashboard/stream ]
  D[ Novo Feedback ] -->|POST| E[ FeedbackController ]
  E -->|Processamento| F[ Pipeline Outbox + RabbitMQ ]
  F -->|Evento Final| G[ DashboardStreamController ]
  G -->|SSE Event| C
  C -->|3. Atualiza UI| A
```

**Fluxo de Operação:**

1. **Carregamento Inicial**: Dashboard faz requisições paralelas para todos os endpoints REST (`/dashboard/metrics`, `/dashboard/sentiments`, `/dashboard/topics`, `/dashboard/trends`, `/dashboard/recent`) para popular os gráficos e KPIs
2. **Conexão SSE**: Estabelece uma conexão persistente com `/dashboard/stream` para receber notificações em tempo real
3. **Processamento de Evento**: Quando um novo feedback é completamente processado (sentimentos analisados + tópicos classificados), o servidor emite um evento SSE `feedback-processed`
4. **Atualização Automática**: O dashboard captura o evento e:
   - Adiciona o novo feedback ao topo do feed
   - Incrementa os KPIs relevantes
   - Recarrega os gráficos com dados atualizados via chamadas aos endpoints REST

---

## API REST — Endpoints Disponíveis

### Ingestão de Feedbacks

#### `POST /feedbacks`
Submete um novo feedback para processamento assíncrono.

**Request Body:**
```json
{
  "comment": "O aplicativo está muito lento ao carregar a tela inicial"
}
```

**Validações:**
- `comment` é obrigatório e não pode ser vazio
- Retorna `400 Bad Request` com detalhes de erro se a validação falhar

**Response:** `201 Created`
```json
{
  "id": "5a0d8c6c-3af6-4af7-9c52-7e4a8d7e5e19"
}
```

**Headers:**
- `Location: /feedbacks/5a0d8c6c-3af6-4af7-9c52-7e4a8d7e5e19`

---

### Endpoints do Dashboard (Dados Agregados)

#### `GET /dashboard/metrics`
Retorna métricas gerais do sistema.

**Response:** `200 OK`
```json
{
  "totalFeedbacks": 1523,
  "distinctTopics": 12,
  "avgSentimentPercentage": 62.45
}
```

---

#### `GET /dashboard/sentiments`
Retorna a distribuição média de sentimentos identificados.

**Response:** `200 OK`
```json
{
  "data": [
    { "sentiment": "POSITIVE", "avgPercentage": 45.67 },
    { "sentiment": "NEUTRAL", "avgPercentage": 32.10 },
    { "sentiment": "NEGATIVE", "avgPercentage": 22.23 }
  ]
}
```

> Os sentimentos retornados são **dinâmicos** e definidos no arquivo `sentiment-rules.json`. O sistema calcula a média dos percentuais de todos os feedbacks processados para cada tipo de sentimento.

---

#### `GET /dashboard/topics`
Retorna a contagem de feedbacks por tópico, ordenada por frequência (decrescente).

**Response:** `200 OK`
```json
{
  "data": [
    { "topic": "performance", "count": 342 },
    { "topic": "usabilidade", "count": 298 },
    { "topic": "suporte", "count": 187 },
    { "topic": "funcionalidade", "count": 156 }
  ]
}
```

> Os tópicos são classificados conforme as regras definidas em `topics.json`.

---

#### `GET /dashboard/recent`
Retorna os feedbacks mais recentes com análise completa (sentimentos e tópicos).

**Response:** `200 OK`
```json
{
  "data": [
    {
      "id": "uuid-aqui",
      "comment": "Adorei a nova funcionalidade de busca avançada!",
      "sentiments": {
        "POSITIVE": 85.5,
        "NEUTRAL": 14.5,
        "NEGATIVE": 0.0
      },
      "topics": ["funcionalidade", "satisfacao"]
    },
    {
      "id": "outro-uuid",
      "comment": "O app trava constantemente",
      "sentiments": {
        "NEGATIVE": 78.3,
        "NEUTRAL": 21.7
      },
      "topics": ["performance", "bugs"]
    }
  ]
}
```

---

#### `GET /dashboard/trends`
Retorna tendências temporais de sentimentos com agregação diária.

**Response:** `200 OK`
```json
{
  "data": [
    {
      "datetime": "2025-11-03T00:00:00",
      "sentiment": "POSITIVE",
      "avgPercentage": 48.32
    },
    {
      "datetime": "2025-11-03T00:00:00",
      "sentiment": "NEGATIVE",
      "avgPercentage": 25.11
    },
    {
      "datetime": "2025-11-04T00:00:00",
      "sentiment": "POSITIVE",
      "avgPercentage": 52.18
    }
  ]
}
```

> Útil para visualizar a evolução dos sentimentos ao longo do tempo e identificar padrões ou anomalias.

---

### Server-Sent Events (SSE)

#### `GET /dashboard/stream`
Estabelece uma conexão SSE para receber notificações de feedbacks processados em tempo real.

**Content-Type:** `text/event-stream`

**Response:** Stream contínuo (`200 OK`)

**Evento Emitido:** `feedback-processed`

**Payload do Evento:**
```json
{
  "feedbackId": "5a0d8c6c-3af6-4af7-9c52-7e4a8d7e5e19",
  "comment": "O aplicativo está muito lento",
  "submittedAt": "2025-11-04T10:30:45",
  "sentiments": {
    "NEGATIVE": 45.8,
    "NEUTRAL": 35.2,
    "POSITIVE": 19.0
  },
  "topics": ["performance", "usabilidade"]
}
```

**Exemplo de Consumo (JavaScript):**
```javascript
const eventSource = new EventSource('http://localhost:8080/dashboard/stream');

eventSource.addEventListener('feedback-processed', (event) => {
  const data = JSON.parse(event.data);
  console.log('Novo feedback processado:', data);
  
  // Atualizar UI dinamicamente
  updateDashboard(data);
});

eventSource.onerror = (error) => {
  console.error('Erro na conexão SSE:', error);
  eventSource.close();
};
```

**Características:**
- Conexão persistente mantida pelo servidor
- Reconexão automática em caso de falha (comportamento padrão do EventSource)
- Gerenciamento de múltiplos clientes via `SseClientRegistry`
- Eventos emitidos apenas após o processamento completo (sentimentos + tópicos)

---

### Arquitetura C4 Model - Nível 1 contexto do sistema
```mermaid
graph LR

    Usuario[Usuário]
    PolyAnalyzerApplication[PolyAnalyzer Application]
    MySQL[MySQL Database]
    RabbitMQ[RabbitMQ Broker]
    Dashboard[Dashboard Web Application]
    Analista[Analista de Dados] 

    Usuario -->|submete feedback| PolyAnalyzerApplication
    PolyAnalyzerApplication -->|persiste dados e outbox| MySQL
    PolyAnalyzerApplication -->|publica e consome eventos| RabbitMQ
    PolyAnalyzerApplication -->|REST API + SSE| Dashboard
    Analista -->|visualiza| Dashboard
```


## Arquitetura C4 Model — Nível de Container

```mermaid
graph TB
  subgraph PolyAnalyzerSystem[ PolyAnalyzer System ]
    WEB[ Web Browser - Dashboard HTML/JS ]
    API[ Spring Boot Application - Java 21 ]
    DB[( MySQL Database - Feedbacks Scores Topics Outbox )]
    MQ[ RabbitMQ - Message Broker ]
  end
  
  USER[Usuário] -->|Submete feedback| API
  Analista[ Analista de dados ] -->|Acessa dashboard| WEB
  API -->|Queries e Persiste transações com outbox| DB
  API -->|Publica eventos via scheduler| MQ
  API -->|Consome eventos assíncronos| MQ
  WEB -->|REST API + SSE| API
  
  style API fill:#7c5cff,color:#fff
  style DB fill:#3dd9b6,color:#000
  style WEB fill:#ff8a5b,color:#fff
  style MQ fill:#ff6600,color:#fff
```

**Componentes:**
- **Web Browser**: Frontend estático (HTML/JS puro) servido pela própria aplicação Spring Boot
- **Spring Boot Application**: Backend que processa feedbacks, analisa sentimentos/tópicos, gerencia Outbox Pattern e consome/publica eventos no RabbitMQ
- **MySQL Database**: Persistência de feedbacks, scores de sentimento, tópicos classificados e tabela outbox para garantia de entrega
- **RabbitMQ**: Message broker para comunicação assíncrona entre componentes via filas (feedback.received.queue, sentiments.analyzed.queue)

---

## Observações e Notas Operacionais
- Console do RabbitMQ: http://localhost:15672 (usuário/senha: polyanalyzer/polyanalyzer)
- Propriedades de tuning:
  - `app.messaging.outbox-batch-size`: 100
  - `app.messaging.outbox-threshold-to-publish`: 50
  - `app.messaging.outbox-publisher-delay-ms`: 1000ms
  - `spring.rabbitmq.listener.simple.concurrency`: 3
  - `spring.rabbitmq.listener.simple.max-concurrency`: 8
  - `spring.rabbitmq.listener.simple.prefetch`: 1
  - `spring.rabbitmq.listener.simple.acknowledge-mode`: auto
- Pool Hikari: `spring.datasource.hikari.maximum-pool-size: 600`
- Virtual Threads: Habilitado via `spring.threads.virtual.enabled: true`
- Spring DevTools:
  - Hot reload habilitado para `src/main/java` e `src/main/resources`
  - Poll interval: 1000ms, Quiet period: 400ms
  - LiveReload habilitado para atualização automática do navegador
- Arquivos de configuração externos:
  - `sentiment-rules.json`: Regras dinâmicas de análise de sentimentos (POSITIVE, NEGATIVE, NEUTRAL)
  - `topics.json`: Definições de tópicos com palavras-chave (usabilidade, desempenho, geolocalização, etc.)
