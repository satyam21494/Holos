import { parseEnv } from 'node:util';
import { readFileSync, writeFileSync, chmodSync } from 'node:fs';
import { randomBytes } from 'node:crypto';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

export function validate(env) {
  const required = ['CONTAINER_IMAGE', 'HOLOS_DOMAIN', 'PUBLIC_BASE_URL', 'CORS_ALLOWED_ORIGINS',
    'DATABASE_PASSWORD', 'ADMIN_PASSWORD', 'SUPPORT_PASSWORD', 'OPERATOR_PASSWORD',
    'AUDITOR_PASSWORD', 'SERVICE_API_KEY', 'TRANSCRIPT_ENCRYPTION_KEY',
    'PROVIDER_CREDENTIAL_ENCRYPTION_KEY', 'OTP_PEPPER'];
  for (const name of required) {
    if (!env[name]?.trim()) throw new Error(`${name} is required`);
  }
  const url = new URL(env.PUBLIC_BASE_URL);
  if (url.protocol !== 'https:' || url.host !== env.HOLOS_DOMAIN || url.username || url.password || url.pathname !== '/') {
    throw new Error('PUBLIC_BASE_URL must be the HTTPS origin for HOLOS_DOMAIN');
  }
  if (env.CORS_ALLOWED_ORIGINS !== url.origin) throw new Error('CORS must match the deployment origin');
  if (env.CONTAINER_IMAGE.endsWith(':latest')) throw new Error('Use a versioned image, not latest');
  for (const name of required.filter(name => name.endsWith('_PASSWORD') || name === 'SERVICE_API_KEY' || name === 'OTP_PEPPER')) {
    if (env[name].length < 24) throw new Error(`${name} must have at least 24 characters`);
  }
  for (const name of ['TRANSCRIPT_ENCRYPTION_KEY', 'PROVIDER_CREDENTIAL_ENCRYPTION_KEY']) {
    const decoded = Buffer.from(env[name], 'base64');
    if (decoded.length !== 32 || decoded.toString('base64') !== env[name]) throw new Error(`${name} must be a base64 32-byte key`);
  }
  if (!['mock', 'razorpay'].includes(env.BILLING_PROVIDER)) throw new Error('Unsupported BILLING_PROVIDER');
  if (env.BILLING_PROVIDER === 'razorpay') {
    if (!/^rzp_(test|live)_[A-Za-z0-9]+$/.test(env.RAZORPAY_KEY_ID || '')) throw new Error('Invalid Razorpay Key ID');
    if (!env.RAZORPAY_KEY_SECRET || !env.RAZORPAY_WEBHOOK_SECRET) throw new Error('Razorpay key and webhook secrets are required');
    if (env.RAZORPAY_KEY_ID.startsWith('rzp_live_') && env.ALLOW_LIVE_PAYMENTS !== 'true') {
      throw new Error('Live payments require explicit ALLOW_LIVE_PAYMENTS=true');
    }
  }
}

function main() {
  const [command, file, ...args] = process.argv.slice(2);
  if (command === 'validate') {
    const env = parseEnv(readFileSync(file, 'utf8'));
    validate(env);
    console.log(`Configuration valid. Billing: ${env.BILLING_PROVIDER === 'mock' ? 'mock' : env.RAZORPAY_KEY_ID.startsWith('rzp_live_') ? 'LIVE (real charges)' : 'Razorpay test'}.`);
    return;
  }
  if (command !== 'init' || !file || !args[0]) throw new Error('Usage: node env.mjs init runtime.env https://dev.example.com [--razorpay-from path] [--allow-live-payments] OR validate runtime.env');
  const origin = new URL(args[0]).origin;
  const env = parseEnv(readFileSync(new URL('./runtime.env.example', import.meta.url), 'utf8'));
  env.CONTAINER_IMAGE = args.includes('--image') ? args[args.indexOf('--image') + 1] : 'holos:dev';
  env.HOLOS_DOMAIN = new URL(origin).host;
  env.PUBLIC_BASE_URL = origin;
  env.CORS_ALLOWED_ORIGINS = origin;
  for (const name of ['DATABASE_PASSWORD', 'ADMIN_PASSWORD', 'SUPPORT_PASSWORD', 'OPERATOR_PASSWORD', 'AUDITOR_PASSWORD', 'SERVICE_API_KEY', 'OTP_PEPPER']) {
    env[name] = randomBytes(32).toString('hex');
  }
  for (const name of ['TRANSCRIPT_ENCRYPTION_KEY', 'PROVIDER_CREDENTIAL_ENCRYPTION_KEY']) env[name] = randomBytes(32).toString('base64');
  for (const name of ['ADMIN_PASSWORD', 'SUPPORT_PASSWORD', 'OPERATOR_PASSWORD', 'AUDITOR_PASSWORD']) env[name] = `{noop}${env[name]}`;
  const sourceIndex = args.indexOf('--razorpay-from');
  if (sourceIndex !== -1) {
    const source = parseEnv(readFileSync(args[sourceIndex + 1], 'utf8'));
    for (const name of ['RAZORPAY_KEY_ID', 'RAZORPAY_KEY_SECRET', 'RAZORPAY_WEBHOOK_SECRET']) env[name] = source[name] || '';
    env.BILLING_PROVIDER = 'razorpay';
    env.ALLOW_LIVE_PAYMENTS = String(args.includes('--allow-live-payments'));
  }
  validate(env);
  // Only generated values and explicitly selected payment credentials enter this file.
  const content = Object.entries(env).map(([key, value]) => {
    if (/[\r\n'\u0000]/.test(value)) throw new Error(`Unsupported character in ${key}`);
    return `${key}='${value}'`;
  }).join('\n') + '\n';
  writeFileSync(file, content, { mode: 0o600, flag: 'wx' });
  chmodSync(file, 0o600);
  console.log('Created private runtime configuration; existing files are never overwritten. Set the versioned image before deploying.');
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  try { main(); } catch (error) { console.error(error.message); process.exitCode = 1; }
}
