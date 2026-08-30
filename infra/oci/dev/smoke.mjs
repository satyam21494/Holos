import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { parseEnv } from 'node:util';
import { createHmac } from 'node:crypto';

const [envFile, origin, ...flags] = process.argv.slice(2);
const env = parseEnv(readFileSync(envFile, 'utf8'));
const url = new URL(origin);
assert.ok(url.origin === env.PUBLIC_BASE_URL || ['127.0.0.1', 'localhost'].includes(url.hostname), 'Only the configured deployment origin or localhost may receive credentials');
const authorization = 'Basic ' + Buffer.from('admin:' + env.ADMIN_PASSWORD.replace(/^\{noop\}/, '')).toString('base64');

async function request(path, expected, options = {}) {
  const response = await fetch(new URL(path, url), { redirect: 'manual', signal: AbortSignal.timeout(15000), ...options });
  assert.equal(response.status, expected, `${path}: expected ${expected}, got ${response.status}`);
  console.log(`PASS ${path}: ${expected}`);
  return response;
}

for (const path of ['/signin.html', '/signup.html', '/checkout-demo.html', '/assets/graph-editor.js', '/assets/graph-editor.css', '/assets/checkout-demo.js']) {
  await request(path, 200);
}
await request('/api/v1/admin/dashboard', 401);
await request('/api/v1/admin/dashboard', 200, { headers: { authorization } });
await request('/graph-editor.html', 200, { headers: { authorization } });
await request('/api/v1/checkout/orders', 400, {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ amountPaise: 0, currency: 'INR' }),
});
const body = JSON.stringify({ event: 'holos.smoke.ignored' });
await request('/webhooks/razorpay', 403, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body });
await request('/webhooks/razorpay', 200, {
  method: 'POST', body,
  headers: { 'Content-Type': 'application/json', 'X-Razorpay-Signature': createHmac('sha256', env.RAZORPAY_WEBHOOK_SECRET).update(body).digest('hex') },
});

if (flags.includes('--create-order')) {
  const response = await request('/api/v1/checkout/orders', 200, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ amountPaise: 100, currency: 'INR', receipt: `holos-smoke-${Date.now()}` }),
  });
  const order = await response.json();
  assert.equal(order.amountPaise, 100);
  assert.equal(order.currency, 'INR');
  assert.ok(order.orderId?.startsWith('order_'));
  console.log('Created one INR 1 order. No payment submitted or charged.');
}
