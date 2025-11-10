import http from 'k6/http';
import { check } from 'k6';

export const options = {
    stages: [
        { duration: '10s', target: 500 },
        { duration: '20s', target: 1000 },
        { duration: '30s', target: 1500 },
        { duration: '10s', target: 500 },
    ],
    thresholds: {
        http_req_duration: ['p(95)<2000'],
        http_req_failed: ['rate<0.3'],
    },
};

const BASE_URL = 'http://localhost:8080/api/v1';
const SINGLE_WALLET_ID = '11111111-1111-1111-1111-111111111111';

export function setup() {
    const createResponse = http.post(`${BASE_URL}/wallet`, JSON.stringify({
        walletId: SINGLE_WALLET_ID,
        operationType: 'DEPOSIT',
        amount: 10000000.00
    }), {
        headers: { 'Content-Type': 'application/json' },
        timeout: '10s'
    });

    return { walletId: SINGLE_WALLET_ID };
}

export default function (data) {
    const walletId = data.walletId;
    const operationType = Math.random() < 0.6 ? 'DEPOSIT' : 'WITHDRAW';
    const amount = (Math.random() * 1000 + 1).toFixed(2);

    const response = http.post(`${BASE_URL}/wallet`, JSON.stringify({
        walletId: walletId,
        operationType: operationType,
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