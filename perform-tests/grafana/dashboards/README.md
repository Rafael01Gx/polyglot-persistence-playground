# Dashboards Grafana - PolyAnalyzer

Este diretório contém os dashboards Grafana para monitoramento de testes de performance e simulações do PolyAnalyzer.

## 📊 Dashboards Disponíveis

### 1. k6-dashboard.json
**Título:** K6 Dashboard Performance Tests  
**UID:** `k6-dashboard-perf`  
**Finalidade:** Monitorar testes de performance do frontend dashboard

**Painéis:**
- HTTP Request Duration Percentiles (geral)
- Virtual Users
- Checks Pass Rate
- Request Rate
- /dashboard/metrics Latency
- /dashboard/sentiments Latency
- /dashboard/topics Latency
- /dashboard/recent Latency
- /dashboard/trends Latency

**Uso:**
```bash
cd perform-tests/feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 \
  poly-k6-dashboard-performance.js
```

**Acesso:** http://localhost:3000 → Dashboard: "K6 Dashboard Performance Tests"

---

### 2. k6-feedback-simulation.json
**Título:** K6 Feedback Simulation  
**UID:** `k6-feedback-sim`  
**Finalidade:** Monitorar simulação de envio de feedbacks via API REST

**Painéis:**
- POST /feedbacks - Response Time Percentiles
- Virtual Users (Concurrent Feedback Submissions)
- Feedback Submission Success Rate
- Feedback Submission Rate (req/s)
- Total Feedbacks Submitted
- HTTP Request Failure Rate
- HTTP Request Duration (avg, min, max)

**Uso:**
```bash
cd perform-tests/feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  poly-k6-feedback-simulation.js
```

**Acesso:** http://localhost:3000 → Dashboard: "K6 Feedback Simulation"

---

## 🔄 Diferenças Principais

| Aspecto | k6-dashboard.json | k6-feedback-simulation.json |
|---------|-------------------|-----------------------------|
| **Foco** | Performance de leitura (GET) | Performance de escrita (POST) |
| **Endpoints** | /dashboard/* (5 endpoints) | /feedbacks (1 endpoint) |
| **Métricas** | Latência por endpoint | Taxa de submissão e sucesso |
| **Janela de tempo** | Últimos 5 minutos | Últimos 15 minutos |
| **Tags** | `k6`, `performance` | `k6`, `feedback-simulation`, `load-testing` |
| **Script K6** | poly-k6-dashboard-performance.js | poly-k6-feedback-simulation.js |
| **InfluxDB** | Porta 8086 | Porta 8087 |

---

## 🚀 Usando Ambos Simultaneamente

Você pode executar ambos os testes ao mesmo tempo mantendo métricas isoladas em bancos distintos:

```bash
# Terminal 1: Inicie a infraestrutura (se ainda não estiver ativa)
cd perform-tests
docker-compose up -d

# Terminal 2: Simule escrita (feedbacks)
cd perform-tests/feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  -e VUS=30 -e DURATION=10m \
  poly-k6-feedback-simulation.js

# Terminal 3: Simule leitura (dashboard)
cd ../feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 \
  -e VUS=50 -e DURATION=10m \
  poly-k6-dashboard-performance.js

# Abra http://localhost:3000 e alterne entre os dashboards
```

**Nota:** Cada dashboard usa um datasource InfluxDB distinto (`InflowDB-K6-dashboards` e `InfluxDB-K6-feedback-simulations`), evitando mistura de métricas de leitura e escrita.

---

## 📝 Provisionamento

Os dashboards são automaticamente carregados no Grafana através do arquivo:
```
../provisioning/dashboards/dashboard.yml
```

Qualquer arquivo JSON neste diretório será automaticamente importado quando o Grafana iniciar.

---

## 🔧 Customização

Para modificar um dashboard:

1. Faça as alterações no Grafana UI
2. Exporte o dashboard (Share → Export → Save to file)
3. Substitua o arquivo JSON correspondente
4. Reinicie o Grafana: `docker-compose restart grafana`

**Acesso anônimo:** Grafana está configurado com acesso anônimo Admin (login não é necessário). Se pedir credenciais: `admin / admin`.

---

**Dashboard Files Location:** `/home/dearrudam/repo/github.com/dearrudam/alura/poly-analyzer/perform-tests/grafana/dashboards/`
