import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { createServer, request } from 'node:http';
import { once } from 'node:events';

// Start Purchasing with --wms.services.inventory-url=http://127.0.0.1:18083.
// Only the Purchasing -> Inventory link is interrupted. Reads still go via Gateway.
let delayNextReceipt = false;
let delayedOrder;
const proxy = createServer((req, res) => {
    const upstream = request({
        host: '127.0.0.1', port: 8083, method: req.method, path: req.url,
        headers: { ...req.headers, host: 'localhost:8083', connection: 'close' }
    }, response => {
        if (delayNextReceipt && req.url === '/internal/receipts' && response.statusCode === 200) {
            delayNextReceipt = false;
            let ack = '';
            response.on('data', chunk => ack += chunk);
            response.on('end', () => {
                delayedOrder = ack;
                // The database has committed. Hold the ACK beyond ServiceClient's 3s timeout.
                setTimeout(() => res.writeHead(200, response.headers).end(ack), 4000);
            });
        } else {
            res.writeHead(response.statusCode, response.headers);
            response.pipe(res);
        }
    });
    upstream.on('error', () => res.writeHead(502).end());
    req.pipe(upstream);
});

async function listen() {
    proxy.listen(18083, '127.0.0.1');
    await once(proxy, 'listening');
}

let token;
async function api(path, body, expected = [200]) {
    const response = await fetch('http://127.0.0.1:8080/api/' + path, {
        method: body ? 'POST' : 'GET',
        headers: { 'Content-Type': 'application/json', ...(token && { Authorization: 'Bearer ' + token }) },
        body: JSON.stringify(body),
        signal: AbortSignal.timeout(10000)
    });
    const data = await response.json();
    assert.ok(expected.includes(response.status), path + ' returned ' + response.status + ' ' + JSON.stringify(data));
    return data;
}

const warehouseId = 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1';
const supplierId = 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1';
const productId = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
const lotNumber = 'M5-' + randomUUID();
const filter = new URLSearchParams({ warehouseId, productId });
const receipt = { items: [{ productId, lotNumber }] };

async function createOrder() {
    const order = await api('purchase-orders', {
        warehouseId, supplierId, items: [{ productId, quantity: 3, unitCost: 100 }]
    });
    return 'purchase-orders/' + order.id;
}

async function snapshot() {
    const inventory = await api('inventory?' + filter);
    const lots = await api('inventory-lots?' + filter + '&lotNumber=' + lotNumber);
    const movements = await api('stock-movements?' + filter);
    assert.equal(inventory.totalElements, 1);
    assert.ok(lots.totalElements <= 1);
    return [inventory.content[0].quantity, lots.content[0]?.quantity ?? 0, movements.totalElements];
}

async function run() {
    token = (await api('auth/login', { username: 'staff', password: 'staff' })).accessToken;
    const [stock, , movements] = await snapshot();
    async function check(count) {
        assert.deepEqual(await snapshot(), [stock + count * 3, count * 3, movements + count]);
    }

    const offline = await createOrder();
    await new Promise(resolve => proxy.close(resolve));
    await api(offline + '/receive', receipt, [503]);
    assert.equal((await api(offline)).status, 'RECEIVING');
    await check(0);
    await listen();
    assert.equal((await api(offline + '/receive/retry', {})).status, 'RECEIVED');
    await check(1);
    console.log('PASS connection refused and retry');

    const slow = await createOrder();
    delayNextReceipt = true;
    await api(slow + '/receive', receipt, [503]);
    assert.equal(delayedOrder, slow.split('/')[1]);
    assert.equal((await api(slow)).status, 'RECEIVING');
    await check(2);
    const retries = await Promise.all(Array.from({ length: 6 }, () =>
        api(slow + '/receive/retry', {}, [200, 409])));
    assert.equal(retries.filter(order => order.status === 'RECEIVED').length, 1);
    assert.equal(retries.filter(error => error.status === 409).length, 5);
    assert.equal((await api(slow)).status, 'RECEIVED');
    await api(slow + '/receive', receipt, [409]);
    await check(2);
    console.log('PASS timeout after commit, six concurrent retries and duplicate receive');

    const orders = await Promise.all(Array.from({ length: 6 }, createOrder));
    await Promise.all(orders.map(async path => {
        assert.equal((await api(path + '/receive', receipt)).status, 'RECEIVED');
    }));
    await check(8);
    console.log('PASS six concurrent orders into the same lot');
}

await listen();
if (process.argv.includes('--proxy-only')) {
    console.log('Forwarding 18083 to Inventory on 8083');
} else {
    try {
        await run();
    } finally {
        proxy.close();
    }
}
