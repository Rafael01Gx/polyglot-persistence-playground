# Guia de Testes de Performance com K6

Este guia descreve como executar testes de performance nos endpoints REST do dashboard do PolyAnalyzer usando K6. Ele cobre o web dashboard embutido do K6 e uma opção avançada com InfluxDB + Grafana para armazenar e visualizar resultados historicamente.

## 📋 Sumário

- [Pré-requisitos](#pré-requisitos)
- [Endpoints testados](#endpoints-testados)
- [Início rápido](#início-rápido)
- [Usando o K6 Web Dashboard](#usando-o-k6-web-dashboard)
- [Configuração avançada: InfluxDB + Grafana](#configuração-avançada-influxdb--grafana)
- [Cenários de teste](#cenários-de-teste)
- [Time Filter (Filtro de Tempo)](#️-time-filter-filtro-de-tempo)
- [Opções de configuração](#opções-de-configuração)
- [Entendendo os resultados](#entendendo-os-resultados)
- [Limiar de performance (thresholds)](#limiar-de-performance-thresholds)
- [Uso avançado](#uso-avançado)

---

## Pré-requisitos

### 1. Instalar o K6

**Linux (Debian/Ubuntu):**
```bash
sudo gpg -k
sudo gpg --no-default-keyring --keyring /usr/share/keyrings/k6-archive-keyring.gpg --keyserver hkp://keyserver.ubuntu.com:80 --recv-keys C5AD17C747E3415A3642D57D77C6C491D6AC1D69
echo "deb [signed-by=/usr/share/keyrings/k6-archive-keyring.gpg] https://dl.k6.io/deb stable main" | sudo tee /etc/apt/sources.list.d/k6.list
sudo apt-get update
sudo apt-get install k6
```

**macOS:**
```bash
brew install k6
```

**Windows (Chocolatey):**
```powershell
choco install k6
```

Verifique a instalação:
```bash
k6 version
```

### 2. Garanta que a aplicação esteja rodando

Certifique-se que o PolyAnalyzer esteja acessível (padrão: `http://localhost:8080`) ou ajuste `BASE_URL` conforme necessário.

```bash
# Com Docker Compose
docker-compose up -d

# Ou com Maven
mvn spring-boot:run
```

---

## Endpoints testados

O script de teste foca nos seguintes endpoints do dashboard:

| Endpoint | Método | Descrição | Frequência |
|---|---:|---|---:|
| `/dashboard/metrics` | GET | Métricas gerais (contagens, tópicos, média de sentimento) | a cada 5s |
| `/dashboard/sentiments` | GET | Distribuição de sentimentos | a cada 5s |
| `/dashboard/topics` | GET | Contagem de tópicos | a cada 5s |
| `/dashboard/recent` | GET | Feedbacks recentes com sentimentos e tópicos | a cada 5s |
| `/dashboard/trends` | GET | Tendências de sentimento ao longo do tempo | a cada 5s |

Observação: cada Virtual User (VU) consulta os 5 endpoints em sequência com intervalo fixo de 5 segundos, simulando o comportamento de um dashboard que atualiza todos os dados periodicamente.

---

## Início rápido

### Executar com as configurações padrão

```bash
k6 run poly-k6-dashboard-performance.js
```

Configuração padrão:
- VUs: 10
- Duração: 30s
- Cenário: normal (ramp-up)

### Executar com configurações customizadas

```bash
# Teste leve: 5 VUs por 1 minuto
k6 run -e VUS=5 -e DURATION=1m -e SCENARIO=light poly-k6-dashboard-performance.js

# Teste pesado: 50 VUs por 5 minutos
k6 run -e VUS=50 -e DURATION=5m -e SCENARIO=stress poly-k6-dashboard-performance.js
```

---

## Usando o K6 Web Dashboard (recomendado)

O K6 fornece um web dashboard em tempo real que facilita a análise durante a execução do teste. Recomendamos usar esta opção para inspeção interativa.

```bash
k6 run --out web-dashboard poly-k6-dashboard-performance.js
```

Isso irá:
1. Iniciar o teste
2. Subir um servidor web local para o dashboard
3. Abrir o navegador automaticamente (quando suportado)
4. Exibir métricas, gráficos e percentis em tempo real

O dashboard mostra:
- 📊 Taxa de requisições e tempos de resposta
- 📈 Percentis de latência (p50, p90, p95, p99)
- ⚠️ Taxa de erros e checks falhos
- 🎯 Violações de thresholds
- 📉 Gráficos detalhados por métrica
- 🧩 Quebra por endpoint (métricas customizadas)

### Visualizando gráficos de latência por endpoint

O web dashboard cria automaticamente gráficos separados para cada métrica customizada. Para visualizá-los:

1. Execute o teste com o web dashboard:
```bash
k6 run --out web-dashboard poly-k6-dashboard-performance.js
```
2. Abra a seção "Metrics" no dashboard
3. Localize as métricas:
	 - `dashboard_metrics_latency` — latência de `/dashboard/metrics`
	 - `dashboard_sentiments_latency` — latência de `/dashboard/sentiments`
	 - `dashboard_topics_latency` — latência de `/dashboard/topics`
	 - `dashboard_recent_latency` — latência de `/dashboard/recent`
	 - `dashboard_trends_latency` — latência de `/dashboard/trends`
4. Clique em qualquer métrica para ver:
	 - Série temporal em tempo real
	 - Mínimo, máximo, média e mediana
	 - Percentis (p90, p95, p99)
	 - Zoom interativo
5. (Opcional) filtre pelo `name` tag em `http_req_duration` para isolar endpoints específicos

Dica: abra em tela cheia e coloque múltiplos gráficos lado a lado para comparar endpoints em tempo real.

---

## Configuração avançada: InfluxDB + Grafana

Para persistência e visualizações avançadas (comparação histórica), utilize InfluxDB + Grafana via Docker Compose, que já está preparado no diretório `perform-tests`.

### Por que usar InfluxDB + Grafana?

- Dashboards personalizáveis com gráficos por endpoint
- Armazenamento persistente (semanas/meses)
- Comparação histórica entre execuções
- Filtros por endpoint, tags e intervalos
- Análise detalhada (zoom/pan)
- Atualização em tempo real durante a execução

### Passo a passo

#### 1) Subir InfluxDB + Grafana

```bash
cd perform-tests
docker-compose up -d
```

Acompanhe os logs (opcional):

```bash
docker-compose logs -f
# Ctrl+C para interromper a visualização
```

Serviços:
- InfluxDB: http://localhost:8086
- Grafana: http://localhost:3000

#### 2) Enviar métricas do K6 para o InfluxDB

```bash
# No diretório perform-tests
k6 run --out influxdb=http://localhost:8086/k6 poly-k6-dashboard-performance.js
```

Ou com parâmetros customizados:

```bash
k6 run \
	--out influxdb=http://localhost:8086/k6 \
	-e VUS=50 \
	-e DURATION=5m \
	-e SCENARIO=normal \
	poly-k6-dashboard-performance.js
```

#### 3) Ver resultados no Grafana

1. Abra http://localhost:3000
2. O dashboard "K6 Dashboard Performance Tests" deve carregar automaticamente
3. O datasource do InfluxDB e o dashboard são provisionados automaticamente

#### 4) Explorar o dashboard

Painéis incluídos:
- Percentis de duração das requisições (p50, p90, p95, p99)
- Gauge de Virtual Users (VUs ativos)
- Taxa de checks com sucesso
- Request Rate (req/s)
- 5 painéis por endpoint (média, p90, p95): metrics, sentiments, topics, recent, trends

Cada painel apresenta:
- Gráfico de linha de latência ao longo do tempo
- Thresholds coloridos (verde/amarelo/vermelho)
- Tabela de estatísticas (média, último, máximo)
- Auto‑refresh a cada 5s

#### 5) Parar serviços

```bash
cd perform-tests
docker-compose down
# Para remover volumes/dados também:
docker-compose down -v
```

### Recursos úteis no Grafana

- Zoom: clique e arraste para selecionar intervalo
- Pan: Shift + arrastar
- Legendas: clique para mostrar/ocultar séries
- Intervalo de tempo: canto superior direito (5m, 15m, 1h...)
- Exportar: compartilhar ou exportar JSON

### Rodando múltiplos testes

1. Rode um baseline
2. Aplique otimizações
3. Rode novamente
4. Compare no Grafana selecionando janelas de tempo diferentes

### Solução de problemas (InfluxDB + Grafana)

**Dashboard vazio no Grafana**

```bash
curl "http://localhost:8086/query?db=k6&q=SHOW+MEASUREMENTS"
# Deve listar métricas como dashboard_metrics_latency, etc.
```

**Sem conexão com InfluxDB**

```bash
docker-compose ps
docker-compose restart
```

**Dashboard não carregou automaticamente**

1. Grafana → Dashboards → Browse
2. Procure por "K6 Dashboard Performance Tests" e abra manualmente

### Exportar resultados

```bash
# JSON
k6 run --out json=results.json poly-k6-dashboard-performance.js

# InfluxDB + Grafana
k6 run --out influxdb=http://localhost:8086/k6 poly-k6-dashboard-performance.js
```

### Opção: K6 Cloud (SaaS)

Para análises na nuvem e colaboração em equipe:

```bash
# Login no K6 Cloud (há plano gratuito)
k6 login cloud

# Enviar execução para o K6 Cloud
k6 run --out cloud poly-k6-dashboard-performance.js
```

### Comando recomendado para testes locais

```bash
# Web dashboard + salvar resultados localmente
k6 run --out web-dashboard --out json=results.json poly-k6-dashboard-performance.js
```

---

## Cenários de teste

O script inclui 4 cenários pré-definidos:

### 1. Teste de carga leve
Constante e baixo tráfego — bom para medir baseline.

```bash
k6 run -e SCENARIO=light -e VUS=5 poly-k6-dashboard-performance.js
```

Comportamento: mantém carga constante com ~30% dos VUs especificados (mínimo 1).

### 2. Teste normal (padrão)
Ramp-up gradual para simular crescimento realista de tráfego.

```bash
k6 run -e SCENARIO=normal -e VUS=20 -e DURATION=2m poly-k6-dashboard-performance.js
```

Comportamento típico:
- 30s: ramp-up de 0 a 20 VUs
- 2m: manter 20 VUs
- 30s: ramp-down para 0

### 3. Teste de stress
Aumenta progressivamente a carga para identificar limites.

```bash
k6 run -e SCENARIO=stress -e VUS=30 poly-k6-dashboard-performance.js
```

### 4. Teste de spike
Picos súbitos para avaliar resiliência.

```bash
k6 run -e SCENARIO=spike -e VUS=20 poly-k6-dashboard-performance.js
```

---

## ⏱️ Time Filter (Filtro de Tempo)

O script suporta filtros de tempo para testar o comportamento dos endpoints com diferentes janelas temporais, seguindo o mesmo padrão do dashboard web.

### Opções de filtro disponíveis

| Filtro | Descrição | Exemplo de uso |
|--------|-----------|----------------|
| `all` | Sem filtro (padrão) - retorna todos os dados | `-e TIME_FILTER_TYPE=all` |
| `5s` | Últimos 5 segundos | `-e TIME_FILTER_TYPE=5s` |
| `10s` | Últimos 10 segundos | `-e TIME_FILTER_TYPE=10s` |
| `30s` | Últimos 30 segundos | `-e TIME_FILTER_TYPE=30s` |
| `1m` | Último 1 minuto | `-e TIME_FILTER_TYPE=1m` |
| `5m` | Últimos 5 minutos | `-e TIME_FILTER_TYPE=5m` |
| `10m` | Últimos 10 minutos | `-e TIME_FILTER_TYPE=10m` |
| `custom` | Intervalo personalizado | `-e TIME_FILTER_TYPE=custom -e TIME_FILTER_START="2025-12-02T10:00:00Z" -e TIME_FILTER_END="2025-12-02T11:00:00Z"` |

### Exemplos de uso

#### Teste com filtro de últimos 30 segundos
```bash
k6 run \
  --out web-dashboard \
  -e TIME_FILTER_TYPE=30s \
  -e VUS=10 \
  -e DURATION=2m \
  poly-k6-dashboard-performance.js
```

#### Teste com filtro de últimos 5 minutos
```bash
k6 run \
  --out influxdb=http://localhost:8086/k6 \
  -e TIME_FILTER_TYPE=5m \
  -e VUS=50 \
  -e SCENARIO=stress \
  poly-k6-dashboard-performance.js
```

#### Teste com intervalo customizado
```bash
k6 run \
  --out web-dashboard \
  -e TIME_FILTER_TYPE=custom \
  -e TIME_FILTER_START="2025-12-02T10:00:00Z" \
  -e TIME_FILTER_END="2025-12-02T11:00:00Z" \
  -e VUS=20 \
  poly-k6-dashboard-performance.js
```

### Como funciona

Quando um filtro de tempo é configurado, o script adiciona parâmetros de query string às requisições:
- `?startTime=<ISO-8601-timestamp>`
- `?endTime=<ISO-8601-timestamp>`

Isso permite testar:
- ✅ Performance com diferentes volumes de dados
- ✅ Comportamento dos índices do banco de dados
- ✅ Cache e otimizações de query
- ✅ Compatibilidade com o dashboard web

---

## Opções de configuração

Todas as configurações são feitas via variáveis de ambiente:

| Variável | Descrição | Padrão | Exemplo |
|---|---|---:|---|
| `BASE_URL` | URL base da aplicação | `http://localhost:8080` | `http://192.168.1.100:8080` |
| `VUS` | Número de Virtual Users | `10` | `50` |
| `DURATION` | Duração do teste | `30s` | `5m`, `1h` |
| `SCENARIO` | Padrão de carga | `normal` | `light`, `stress`, `spike` |
| `TIME_FILTER_TYPE` | Tipo de filtro de tempo | `all` | `5s`, `10s`, `30s`, `1m`, `5m`, `10m`, `custom` |
| `TIME_FILTER_START` | Início do intervalo (para `custom`) | - | `2025-12-02T10:00:00Z` |
| `TIME_FILTER_END` | Fim do intervalo (para `custom`) | - | `2025-12-02T11:00:00Z` |

### Exemplo completo

```bash
k6 run \
	--out web-dashboard \
	-e BASE_URL=http://production.example.com:8080 \
	-e VUS=100 \
	-e DURATION=10m \
	-e SCENARIO=stress \
	-e TIME_FILTER_TYPE=5m \
	poly-k6-dashboard-performance.js
```

---

## Entendendo os resultados

### Métricas principais

Ao final do teste você verá uma saída como:

```
✓ status is 200
✓ response has body
✓ response time < 2s

checks.........................: 99.85% ✓ 2995      ✗ 5
data_received..................: 1.2 MB 20 kB/s
data_sent......................: 145 kB 2.4 kB/s
http_req_duration..............: avg=125ms min=45ms med=110ms max=980ms p(90)=210ms p(95)=285ms
http_req_failed................: 0.16%  ✓ 5         ✗ 2995
iterations.....................: 1000   16.66/s
vus............................: 10     min=10      max=10
```

Métricas críticas:

1. `http_req_duration`
- avg: tempo médio de resposta
- p(90): 90% das requisições abaixo desse tempo
- p(95): 95% das requisições abaixo desse tempo
- p(99): 99% das requisições abaixo desse tempo

Meta sugerida: p(95) < 500 ms, p(99) < 1 s

2. `http_req_failed`
- Percentual de requisições com falha (status != 2xx)

Meta sugerida: < 5%

3. Latência por endpoint (métricas customizadas)
- `dashboard_metrics_latency`: p(90) < 300ms, p(95) < 500ms
- `dashboard_sentiments_latency`: p(90) < 400ms, p(95) < 600ms
- `dashboard_topics_latency`: p(90) < 400ms, p(95) < 600ms
- `dashboard_recent_latency`: p(90) < 500ms, p(95) < 800ms
- `dashboard_trends_latency`: p(90) < 600ms, p(95) < 1000ms

4. `errors`
- Taxa de erro derivada de checks customizados

Meta sugerida: < 5%

Quando usar `--out web-dashboard` você verá também RPS, distribuição de tempos, taxa de erros ao longo do tempo, VUs ativos e quebra por endpoint.

---

## Limiar de performance (thresholds)

O script já inclui thresholds configurados; se um threshold for violado o K6 retornará código de saída != 0.

Trecho de exemplo:

```javascript
thresholds: {
		http_req_duration: ['p(95)<500', 'p(99)<1000'],
		http_req_failed: ['rate<0.05'],
		dashboard_metrics_latency: ['p(90)<300', 'p(95)<500'],
		// ... outros thresholds
}
```

### Interpretando falhas de threshold

Exemplo de saída:

```
✗ http_req_duration.....: p(95)=650ms  [FAIL: p(95)<500]
```

Significa que 95% das requisições excederam 500ms — ação recomendada: investigar consultas, índices ou escalabilidade.

---

## Uso avançado

### 1. Rodar múltiplos testes e comparar

```bash
# Teste baseline
k6 run --out json=baseline.json -e VUS=20 poly-k6-dashboard-performance.js

# Após otimização
k6 run --out json=optimized.json -e VUS=20 poly-k6-dashboard-performance.js

# Comparar (requer jq)
echo "Baseline p95:" && jq '.metrics.http_req_duration.values["p(95)"]' baseline.json
echo "Optimized p95:" && jq '.metrics.http_req_duration.values["p(95)"]' optimized.json
```

### 2. Testar apenas endpoints específicos

Edite `poly-k6-dashboard-performance.js` e ajuste os pesos (ou desative grupos) para focar em um endpoint.

Exemplo:
```javascript
const endpointWeights = {
		metrics: 0,
		sentiments: 0,
		topics: 0,
		recent: 1.0, // testar somente este endpoint
		trends: 0,
};
```

### 3. Testes contínuos (CI/CD)

Exemplo de script de CI simples que falha quando thresholds são violados:

```bash
#!/usr/bin/env bash
k6 run --quiet --out json=perf-results.json poly-k6-dashboard-performance.js
if [ $? -eq 0 ]; then
	echo "✅ Performance tests passed"; exit 0
else
	echo "❌ Performance tests failed"; exit 1
fi
```

### 4. Monitorar aplicação ao vivo

```bash
# Terminal 1: carga leve contínua
k6 run -e SCENARIO=light -e DURATION=1h poly-k6-dashboard-performance.js

# Terminal 2: logs da aplicação
docker-compose logs -f app

# Terminal 3: monitoramento de recursos
htop
```

---

## Solução de problemas

**Problema: a aplicação não está respondendo**

1. Verifique: `curl http://localhost:8080/dashboard/metrics`
2. Ajuste `BASE_URL` ao executar o K6: `k6 run -e BASE_URL=http://seu-host:porta poly-k6-dashboard-performance.js`

**Problema: taxa alta de erros**

1. Verificar logs da aplicação (`docker-compose logs -f` ou logs do app)
2. Conferir conexão com o banco
3. Reduzir VUS ou aumentar DURATION para ramp-up mais suave

**Problema: web dashboard não abre**

1. Verifique a versão do K6: `k6 version` (requer v0.40+ para o web dashboard)
2. Abra manualmente a URL exibida na saída do K6

---

## Boas práticas

1. Comece com cargas pequenas e aumente gradualmente
2. Utilize o web dashboard (`--out web-dashboard`) para obter insights em tempo real
3. Rode testes de baseline em horários de menor tráfego
4. Monitore CPU, memória e banco durante os testes
5. Compare resultados antes/depois de otimizações
6. Inclua testes de performance no pipeline de CI/CD

## Fluxo de teste — exemplo

```bash
# 1. Subir a aplicação
docker-compose up -d

# 2. Aguarde a aplicação ficar pronta
sleep 10

# 3. Baseline (carga leve)
k6 run --out web-dashboard -e SCENARIO=light -e VUS=10 -e DURATION=2m poly-k6-dashboard-performance.js

# 4. Carga normal
k6 run --out web-dashboard -e SCENARIO=normal -e VUS=50 -e DURATION=5m poly-k6-dashboard-performance.js

# 5. Estresse (para encontrar limites)
k6 run --out web-dashboard -e SCENARIO=stress -e VUS=30 poly-k6-dashboard-performance.js

# 6. Analise resultados e otimize

# 7. Re-run para validar melhorias
```

## Recursos adicionais

- [Documentação do K6](https://k6.io/docs/)
- [K6 Cloud](https://k6.io/cloud/)
- [Boas práticas de testes de performance](https://k6.io/docs/testing-guides/automated-performance-testing/)
- [Referência de métricas do K6](https://k6.io/docs/using-k6/metrics/)

---

**Bons testes! 🚀**
