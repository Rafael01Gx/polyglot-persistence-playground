# 🧪 Testes de Performance - PolyAnalyzer

Este diretório contém toda a infraestrutura e scripts para executar testes de performance e simulações de carga no PolyAnalyzer usando K6, InfluxDB e Grafana.

## 📋 Visão Geral

O sistema de testes está dividido em duas features principais:

1. **Testes de Performance do Dashboard** - Avalia a performance dos endpoints REST do dashboard
2. **Simulação de Feedbacks** - Simula usuários enviando feedbacks reais ao sistema

Ambas as features utilizam **K6** como ferramenta de teste de carga e podem enviar métricas para **InfluxDB + Grafana** para visualização avançada e análise histórica.

## 📁 Estrutura do Diretório

```
perform-tests/
├── docker-compose.yml                    # Infraestrutura InfluxDB + Grafana
├── README.md                             # Este arquivo
│
├── feedback-dashboard-tests/             # Testes de performance do dashboard
│   ├── poly-k6-dashboard-performance.js  # Script K6 de testes
│   ├── feedback-dashboard-tests.sh       # Script automático
│   ├── K6-DASHBOARD-TESTS.md            # Guia completo de testes
│   └── README.md                         # Documentação específica
│
├── feedback-simulation/                  # Simulação de envio de feedbacks
│   ├── poly-k6-feedback-simulation.js    # Script K6 de simulação
│   ├── feedback-simulation.sh            # Script automático
│   ├── TESTE-DASHBOARD.md               # Guia de validação do dashboard
│   └── README.md                         # Documentação específica
│
└── grafana/                              # Configurações do Grafana
    ├── dashboards/                       # Dashboards provisionados
    │   ├── k6-dashboard.json            # Dashboard de performance
    │   ├── k6-feedback-simulation.json  # Dashboard de simulação
    │   └── README.md
    └── provisioning/                     # Configuração automática
        ├── dashboards/
        │   └── dashboard.yml
        └── datasources/
            └── influxdb.yml
```

## 🎯 Features

### 1. Testes de Performance do Dashboard 📊

Avalia a performance dos 5 endpoints REST do dashboard com consultas a cada 5 segundos:

- `GET /dashboard/metrics` - Métricas gerais
- `GET /dashboard/sentiments` - Distribuição de sentimentos
- `GET /dashboard/topics` - Contagem de tópicos
- `GET /dashboard/recent` - Feedbacks recentes
- `GET /dashboard/trends` - Tendências de sentimento

**Documentação detalhada:** [`feedback-dashboard-tests/README.md`](./feedback-dashboard-tests/README.md)

**Guia completo:** [`feedback-dashboard-tests/K6-DASHBOARD-TESTS.md`](./feedback-dashboard-tests/K6-DASHBOARD-TESTS.md)

#### Início Rápido

```bash
cd perform-tests/feedback-dashboard-tests

# Opção 1: Console simples
k6 run poly-k6-dashboard-performance.js

# Opção 2: Web Dashboard do K6
k6 run --out web-dashboard poly-k6-dashboard-performance.js

# Opção 3: Script automático com Grafana
./feedback-dashboard-tests.sh

# Opção 4: Manual com Grafana
cd ..
docker-compose up -d
cd feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 poly-k6-dashboard-performance.js
```

### 2. Simulação de Feedbacks 💬

Simula usuários reais enviando feedbacks ao sistema:

- Gera comentários realistas combinando palavras-chave de sentimentos e tópicos
- Envia requisições `POST /feedbacks`
- Simula comportamento humano com intervalos aleatórios (1-15s)
- Usa dados reais dos arquivos `sentiment-rules.json` e `topics.json`

**Documentação detalhada:** [`feedback-simulation/README.md`](./feedback-simulation/README.md)

**Guia de validação:** [`feedback-simulation/TESTE-DASHBOARD.md`](./feedback-simulation/TESTE-DASHBOARD.md)

#### Início Rápido

```bash
cd perform-tests/feedback-simulation

# Opção 1: Console simples
k6 run poly-k6-feedback-simulation.js

# Opção 2: Web Dashboard do K6
k6 run --out web-dashboard poly-k6-feedback-simulation.js

# Opção 3: Script automático com Grafana
./feedback-simulation.sh

# Opção 4: Manual com Grafana
cd ..
docker-compose up -d
cd feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 poly-k6-feedback-simulation.js
```

## 🛠️ Pré-requisitos

### 1. K6 (Obrigatório)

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

Verificar instalação:
```bash
k6 version
```

### 2. Docker & Docker Compose (Opcional - para Grafana)

Necessário apenas se quiser usar visualização avançada com InfluxDB + Grafana.

### 3. PolyAnalyzer em Execução

```bash
# Verificar se está rodando
curl http://localhost:8080/actuator/health
```

## 🚀 Infraestrutura InfluxDB + Grafana

### Por que usar?

- **Persistência**: armazena métricas historicamente
- **Dashboards customizados**: gráficos por endpoint
- **Análise comparativa**: compare execuções diferentes
- **Visualização em tempo real**: atualizações a cada 5 segundos
- **Isolamento**: dois bancos InfluxDB independentes (dashboard e feedback)

### Arquitetura

```
┌─────────────────────────────────────────────────────────┐
│                      Grafana :3000                      │
│  ┌──────────────────────┐  ┌──────────────────────┐   │
│  │ K6 Dashboard Perf    │  │ K6 Feedback Sim      │   │
│  └──────────┬───────────┘  └───────────┬──────────┘   │
└─────────────┼──────────────────────────┼──────────────┘
              │                          │
      ┌───────┴────────┐        ┌────────┴─────────┐
      │  InfluxDB      │        │   InfluxDB       │
      │  :8086 (k6)    │        │   :8087 (k6)     │
      │  dashboards    │        │   feedback       │
      └───────▲────────┘        └────────▲─────────┘
              │                          │
      ┌───────┴────────┐        ┌────────┴─────────┐
      │ K6 Dashboard   │        │ K6 Feedback      │
      │ Performance    │        │ Simulation       │
      └────────────────┘        └──────────────────┘
```

### Iniciar Serviços

```bash
cd perform-tests
docker-compose up -d
```

**Serviços disponíveis:**
- InfluxDB (dashboard): http://localhost:8086
- InfluxDB (feedback): http://localhost:8087
- Grafana: http://localhost:3000

**Acesso ao Grafana:**
- Acesso anônimo habilitado (Admin)
- Se solicitado login: `admin` / `admin`

### Dashboards Provisionados

Ambos os dashboards são carregados automaticamente:

1. **K6 Dashboard Performance Tests** (InfluxDB porta 8086)
   - Percentis de latência (p50, p90, p95, p99)
   - Virtual Users ativos
   - Taxa de sucesso de checks
   - Request rate (req/s)
   - Painéis por endpoint (5 endpoints)

2. **K6 Feedback Simulation** (InfluxDB porta 8087)
   - Response time percentiles do POST /feedbacks
   - Virtual Users concorrentes
   - Taxa de sucesso de submissões
   - Taxa de submissão (req/s)
   - Total de feedbacks enviados
   - Taxa de falhas HTTP
   - Duração média/min/max

### Parar Serviços

```bash
cd perform-tests

# Parar mas manter dados
docker-compose down

# Parar e remover todos os dados
docker-compose down -v
```

## ⚙️ Cenários de Teste

Ambas as features suportam 4 cenários pré-configurados:

### 1. Light (Leve)
Carga constante e leve - baseline.
```bash
k6 run -e SCENARIO=light -e VUS=10 -e DURATION=2m <script.js>
```

### 2. Normal (Padrão)
Ramp-up gradual - simula crescimento realista.
```bash
k6 run -e SCENARIO=normal -e VUS=50 -e DURATION=5m <script.js>
```

### 3. Stress (Estresse)
Aumenta progressivamente para encontrar limites.
```bash
k6 run -e SCENARIO=stress -e VUS=100 <script.js>
```

### 4. Spike (Pico)
Picos súbitos de tráfego - avalia resiliência.
```bash
k6 run -e SCENARIO=spike -e VUS=30 <script.js>
```

## 📊 Configuração via Variáveis de Ambiente

Ambos os scripts aceitam as mesmas variáveis:

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `VUS` | `10` | Número de usuários virtuais |
| `DURATION` | `5m` | Duração do teste (30s, 5m, 1h) |
| `SCENARIO` | `normal` | Cenário de carga (light, normal, stress, spike) |
| `BASE_URL` | `http://localhost:8080` | URL da aplicação |

**Exemplo:**
```bash
k6 run --out web-dashboard \
  -e VUS=50 \
  -e DURATION=10m \
  -e SCENARIO=stress \
  poly-k6-dashboard-performance.js
```

## 🎯 Casos de Uso Comuns

### Teste Básico de Baseline
```bash
# Dashboard
cd perform-tests/feedback-dashboard-tests
k6 run -e SCENARIO=light -e VUS=5 -e DURATION=2m \
  poly-k6-dashboard-performance.js

# Feedback
cd perform-tests/feedback-simulation
k6 run -e SCENARIO=light -e VUS=5 -e DURATION=2m \
  poly-k6-feedback-simulation.js
```

### Popular Base de Dados
```bash
cd perform-tests/feedback-simulation
k6 run -e SCENARIO=normal -e VUS=30 -e DURATION=5m \
  poly-k6-feedback-simulation.js
```

### Teste de Carga Completo
```bash
# Terminal 1: Simular feedbacks
cd perform-tests/feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  -e SCENARIO=normal -e VUS=20 -e DURATION=10m \
  poly-k6-feedback-simulation.js

# Terminal 2: Testar dashboard (simultâneo)
cd perform-tests/feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 \
  -e SCENARIO=normal -e VUS=30 -e DURATION=10m \
  poly-k6-dashboard-performance.js
```

### Teste de Estresse
```bash
cd perform-tests/feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 \
  -e SCENARIO=stress -e VUS=100 \
  poly-k6-dashboard-performance.js
```

## 📈 Interpretando Resultados

### Métricas Principais (Console)

```
✓ status is 200
✓ response has body

     http_req_duration..........: avg=125ms min=45ms med=110ms max=980ms p(90)=210ms p(95)=285ms
     http_req_failed............: 0.16%  ✓ 5         ✗ 2995
     http_reqs..................: 3000   50/s
     vus.........................: 20     min=0  max=20
     iterations..................: 1000   16.66/s
```

**Métricas críticas:**
- `http_req_duration` p(95) < 500ms, p(99) < 1s ✅
- `http_req_failed` < 5% ✅
- `checks` > 95% ✅

### Grafana

Acesse http://localhost:3000 e navegue entre os dashboards:

- **K6 Dashboard Performance Tests**: métricas dos endpoints do dashboard
- **K6 Feedback Simulation**: métricas de envio de feedbacks

Recursos:
- Zoom: clique e arraste
- Pan: Shift + arrastar
- Filtro de tempo: canto superior direito
- Auto-refresh: a cada 5s

## 🐛 Solução de Problemas

### Aplicação não responde
```bash
curl http://localhost:8080/actuator/health
# Se falhar, inicie a aplicação:
docker-compose up -d
```

### Dashboard Grafana vazio
```bash
# Verificar dados no InfluxDB (dashboards)
curl "http://localhost:8086/query?db=k6&q=SHOW+MEASUREMENTS"

# Verificar dados no InfluxDB (feedback)
curl "http://localhost:8087/query?db=k6&q=SHOW+MEASUREMENTS"
```

### Serviços não iniciam
```bash
docker-compose ps
docker-compose logs
docker-compose restart
```

### K6 não encontrado
```bash
# Instalar K6
# Linux
sudo apt-get install k6
# macOS
brew install k6
```

## 📚 Documentação Detalhada

- **Testes de Dashboard**: [`feedback-dashboard-tests/README.md`](./feedback-dashboard-tests/README.md)
- **Guia Completo K6**: [`feedback-dashboard-tests/K6-DASHBOARD-TESTS.md`](./feedback-dashboard-tests/K6-DASHBOARD-TESTS.md)
- **Simulação de Feedbacks**: [`feedback-simulation/README.md`](./feedback-simulation/README.md)
- **Validação do Dashboard**: [`feedback-simulation/TESTE-DASHBOARD.md`](./feedback-simulation/TESTE-DASHBOARD.md)
- **Dashboards Grafana**: [`grafana/dashboards/README.md`](./grafana/dashboards/README.md)

## 🔗 Recursos Externos

- [Documentação K6](https://k6.io/docs/)
- [K6 Cloud](https://k6.io/cloud/)
- [Documentação InfluxDB](https://docs.influxdata.com/influxdb/v1.8/)
- [Documentação Grafana](https://grafana.com/docs/)
- [Boas Práticas de Teste de Performance](https://k6.io/docs/testing-guides/automated-performance-testing/)

## 🎓 Fluxo de Trabalho Recomendado

```bash
# 1. Iniciar infraestrutura de monitoramento
cd perform-tests
docker-compose up -d
sleep 25

# 2. Popular base com feedbacks simulados
cd feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  -e SCENARIO=normal -e VUS=20 -e DURATION=5m \
  poly-k6-feedback-simulation.js

# 3. Abrir Grafana para acompanhar
xdg-open http://localhost:3000

# 4. Testar performance do dashboard (após popular)
cd ../feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 \
  -e SCENARIO=normal -e VUS=50 -e DURATION=5m \
  poly-k6-dashboard-performance.js

# 5. Analisar resultados no Grafana

# 6. Executar teste de estresse
k6 run --out influxdb=http://localhost:8086/k6 \
  -e SCENARIO=stress -e VUS=100 \
  poly-k6-dashboard-performance.js

# 7. Limpar ambiente
cd ..
docker-compose down
```

## 🚦 Boas Práticas

1. ✅ Comece sempre com cenário `light` para baseline
2. ✅ Use `--out web-dashboard` para visualização rápida
3. ✅ Use InfluxDB + Grafana para análise histórica
4. ✅ Execute testes em horários de baixo tráfego
5. ✅ Monitore CPU, memória e banco durante os testes
6. ✅ Compare resultados antes/depois de otimizações
7. ✅ Inclua testes no pipeline CI/CD
8. ✅ Documente os resultados de cada execução

## 📊 Tabela Comparativa das Features

| Característica | Testes de Dashboard | Simulação de Feedbacks |
|----------------|---------------------|------------------------|
| **Objetivo** | Avaliar performance de leitura | Simular carga de escrita |
| **Endpoints** | 5 GET endpoints | 1 POST endpoint |
| **InfluxDB** | Porta 8086 | Porta 8087 |
| **Dashboard** | K6 Dashboard Performance Tests | K6 Feedback Simulation |
| **Intervalo** | 5s fixo entre consultas | 1-15s aleatório |
| **Dados usados** | Endpoints REST existentes | sentiment-rules.json + topics.json |
| **Uso típico** | Após popular base | Popular base / carga contínua |

## ⚡ Scripts de Automação

Ambas as features incluem scripts bash para execução facilitada:

- **`feedback-dashboard-tests.sh`**: Automatiza testes de performance do dashboard
- **`feedback-simulation.sh`**: Automatiza simulação de feedbacks

Ambos os scripts:
- ✅ Verificam pré-requisitos (Docker, K6)
- ✅ Iniciam InfluxDB + Grafana automaticamente
- ✅ Pedem configurações interativamente
- ✅ Executam o teste apropriado
- ✅ Abrem o Grafana no navegador

**Uso:**
```bash
cd perform-tests/feedback-dashboard-tests
./feedback-dashboard-tests.sh

# ou

cd perform-tests/feedback-simulation
./feedback-simulation.sh
```

---

**Bons testes! 🚀**
