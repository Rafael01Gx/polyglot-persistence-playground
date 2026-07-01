# 🧪 Guia de Teste Rápido - Dashboard Grafana

Este guia permite verificar rapidamente que o novo dashboard está funcionando corretamente.

## 📋 Pré-requisitos

- [ ] Docker e Docker Compose instalados
- [ ] K6 instalado
- [ ] PolyAnalyzer rodando em http://localhost:8080

## 🚀 Teste Completo (5–6 minutos)

### Passo 1: Iniciar Infraestrutura
```bash
cd perform-tests
docker-compose up -d
```

**Verificação:**
```bash
docker ps --format "table {{.Names}}\t{{.Status}}"
# Deve listar: k6-influxdb-dashboards, k6-influxdb-feedback-simulations, k6-grafana
```

### Passo 2: Aguardar Inicialização
```bash
# Aguarde ~25 segundos para o Grafana inicializar completamente
sleep 25

# Teste o InfluxDB (dashboards)
curl -I http://localhost:8086/ping
# Deve retornar: HTTP/1.1 204 No Content

# Teste o InfluxDB (feedback simulations)
curl -I http://localhost:8087/ping
# Deve retornar: HTTP/1.1 204 No Content

# Teste o Grafana (segue redirecionamentos)
curl -I -L http://localhost:3000 | head -n 1
# Deve terminar em: HTTP/1.1 200 OK
```

### Passo 3: Acessar o Grafana
```bash
xdg-open http://localhost:3000 2>/dev/null || open http://localhost:3000 2>/dev/null || echo "Acesse: http://localhost:3000"
```

**Acesso:**
- Grafana está com acesso anônimo habilitado (Admin). Se o login for solicitado:
  - Usuário: `admin`
  - Senha: `admin`

**Verificações:**
1. Dashboard inicial carregou sem erro
2. Menu lateral → "Dashboards" (ícone de grade)
3. Você deve ver **2 dashboards**:
   - ✅ K6 Dashboard Performance Tests
   - ✅ K6 Feedback Simulation ⬅️ **NOVO**

### Passo 4: Executar Simulação Curta
```bash
cd perform-tests/feedback-simulation

# Execute um teste rápido de 2 minutos enviando métricas para o InfluxDB dedicado (porta 8087)
k6 run --out influxdb=http://localhost:8087/k6 \
  -e SCENARIO=light \
  -e VUS=5 \
  -e DURATION=2m \
  poly-k6-feedback-simulation.js
```

### Passo 5: Verificar Dados no Dashboard

**No Grafana:**
1. Abra o dashboard "K6 Feedback Simulation"
2. Você deve ver dados aparecendo em tempo real em **todos os 7 painéis**:
   - ✅ POST /feedbacks - Response Time Percentiles
   - ✅ Virtual Users (Concurrent Feedback Submissions)
   - ✅ Feedback Submission Success Rate
   - ✅ Feedback Submission Rate (req/s)
   - ✅ Total Feedbacks Submitted
   - ✅ HTTP Request Failure Rate
   - ✅ HTTP Request Duration (avg, min, max)

3. Verifique que:
   - Os gráficos são atualizados a cada 5 segundos
   - A legenda mostra valores (mean, lastNotNull, max ou sum conforme painel)
   - Não há mensagens de erro "No Data"

### Passo 6: Comparar com Dashboard de Performance

**Teste opcional - executar ambos simultaneamente (cada um em seu InfluxDB):**

**Terminal 1 (feedbacks - porta 8087):**
```bash
cd perform-tests/feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 \
  -e VUS=10 -e DURATION=3m \
  poly-k6-feedback-simulation.js
```

**Terminal 2 (dashboard - porta 8086):**
```bash
cd perform-tests/feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 \
  -e VUS=20 -e DURATION=3m \
  poly-k6-dashboard-performance.js
```

**No Grafana:**
- Alterne entre os dois dashboards usando o seletor no topo
- Ambos devem mostrar dados simultaneamente em datasources distintos
- Cada dashboard mostra métricas diferentes do mesmo período

## ✅ Checklist Final

- [ ] InfluxDB dashboards rodando (porta 8086)
- [ ] InfluxDB feedback simulations rodando (porta 8087)
- [ ] Grafana rodando (porta 3000)
- [ ] Dashboard "K6 Feedback Simulation" aparece na lista
- [ ] Dashboard abre sem erros
- [ ] Todos os 7 painéis exibem dados
- [ ] Dados são atualizados em tempo real
- [ ] Success rate acima de 95%
- [ ] Failure rate próximo de 0%

## 🐛 Se algo der errado

### Dashboard não aparece na lista
```bash
docker-compose restart grafana
sleep 25
# Recarregue http://localhost:3000
```

### Painéis mostram "No Data"
```bash
# 1. Verifique se o teste K6 está rodando
ps aux | grep k6 | grep -v grep

# 2. Confirme a porta correta do InfluxDB no comando usado:
# Feedback Simulation → --out influxdb=http://localhost:8087/k6
# Dashboard Performance → --out influxdb=http://localhost:8086/k6

# 3. Verifique se há dados no InfluxDB usado
curl "http://localhost:8087/query?db=k6&q=SHOW+MEASUREMENTS" | grep http || echo "Nenhum measurement ainda (aguarde alguns segundos)"

# 4. Verifique o datasource no Grafana (Configuration → Data Sources → InfluxDB-K6-feedback-simulations)
# Clique em "Test" - deve mostrar "Data source is working"
```

### Métricas parecem erradas
```bash
# Limpe os bancos e reinicie
cd perform-tests
docker-compose down -v
docker-compose up -d
sleep 25

# Execute novamente
cd feedback-simulation
k6 run --out influxdb=http://localhost:8087/k6 poly-k6-feedback-simulation.js
```

## 🧹 Limpeza

Para parar e remover tudo:
```bash
cd perform-tests
docker-compose down -v
```

Para parar mas manter os dados:
```bash
cd perform-tests
docker-compose down
```

## 📊 Exemplo de Saída Esperada

### Console K6:
```
✓ Application is responding

     ✓ http_req_duration..........: avg=45ms  min=12ms med=38ms max=234ms
     http_req_failed............: 0.00%  ✓ 0   ✗ 300
     http_reqs...................: 300    5/s
     vus.........................: 5      min=0  max=5
     iterations..................: 300    5/s
```

### Grafana - Painel "POST /feedbacks - Response Time Percentiles":
- p50: ~40ms
- p90: ~80ms
- p95: ~100ms
- p99: ~150ms

### Grafana - Painel "Feedback Submission Success Rate":
- Linha constante em ~100%

### Grafana - Painel "HTTP Request Failure Rate":
- Linha constante em ~0%

---

**Teste completo! ✅** 

Se todos os passos funcionaram, o dashboard está corretamente configurado e pronto para uso em testes reais.
