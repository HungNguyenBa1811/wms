import assert from 'node:assert/strict';
import { execFile, spawn } from 'node:child_process';
import { randomBytes, randomUUID } from 'node:crypto';
import { once } from 'node:events';
import { createWriteStream, mkdtempSync, rmSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';
import { promisify } from 'node:util';

// Runs the four packaged services on MySQL and breaks the Purchasing -> Inventory link.
// The first start recreates the <prefix>_*_test schemas. The restart uses the default settings, which keep data.
const prefix = process.env.WMS_TEST_SCHEMA ?? 'wms';
const services = ['identity', 'catalog', 'inventory', 'purchasing'];
const ports = { identity: 19081, catalog: 19082, inventory: 19083, purchasing: 19084, proxy: 19183 };
const url = name => 'http://127.0.0.1:' + ports[name];
const secret = randomBytes(64).toString('base64');
const receiptKey = randomBytes(32).toString('hex');
const temp = mkdtempSync(join(tmpdir(), 'wms-recovery-'));
const running = {};

const warehouseId = 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1';
const supplierId = 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1';
const productId = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

const jar = name => name + '-service-0.0.1-SNAPSHOT.jar';

// An extracted jar starts in about half the time
async function extract(name) {
    await promisify(execFile)('java', ['-Djarmode=tools', '-jar', `services/${name}-service/target/${jar(name)}`,
        'extract', '--destination', join(temp, name)]);
}

async function start(name, profile = 'default') {
    const child = spawn('java', ['-Xmx256m', '-XX:TieredStopAtLevel=1', '-XX:+UseSerialGC', '-jar', join(temp, name, jar(name)),
        '--spring.profiles.active=' + profile, '--server.port=' + ports[name], '--eureka.client.enabled=false',
        '--wms.services.catalog-url=' + url('catalog'), '--wms.services.purchasing-url=' + url('purchasing'),
        '--wms.services.inventory-url=' + url(name === 'purchasing' ? 'proxy' : 'inventory'),
        // Same schedule as production, in fractions of a second instead of minutes
        '--wms.receipt-retry.first-delay=300ms', '--wms.receipt-retry.scan-cron=* * * * * ?'
    ], {
        env: {
            ...process.env,
            SPRING_DATASOURCE_URL: `jdbc:mysql://${process.env.WMS_DB_HOST ?? 'localhost:3306'}/${prefix}_${name}_test`
                + '?createDatabaseIfNotExist=true&rewriteBatchedStatements=true',
            SPRING_DATASOURCE_USERNAME: process.env.WMS_DB_USERNAME ?? 'wms',
            SPRING_DATASOURCE_PASSWORD: process.env.WMS_DB_PASSWORD ?? 'wms',
            JWT_SECRET: secret,
            WMS_RECEIPT_KEY: receiptKey
        }
    });
    running[name] = child;
    const log = createWriteStream(join(temp, name + '.log'), { flags: 'a' });
    child.stdout.pipe(log, { end: false });
    child.stderr.pipe(log, { end: false });
    await until(name + ' to start', async () => {
        assert.equal(child.exitCode, null, `${name} stopped, see ${temp}`);
        return fetch(url(name)).then(() => true, () => false);
    }, 90);
}

async function kill(name) {
    running[name].kill('SIGKILL');
    await once(running[name], 'exit');
}

async function until(what, check, seconds = 40) {
    for (const end = Date.now() + seconds * 1000; Date.now() < end; await sleep(200)) {
        const result = await check();
        if (result) return result;
    }
    assert.fail('Timed out waiting for ' + what);
}

// What happens to the receipt of an order on its way to Inventory:
// refuse       never forwarded
// lose-answer  Inventory commits, the connection closes without an answer
// hang-before  never forwarded, Purchasing keeps waiting
// hang-after   Inventory commits, Purchasing keeps waiting
const faults = new Map();
const seen = new Set();
const held = new Map();
const proxy = createServer(async (req, res) => {
    const chunks = [];
    for await (const chunk of req) chunks.push(chunk);
    const body = Buffer.concat(chunks);
    const forward = () => fetch(url('inventory') + req.url, {
        method: req.method, body: body.length ? body : undefined,
        headers: Object.fromEntries(['authorization', 'content-type', 'x-wms-receipt-key', 'accept']
            .filter(name => req.headers[name]).map(name => [name, req.headers[name]]))
    });
    const orderId = req.url === '/internal/receipts' ? JSON.parse(body).orderId : undefined;
    const fault = faults.get(orderId);
    try {
        if (fault === 'refuse') return res.destroy();
        if (fault === 'hang-before') {
            held.set(orderId, forward);
            return seen.add(orderId);
        }
        const answer = await forward();
        const content = Buffer.from(await answer.arrayBuffer());
        if (fault) {
            assert.equal(answer.status, 200);
            seen.add(orderId);
            if (fault === 'lose-answer') res.destroy();
            return;
        }
        res.writeHead(answer.status, { 'Content-Type': answer.headers.get('content-type') ?? 'text/plain' }).end(content);
    } catch {
        res.destroy();
    }
});

let staff;
let admin;
async function login() {
    const token = async (username, password) =>
        (await api('identity', 'auth/login', { body: { username, password }, as: null })).accessToken;
    [staff, admin] = await Promise.all([token('staff', 'staff'), token('admin', '12345678')]);
}

async function api(service, path, { body, as = staff, expected = 200 } = {}) {
    const response = await fetch(url(service) + '/api/' + path, {
        method: body ? 'POST' : 'GET',
        headers: { 'Content-Type': 'application/json', ...(as && { Authorization: 'Bearer ' + as }) },
        body: body && JSON.stringify(body)
    });
    const data = await response.json();
    assert.equal(response.status, expected, `${path}: ${JSON.stringify(data)}`);
    return data;
}

const find = id => api('purchasing', 'purchase-orders/' + id);
const reconcile = (id, options) => api('purchasing', `purchase-orders/${id}/receive/reconcile`, { body: {}, as: admin, ...options });
const receive = (id, lotNumber, expected) =>
    api('purchasing', `purchase-orders/${id}/receive`, { body: { items: [{ productId, lotNumber }] }, expected });
const received = id => until(id + ' to be received', async () => (await find(id)).status === 'RECEIVED');

async function newOrder(fault) {
    const { id } = await api('purchasing', 'purchase-orders', {
        body: { warehouseId, supplierId, items: [{ productId, quantity: 3, unitCost: 100 }] }
    });
    if (fault) faults.set(id, fault);
    return id;
}

async function assertPosted(lotNumber, times) {
    const filter = new URLSearchParams({ warehouseId, productId, size: '1000' });
    const lots = await api('inventory', `inventory-lots?${filter}&lotNumber=${lotNumber}`);
    const movements = await api('inventory', 'stock-movements?' + filter);
    assert.equal(lots.content[0]?.quantity ?? 0, times * 3, lotNumber + ' quantity');
    assert.equal(movements.content.filter(movement => movement.lotNumber === lotNumber).length, times, lotNumber + ' movements');
}

const newLot = name => `${name}-${randomUUID()}`.toUpperCase();
const pass = message => console.log('PASS', message);

async function lostAnswer() {
    const id = await newOrder('lose-answer');
    const lot = newLot('lost');
    await receive(id, lot, 503);
    assert.equal((await find(id)).status, 'RECEIVING');
    await assertPosted(lot, 1);
    faults.delete(id);
    await received(id);
    await assertPosted(lot, 1);
    pass('answer lost after Inventory committed: received automatically, stock added once');
}

const totals = async () => {
    const pages = await Promise.all([api('catalog', 'products'), api('inventory', 'inventory-lots'),
        api('inventory', 'stock-movements'), api('purchasing', 'purchase-orders')]);
    return pages.map(page => page.totalElements);
};

async function restart() {
    const orders = { before: await newOrder('hang-before'), after: await newOrder('hang-after') };
    const lots = { before: newLot('before'), after: newLot('after') };
    const calls = Object.keys(orders).map(key => receive(orders[key], lots[key]).then(() => 'answered', () => 'cut off'));
    await until('both receipts to be in flight', () => Object.values(orders).every(id => seen.has(id)));
    const before = await totals();
    await kill('purchasing');
    assert.deepEqual(await Promise.all(calls), ['cut off', 'cut off']);
    await assertPosted(lots.before, 0);
    await assertPosted(lots.after, 1);

    await Promise.all(['identity', 'catalog', 'inventory'].map(kill));
    await Promise.all(['identity', 'catalog', 'inventory'].map(name => start(name)));
    assert.equal((await api('inventory', 'stock-movements')).totalElements, before[2]);
    faults.clear();
    await start('purchasing');
    await login();
    for (const key of Object.keys(orders)) {
        await received(orders[key]);
        await assertPosted(lots[key], 1);
    }
    before[1]++;
    before[2]++;
    assert.deepEqual(await totals(), before);
    pass('Purchasing killed before and after Inventory committed: both orders received after restart, stock added once');
    pass('restart with the default settings keeps the data of all four services');
}

const exhausted = id => until(id + ' to use every attempt', async () => {
    const order = await find(id);
    assert.equal(order.status, 'RECEIVING');
    return order.nextRetryAt === null && order;
});

async function exhaustAndReconcile() {
    const [missing, posted, late] = [await newOrder('refuse'), await newOrder('lose-answer'), await newOrder('hang-before')];
    const lots = { missing: newLot('missing'), posted: newLot('posted'), late: newLot('late') };
    const lateCall = receive(late, lots.late, 503);
    await until('the late receipt to be held', () => held.has(late));
    const release = held.get(late);
    faults.set(late, 'refuse');
    await Promise.all([lateCall, receive(missing, lots.missing, 503), receive(posted, lots.posted, 503)]);
    await reconcile(missing, { expected: 409 });

    for (const order of await Promise.all([missing, posted, late].map(exhausted))) assert.equal(order.retryCount, 5);
    await reconcile(missing, { as: staff, expected: 403 });
    pass('five automatic attempts, then the order waits for an admin');

    faults.clear();
    assert.equal((await reconcile(posted)).status, 'RECEIVED');
    await assertPosted(lots.posted, 1);
    assert.equal((await reconcile(missing)).status, 'PENDING');
    const corrected = newLot('corrected');
    assert.equal((await receive(missing, corrected)).status, 'RECEIVED');
    await assertPosted(lots.missing, 0);
    await assertPosted(corrected, 1);
    pass('reconciliation confirms a posted receipt and reopens a missing one');

    assert.equal((await reconcile(late)).status, 'PENDING');
    assert.equal((await release()).status, 200);
    const replacement = newLot('replacement');
    await receive(late, replacement, 503);
    const stuck = await exhausted(late);
    const conflict = await reconcile(late, { expected: 409 });
    assert.match(conflict.message, /different receipt/);
    assert.equal((await find(late)).status, 'RECEIVING');
    await assertPosted(lots.late, 1);
    await assertPosted(replacement, 0);
    pass(`late receipt with another lot: reconciliation answers 409, stock added once (lastError: ${stuck.lastError})`);
}

try {
    proxy.listen(ports.proxy, '127.0.0.1');
    await once(proxy, 'listening');
    await Promise.all(services.map(extract));
    await Promise.all(services.map(name => start(name, 'seed')));
    await login();
    await lostAnswer();
    await restart();
    await exhaustAndReconcile();
} catch (error) {
    console.error('FAIL', error.message, '\nLogs:', temp);
    process.exitCode = 1;
} finally {
    await Promise.all(Object.keys(running).filter(name => running[name].exitCode === null && !running[name].killed).map(kill));
    proxy.close();
    proxy.closeAllConnections();
    const finished = process.exitCode ? services.map(name => join(temp, name)) : [temp];
    for (const path of finished) rmSync(path, { recursive: true, force: true, maxRetries: 5 });
}
