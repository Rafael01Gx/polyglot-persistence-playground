const state = { charts: {}, sse: null, theme: 'dark' };
// track current data source and optional animation config for updates
state.currentDataSource = null;
state.animateConfig = null;
state.forceReplaceCharts = false;
// persistent cache for trends: Map<datetime, Map<sentiment, value>>
state.trendsCache = new Map();
// time filter state
state.timeFilter = {
    type: 'all', // 'all', '5s', '10s', etc., or 'custom'
    startTime: null,
    endTime: null
};

function addRowsToCache(rows, replace = false) {
    if (replace) state.trendsCache = new Map();
    for (const r of rows) {
        const dtKey = dateFormat(new Date(r.datetime));
        let inner = state.trendsCache.get(dtKey);
        if (!inner) {
            inner = new Map();
            state.trendsCache.set(dtKey, inner);
        }
        const incoming = Number(r.avgPercentage);
        const existing = inner.get(r.sentiment);
        if (existing === undefined || existing === null) {
            inner.set(r.sentiment, incoming);
        } else if (Number.isFinite(existing) && Number.isFinite(incoming)) {
            inner.set(r.sentiment, (existing + incoming) / 2);
        } else {
            inner.set(r.sentiment, incoming);
        }
    }
}

const endpoints = {
    metrics: '/dashboard/metrics',
    sentiments: '/dashboard/sentiments',
    topics: '/dashboard/topics',
    trends: '/dashboard/trends',
    recent: '/dashboard/recent',
    stream: '/dashboard/stream'
};

const mocks = {
    metrics: { totalFeedbacks: 1284, distinctTopics: 12, avgSentimentPercentage: 64.37 },
    sentiments: {
        data: [
            { sentiment: 'satisfied', avgPercentage: 42.15 },
            { sentiment: 'neutral', avgPercentage: 30.05 },
            { sentiment: 'frustrated', avgPercentage: 18.34 },
            { sentiment: 'curious', avgPercentage: 9.46 }
        ]
    },
    topics: {
        data: [
            { topic: 'usabilidade', count: 287 },
            { topic: 'desempenho', count: 254 },
            { topic: 'design', count: 200 },
            { topic: 'geolocalizacao', count: 141 },
            { topic: 'notificacoes', count: 130 }
        ]
    },
    trends: {
        data: [
            { datetime: '2025-10-10 00:01', sentiment: 'satisfied', avgPercentage: 55.21 },
            { datetime: '2025-10-10 00:02', sentiment: 'neutral', avgPercentage: 29.83 },
            { datetime: '2025-10-11 00:00', sentiment: 'satisfied', avgPercentage: 62.44 },
            { datetime: '2025-10-11 00:01', sentiment: 'frustrated', avgPercentage: 21.10 },
            { datetime: '2025-10-12 00:00', sentiment: 'satisfied', avgPercentage: 65.72 },
            { datetime: '2025-10-12 00:01', sentiment: 'neutral', avgPercentage: 20.55 }
        ]
    },
    recent: {
        data: [
            {
                id: '94049c2a-f660-4cac-96f6-b670ed3d8781',
                comment: 'O aplicativo ficou muito mais rápido!',
                submittedAt: '2025-10-22T12:40:00Z',
                sentiments: { satisfied: 75.0, curious: 15.0, neutral: 10.0 }
            },
            {
                id: 'a1221fa3-9ed3-4e41-9ab3-6df87407a122',
                comment: 'A interface ainda confunde em alguns pontos.',
                submittedAt: '2025-10-22T12:35:00Z',
                sentiments: { frustrated: 55.0, neutral: 35.0, hopeful: 10.0 }
            }
        ]
    }
};

function getSource() {
    return document.getElementById('dataSource').value;
}

/**
 * Calcula o intervalo de tempo baseado no filtro selecionado
 * @returns {{startTime: string|null, endTime: string|null}}
 */
function calculateTimeRange() {
    const { type, startTime, endTime } = state.timeFilter;

    if (type === 'all') {
        return { startTime: null, endTime: null };
    }

    if (type === 'custom') {
        return {
            startTime: startTime ? new Date(startTime).toISOString() : null,
            endTime: endTime ? new Date(endTime).toISOString() : null
        };
    }

    // Calcular para períodos pré-definidos (5s, 10s, 30s, 1m, etc.)
    const now = new Date();
    const endTimeISO = now.toISOString();
    let startTimeISO;

    const match = type.match(/^(\d+)[smh]$/);
    if (match) {
        const value = parseInt(match[1]);
        const unit = type.slice(-1); // último caractere
        const start = new Date(now);

        if (unit === 's') {
            start.setSeconds(start.getSeconds() - value);
        } else if (unit === 'm') {
            start.setMinutes(start.getMinutes() - value);
        } else if (unit === 'h') {
            start.setHours(start.getHours() - value);
        }

        startTimeISO = start.toISOString();
    }

    return { startTime: startTimeISO, endTime: endTimeISO };
}

/**
 * Constrói URL com parâmetros de query para filtros de tempo
 */
function buildEndpointURL(endpoint) {
    const { startTime, endTime } = calculateTimeRange();
    const url = new URL(endpoint, window.location.origin);

    if (startTime) {
        url.searchParams.set('startTime', startTime);
    }
    if (endTime) {
        url.searchParams.set('endTime', endTime);
    }

    return url.toString();
}

async function getData(kind, dontTimeFilter = false) {
    const source = getSource();
    if (source === 'mock') {
        const delay = Math.random() * 80 + 20;
        await new Promise(r => setTimeout(r, delay));
        return mocks[kind];
    }
    const url = dontTimeFilter ? endpoints[kind] : buildEndpointURL(endpoints[kind]);
    const res = await fetch(url);
    return res.json();
}

async function timedGetData(kind, dontTimeFilter = false) {
    const start = performance.now();
    const data = await getData(kind ,dontTimeFilter);
    const duration = performance.now() - start;
    return { data, duration };
}

function updateDuration(id, duration) {
    document.getElementById(id).textContent = `⏱ ${duration.toFixed(0)} ms`;
}

// charts simplified
function ensureChart(ctxId, type, data, options = {}) {
    const ctx = document.getElementById(ctxId);
    if (state.charts[ctxId]) {
        state.charts[ctxId].data = data;
        state.charts[ctxId].options = buildOptions(type, options);
        state.charts[ctxId].update(state.animateConfig || undefined);
        return state.charts[ctxId];
    }
    state.charts[ctxId] = new Chart(ctx, { type, data, options: { ...buildOptions(type, options), ...options } });
    return state.charts[ctxId];
}

function buildOptions(type, overrides = {}) {
    const theme = getThemeColors();
    const base = {
        responsive: true,
        maintainAspectRatio: false, // fill the parent .chart height without distorting
        plugins: {
            legend: { labels: { color: theme.legend } },
            tooltip: { enabled: true }
        }
    };
    const scalesDark = {
        x: {
            ticks: { color: theme.ticks },
            grid: { color: theme.grid }
        },
        y: {
            ticks: { color: theme.ticks },
            grid: { color: theme.grid }
        }
    };
    if (type === 'bar' || type === 'line') {
        base.scales = scalesDark;
    }
    return deepMerge(base, overrides);
}

function getThemeVar(name) {
    return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
}

function getThemeColors() {
    return {
        text: getThemeVar('--text') || '#e9ecf1',
        legend: getThemeVar('--legend-label') || '#cdd5f0',
        ticks: getThemeVar('--legend-label') || '#cdd5f0',
        grid: getThemeVar('--grid-line') || 'rgba(255,255,255,0.08)'
    };
}

function getSeriesPalette(n = 8) {
    const names = ['--c1', '--c2', '--c3', '--c4', '--c5', '--c6', '--c7', '--c8'];
    return names.slice(0, n).map(v => getThemeVar(v) || '#7c5cff');
}

function withAlpha(hex, alphaHex) {
    // If already has alpha, replace; else append
    const clean = hex.replace(/\s+/g, '');
    if (/^#([\da-fA-F]{8})$/.test(clean)) return clean.slice(0, 7) + alphaHex;
    if (/^#([\da-fA-F]{6})$/.test(clean)) return clean + alphaHex;
    return clean; // fallback
}

function deepMerge(target, source) {
    const out = { ...target };
    for (const [k, v] of Object.entries(source || {})) {
        if (v && typeof v === 'object' && !Array.isArray(v)) {
            out[k] = deepMerge(out[k] || {}, v);
        } else {
            out[k] = v;
        }
    }
    return out;
}

function buildSentimentsChart(rows) {
    const palette = getSeriesPalette(rows.length);
    if (state.charts['sentimentsChart']) {
        const chart = state.charts['sentimentsChart'];
        chart.data.labels = rows.map(r => r.sentiment);
        chart.data.datasets[0].data = rows.map(r => r.avgPercentage);
        chart.data.datasets[0].backgroundColor = palette;
        chart.update(state.animateConfig || undefined);
        return;
    }
    ensureChart('sentimentsChart', 'pie', {
        labels: rows.map(r => r.sentiment),
        datasets: [{ data: rows.map(r => r.avgPercentage), backgroundColor: palette }]
    });
}

function buildTopicsChart(rows) {
    const p = getSeriesPalette(1)[0];
    if (state.charts['topicsChart']) {
        const chart = state.charts['topicsChart'];
        chart.data.labels = rows.map(r => r.topic);
        chart.data.datasets[0].data = rows.map(r => r.count);
        chart.data.datasets[0].backgroundColor = rows.map(() => withAlpha(p, 'B3'));
        chart.data.datasets[0].borderColor = rows.map(() => p);
        chart.update();
        return;
    }
    ensureChart('topicsChart', 'bar', {
        labels: rows.map(r => r.topic),
        datasets: [{ data: rows.map(r => r.count), backgroundColor: withAlpha(p, 'B3'), borderColor: p }]
    });
}

// Helpers for incremental time-series merging (trends)
function _ensureDatasetForSentiment(chart, sentiment) {
    let ds = chart.data.datasets.find(d => d.label === sentiment);
    if (!ds) {
        ds = {
            label: sentiment,
            data: chart.data.labels.map(() => null),
            spanGaps: true,
            borderColor: '#777',
            backgroundColor: withAlpha('#777', '4D'),
            tension: 0.25,
            pointRadius: 2
        };
        chart.data.datasets.push(ds);
    }
    return ds;
}

function mergeTimeSeriesIntoChart(chart, rows) {
    // aggregate incoming rows into persistent cache
    addRowsToCache(rows, false);

    // rebuild datasets from the cache
    const allLabels = Array.from(state.trendsCache.keys()).sort();
    const sentiments = new Set();
    for (const m of state.trendsCache.values()) {
        for (const s of m.keys()) sentiments.add(s);
    }

    const datasets = Array.from(sentiments).map(sentiment => {
        const data = allLabels.map(label => {
            const m = state.trendsCache.get(label);
            return m && m.has(sentiment) ? m.get(sentiment) : null;
        });
        return { label: sentiment, data, spanGaps: true, tension: 0.25, pointRadius: 2 };
    });

    // apply palette and set chart data
    const palette = getSeriesPalette(datasets.length);
    const styled = datasets.map((d, i) => ({
        ...d,
        borderColor: palette[i],
        backgroundColor: withAlpha(palette[i], '4D')
    }));
    chart.data.labels = allLabels;
    chart.data.datasets = styled;
    //chart.update(state.animateConfig || undefined);
    chart.update('none');
    // if this operation was triggered by a force replace, clear the flag
    if (state.forceReplaceCharts) state.forceReplaceCharts = false;
}

function buildTrendsChart(rows) {
    // rows expected to contain { datetime, sentiment, avgPercentage }
    // if a dataSource change requested a full replace, rebuild datasets from rows
    if (state.forceReplaceCharts && state.charts['trendsChart']) {
        // replace cache with incoming rows then rebuild from cache
        addRowsToCache(rows, true);
        const allLabels = Array.from(state.trendsCache.keys()).sort();
        const sentiments = new Set();
        for (const m of state.trendsCache.values()) {
            for (const s of m.keys()) sentiments.add(s);
        }
        const datasets = Array.from(sentiments).map(sentiment => {
            const data = allLabels.map(label => {
                const m = state.trendsCache.get(label);
                return m && m.has(sentiment) ? m.get(sentiment) : null;
            });
            return { label: sentiment, data, spanGaps: true, tension: 0.25, pointRadius: 2 };
        });
        const palette = getSeriesPalette(datasets.length);
        const styled = datasets.map((d, i) => ({
            ...d,
            borderColor: palette[i],
            backgroundColor: withAlpha(palette[i], '4D')
        }));
        ensureChart('trendsChart', 'line', {
            animation: false,
            labels: allLabels, datasets: styled
        });
        state.forceReplaceCharts = false;
        return;
    }

    if (state.charts['trendsChart']) {
        const chart = state.charts['trendsChart'];
        mergeTimeSeriesIntoChart(chart, rows);
        return;
    }
    // initial build - replace cache and build from it so aggregation persists
    addRowsToCache(rows, true);
    const allLabels = Array.from(state.trendsCache.keys()).sort();
    const sentiments = new Set();
    for (const m of state.trendsCache.values()) {
        for (const s of m.keys()) sentiments.add(s);
    }
    const datasets = Array.from(sentiments).map(sentiment => {
        const data = allLabels.map(label => {
            const m = state.trendsCache.get(label);
            return m && m.has(sentiment) ? m.get(sentiment) : null;
        });
        return { label: sentiment, data, spanGaps: true, tension: 0.25, pointRadius: 2 };
    });
    const palette = getSeriesPalette(datasets.length);
    const styled = datasets.map((d, i) => ({
        ...d,
        borderColor: palette[i],
        backgroundColor: withAlpha(palette[i], '4D')
    }));
    ensureChart('trendsChart', 'line', {
        animation: false, labels: allLabels, datasets: styled,
    });
}

function appendFeedItem(item) {
    const itemId = 'feed-item-' + item.id;

    if(document.getElementById(itemId)) return; // já existe

    const container = document.getElementById('feed');
    const div = document.createElement('div');
    div.id = itemId;
    div.className = 'feed-item';
    const date = dateFormat(new Date(item.submittedAt || Date.now()));
    const sentiments = item.sentiments ? Object.entries(item.sentiments).sort(([a], [b]) => a.localeCompare(b)).map(([k, v]) => `<span class="tag">${k}: ${v}%</span>`).join(' ') : '';
    const topics = item.topics ? item.topics.sort((a, b) => a.localeCompare(b)).map((a) => `<span class="tag tag-topic">${a}</span>`).join(' ') : '';
    div.innerHTML = `<div class='muted'>${date}</div><div>Comment: ${item.comment}</div><div>Sentiments: ${sentiments}</div><div>Topics: ${topics}</div>`;
    container.prepend(div);
    while (container.childElementCount > 30) container.removeChild(container.lastChild);
}

function dateFormat(d) {
    const pad = n => String(n).padStart(2, '0');
    const date = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
    return date;
}

function updateSSEFeedStatus(isError, message) {
    const statusEl = document.getElementById('sseStatus');
    if (statusEl) statusEl.textContent = message;
    if (isError) statusEl.classList.add('sse-error');
    else statusEl.classList.remove('sse-error');
}

async function fetchFeedByPolling() {
    try {
        const { data, duration } = await timedGetData('recent');
        for (const item of data.data) {
            appendFeedItem(item);
        }
        updateSSEFeedStatus(false, 'Feed atualizado via polling');
        updateDuration('feedDuration', duration);
    } catch (e) {
        console.error('feed polling error', e);
        updateSSEFeedStatus(true, 'Erro ao buscar feed (polling)');
    }
}

function stopSSEFeed() {
    if (state.sse) {
        try {
            state.sse.close();
        } catch (e) {
            console.warn('Erro ao fechar SSE:', e);
        } finally {
            updateSSEFeedStatus(true, 'SSE parado!');
        }
        state.sse = null;
    }
}

// Substitui loadFeed por implementação baseada em SSE com reconexão e fallback polling
function setupSSEFeed() {
    if (state.sse) return; // idempotente
    state.feedReconnectAttempts = 0;
    state.feedPollIntervalId = null;

    const MAX_BACKOFF = 30000; // ms

    if (!window.EventSource) {
        console.warn('EventSource não suportado, usando polling de fallback');
        updateSSEFeedStatus(true, 'SSE não suportado, usando polling');
        (fetchFeedByPolling)();
        return;
    }

    function connect() {
        try {
            updateSSEFeedStatus(false, 'Conectando via SSE...');
            document.getElementById('feedDuration').textContent = 'atualização via SSE';
            const es = new EventSource(endpoints.stream);
            state.sse = es;
            es.onopen = () => {
                console.info('SSE conectado');
                updateSSEFeedStatus(false, 'Conectado via SSE');
                state.feedReconnectAttempts = 0;
            };

            es.onerror = (err) => {
                console.warn('Erro SSE, tentando reconectar', err);
                updateSSEFeedStatus(true, 'Erro na conexão SSE, tentando reconectar...');
                try {
                    es.close();
                } catch (e) {
                    console.warn('Erro ao fechar EventSource:', e);
                }
                state.sse = null;
                state.feedReconnectAttempts = (state.feedReconnectAttempts || 0) + 1;
                const attempt = state.feedReconnectAttempts;
                const backoff = Math.min(MAX_BACKOFF, 1000 * Math.pow(2, attempt - 1));
                const jitter = Math.floor(Math.random() * 1000);
                const delay = backoff + jitter;
                // se já chegou no máximo, cai para polling
                if (backoff >= MAX_BACKOFF) {
                    console.warn('Reconexões SSE excederam limite, ativando polling de fallback');
                    updateSSEFeedStatus(true, 'Não foi possível reconectar via SSE, usando polling');
                    return;
                }
                setTimeout(() => connect(), delay);
            };

            es.addEventListener('feedback-processed', (event) => {
                try {
                    const payload = JSON.parse(event.data);
                    if (Array.isArray(payload)) {
                        for (const item of payload) {
                            appendFeedItem(item);
                        }
                    } else {
                        appendFeedItem(payload);
                    }
                } catch (err) {
                    console.error('Mensagem SSE inválida', err, event.data);
                    updateSSEFeedStatus(true, 'Erro ao processar mensagem SSE');
                }
            });

        } catch (e) {
            console.error('falha ao inicializar EventSource, utilize polling', e);
            updateSSEFeedStatus(true, 'Erro ao conectar via SSE, usando polling');
            stopSSEFeed();
            (fetchFeedByPolling)();
        }
    }

    // inicializa conexão
    connect();

}

async function loadFeed() {
    // Check if SSE toggle is enabled
    const feedToggle = document.getElementById('feedToggle');
    const sseEnabled = feedToggle?.checked;

    // If SSE is enabled and time filter allows it, setup SSE
    if (sseEnabled && state.timeFilter.type === 'all') {
        setupSSEFeed();
    } else {
        // Use polling for initial load or when SSE is disabled
        await fetchFeedByPolling();
    }
}

async function refreshGlobalMetrics() {
    const m = await timedGetData('metrics', true);
    document.getElementById('kpiGlobalTotal').textContent = m.data.totalFeedbacks;
    document.getElementById('kpiGlobalTopics').textContent = m.data.distinctTopics;
    document.getElementById('kpiGlobalAvg').textContent = `${m.data.avgSentimentPercentage}%`;
    updateDuration('kpiGlobalDuration', m.duration);
}

async function refreshMetrics() {
    const { startTime, endTime } = calculateTimeRange();
    updateTimeFilterDisplay(startTime, endTime);
    const m = await timedGetData('metrics');
    document.getElementById('kpiTotal').textContent = m.data.totalFeedbacks;
    document.getElementById('kpiTopics').textContent = m.data.distinctTopics;
    document.getElementById('kpiAvg').textContent = `${m.data.avgSentimentPercentage}%`;
    updateDuration('kpiDuration', m.duration);
}

function updateTimeFilterDisplay(startTime, endTime){

    const timeFilterSelect = document.getElementById('timeFilterSelect');

    const selectedOption = `${timeFilterSelect.options[timeFilterSelect.selectedIndex].text}`;    

    const displayElement = document.getElementById('kpiPeriodo');
    if (startTime && endTime) {
        const date1 = dateFormat(new Date(startTime));
        const date2 = dateFormat(new Date(endTime));
        displayElement.textContent = `${selectedOption} - ${date1} - ${date2}`;
    } else {
        displayElement.textContent = 'Todos';
    }
}

async function refreshSentiments() {
    const s = await timedGetData('sentiments');
    buildSentimentsChart(s.data.data);
    updateDuration('sentimentsDuration', s.duration);
}

async function refreshTopics() {
    const t = await timedGetData('topics');
    buildTopicsChart(t.data.data);
    updateDuration('topicsDuration', t.duration);
}

async function refreshTrends() {
    const tr = await timedGetData('trends');
    buildTrendsChart(tr.data.data);
    updateDuration('trendsDuration', tr.duration);
}

async function refreshAll() {
    // Fire all refreshes concurrently and do not wait sequentially
    const tasks = [refreshGlobalMetrics(), refreshMetrics(), refreshSentiments(), refreshTopics(), refreshTrends(), loadFeed()];
    const results = await Promise.allSettled(tasks);
    for (const [idx, res] of results.entries()) {
        if (res.status === 'rejected') {
            console.error(`refreshAll: task ${idx} failed`, res.reason);
        }
    }
}

// --- Polling for data refresh (configurable via combobox) ---
// state.dataPollIntervalId holds the interval timer id (if any)
state.dataPollIntervalId = null;
state.dataPollProgressTimerId = null; // updates the progress bar frequently
state.dataPollRemainingMs = 0;
const POLL_STORAGE_KEY = 'poly_poll_interval_ms';

function stopDataPolling() {
    if (state.dataPollIntervalId) {
        clearInterval(state.dataPollIntervalId);
        state.dataPollIntervalId = null;
        console.info('Data polling stopped');
    }
    stopProgressBar();
}

function startDataPolling(intervalMs) {
    stopDataPolling();
    if (!intervalMs || intervalMs <= 0) return;

    // run immediately once, then schedule
    const runOnce = () => {
        // reset remaining so progress bar restarts
        state.dataPollRemainingMs = intervalMs;
        updateProgressBar();

        // Only refresh the four data charts as requested
        Promise.allSettled([refreshGlobalMetrics(),refreshMetrics(), refreshSentiments(), refreshTopics(), refreshTrends(), loadFeed()])
            .then(results => {
                for (const [i, r] of results.entries()) {
                    if (r.status === 'rejected') console.error('polling task failed', i, r.reason);
                }
            });
    };

    // execute immediately and schedule next runs
    runOnce();
    state.dataPollIntervalId = setInterval(runOnce, intervalMs);

    // start progress updater to animate time remaining
    startProgressBar(intervalMs);
    console.info('Data polling started, interval ms=', intervalMs);
}

function startProgressBar(intervalMs) {
    stopProgressBar();
    state.dataPollRemainingMs = intervalMs;

    // ensure UI element exists
    const select = createOrAttachPollSelect();
    const wrapper = select.closest('.poll-select-wrapper') || document.getElementById('pollWrapper');
    if (!wrapper) return;
    wrapper.classList.remove('hidden');
    const bar = wrapper.querySelector('.poll-progress-bar');
    const label = wrapper.querySelector('.poll-progress-label');
    if (!bar || !label) return;

    const TICK = 200; // ms
    state.dataPollProgressTimerId = setInterval(() => {
        state.dataPollRemainingMs = Math.max(0, state.dataPollRemainingMs - TICK);
        updateProgressBar();
    }, TICK);
    updateProgressBar();
}

function stopProgressBar() {
    if (state.dataPollProgressTimerId) {
        clearInterval(state.dataPollProgressTimerId);
        state.dataPollProgressTimerId = null;
    }
    // hide UI
    const sel = document.getElementById('pollIntervalSelect');
    if (sel) {
        const wrapper = sel.closest('.poll-select-wrapper') || document.getElementById('pollWrapper');
        if (wrapper) {
            const bar = wrapper.querySelector('.poll-progress-bar');
            const label = wrapper.querySelector('.poll-progress-label');
            if (bar) bar.style.width = '0%';
            if (label) label.textContent = '';
            // keep wrapper visible but show empty state
        }
    }
}

function updateProgressBar() {
    const sel = document.getElementById('pollIntervalSelect');
    if (!sel) return;
    const wrapper = sel.closest('.poll-select-wrapper') || document.getElementById('pollWrapper');
    if (!wrapper) return;
    const bar = wrapper.querySelector('.poll-progress-bar');
    const label = wrapper.querySelector('.poll-progress-label');
    const intervalMs = parseInt(sel.value, 10) || 0;
    if (!bar || !label) return;
    if (!intervalMs || intervalMs <= 0) {
        bar.style.width = '0%';
        label.textContent = 'Polling Off';
        return;
    }
    const remaining = Math.max(0, state.dataPollRemainingMs || 0);
    const pct = Math.max(0, Math.min(100, Math.round(((intervalMs - remaining) / intervalMs) * 100)));
    bar.style.width = pct + '%';
    // show remaining seconds with 1 decimal
    label.textContent = `${(remaining / 1000).toFixed(1)}s`;
}

function createOrAttachPollSelect() {
    const existing = document.getElementById('pollIntervalSelect');
    if (existing) return existing;

    // build select with options: Off, 5s, 10s, 30s, 1m
    const select = document.createElement('select');
    select.id = 'pollIntervalSelect';
    select.title = 'Polling interval for data charts';
    const opts = [
        { v: '0', t: 'Off' },
        { v: '5000', t: '5s' },
        { v: '10000', t: '10s' },
        { v: '30000', t: '30s' },
        { v: '60000', t: '1m' }
    ];
    for (const o of opts) {
        const opt = document.createElement('option');
        opt.value = o.v;
        opt.textContent = o.t;
        select.appendChild(opt);
    }

    // try to append near the refresh button if present
    const refreshBtn = document.getElementById('refreshBtn');
    const wrapper = document.createElement('div');
    wrapper.id = 'pollWrapper';
    wrapper.className = 'poll-select-wrapper';
    const label = document.createElement('label');
    label.htmlFor = select.id;
    label.textContent = 'Polling: ';
    label.style.marginLeft = '8px';
    // progress bar container
    const progressContainer = document.createElement('div');
    progressContainer.className = 'poll-progress-container';
    progressContainer.style.display = 'inline-block';
    progressContainer.style.width = '180px';
    progressContainer.style.height = '10px';
    progressContainer.style.marginLeft = '8px';
    progressContainer.style.verticalAlign = 'middle';
    progressContainer.style.background = 'rgba(0,0,0,0.12)';
    progressContainer.style.borderRadius = '6px';
    progressContainer.style.overflow = 'hidden';

    const progressBar = document.createElement('div');
    progressBar.className = 'poll-progress-bar';
    progressBar.style.height = '100%';
    progressBar.style.width = '0%';
    progressBar.style.background = 'linear-gradient(90deg, #7c5cff, #4fa3ff)';
    progressBar.style.transition = 'width 0.2s linear';

    progressContainer.appendChild(progressBar);

    const progressLabel = document.createElement('span');
    progressLabel.className = 'poll-progress-label';
    progressLabel.style.marginLeft = '8px';
    progressLabel.style.fontSize = '12px';
    progressLabel.style.color = getThemeVar('--legend-label') || '#cdd5f0';

    wrapper.appendChild(label);
    wrapper.appendChild(select);
    wrapper.appendChild(progressContainer);
    wrapper.appendChild(progressLabel);

    if (refreshBtn && refreshBtn.parentNode) {
        refreshBtn.parentNode.insertBefore(wrapper, refreshBtn.nextSibling);
    } else {
        // fallback: append to body
        document.body.appendChild(wrapper);
    }

    // restore saved value
    const saved = localStorage.getItem(POLL_STORAGE_KEY);
    if (saved) {
        select.value = saved;
    }

    select.addEventListener('change', (e) => {
        const v = parseInt(e.target.value, 10) || 0;
        localStorage.setItem(POLL_STORAGE_KEY, String(v));
        if (v > 0) startDataPolling(v);
        else stopDataPolling();
    });

    // if a saved positive value exists, start polling
    if (saved && parseInt(saved, 10) > 0) startDataPolling(parseInt(saved, 10));

    return select;
}


// replace refreshBtn listener to also reset progress when manual refresh occurs
const refreshBtnEl = document.getElementById('refreshBtn');
if (refreshBtnEl) {
    refreshBtnEl.addEventListener('click', () => {
        refreshAll();
        // reset progress remaining if polling active
        const sel = document.getElementById('pollIntervalSelect');
        if (sel) {
            const iv = parseInt(sel.value, 10) || 0;
            if (iv > 0) state.dataPollRemainingMs = iv;
        }
        updateProgressBar();
    });
}

// Theme handling
const THEME_KEY = 'poly_theme';

function detectInitialTheme() {
    const saved = localStorage.getItem(THEME_KEY);
    if (saved === 'dark' || saved === 'light') return saved;
    const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    return prefersDark ? 'dark' : 'light';
}

function applyFeedBySSE(activateSSE) {
    // Disable SSE if time filter is active (not "all")
    const hasTimeFilter = state.timeFilter.type !== 'all';

    if (hasTimeFilter && activateSSE) {
        document.getElementById('feedToggleLabel').textContent = 'SSE desabilitado (filtro temporal ativo)';
        document.getElementById('feedToggle').checked = false;
        localStorage.setItem('sseEnabled', 'false');
        stopSSEFeed();
        return;
    }

    if (activateSSE) {
        document.getElementById('feedToggleLabel').textContent = 'Usando Server-Sent Events (SSE)';
        setupSSEFeed();
    } else {
        document.getElementById('feedToggleLabel').textContent = 'Usando Polling';
        stopSSEFeed();
    }
}

function applyTheme(theme) {
    state.theme = theme;
    document.documentElement.setAttribute('data-theme', theme);
    const sel = document.getElementById('themeSelect');
    if (sel && sel.value !== theme) sel.value = theme;
    const tog = document.getElementById('themeToggle');
    if (tog) tog.checked = theme === 'dark';
    localStorage.setItem(THEME_KEY, theme);
    // Re-apply chart options/colors without re-fetching data
    for (const id in state.charts) {
        const chart = state.charts[id];
        // rebuild options for current type
        chart.options = buildOptions(chart.config.type, {});
        // recolor datasets
        if (chart.config.type === 'pie') {
            const palette = getSeriesPalette(chart.data.labels.length);
            chart.data.datasets.forEach(ds => ds.backgroundColor = palette);
        } else if (chart.config.type === 'bar') {
            const p = getSeriesPalette(1)[0];
            chart.data.datasets.forEach(ds => {
                ds.backgroundColor = withAlpha(p, 'B3');
                ds.borderColor = p;
            });
        } else if (chart.config.type === 'line') {
            const palette = getSeriesPalette(chart.data.datasets.length);
            chart.data.datasets.forEach((ds, i) => {
                ds.borderColor = palette[i];
                ds.backgroundColor = withAlpha(palette[i], '4D');
            });
        }
        chart.update('none');
    }
}

const themeSelect = document.getElementById('themeSelect');
if (themeSelect) {
    themeSelect.addEventListener('change', (e) => applyTheme(e.target.value));
}

const themeToggle = document.getElementById('themeToggle');
if (themeToggle) {
    themeToggle.addEventListener('change', (e) => applyTheme(e.target.checked ? 'dark' : 'light'));
}

const feedToggle = document.getElementById('feedToggle');
if (feedToggle) {
    // Load saved SSE preference
    const savedSSEEnabled = localStorage.getItem('sseEnabled');
    if (savedSSEEnabled !== null) {
        feedToggle.checked = savedSSEEnabled === 'true';
    }

    feedToggle.addEventListener('change', (e) => {
        const isChecked = e.target.checked;
        // Save preference
        localStorage.setItem('sseEnabled', isChecked.toString());
        applyFeedBySSE(isChecked);
    });
}

// Time Filter Event Listeners
const timeFilterSelect = document.getElementById('timeFilterSelect');
const customRangeDiv = document.getElementById('customRange');
const startTimeInput = document.getElementById('startTime');
const endTimeInput = document.getElementById('endTime');

if (timeFilterSelect) {
    // Load saved filter from localStorage
    const savedFilter = localStorage.getItem('timeFilter');
    if (savedFilter) {
        try {
            const filter = JSON.parse(savedFilter);
            state.timeFilter = filter;
            timeFilterSelect.value = filter.type;

            if (filter.type === 'custom' && filter.startTime && filter.endTime) {
                startTimeInput.value = filter.startTime.slice(0, 16);
                endTimeInput.value = filter.endTime.slice(0, 16);
                customRangeDiv.style.display = 'flex';
            }

            // Apply SSE logic based on saved filter
            if (filter.type !== 'all') {
                const feedToggle = document.getElementById('feedToggle');
                if (feedToggle?.checked) {
                    feedToggle.checked = false;
                    localStorage.setItem('sseEnabled', 'false');
                    applyFeedBySSE(false);
                }
            }
        } catch (e) {
            console.error('Failed to load saved filter:', e);
        }
    }

    timeFilterSelect.addEventListener('change', (e) => {
        const filterType = e.target.value;
        state.timeFilter.type = filterType;

        // Limpar cache de trends quando filtro muda para garantir dados frescos
        if (state.trendsCache) {
            state.trendsCache.clear();
        }

        if (filterType === 'custom') {
            customRangeDiv.style.display = 'flex';

            // Set default values if empty
            if (!startTimeInput.value) {
                const now = new Date();
                const oneHourAgo = new Date(now.getTime() - 60 * 60 * 1000);
                startTimeInput.value = oneHourAgo.toISOString().slice(0, 16);
                endTimeInput.value = now.toISOString().slice(0, 16);
            }

            // No need to call updateCustomRange here, just save the filter
            saveTimeFilter();
        } else {
            customRangeDiv.style.display = 'none';
            state.timeFilter.startTime = null;
            state.timeFilter.endTime = null;
            saveTimeFilter();

            // Disable SSE when filter is active (not "all")
            if (filterType !== 'all') {
                const feedToggle = document.getElementById('feedToggle');
                if (feedToggle?.checked) {
                    feedToggle.checked = false;
                    localStorage.setItem('sseEnabled', 'false');
                    applyFeedBySSE(false);
                }
            }

            refreshAll();
        }
    });
}

function updateCustomRange() {
    const startValue = startTimeInput.value;
    const endValue = endTimeInput.value;

    if (!startValue || !endValue) {
        return;
    }

    const startDate = new Date(startValue);
    const endDate = new Date(endValue);

    // Validation: start must be before end
    if (startDate >= endDate) {
        alert('Data inicial deve ser anterior à data final');
        return;
    }

    state.timeFilter.startTime = startDate.toISOString();
    state.timeFilter.endTime = endDate.toISOString();
    saveTimeFilter();

    // Limpar cache de trends quando filtro personalizado muda
    if (state.trendsCache) {
        state.trendsCache.clear();
    }

    // Disable SSE when custom range is active
    const feedToggle = document.getElementById('feedToggle');
    if (feedToggle?.checked) {
        feedToggle.checked = false;
        localStorage.setItem('sseEnabled', 'false');
        applyFeedBySSE(false);
    }

    refreshAll();
};

if (startTimeInput && endTimeInput) {


    startTimeInput.addEventListener('change', updateCustomRange);
    endTimeInput.addEventListener('change', updateCustomRange);
}

function saveTimeFilter() {
    localStorage.setItem('timeFilter', JSON.stringify(state.timeFilter));
}

// Initialize theme before drawing charts
applyTheme(detectInitialTheme());

// Apply SSE toggle state based on saved preference and current filter
const initialFeedToggle = document.getElementById('feedToggle');
const sseEnabled = initialFeedToggle?.checked;
applyFeedBySSE(sseEnabled);

// initialize poll select on page load
createOrAttachPollSelect();

// Initial data refresh with applied time filters
refreshAll();