import http from 'k6/http';
import { check, sleep } from 'k6';
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js';

export const options = {
    stages: [
        { duration: '30s', target: 200 },   // Постепенный разгон
        { duration: '2m', target: 1000 },   // Пиковая нагрузка 1000 RPS
        { duration: '30s', target: 500 },   // Снижение нагрузки
        { duration: '30s', target: 0 },     // Завершение
    ],
    thresholds: {
        http_req_duration: ['p(95)<2000'],  // 95% запросов < 2s
        http_req_failed: ['rate<0.01'],     // Меньше 1% ошибок
        http_reqs: ['rate>800'],            // Минимум 800 RPS
    },
    noConnectionReuse: true, // Не переиспользовать соединения для реалистичной нагрузки
};

const BASE_URL = 'http://localhost:8080/api/v1';

// Глобальный массив кошельков
let wallets = [];

export function setup() {
    console.log('🚀 Creating 1000 wallets for stress test...');

    // Создаем 1000 кошельков через депозиты
    for (let i = 0; i < 1000; i++) {
        const walletId = uuidv4();
        const createResponse = http.post(`${BASE_URL}/wallet`, JSON.stringify({
            walletId: walletId,
            operationType: 'DEPOSIT',
            amount: 10000.00  // Начальный баланс для операций
        }), {
            headers: { 'Content-Type': 'application/json' },
            timeout: '10s'
        });

        if (createResponse.status === 200) {
            wallets.push(walletId);
            if (i % 100 === 0) {
                console.log(`Created ${i} wallets...`);
            }
        } else {
            console.log(`Failed to create wallet ${i}: ${createResponse.status}`);
        }
    }

    console.log(`✅ Created ${wallets.length} wallets successfully`);
    return { wallets: wallets };
}

export default function (data) {
    const wallets = data.wallets;

    if (wallets.length === 0) {
        console.log('❌ No wallets available for testing');
        return;
    }

    // Случайно выбираем кошелек
    const walletIndex = Math.floor(Math.random() * wallets.length);
    const walletId = wallets[walletIndex];

    // 60% депозитов, 40% выводов для реалистичного сценария
    const operationType = Math.random() < 0.6 ? 'DEPOSIT' : 'WITHDRAW';

    // Случайная сумма (1-500)
    const amount = (Math.random() * 499 + 1).toFixed(2);

    const payload = JSON.stringify({
        walletId: walletId,
        operationType: operationType,
        amount: parseFloat(amount)
    });

    const params = {
        headers: {
            'Content-Type': 'application/json',
        },
        tags: {
            name: 'wallet-operation',
            type: operationType
        },
        timeout: '15s'
    };

    // Отправляем операцию
    const operationResponse = http.post(`${BASE_URL}/wallet`, payload, params);

    // Проверяем успешность операции
    const operationChecks = check(operationResponse, {
        [`${operationType} operation status is 2xx`]: (r) => r.status >= 200 && r.status < 300,
        'operation response time < 3s': (r) => r.timings.duration < 3000,
        'operation has valid response format': (r) => {
            if (r.status >= 200 && r.status < 300) {
                try {
                    const body = JSON.parse(r.body);
                    return body.success !== undefined;
                } catch (e) {
                    return false;
                }
            }
            return true;
        }
    });

    // Если операция не удалась, логируем для отладки
    if (!operationChecks) {
        console.log(`❌ Operation failed: ${operationResponse.status} - ${operationResponse.body}`);
    }

    // 15% запросов проверяют баланс
    if (Math.random() < 0.15) {
        const balanceParams = {
            tags: { name: 'get-balance' },
            timeout: '5s'
        };

        const balanceResponse = http.get(`${BASE_URL}/wallets/${walletId}`, balanceParams);

        check(balanceResponse, {
            'balance check status is 200': (r) => r.status === 200,
            'balance response time < 1s': (r) => r.timings.duration < 1000,
            'balance has valid data structure': (r) => {
                if (r.status === 200) {
                    try {
                        const body = JSON.parse(r.body);
                        return body.success && body.data && body.data.id !== undefined;
                    } catch (e) {
                        return false;
                    }
                }
                return false;
            },
        });
    }

    // 5% запросов создают новые кошельки для динамической нагрузки
    if (Math.random() < 0.05) {
        const newWalletId = uuidv4();
        const newWalletResponse = http.post(`${BASE_URL}/wallet`, JSON.stringify({
            walletId: newWalletId,
            operationType: 'DEPOSIT',
            amount: 1000.00
        }), {
            headers: { 'Content-Type': 'application/json' },
            tags: { name: 'create-wallet' }
        });

        if (newWalletResponse.status === 200) {
            wallets.push(newWalletId);
        }
    }
}

export function teardown(data) {
    console.log(`\n📊 STRESS TEST COMPLETED`);
    console.log(`========================`);
    console.log(`Total wallets used: ${data.wallets.length}`);

    // Финальная проверка балансов случайных кошельков
    console.log('\n🔍 Final balance check for sample wallets:');
    const sampleWallets = data.wallets.slice(0, 10); // Проверяем первые 10

    for (let i = 0; i < sampleWallets.length; i++) {
        const walletId = sampleWallets[i];
        const response = http.get(`${BASE_URL}/wallets/${walletId}`, { timeout: '5s' });

        if (response.status === 200) {
            try {
                const body = JSON.parse(response.body);
                if (body.success && body.data) {
                    console.log(`Wallet ${i + 1}: ${walletId} - Balance: ${body.data.balance || 'N/A'}`);
                }
            } catch (e) {
                console.log(`Wallet ${i + 1}: ${walletId} - Failed to parse response`);
            }
        } else {
            console.log(`Wallet ${i + 1}: ${walletId} - Error: ${response.status}`);
        }
    }

    console.log('\n🎯 Test completed. Check k6 summary for detailed metrics.');
}