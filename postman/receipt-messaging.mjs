import assert from 'node:assert/strict';
import { execFile } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { setTimeout as sleep } from 'node:timers/promises';
import { promisify } from 'node:util';

// Breaks the receiving flow in every place it can break: RabbitMQ, Inventory, Purchasing and the database.
// Runs on the disposable stack of postman/test-stack.sh, never on the data of the real one.
// Run some scenarios only: node postman/receipt-messaging.mjs duplicates poison
const gateway = 'http://127.0.0.1:18080/api/';
const broker = 'http://127.0.0.1:25672/api/';
const run = promisify(execFile);
const compose = (...args) => run('docker', ['compose', '-p', 'wms-test', '-f', 'compose.yaml', '-f', 'compose.test.yaml', ...args]);

const warehouseId = 'c1c1c1c1-c1c1-c1c1-c1c1-c1c1c1c1c1c1';
const supplierId = 'd1d1d1d1-d1d1-d1d1-d1d1-d1d1d1d1d1d1';
const productId = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
const quantity = 3;

// ---------- Containers, database and broker ----------

const stop = (...names) => compose('stop', ...names);
const kill = (...names) => compose('kill', ...names);
// One at a time, several JVMs starting together can freeze a laptop
async function start(...names) {
    for (const name of names) await compose('up', '-d', '--no-deps', '--no-build', '--wait', name);
}

async function sql(statement) {
    const { stdout } = await compose('exec', '-T', 'mysql', 'sh', '-c',
        'MYSQL_PWD=$MYSQL_PASSWORD mysql -uwms -N -B --default-character-set=utf8mb4 -e "$0"', statement);
    return stdout.trim().split('\n').filter(Boolean).map(row => row.split('\t'));
}

const count = async statement => Number((await sql(statement))[0][0]);

let brokerAuth;
async function rabbit(path, body, method = body ? 'POST' : 'GET') {
    const response = await fetch(broker + path, {
        method, headers: { Authorization: brokerAuth, 'Content-Type': 'application/json' }, body: body && JSON.stringify(body)
    });
    assert.ok(response.ok, `RabbitMQ ${path}: ${response.status}`);
    return response.status === 204 ? undefined : response.json();
}

const depth = async queue => (await rabbit('queues/%2F/' + queue)).messages;

const publish = (type, id, payload) => rabbit('exchanges/%2F/wms.messages/publish', {
    routing_key: type, payload, payload_encoding: 'string',
    properties: { message_id: id, content_type: 'application/json', delivery_mode: 2 }
}).then(({ routed }) => assert.ok(routed));

// ---------- API ----------

const tokens = {};
async function api(path, { body, as = 'warehouse', expected = 200 } = {}) {
    const response = await fetch(gateway + path, {
        method: body ? 'POST' : 'GET',
        headers: { 'Content-Type': 'application/json', ...(tokens[as] && { Authorization: 'Bearer ' + tokens[as] }) },
        body: body && JSON.stringify(body)
    });
    const text = await response.text();
    if (expected) assert.equal(response.status, expected, `${path}: ${text}`);
    const data = JSON.parse(text);
    return expected ? data : { status: response.status, data };
}

const received = [];
const find = id => api('purchase-orders/' + id);
const line = (lotNumber, expiryDate = null) => ({ items: [{ productId, lotNumber, expiryDate }] });
const receive = (id, lot, options = {}) =>
    api(`purchase-orders/${id}/receive`, { body: line(lot, options.expiryDate), expected: 202, ...options });
const retry = (id, options) => api(`purchase-orders/${id}/receive/retry`, { body: {}, expected: 202, ...options });
const reconcile = (id, options) => api(`purchase-orders/${id}/receive/reconcile`, { body: {}, as: 'manager', ...options });
const newLot = name => `${name}-${randomUUID().slice(0, 8)}`.toUpperCase();

async function newOrder() {
    const order = await api('purchase-orders', {
        as: 'purchasing',
        body: { warehouseId, supplierId, items: [{ productId, quantity, unitCost: 100 }] }
    });
    return order.id;
}

const newOrders = n => Promise.all(Array.from({ length: n }, newOrder));

async function until(what, check, seconds = 60) {
    for (const end = Date.now() + seconds * 1000; Date.now() < end; await sleep(150)) {
        const result = await check().catch(error => { if (error.code === 'ERR_ASSERTION' || error instanceof TypeError) return false; throw error; });
        if (result) return result;
    }
    assert.fail('Timed out waiting for ' + what);
}

const becomes = (id, status, seconds) => until(`${id} to be ${status}`, async () => {
    const order = await find(id);
    return order.status === status && order;
}, seconds);

async function assertReceived(id, seconds) {
    const order = await becomes(id, 'RECEIVED', seconds);
    assert.equal(order.receivedBy.username, 'warehouse');
    received.push(id);
    return order;
}

const movements = id => count(`SELECT COUNT(*) FROM wms_inventory.stock_movements WHERE reason = 'Receive purchase order ${id}'`);
const movementsInto = lots => count(`SELECT COUNT(*) FROM wms_inventory.stock_movements m
    JOIN wms_inventory.inventory i ON i.id = m.inventory_id WHERE i.lot_number LIKE '${lots}'`);
const lotStock = lot => count(`SELECT COALESCE(SUM(quantity), 0) FROM wms_inventory.inventory WHERE lot_number = '${lot}'`);
const requests = id => sql(`SELECT id, payload FROM wms_purchasing.outbox_messages
    WHERE type = 'receipt.requested' AND payload LIKE '%${id}%' ORDER BY created_at`);

async function assertPosted(id, lot, times = 1) {
    assert.equal(await movements(id), times, `movements of ${id}`);
    assert.equal(await lotStock(lot), times * quantity, `stock of ${lot}`);
}

// ---------- Scenarios ----------

const scenarios = {
    async 'happy path'() {
        const id = await newOrder();
        const lot = newLot('ok');
        await receive(id, lot, { as: 'purchasing', expected: 403 });
        assert.equal((await find(id)).status, 'PENDING');
        const from = Date.now();
        assert.equal((await receive(id, lot)).status, 'RECEIVING');
        await assertReceived(id, 10);
        const took = Date.now() - from;
        await assertPosted(id, lot);
        await receive(id, lot, { expected: 409 });
        return `received ${took} ms after the click`;
    },

    async duplicates() {
        const id = await newOrder();
        const lot = newLot('dup');
        const clicks = await Promise.all(Array.from({ length: 10 }, () => receive(id, lot, { expected: 0 })));
        assert.ok(clicks.every(({ status }) => status === 202 || status === 409), JSON.stringify(clicks.map(c => c.status)));
        await assertReceived(id);
        const sent = await requests(id);
        assert.equal(sent.length, 1);
        await assertPosted(id, lot);

        // The broker delivers the same message again, then Purchasing sends another one for the same order
        const [messageId, payload] = sent[0];
        await Promise.all(Array.from({ length: 5 }, () => publish('receipt.requested', messageId, payload)));
        const others = Array.from({ length: 6 }, () => randomUUID());
        await Promise.all(others.map((other, i) =>
            publish('receipt.requested', other, i ? payload : payload.replace(lot, lot + '-OTHER'))));
        await until('the repeated messages to be processed', async () => await count(`SELECT COUNT(*)
            FROM wms_inventory.processed_messages WHERE message_id IN ('${others.join("','")}')`) === others.length);
        const answers = await sql(`SELECT payload FROM wms_inventory.outbox_messages WHERE payload LIKE '%${id}%'`);
        assert.deepEqual(new Set(answers.map(([answer]) => answer)).size, 1, 'every answer is the receipt that was posted');
        await assertPosted(id, lot);
        assert.equal(await lotStock(lot + '-OTHER'), 0);
        assert.equal((await find(id)).status, 'RECEIVED');
        return '10 clicks and 11 repeated messages, stock added once';
    },

    async 'expiry mismatch'() {
        const lot = newLot('exp');
        const [first, second] = await newOrders(2);
        await receive(first, lot, { expiryDate: '2030-01-31' });
        await assertReceived(first);
        await receive(second, lot, { expiryDate: '2030-02-28' });
        const order = await becomes(second, 'PENDING');
        assert.match(order.lastError, /2030-01-31/);
        assert.equal(await movements(second), 0);
        await receive(second, lot, { expiryDate: '2030-01-31' });
        assert.equal((await assertReceived(second)).lastError, null);
        assert.equal(await lotStock(lot), 2 * quantity);
        return 'back to PENDING with the reason, received after the correction';
    },

    async 'rabbitmq down'() {
        const orders = await newOrders(3);
        const lots = orders.map(() => newLot('mq'));
        await stop('rabbitmq');
        for (const [i, id] of orders.entries()) assert.equal((await receive(id, lots[i])).status, 'RECEIVING');
        await sleep(1500);
        assert.equal(await count('SELECT COUNT(*) FROM wms_purchasing.outbox_messages WHERE sent_at IS NULL'), 3);
        // Purchasing also has to come up without the broker
        await kill('purchasing-service');
        await start('purchasing-service');
        await start('rabbitmq');
        for (const [i, id] of orders.entries()) {
            await assertReceived(id, 90);
            await assertPosted(id, lots[i]);
        }
        return 'orders accepted without the broker, sent after it and Purchasing came back';
    },

    async 'inventory down'() {
        const orders = await newOrders(3);
        const lots = orders.map(() => newLot('inv'));
        await stop('inventory-service');
        for (const [i, id] of orders.entries()) await receive(id, lots[i]);
        await until('the messages to wait in the queue', async () => await depth('inventory.receipt-requested') === 3);
        await compose('restart', 'rabbitmq');
        await start('rabbitmq');
        await until('the queue to survive the restart', async () => await depth('inventory.receipt-requested') === 3);
        const waiting = await until('the answer to be overdue', async () => {
            const order = await find(orders[0]);
            return order.receiptOverdue && order;
        });
        assert.equal(waiting.status, 'RECEIVING');
        await reconcile(orders[0], { expected: 503 });
        // Sent twice now, still one receipt
        await retry(orders[0]);
        await start('inventory-service');
        for (const [i, id] of orders.entries()) {
            await assertReceived(id, 90);
            await assertPosted(id, lots[i]);
        }
        return 'messages waited in the queue, also across a RabbitMQ restart';
    },

    async 'killed while working'() {
        const orders = await newOrders(40);
        const lots = orders.map(() => newLot('kill'));
        const answers = Promise.all(orders.map((id, i) => receive(id, lots[i], { expected: 0 }).catch(() => ({ status: 0 }))));
        await until('some receipts to be posted', async () =>
            await movementsInto('KILL-%') > 0);
        const done = await Promise.all([kill('inventory-service', 'purchasing-service'), answers]);
        const accepted = done[1].filter(({ status }) => status === 202).length;
        const posted = await movementsInto('KILL-%');
        await start('inventory-service', 'purchasing-service');
        await until('the services to be back in Eureka', () => find(orders[0]));
        for (const [i, id] of orders.entries()) {
            // A click that got no answer: the user presses the button again
            if (done[1][i].status !== 202) await receive(id, lots[i], { expected: 0 });
        }
        for (const [i, id] of orders.entries()) {
            await assertReceived(id, 90);
            await assertPosted(id, lots[i]);
        }
        return `both services killed after ${posted} of 40 receipts (${accepted} accepted), all received once`;
    },

    async poison() {
        // Inventory cannot write movements: not an answer for the user, so it retries and then gives up
        const [resent, reopened] = await newOrders(2);
        const lots = [newLot('dead'), newLot('dead')];
        const dead = await depth('wms.dead-letters');
        await sql('RENAME TABLE wms_inventory.stock_movements TO wms_inventory.stock_movements_off');
        try {
            await receive(resent, lots[0]);
            await receive(reopened, lots[1]);
            await reconcile(resent, { expected: 409 });
            for (const id of [resent, reopened]) {
                const order = await until(id + ' to need a check', async () => {
                    const found = await find(id);
                    return found.receiptOverdue && found.lastError && found;
                });
                assert.equal(order.status, 'RECEIVING');
                assert.match(order.lastError, /could not process/);
            }
            await until('the dead letters', async () => await depth('wms.dead-letters') === dead + 2);
            assert.equal(await lotStock(lots[0]), 0);
        } finally {
            await sql('RENAME TABLE wms_inventory.stock_movements_off TO wms_inventory.stock_movements');
        }

        await retry(resent, { as: 'admin', expected: 409 });
        await retry(resent);
        await assertReceived(resent);
        await assertPosted(resent, lots[0]);

        await reconcile(reopened, { as: 'warehouse', expected: 403 });
        assert.equal((await reconcile(reopened)).status, 'PENDING');
        return [reopened, lots[1]];
    },

    async 'late message'() {
        // Somebody moves the old message back to its queue after the order was reopened
        const [reopened, oldLot] = state.poison ?? await scenarios.poison();
        const [[, payload]] = await requests(reopened);
        await publish('receipt.requested', randomUUID(), payload);
        await assertReceived(reopened);
        await assertPosted(reopened, oldLot);

        // The same, but the user has already sent other lots, which must not be added too
        const id = await newOrder();
        const lots = [newLot('late'), newLot('late')];
        await stop('inventory-service');
        await receive(id, lots[0]);
        const [[messageId, first]] = await requests(id);
        await until('the message to be queued', async () => await depth('inventory.receipt-requested') === 1);
        await rabbit('queues/%2F/inventory.receipt-requested/contents', undefined, 'DELETE');
        await start('inventory-service');
        await until('the answer to be overdue', async () => (await find(id)).receiptOverdue);
        await until('Inventory to answer', async () => (await reconcile(id, { expected: 0 })).status === 200);
        assert.equal((await find(id)).status, 'PENDING');
        await publish('receipt.requested', messageId, first);
        await receive(id, lots[1], { expected: 0 });
        await assertReceived(id);
        assert.equal(await movements(id), 1);
        assert.equal(await lotStock(lots[0]) + await lotStock(lots[1]), quantity);
        return 'reopened order received by the late message, never added twice';
    },

    async 'broken message'() {
        const dead = await depth('wms.dead-letters');
        await publish('receipt.requested', randomUUID(), 'not json');
        await until('the broken message to be set aside', async () => await depth('wms.dead-letters') === dead + 1);
        const id = await newOrder();
        const lot = newLot('after');
        await receive(id, lot);
        await assertReceived(id);
        return 'set aside, the next receipt goes through';
    },

    async load() {
        const orders = await newOrders(100);
        const lot = newLot('load');
        const from = Date.now();
        await Promise.all(orders.map(id => receive(id, lot)));
        const accepted = Date.now() - from;
        await until('100 movements', async () => await movementsInto(lot) === 100);
        await Promise.all(orders.map(id => assertReceived(id)));
        const took = Date.now() - from;
        assert.equal(await lotStock(lot), 100 * quantity);
        return `100 orders into one lot: accepted in ${accepted} ms, all received in ${took} ms`;
    }
};

async function invariants() {
    for (const schema of ['wms_purchasing', 'wms_inventory']) {
        await until(schema + ' to have sent everything', async () =>
            await count(`SELECT COUNT(*) FROM ${schema}.outbox_messages WHERE sent_at IS NULL`) === 0);
    }
    const ids = received.map(id => `'${id}'`).join();
    const wrong = await sql(`SELECT o.id, COUNT(m.id) FROM wms_purchasing.purchase_orders o
        LEFT JOIN wms_inventory.stock_movements m ON m.reason = CONCAT('Receive purchase order ', o.id)
        WHERE o.id IN (${ids}) GROUP BY o.id HAVING COUNT(m.id) <> 1`);
    assert.deepEqual(wrong, [], 'orders with a wrong number of movements');
    const drift = await sql(`SELECT i.lot_number, i.quantity, SUM(m.quantity) FROM wms_inventory.inventory i
        LEFT JOIN wms_inventory.stock_movements m ON m.inventory_id = i.id
        GROUP BY i.id, i.lot_number, i.quantity HAVING NOT (i.quantity <=> SUM(m.quantity))`);
    assert.deepEqual(drift, [], 'lots that do not match their movements');
    assert.equal(await count(`SELECT COUNT(*) FROM wms_purchasing.purchase_orders WHERE status = 'RECEIVING' AND id NOT LIKE 'f1f1%'`), 0);
    return `${received.length} orders received, one movement each, every lot matches its movements`;
}

const state = {};
const chosen = process.argv.slice(2);
for (const name of chosen) assert.ok(scenarios[name], `Unknown scenario ${name}, choose from: ${Object.keys(scenarios).join(', ')}`);
const from = Date.now();
let failed = 0;

async function check(name, work) {
    const begin = Date.now();
    try {
        const result = await work();
        state[name] = result;
        console.log('PASS', name.padEnd(22), ((Date.now() - begin) / 1000).toFixed(1).padStart(5) + 's ', Array.isArray(result) ? 'retried, set aside, then sent again or reconciled' : result);
    } catch (error) {
        failed++;
        console.error('FAIL', name.padEnd(22), error.message);
    }
}

const { stdout: password } = await compose('exec', '-T', 'rabbitmq', 'printenv', 'RABBITMQ_DEFAULT_PASS');
brokerAuth = 'Basic ' + Buffer.from('wms:' + password.trim()).toString('base64');
for (const [user, secret] of [['purchasing', 'staff'], ['warehouse', 'staff'], ['manager', 'staff'], ['admin', '12345678']])
    tokens[user] = (await until('login', () => api('auth/login', { body: { username: user, password: secret }, as: null }))).accessToken;
await until('Purchasing and Inventory', newOrder);
for (const name of chosen.length ? chosen : Object.keys(scenarios)) await check(name, scenarios[name]);
if (received.length) await check('invariants', invariants);
console.log(failed ? `${failed} FAILED` : 'ALL PASSED', `in ${((Date.now() - from) / 1000).toFixed(0)}s`);
process.exitCode = failed ? 1 : 0;
