/**
 * CapForge TinyWebDB: a TinyWebDB server for Cloudflare Workers.
 *
 * It speaks the protocol of the App Inventor TinyWebDB component:
 *   POST /storeavalue  tag, value      -> ["STORED", tag, value]
 *   POST /getvalue     tag             -> ["VALUE", tag, value]   ("" when missing)
 * and adds:
 *   POST /deletevalue  tag             -> ["DELETED", tag]
 *
 * Data is kept in a Workers KV namespace bound as TINYWEBDB. Nothing is stored
 * on GitHub.
 *
 * Security
 * - Every request carries an access key (form field "key", or the header
 *   X-CapForge-Key). The CapForge TinyWebDB component sends its ApiKey
 *   property this way.
 * - Each key has its own space: the data is stored under a SHA-256 hash of the
 *   key, so one app can never read another app's data, and the key itself is
 *   never stored.
 * - ALLOWED_KEYS (a secret, keys separated by commas or new lines) limits the
 *   server to those keys. Without it, any key of 20 or more characters gets its
 *   own space.
 * - READONLY_KEYS (a secret, same format) lists keys that may only read.
 * - Requests without a key are refused, unless the variable ALLOW_NO_KEY is
 *   "true"; then they share one public space, like the old MIT server.
 * - Only POST is accepted; tags and values have size limits; an optional
 *   Rate Limiting binding named RATE_LIMITER limits requests per key.
 */

const MAX_TAG = 512;
const MAX_VALUE = 512 * 1024;
const MIN_KEY = 20;
const MAX_KEY = 256;

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store',
      'X-Content-Type-Options': 'nosniff',
      'Access-Control-Allow-Origin': '*',
    },
  });
}

function fail(status, message) {
  return json(['ERROR', message], status);
}

function list(text) {
  return (text || '').split(/[\s,]+/).map((s) => s.trim()).filter(Boolean);
}

async function sha256(text) {
  const bytes = new TextEncoder().encode(text);
  const hash = await crypto.subtle.digest('SHA-256', bytes);
  return [...new Uint8Array(hash)].map((b) => b.toString(16).padStart(2, '0')).join('');
}

/** Compares two hex hashes in constant time. */
function sameHash(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

async function inList(keyHash, text) {
  let found = false;
  for (const k of list(text)) {
    if (sameHash(keyHash, await sha256(k))) found = true;
  }
  return found;
}

async function readForm(request) {
  const type = request.headers.get('Content-Type') || '';
  if (type.includes('application/json')) {
    const body = await request.json();
    return body && typeof body === 'object' ? body : {};
  }
  const form = await request.formData();
  const out = {};
  for (const [k, v] of form.entries()) {
    if (typeof v === 'string') out[k] = v;
  }
  return out;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const command = url.pathname.replace(/\/+$/, '').split('/').pop().toLowerCase();

    if (request.method === 'OPTIONS') {
      return new Response(null, {
        status: 204,
        headers: {
          'Access-Control-Allow-Origin': '*',
          'Access-Control-Allow-Methods': 'POST, OPTIONS',
          'Access-Control-Allow-Headers': 'Content-Type, X-CapForge-Key',
          'Access-Control-Max-Age': '86400',
        },
      });
    }
    if (request.method === 'GET' && (command === '' || url.pathname === '/')) {
      return new Response('CapForge TinyWebDB is running.\n', {
        headers: { 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': 'no-store' },
      });
    }
    if (request.method !== 'POST') return fail(405, 'Use POST.');
    if (!['storeavalue', 'getvalue', 'deletevalue'].includes(command)) {
      return fail(404, 'Unknown command.');
    }
    if (!env.TINYWEBDB) return fail(500, 'The KV namespace TINYWEBDB is not bound.');

    const length = Number(request.headers.get('Content-Length') || 0);
    if (length > MAX_VALUE + 4096) return fail(413, 'The value is too large.');

    let form;
    try {
      form = await readForm(request);
    } catch (e) {
      return fail(400, 'Could not read the request.');
    }

    const key = String(request.headers.get('X-CapForge-Key') || form.key || '');
    let space;
    let readOnly = false;
    if (!key) {
      if (env.ALLOW_NO_KEY !== 'true') {
        return fail(401, 'This TinyWebDB needs an access key (the ApiKey property).');
      }
      space = 'public';
    } else {
      if (key.length > MAX_KEY) return fail(401, 'Invalid access key.');
      const keyHash = await sha256(key);
      if (env.ALLOWED_KEYS || env.READONLY_KEYS) {
        const full = await inList(keyHash, env.ALLOWED_KEYS);
        readOnly = !full && (await inList(keyHash, env.READONLY_KEYS));
        if (!full && !readOnly) return fail(403, 'This access key is not allowed here.');
      } else if (key.length < MIN_KEY) {
        return fail(401, `The access key needs at least ${MIN_KEY} characters.`);
      }
      space = 'k:' + keyHash;
    }

    if (env.RATE_LIMITER) {
      const { success } = await env.RATE_LIMITER.limit({ key: space });
      if (!success) return fail(429, 'Too many requests. Try again in a moment.');
    }

    const tag = String(form.tag ?? '');
    if (!tag) return fail(400, 'The tag is empty.');
    if (tag.length > MAX_TAG) return fail(400, 'The tag is too long.');
    const kvKey = space + ':' + tag;

    if (command === 'getvalue') {
      const value = await env.TINYWEBDB.get(kvKey);
      return json(['VALUE', tag, value ?? '']);
    }
    if (readOnly) return fail(403, 'This access key can only read.');
    if (command === 'deletevalue') {
      await env.TINYWEBDB.delete(kvKey);
      return json(['DELETED', tag]);
    }
    const value = String(form.value ?? '');
    if (new TextEncoder().encode(value).length > MAX_VALUE) {
      return fail(413, 'The value is too large.');
    }
    await env.TINYWEBDB.put(kvKey, value);
    return json(['STORED', tag, value]);
  },
};
