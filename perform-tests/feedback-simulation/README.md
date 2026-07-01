# Simulação de Feedbacks

Este diretório contém a infraestrutura de simulação de envio de feedbacks com K6 para o endpoint REST do PolyAnalyzer.

## 📁 Conteúdo do diretório

```
perform-tests/feedback-simulation/
├── poly-k6-feedback-simulation.js        # Script de simulação K6
├── feedback-simulation.sh                # Script de início rápido com Grafana
├── README.md                             # Este arquivo
└── TESTE-DASHBOARD.md                    # Guia de teste do dashboard
```

## 🎯 O que faz este simulador

O script `poly-k6-feedback-simulation.js` simula usuários reais enviando feedbacks para o PolyAnalyzer. Ele:

- **Gera comentários realistas** combinando palavras-chave de tópicos e sentimentos
- **Envia requisições POST** para o endpoint `/feedbacks`
- **Varia a complexidade** dos comentários (1 a 3 partes por comentário)
- **Simula comportamento humano** com intervalos aleatórios de 1 a 15 segundos entre envios
- **Usa dados reais** dos arquivos `sentiment-rules.json` e `topics.json` da raiz do projeto

### Exemplo de comentário gerado:

```
desempenho ótimo; usabilidade excelente; login rápido;
```

## 🚀 Início Rápido

### Opção 1: Executar simulação básica (console)

```bash
cd perform-tests/feedback-simulation
k6 run poly-k6-feedback-simulation.js
```

Configuração padrão:
- **10 Virtual Users (VUs)**
- **Duração: 5 minutos**
- **Cenário: normal**
- **Saída: Console**

### Opção 2: Executar com Dashboard Grafana (recomendado)

#### Método A: Script Automático (mais fácil)

```bash
cd perform-tests/feedback-simulation
./feedback-simulation.sh
```

O script irá:
- ✅ Verificar pré-requisitos (Docker, K6)
- ✅ Iniciar InfluxDB + Grafana automaticamente
- ✅ Pedir configurações (VUs, duração, cenário)
- ✅ Executar a simulação
- ✅ Abrir o Grafana no navegador

#### Método B: Manual

```bash
# 1. Inicie a infraestrutura (InfluxDB + Grafana)
cd perform-tests
docker-compose up -d

# 2. Execute a simulação enviando métricas para o InfluxDB dedicado (porta 8087)
cd feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  poly-k6-feedback-simulation.js

# 3. Abra o dashboard no navegador
# http://localhost:3000
# Acesso anônimo habilitado. Se necessário: Usuário admin / Senha admin
# Dashboard: "K6 Feedback Simulation"
```

## ⚙️ Configuração

Personalize a simulação usando variáveis de ambiente:

```bash
k6 run \
  -e VUS=20 \              # Número de usuários virtuais
  -e DURATION=10m \        # Duração do teste
  -e SCENARIO=stress \     # Cenário: light, normal, stress, spike
  poly-k6-feedback-simulation.js
```

### Variáveis disponíveis

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `VUS` | `10` | Número de usuários virtuais simultâneos |
| `DURATION` | `5m` | Duração do teste (ex: 30s, 5m, 1h) |
| `SCENARIO` | `normal` | Cenário de carga (veja abaixo) |
| `BASE_URL` | `http://localhost:8080` | URL base da aplicação |

## 🎭 Cenários de Simulação

### 1. Light (Leve)
Carga leve e constante.
```bash
k6 run -e SCENARIO=light -e VUS=10 -e DURATION=2m \
  poly-k6-feedback-simulation.js
```
- VUs: 30% do valor configurado (mínimo 1)
- Execução constante

### 2. Normal (Padrão)
Rampa suave de subida/descida.
```bash
k6 run -e SCENARIO=normal -e VUS=20 -e DURATION=5m \
  poly-k6-feedback-simulation.js
```
- 30s sobe até VUS
- DURATION mantém
- 30s desce

### 3. Stress (Estresse)
Descobrir limites.
```bash
k6 run -e SCENARIO=stress -e VUS=50 \
  poly-k6-feedback-simulation.js
```
- 1m → VUS
- 3m → VUS × 2
- 2m → VUS × 3
- 1m → 0

### 4. Spike (Pico)
Picos súbitos.
```bash
k6 run -e SCENARIO=spike -e VUS=30 \
  poly-k6-feedback-simulation.js
```
- Alterna entre VUS e VUS × 5
- Dois picos de 10s

## 📊 Saídas e Visualização

### Saída padrão (console)
```bash
k6 run poly-k6-feedback-simulation.js
```

### Dashboard Web do K6
```bash
k6 run --out web-dashboard poly-k6-feedback-simulation.js
```

### Visualização avançada (InfluxDB + Grafana)

1. Subir infraestrutura (se não ativa):
```bash
cd perform-tests
docker-compose up -d
sleep 25
```
2. Executar simulador com saída InfluxDB dedicada (porta 8087):
```bash
cd perform-tests/feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  poly-k6-feedback-simulation.js
```
3. Abrir Grafana: http://localhost:3000 (acesso anônimo / admin:admin se requisitado)
4. Dashboard: "K6 Feedback Simulation" (auto-provisionado)

## 📈 Métricas dos Painéis

- Percentis (p50, p90, p95, p99) de `http_req_duration`
- Usuários virtuais (`vus`)
- Taxa de sucesso (`checks` → %)
- Taxa de submissão (`http_reqs` derivado por segundo)
- Total de iterações (`iterations` cumulativo)
- Falhas HTTP (% `http_req_failed`)
- Duração média/mínima/máxima (`http_req_duration`)

## 📈 Métricas do Script

- `http_req_duration`
- `http_req_failed`
- `http_reqs`
- `vus`
- `iterations`

## 🎯 Casos de Uso

### Desenvolvimento local
```bash
k6 run -e SCENARIO=light -e VUS=5 -e DURATION=1m \
  poly-k6-feedback-simulation.js
```
### Popular base para testes
```bash
k6 run -e SCENARIO=normal -e VUS=30 -e DURATION=3m \
  poly-k6-feedback-simulation.js
```
### Teste de carga antes do deploy
```bash
k6 run -e SCENARIO=stress -e VUS=100 \
  poly-k6-feedback-simulation.js
```
### Evento especial (picos)
```bash
k6 run -e SCENARIO=spike -e VUS=50 \
  poly-k6-feedback-simulation.js
```

## 🔧 Dados de Entrada

Usa arquivos da raiz:
- `sentiment-rules.json` (palavras por sentimento)
- `topics.json` (tópicos e palavras-chave)

## 🛠️ Requisitos

- K6 instalado
- PolyAnalyzer em execução em `http://localhost:8080`
- (Opcional) Docker para usar InfluxDB + Grafana

## 📊 Interpretando os Resultados (Console)

Exemplo:
```
✓ Application is responding

     ✓ http_req_duration..........: avg=45ms  min=12ms med=38ms max=234ms
     http_req_failed............: 0.00%  ✓ 0   ✗ 2145
     http_reqs...................: 2145   71.5/s
     vus.........................: 20     min=0  max=20
     iterations..................: 2145   71.5/s
```

### Limiares sugeridos
- Saudável: avg < 100ms, p95 < 200ms, falhas = 0%
- Atenção: avg 100–500ms, p95 200–500ms, falhas 0.1–1%
- Crítico: avg > 1s, p95 > 5s, falhas > 1%

## 🐛 Troubleshooting Rápido

```bash
# Verificar aplicação
curl http://localhost:8080/actuator/health

# Verificar Influx feedback (porta 8087)
curl -I http://localhost:8087/ping

# Verificar measurements
curl "http://localhost:8087/query?db=k6&q=SHOW+MEASUREMENTS" | grep http

# Verificar dashboard auto-provisionado
curl -I -L http://localhost:3000 | head -n 1
```

Se sem dados: confirme que o comando usa `--out influxdb=http://localhost:8087/k6`.

## 🧹 Limpeza
```bash
cd perform-tests
docker-compose down
# Para remover volumes e dados:
docker-compose down -v
```

## 📚 Guia de Teste do Dashboard

Consulte `TESTE-DASHBOARD.md` para um roteiro de validação visual detalhado do dashboard.
