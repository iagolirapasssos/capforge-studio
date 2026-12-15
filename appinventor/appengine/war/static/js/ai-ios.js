// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
//
// iOS signing helpers for the browser-only editor:
//  - keeps the user's signing key (android.keystore, a PKCS#12 store with the
//    App Inventor password "android" and alias "androidkey") in the browser;
//  - makes the certificate signing request (CSR) that Apple turns into an iOS
//    development or distribution certificate for that key.
// The build server signs an iOS app with this key and the certificate inside the
// project's .mobileprovision, as MIT's server does.

import { strings, fmt } from './ai-i18n.js';

const KEYSTORE = 'userfile:android.keystore';
const EMAIL_KEY = 'capforge.ios.email';
const T = strings();
const KEYTOOL = 'keytool -importkeystore -srckeystore android.keystore -destkeystore android-p12.keystore ' +
  '-deststoretype pkcs12 -srcstorepass android -deststorepass android';

let forgeReady;
function loadForge() {
  if (window.forge) return Promise.resolve(window.forge);
  if (!forgeReady) {
    forgeReady = new Promise((resolve, reject) => {
      const s = document.createElement('script');
      s.src = new URL('forge-1.3.1.min.js', import.meta.url).href;
      s.onload = () => resolve(window.forge);
      s.onerror = () => reject(new Error('Could not load forge'));
      document.head.append(s);
    });
  }
  return forgeReady;
}

function toBinary(bytes) {
  const u = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  let s = '';
  for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode.apply(null, u.subarray(i, i + 0x8000));
  return s;
}
function fromBinary(s) {
  const u = new Uint8Array(s.length);
  for (let i = 0; i < s.length; i++) u[i] = s.charCodeAt(i) & 0xff;
  return u;
}

async function newKeyPair(forge) {
  // WebCrypto makes the RSA key quickly; forge then builds the certificate and store.
  const pair = await crypto.subtle.generateKey({ name: 'RSASSA-PKCS1-v1_5', modulusLength: 2048,
    publicExponent: new Uint8Array([1, 0, 1]), hash: 'SHA-256' }, true, ['sign', 'verify']);
  const pkcs8 = await crypto.subtle.exportKey('pkcs8', pair.privateKey);
  const privateKey = forge.pki.privateKeyFromAsn1(forge.asn1.fromDer(toBinary(new Uint8Array(pkcs8))));
  const publicKey = forge.pki.setRsaPublicKey(privateKey.n, privateKey.e);
  return { privateKey, publicKey };
}

function subjectFor(email) {
  return [{ name: 'commonName', value: email }, { name: 'emailAddress', value: email }];
}

/** Makes an App Inventor style keystore (PKCS#12, password "android", alias "androidkey"). */
async function createKeystore(email) {
  const forge = await loadForge();
  const { privateKey, publicKey } = await newKeyPair(forge);
  const cert = forge.pki.createCertificate();
  cert.publicKey = publicKey;
  cert.serialNumber = '01' + forge.util.bytesToHex(forge.random.getBytesSync(8));
  cert.validity.notBefore = new Date();
  cert.validity.notAfter = new Date(Date.now() + 10000 * 24 * 3600 * 1000);
  cert.setSubject(subjectFor(email));
  cert.setIssuer(subjectFor(email));
  cert.sign(privateKey, forge.md.sha256.create());
  const p12 = forge.pkcs12.toPkcs12Asn1(privateKey, [cert], 'android',
    { friendlyName: 'androidkey', algorithm: '3des', generateLocalKeyId: true });
  return fromBinary(forge.asn1.toDer(p12).getBytes());
}

/** Reads the private key out of a PKCS#12 keystore. Throws on a JKS keystore. */
async function readKey(bytes) {
  const forge = await loadForge();
  const u = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  // JKS files start with the magic 0xFEEDFEED.
  if (u[0] === 0xfe && u[1] === 0xed && u[2] === 0xfe && u[3] === 0xed) throw new Error(fmt(T.ios_jks, { cmd: KEYTOOL }));
  const p12 = forge.pkcs12.pkcs12FromAsn1(forge.asn1.fromDer(toBinary(u)), 'android');
  const bags = p12.getBags({ bagType: forge.pki.oids.pkcs8ShroudedKeyBag })[forge.pki.oids.pkcs8ShroudedKeyBag] ||
    p12.getBags({ bagType: forge.pki.oids.keyBag })[forge.pki.oids.keyBag] || [];
  if (!bags.length || !bags[0].key) throw new Error('No private key in android.keystore');
  return bags[0].key;
}

/** Returns the user's keystore bytes, creating and saving one first if there is none. */
async function ensureKeystore(email) {
  let ks = window.AILocal.kvGet(KEYSTORE);
  if (!ks) {
    ks = await createKeystore(email || 'appinventor@localhost');
    await window.AILocal.kvPut(KEYSTORE, ks);
  }
  return ks;
}

/** Builds the PEM certificate signing request for the user's key. */
async function makeCsr(email) {
  const forge = await loadForge();
  const key = await readKey(await ensureKeystore(email));
  const csr = forge.pki.createCertificationRequest();
  csr.publicKey = forge.pki.setRsaPublicKey(key.n, key.e);
  csr.setSubject(subjectFor(email));
  csr.sign(key, forge.md.sha256.create());
  return forge.pki.certificationRequestToPem(csr);
}

/** Asks for the Apple account email and downloads AppInventor.certSigningRequest. */
async function downloadCsr() {
  try {
    const email = (window.prompt(T.ios_email, localStorage.getItem(EMAIL_KEY) || '') || '').trim();
    if (!email) return;
    localStorage.setItem(EMAIL_KEY, email);
    const pem = await makeCsr(email);
    window.AILocal.saveAs(new TextEncoder().encode(pem), 'AppInventor.certSigningRequest', 'application/pkcs10');
  } catch (e) {
    console.error(e);
    window.alert(e && e.message ? e.message : String(e));
  }
}


/** Returns the DER bytes of the certificate in a PKCS#12 or JKS keystore. */
async function readCertDer(bytes) {
  const u = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  if (u[0] === 0xfe && u[1] === 0xed && u[2] === 0xfe && u[3] === 0xed) {
    // JKS: magic, version, count, then entries (tag, alias, date, ...).
    const dv = new DataView(u.buffer, u.byteOffset, u.byteLength);
    const version = dv.getUint32(4);
    let pos = 12;
    const skipUtf = () => { pos += 2 + dv.getUint16(pos); };
    const count = dv.getUint32(8);
    for (let i = 0; i < count; i++) {
      const tag = dv.getUint32(pos); pos += 4;
      skipUtf(); pos += 8;
      if (tag === 1) {
        pos += 4 + dv.getUint32(pos);
        const chain = dv.getUint32(pos); pos += 4;
        if (chain > 0) {
          if (version === 2) skipUtf();
          const len = dv.getUint32(pos); pos += 4;
          return u.slice(pos, pos + len);
        }
      } else if (tag === 2) {
        if (version === 2) skipUtf();
        const len = dv.getUint32(pos); pos += 4;
        return u.slice(pos, pos + len);
      }
    }
    throw new Error('No certificate in android.keystore');
  }
  const forge = await loadForge();
  const p12 = forge.pkcs12.pkcs12FromAsn1(forge.asn1.fromDer(toBinary(u)), 'android');
  const bags = p12.getBags({ bagType: forge.pki.oids.certBag })[forge.pki.oids.certBag] || [];
  if (!bags.length || !bags[0].cert) throw new Error('No certificate in android.keystore');
  return fromBinary(forge.asn1.toDer(forge.pki.certificateToAsn1(bags[0].cert)).getBytes());
}

function colonHex(buf) {
  return Array.from(new Uint8Array(buf), b => b.toString(16).padStart(2, '0').toUpperCase()).join(':');
}

/** SHA-1, SHA-256 and MD5 fingerprints of the certificate that signs the user's Android apps. */
async function certHashes() {
  const der = await readCertDer(await ensureKeystore(localStorage.getItem(EMAIL_KEY) || ''));
  const forge = await loadForge();
  const md5 = forge.md.md5.create(); md5.update(toBinary(der));
  return {
    sha1: colonHex(await crypto.subtle.digest('SHA-1', der)),
    sha256: colonHex(await crypto.subtle.digest('SHA-256', der)),
    md5: md5.digest().toHex().toUpperCase().match(/../g).join(':'),
  };
}

/** Shows the signing hashes in a dialog with copy buttons. */
async function showHashes() {
  let h;
  try {
    h = await certHashes();
  } catch (e) {
    console.error(e);
    window.alert(e && e.message ? e.message : String(e));
    return;
  }
  const back = document.createElement('div');
  back.style.cssText = 'position:fixed;inset:0;background:rgba(0,0,0,.4);z-index:2147483000;display:flex;' +
    'align-items:center;justify-content:center;font:14px Poppins,Arial,sans-serif';
  const box = document.createElement('div');
  box.setAttribute('role', 'dialog');
  box.setAttribute('aria-label', T.hash_title);
  box.style.cssText = 'background:#fff;color:#1F2937;border-radius:14px;max-width:640px;width:calc(100% - 32px);' +
    'padding:20px 22px;box-shadow:0 10px 40px rgba(0,0,0,.25)';
  const h3 = document.createElement('h3');
  h3.style.cssText = 'margin:0 0 8px;font-size:18px';
  h3.textContent = T.hash_title;
  const intro = document.createElement('p');
  intro.style.cssText = 'margin:0 0 14px;color:#4B5563;line-height:1.45';
  intro.textContent = T.hash_intro;
  box.append(h3, intro);
  for (const [name, value] of [['SHA-1', h.sha1], ['SHA-256', h.sha256], ['MD5', h.md5]]) {
    const row = document.createElement('div');
    row.style.cssText = 'margin-bottom:12px';
    const label = document.createElement('div');
    label.style.cssText = 'font-weight:600;margin-bottom:4px';
    label.textContent = name;
    const line = document.createElement('div');
    line.style.cssText = 'display:flex;gap:8px;align-items:center';
    const code = document.createElement('code');
    code.style.cssText = 'flex:1;background:#F3F4F6;border-radius:8px;padding:8px 10px;font:12px ui-monospace,Menlo,Consolas,monospace;' +
      'word-break:break-all;user-select:all';
    code.textContent = value;
    const copy = document.createElement('button');
    copy.type = 'button';
    copy.textContent = T.hash_copy;
    copy.style.cssText = 'border:0;border-radius:8px;padding:8px 12px;cursor:pointer;background:#4F46E5;color:#fff';
    copy.onclick = async () => {
      try { await navigator.clipboard.writeText(value); copy.textContent = T.hash_copied; }
      catch (e) { window.getSelection().selectAllChildren(code); }
    };
    line.append(code, copy);
    row.append(label, line);
    box.append(row);
  }
  const close = document.createElement('button');
  close.type = 'button';
  close.textContent = T.hash_close;
  close.style.cssText = 'display:block;margin:8px 0 0 auto;border:1px solid #D1D5DB;background:#fff;border-radius:8px;' +
    'padding:8px 16px;cursor:pointer';
  close.onclick = () => back.remove();
  back.onclick = (e) => { if (e.target === back) back.remove(); };
  box.append(close);
  back.append(box);
  document.body.append(back);
  close.focus();
}

window.AIiOS = { downloadCsr, makeCsr, ensureKeystore, createKeystore, readKey, certHashes, showHashes };
