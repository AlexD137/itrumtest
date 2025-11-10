import http from 'k6/http';
import { check } from 'k6';
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js';

export const options = {
    stages: [
        { duration: '10s', target: 100 },
        { duration: '20s', target: 500 },
        { duration: '30s', target: 1000 },
        { duration: '20s', target: 1500 },
        { duration: '10s', target: 500 },
    ],
    thresholds: {
        http_req_duration: ['p(95)<2000'],
        http_req_failed: ['rate<0.3'],
    },
};

const BASE_URL = 'http://localhost:8080/api/v1';

export default function () {
    const walletId = uuidv4();
    const amount = (Math.random() * 1000 + 1).toFixed(2);

    const response = http.post(`${BASE_URL}/wallet`, JSON.stringify({
        walletId: walletId,
        operationType: 'DEPOSIT',
        amount: parseFloat(amount)
    }), {
        headers: { 'Content-Type': 'application/json' },
        timeout: '10s'
    });

    check(response, {
        'status is 2xx': (r) => r.status >= 200 && r.status < 300,
        'response time < 5s': (r) => r.timings.duration < 5000,
    });
}