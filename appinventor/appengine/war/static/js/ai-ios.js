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

const KEYSTORE = 'userfile:android.keystore';
const EMAIL_KEY = 'capforge.ios.email';
const pt = /^pt/i.test((new URLSearchParams(location.search).get('locale')) || navigator.language || '');
const T = pt ? {
  email: 'E-mail da sua conta de desenvolvedor da Apple (vai no pedido de certificado):',
  jks: 'Sua chave de assinatura (android.keystore) está no formato JKS, que o navegador não lê. ' +
    'Converta para PKCS12 com:\nkeytool -importkeystore -srckeystore android.keystore ' +
    '-destkeystore android-p12.keystore -deststoretype pkcs12 -srcstorepass android -deststorepass android\n' +
    'e importe o arquivo novo em Projetos > Importar keystore.',
} : {
  email: 'Email of your Apple developer account (it goes in the certificate request):',
  jks: 'Your signing key (android.keystore) is in JKS format, which the browser cannot read. ' +
    'Convert it to PKCS12 with:\nkeytool -importkeystore -srckeystore android.keystore ' +
    '-destkeystore android-p12.keystore -deststoretype pkcs12 -srcstorepass android -deststorepass android\n' +
    'and import the new file with Projects > Import keystore.',
};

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
  if (u[0] === 0xfe && u[1] === 0xed && u[2] === 0xfe && u[3] === 0xed) throw new Error(T.jks);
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
    const email = (window.prompt(T.email, localStorage.getItem(EMAIL_KEY) || '') || '').trim();
    if (!email) return;
    localStorage.setItem(EMAIL_KEY, email);
    const pem = await makeCsr(email);
    window.AILocal.saveAs(new TextEncoder().encode(pem), 'AppInventor.certSigningRequest', 'application/pkcs10');
  } catch (e) {
    console.error(e);
    window.alert(e && e.message ? e.message : String(e));
  }
}

window.AIiOS = { downloadCsr, makeCsr, ensureKeystore, createKeystore, readKey };
