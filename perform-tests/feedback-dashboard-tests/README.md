# Testes de Performance

Este diretório contém a infraestrutura de testes de performance com K6 para os endpoints REST do dashboard do PolyAnalyzer.

## 📁 Conteúdo do diretório

```
perform-tests/feedback-dashboard-tests/
├── poly-k6-dashboard-performance.js      # Script de teste K6
├── feedback-dashboard-tests.sh           # Script de início rápido com Grafana
├── K6-DASHBOARD-TESTS.md                 # Guia completo de testes
└── README.md                             # Este arquivo

Nota: docker-compose.yml está na pasta pai (perform-tests/)
```

## 🚀 Início Rápido

### Opção 1: Painel Web do K6 (Simples)

```bash
cd perform-tests/feedback-dashboard-tests
k6 run --out web-dashboard poly-k6-dashboard-performance.js
```

Abre automaticamente um navegador com gráficos em tempo real.

### Opção 2: InfluxDB + Grafana (Recomendado)

#### Método A: Script Automático (mais fácil)

```bash
cd perform-tests/feedback-dashboard-tests
./feedback-dashboard-tests.sh
```

O script irá:
- ✅ Verificar pré-requisitos (Docker, K6)
- ✅ Verificar se o PolyAnalyzer está rodando
- ✅ Iniciar InfluxDB + Grafana automaticamente
- ✅ Pedir configurações (VUs, duração, cenário)
- ✅ Executar o teste de performance
- ✅ Abrir o Grafana no navegador

#### Método B: Manual

```bash
# 1. Inicie InfluxDB + Grafana
cd perform-tests
docker-compose up -d

# 2. Execute o teste
cd feedback-dashboard-tests
k6 run --out influxdb=http://localhost:8086/k6 poly-k6-dashboard-performance.js

# 3. Abra o Grafana
# Acesse http://localhost:3000
# O dashboard é carregado automaticamente com visualizações prontas!
```

## 📊 O que é testado

Todos os 5 endpoints do dashboard são testados com um **intervalo fixo de 5 segundos** entre as coletas:

- `GET /dashboard/metrics` - Métricas gerais
- `GET /dashboard/sentiments` - Distribuição de sentimentos
- `GET /dashboard/topics` - Contagem de tópicos
- `GET /dashboard/recent` - Feedbacks recentes
- `GET /dashboard/trends` - Tendências de sentimento

Cada Virtual User (VU) consulta todos os endpoints sequencialmente a cada 5 segundos.

## ⏱️ Time Filter

O script suporta filtros de tempo compatíveis com o dashboard web:

- **all** - Sem filtro, retorna todos os dados (padrão)
- **5s, 10s, 30s** - Últimos N segundos
- **1m, 5m, 10m** - Últimos N minutos
- **custom** - Intervalo personalizado com startTime e endTime

O script interativo (`feedback-dashboard-tests.sh`) pergunta qual filtro usar.

### Uso manual

```bash
# Filtro de últimos 30 segundos
k6 run \
  --out web-dashboard \
  -e TIME_FILTER_TYPE=30s \
  poly-k6-dashboard-performance.js

# Filtro de últimos 5 minutos
k6 run \
  --out influxdb=http://localhost:8086/k6 \
  -e TIME_FILTER_TYPE=5m \
  poly-k6-dashboard-performance.js

# Filtro customizado
k6 run \
  --out web-dashboard \
  -e TIME_FILTER_TYPE=custom \
  -e TIME_FILTER_START="2025-12-02T10:00:00Z" \
  -e TIME_FILTER_END="2025-12-02T11:00:00Z" \
  poly-k6-dashboard-performance.js
```

## ⚙️ Configuração

Personalize por variáveis de ambiente:

```bash
k6 run \
  --out web-dashboard \
  -e VUS=50 \                    # Número de usuários virtuais
  -e DURATION=5m \               # Duração do teste
  -e SCENARIO=stress \           # Cenário: light, normal, stress, spike
  -e TIME_FILTER_TYPE=5m \       # Filtro de tempo: all, 5s, 10s, 30s, 1m, 5m, 10m, custom
  poly-k6-dashboard-performance.js
```

Abaixo, um exemplo com o output para o grafana:

```bash
k6 run \
  --out influxdb=http://localhost:8086/k6 \
  -e VUS=50 \
  -e DURATION=5m \
  -e SCENARIO=stress \
  -e TIME_FILTER_TYPE=1m \
  poly-k6-dashboard-performance.js
```


## 📈 Métricas monitoradas

- **Percentis de latência**: avg, p50, p70, p90, p95, p99
- **Taxas de erro**: falhas HTTP e falhas em checks
- **Taxa de requisições**: reqs por segundo
- **Usuários virtuais**: usuários concorrentes ativos
- **Métricas por endpoint**: latência individual por endpoint

## 📚 Documentação completa

Veja **[K6-DASHBOARD-TESTS.md](./K6-DASHBOARD-TESTS.md)** para:
- Instruções de instalação
- Exemplos detalhados de uso
- Explicação dos cenários de teste
- Guia para interpretação dos resultados
- Dicas de solução de problemas
- Padrões de uso avançados

## 🛠️ Requisitos

- **K6** - Instale em https://k6.io/docs/getting-started/installation/
- **Docker** & **Docker Compose** - Para InfluxDB + Grafana (opcional)
- **PolyAnalyzer** - Deve estar em execução em `http://localhost:8080`

## 🔧 Gerenciando InfluxDB + Grafana

```bash
# Iniciar serviços (a partir da pasta perform-tests)
cd perform-tests
docker-compose up -d

# Ver logs
docker-compose logs -f

# Parar serviços
docker-compose down

# Parar e remover dados
docker-compose down -v
```

## 🎯 Casos de uso comuns

### Teste de linha de base
```bash
k6 run -e SCENARIO=light -e VUS=10 -e DURATION=2m \
  --out influxdb=http://localhost:8086/k6 \
  poly-k6-dashboard-performance.js
```

### Teste de carga (Tráfego normal)
```bash
k6 run -e SCENARIO=normal -e VUS=50 -e DURATION=5m \
  --out influxdb=http://localhost:8086/k6 \
  poly-k6-dashboard-performance.js
```

### Teste de estresse (Encontrar limites)
```bash
k6 run -e SCENARIO=stress -e VUS=100 \
  --out influxdb=http://localhost:8086/k6 \
  poly-k6-dashboard-performance.js
```

### Teste de pico (Tráfego súbito)
```bash
k6 run -e SCENARIO=spike -e VUS=30 \
  --out influxdb=http://localhost:8086/k6 \
  poly-k6-dashboard-performance.js
```

## 📊 Dashboard do Grafana

Ao usar InfluxDB + Grafana você terá:
- Gráficos em tempo real por endpoint
- Sinalização por cores para violações de limite
- Capacidade de zoom e pan
- Comparação histórica de dados
- Atualização automática a cada 5 segundos

## 🐛 Solução de problemas

**Aplicação não respondendo:**
```bash
# Verifique se o PolyAnalyzer está em execução
curl http://localhost:8080/dashboard/metrics
```

**Dashboard Grafana vazio:**
```bash
# Verifique se o InfluxDB tem dados
curl http://localhost:8086/query?db=k6&q=SHOW+MEASUREMENTS
```

**Serviços não iniciam:**
```bash
# Verifique o status do Docker
docker-compose ps
docker-compose logs
```

## 📖 Recursos

- [Documentação K6](https://k6.io/docs/)
- [Documentação InfluxDB](https://docs.influxdata.com/influxdb/v1.8/)
- [Documentação Grafana](https://grafana.com/docs/)

---

**Boas medições! 🚀**
