import http from 'k6/http';
import { sleep, check, group } from 'k6';
import { Trend, Rate, Counter } from 'k6/metrics';

// ========================================================================
// K6 Dashboard Performance Test
// ========================================================================
// This script tests all 5 dashboard REST endpoints at a fixed 5-second
// polling interval. Each VU polls all endpoints sequentially.
//
// USAGE:
//   Basic (K6 Web Dashboard):
//     k6 run --out web-dashboard poly-k6-dashboard-performance.js
//
//   With InfluxDB + Grafana (Advanced):
//     k6 run --out influxdb=http://localhost:8086/k6 poly-k6-dashboard-performance.js
//
//   Custom configuration:
//     k6 run -e VUS=50 -e DURATION=5m -e SCENARIO=stress poly-k6-dashboard-performance.js
// ========================================================================

// Custom metrics for detailed analysis
const metricsLatency = new Trend('dashboard_metrics_latency', true);
const sentimentsLatency = new Trend('dashboard_sentiments_latency', true);
const topicsLatency = new Trend('dashboard_topics_latency', true);
const recentLatency = new Trend('dashboard_recent_latency', true);
const trendsLatency = new Trend('dashboard_trends_latency', true);

const errorRate = new Rate('errors');
const requestCounter = new Counter('requests_total');

// Configuration from environment variables
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const VUS = parseInt(__ENV.VUS || '10', 10);
const DURATION = __ENV.DURATION || '30s';
const SCENARIO = __ENV.SCENARIO || 'normal'; // Options: light, normal, stress, spike
const TIME_FILTER_TYPE = __ENV.TIME_FILTER_TYPE || 'all'; // Options: all, 5s, 10s, 30s, 1m, 5m, 10m, custom
const TIME_FILTER_START = __ENV.TIME_FILTER_START || null;
const TIME_FILTER_END = __ENV.TIME_FILTER_END || null;

// Calculate time range based on filter type (compatible with dashboard.js)
function calculateTimeRange() {
    if (TIME_FILTER_TYPE === 'all') {
        return { startTime: null, endTime: null };
    }

    if (TIME_FILTER_TYPE === 'custom') {
        return {
            startTime: TIME_FILTER_START || null,
            endTime: TIME_FILTER_END || null
        };
    }

    // Calculate for pre-defined periods (5s, 10s, 30s, 1m, etc.)
    const now = new Date();
    const endTimeISO = now.toISOString();
    let startTimeISO = null;

    const match = TIME_FILTER_TYPE.match(/^(\d+)[smh]$/);
    if (match) {
        const value = parseInt(match[1], 10);
        const unit = TIME_FILTER_TYPE.slice(-1); // last character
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

// Build URL with time filter query parameters
function buildURL(endpoint) {
    const { startTime, endTime } = calculateTimeRange();
    let url = `${BASE_URL}${endpoint}`;
    const params = [];
    
    if (startTime) {
        params.push(`startTime=${encodeURIComponent(startTime)}`);
    }
    if (endTime) {
        params.push(`endTime=${encodeURIComponent(endTime)}`);
    }
    
    if (params.length > 0) {
        url += '?' + params.join('&');
    }
    
    return url;
}

// Scenario configurations
const scenarios = {
    light: {
        executor: 'constant-vus',
        vus: Math.max(1, Math.floor(VUS * 0.3)),
        duration: DURATION,
    },
    normal: {
        executor: 'ramping-vus',
        startVUs: 0,
        stages: [
            { duration: '30s', target: VUS },
            { duration: DURATION, target: VUS },
            { duration: '30s', target: 0 },
        ],
    },
    stress: {
        executor: 'ramping-vus',
        startVUs: 0,
        stages: [
            { duration: '1m', target: VUS },
            { duration: '3m', target: VUS * 2 },
            { duration: '2m', target: VUS * 3 },
            { duration: '1m', target: 0 },
        ],
    },
    spike: {
        executor: 'ramping-vus',
        startVUs: 0,
        stages: [
            { duration: '30s', target: VUS },
            { duration: '10s', target: VUS * 5 },
            { duration: '30s', target: VUS },
            { duration: '10s', target: VUS * 5 },
            { duration: '30s', target: 0 },
        ],
    },
};

export const options = {
    scenarios: {
        dashboard_load: scenarios[SCENARIO] || scenarios.normal,
    },
    thresholds: {
        http_req_duration: ['p(95)<500', 'p(99)<1000'], // 95% of requests under 500ms, 99% under 1s
        http_req_failed: ['rate<0.05'], // Error rate should be less than 5%
        errors: ['rate<0.05'],
        dashboard_metrics_latency: ['p(90)<300', 'p(95)<500'],
        dashboard_sentiments_latency: ['p(90)<400', 'p(95)<600'],
        dashboard_topics_latency: ['p(90)<400', 'p(95)<600'],
        dashboard_recent_latency: ['p(90)<500', 'p(95)<800'],
        dashboard_trends_latency: ['p(90)<600', 'p(95)<1000'],
    },
    // Web dashboard configuration
    // Use --out web-dashboard when running the test
};

// Helper function to make requests and track metrics
function makeRequest(endpoint, name, metricTrend) {
    const url = buildURL(endpoint);
    const res = http.get(url, {
        tags: { name: name },
    });
    
    requestCounter.add(1);
    metricTrend.add(res.timings.duration);
    
    const success = check(res, {
        'status is 200': (r) => r.status === 200,
        'response has body': (r) => r.body && r.body.length > 0,
        'response time < 2s': (r) => r.timings.duration < 2000,
    });
    
    if (!success) {
        errorRate.add(1);
        console.error(`Request to ${name} failed: status=${res.status}, duration=${res.timings.duration}ms`);
    }
    
    return res;
}

// Fixed polling interval (5 seconds)
const POLL_INTERVAL = 5;

export default function () {
    // Each VU polls all endpoints in sequence at fixed interval
    
    group('Dashboard Metrics', () => {
        makeRequest('/dashboard/metrics', 'GET /dashboard/metrics', metricsLatency);
    });
    
    group('Dashboard Sentiments', () => {
        makeRequest('/dashboard/sentiments', 'GET /dashboard/sentiments', sentimentsLatency);
    });
    
    group('Dashboard Topics', () => {
        makeRequest('/dashboard/topics', 'GET /dashboard/topics', topicsLatency);
    });
    
    group('Dashboard Recent', () => {
        makeRequest('/dashboard/recent', 'GET /dashboard/recent', recentLatency);
    });
    
    group('Dashboard Trends', () => {
        makeRequest('/dashboard/trends', 'GET /dashboard/trends', trendsLatency);
    });
    
    // Fixed 5-second polling interval
    sleep(POLL_INTERVAL);
}

// Setup function (runs once before the test)
export function setup() {
    console.log('='.repeat(60));
    console.log('K6 Dashboard Performance Test');
    console.log('='.repeat(60));
    console.log(`Base URL: ${BASE_URL}`);
    console.log(`Scenario: ${SCENARIO}`);
    console.log(`Virtual Users: ${VUS}`);
    console.log(`Duration: ${DURATION}`);
    console.log(`Time Filter: ${TIME_FILTER_TYPE}`);
    if (TIME_FILTER_TYPE === 'custom') {
        console.log(`  Start Time: ${TIME_FILTER_START || 'not set'}`);
        console.log(`  End Time: ${TIME_FILTER_END || 'not set'}`);
    }
    console.log('='.repeat(60));
    
    // Verify that the application is running
    const healthCheck = http.get(`${BASE_URL}/dashboard/metrics`);
    if (healthCheck.status !== 200) {
        throw new Error(`Application is not responding at ${BASE_URL}. Status: ${healthCheck.status}`);
    }
    console.log('✓ Application is responding');
    console.log('='.repeat(60));
}

// Teardown function (runs once after the test)
export function teardown(data) {
    console.log('='.repeat(60));
    console.log('Test completed');
    console.log('='.repeat(60));
}
