import { test } from 'node:test';
import assert from 'node:assert/strict';
import { validate } from './env.mjs';

function fixture() {
  const env = { CONTAINER_IMAGE: 'holos:abc123', HOLOS_DOMAIN: 'dev.example.com', PUBLIC_BASE_URL: 'https://dev.example.com', CORS_ALLOWED_ORIGINS: 'https://dev.example.com', BILLING_PROVIDER: 'mock' };
  for (const name of ['DATABASE_PASSWORD', 'ADMIN_PASSWORD', 'SUPPORT_PASSWORD', 'OPERATOR_PASSWORD', 'AUDITOR_PASSWORD', 'SERVICE_API_KEY', 'OTP_PEPPER']) env[name] = 'a'.repeat(32);
  for (const name of ['TRANSCRIPT_ENCRYPTION_KEY', 'PROVIDER_CREDENTIAL_ENCRYPTION_KEY']) env[name] = Buffer.alloc(32, 1).toString('base64');
  return env;
}
test('accepts minimal authenticated configuration', () => assert.doesNotThrow(() => validate(fixture())));
test('rejects missing encryption key and default passwords', () => {
  assert.throws(() => validate({ ...fixture(), TRANSCRIPT_ENCRYPTION_KEY: '' }), /required/);
  assert.throws(() => validate({ ...fixture(), ADMIN_PASSWORD: 'admin' }), /24 characters/);
});
test('rejects insecure or mismatched public origin', () => {
  assert.throws(() => validate({ ...fixture(), PUBLIC_BASE_URL: 'http://dev.example.com' }), /HTTPS/);
  assert.throws(() => validate({ ...fixture(), CORS_ALLOWED_ORIGINS: '*' }), /CORS/);
});
test('requires explicit live payment acknowledgement', () => {
  const env = { ...fixture(), BILLING_PROVIDER: 'razorpay', RAZORPAY_KEY_ID: 'rzp_live_example', RAZORPAY_KEY_SECRET: 'secret', RAZORPAY_WEBHOOK_SECRET: 'webhook' };
  assert.throws(() => validate(env), /ALLOW_LIVE_PAYMENTS/);
  assert.doesNotThrow(() => validate({ ...env, ALLOW_LIVE_PAYMENTS: 'true' }));
  assert.doesNotThrow(() => validate({ ...env, RAZORPAY_KEY_ID: 'rzp_test_example' }));
});
test('requires webhook verification secret when payments are enabled', () => {
  assert.throws(() => validate({ ...fixture(), BILLING_PROVIDER: 'razorpay', RAZORPAY_KEY_ID: 'rzp_test_example', RAZORPAY_KEY_SECRET: 'secret' }), /webhook/);
});
