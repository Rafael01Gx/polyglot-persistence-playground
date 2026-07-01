import http from 'k6/http';
import {sleep} from 'k6';

// Configuration from environment variables
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const VUS = parseInt(__ENV.VUS || '10', 10); // Default to 10 VUs if K6_VUS is not set
const DURATION = __ENV.DURATION || '5m'; // Default to 5 minute if K6_DURATION is not set
const SCENARIO = __ENV.SCENARIO || 'normal'; // Options: light, normal, stress, spike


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
}

export const options = {
    scenarios: {
        dashboard_load: scenarios[SCENARIO] || scenarios.normal,
    },
};

const loadJSON = (file) => {
    const f = open(file);
    return JSON.parse(f);
}

const loadSentiments = () => {
    const data = loadJSON('./../../sentiment-rules.json');
    const arr = new Array();
    for (const key in data) {
        const dataItem = data[key];
        if (dataItem)
            dataItem.forEach(item => arr.push(item));
    }
    return arr;
}

const loadTopics = () => {
    const data = loadJSON('./../../topics.json');
    return data.map(item => {
        const keywords = item['palavrasChave'];
        return keywords ? keywords : [];
    }).filter(a => a.length > 0).reduce((a, b) => a.concat(b));
}

const API_URL = 'http://localhost:8080/feedbacks';
const sentiments = loadSentiments();
const topics = loadTopics();

const getRandomInt = (min, max) => Math.floor(Math.random() * (max - min)) + min;
const getRandomElement = (arr) => arr[Math.floor(Math.random() * arr.length)];

const generateComment = () => {
    const commentPartsNumber = getRandomInt(1, 4);
    const sentimentsToCompute = new Array();
    const topicsToCompute = new Array();
    let comment = '';
    for (let i = 0; i < commentPartsNumber; i++) {
        const sentiment = getRandomElement(sentiments
            .filter(v => !sentimentsToCompute.includes(v)));
        sentimentsToCompute.push(sentiment);
        const topic = getRandomElement(topics
            .filter(v => !topicsToCompute.includes(v)));
        topicsToCompute.push(topic);
        comment += topic + " " + sentiment + "; ";
    }
    return comment;
}


export default function () {
    const url = API_URL;
    const comment = generateComment();
    console.log(`Sending comment: ${comment}`);
    http.post(url, JSON.stringify({"comment": comment}), {headers: {'Content-Type': 'application/json'}});
    sleep(getRandomInt(1, 15))
}


// Setup function (runs once before the test)
export function setup() {
    console.log('='.repeat(60));
    console.log('K6 Feedback Submission Simulation');
    console.log('='.repeat(60));
    console.log(`Base URL: ${BASE_URL}`);
    console.log(`Scenario: ${SCENARIO}`);
    console.log(`Virtual Users: ${VUS}`);
    console.log(`Duration: ${DURATION}`);
    console.log('='.repeat(60));

    // Verify that the application is running
    const healthCheck = http.get(`${BASE_URL}/actuator/health`);
    if (healthCheck.status !== 200) {
        throw new Error(`Application is not responding at ${BASE_URL}. Status: ${healthCheck.status}`);
    }
    console.log('✓ Application is responding');
    console.log('='.repeat(60));
}

// Teardown function (runs once after the test)
export function teardown(data) {
    console.log('='.repeat(60));
    console.log('Simulation completed');
    console.log('='.repeat(60));
}
