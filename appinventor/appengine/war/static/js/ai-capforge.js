// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0
//
// Builds apps of the browser-only App Inventor with CapForge
// (https://github.com/iagolirapasssos/capforge): the project is pushed to a private
// GitHub repository of the user and compiled there by the App Inventor build server on
// GitHub Actions. The user's GitHub token stays in this browser (localStorage).

import { CapForge } from './capforge/capforge.js';
import { strings, fmt } from './ai-i18n.js';

const KEY = 'capforge.settings';
const OUTPUT_BRANCH = 'capforge-output';
// GitHub's page for a new classic token, with the scopes CapForge needs already ticked.
const TOKEN_URL = 'https://github.com/settings/tokens/new?scopes=repo,workflow&description=App%20Inventor%20CapForge';
const builds = {};   // projectId -> {state, progress, message, outputs, runUrl, repoUrl}

const T = strings();

function load() {
  try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch (e) { return {}; }
}
function store(s) { localStorage.setItem(KEY, JSON.stringify(s)); }

function el(tag, attrs, ...kids) {
  const e = document.createElement(tag);
  Object.entries(attrs || {}).forEach(([k, v]) => {
    if (k === 'style') e.style.cssText = v;
    else if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
    else e.setAttribute(k, v);
  });
  kids.flat().forEach((k) => k != null && e.append(k));
  return e;
}

function modal(title, body, buttons) {
  const back = el('div', { style: 'position:fixed;inset:0;background:rgba(0,0,0,.35);z-index:100000;' +
    'display:flex;align-items:center;justify-content:center;font:14px Poppins,Arial,sans-serif' });
  const box = el('div', { role: 'dialog', 'aria-label': title, style: 'background:#fff;color:#222;' +
    'border-radius:12px;max-width:460px;width:calc(100% - 32px);padding:20px 22px;' +
    'box-shadow:0 10px 40px rgba(0,0,0,.25)' },
    el('h3', { style: 'margin:0 0 12px;font-size:17px' }, title), body,
    el('div', { style: 'display:flex;gap:8px;justify-content:flex-end;flex-wrap:wrap;margin-top:16px' }, buttons));
  back.append(box);
  document.body.append(back);
  return () => back.remove();
}

function button(label, onclick, primary) {
  return el('button', { type: 'button', onclick, style: 'border-radius:8px;padding:7px 14px;cursor:pointer;' +
    (primary ? 'background:#7cb342;color:#fff;border:1px solid #689f38' : 'background:#fff;border:1px solid #bbb') }, label);
}

function openSettings() {
  return new Promise((resolve) => {
    const s = load();
    const input = (value, type) => el('input', { type: type || 'text', value: value || '',
      style: 'width:100%;box-sizing:border-box;padding:7px;border:1px solid #bbb;border-radius:6px;margin:4px 0 10px' });
    const token = input(s.token, 'password');
    token.autocomplete = 'off';
    const owner = input(s.owner);
    const prefix = input(s.prefix || 'ai-app-');
    const small = (t) => el('div', { style: 'font-size:12px;color:#666;margin:-6px 0 10px' }, t);
    const body = el('div', null,
      el('p', { style: 'margin:0 0 12px' }, T.intro),
      el('label', null, T.token), token, small(T.tokenHelp),
      el('a', { href: TOKEN_URL, target: '_blank', rel: 'noopener',
        style: 'display:inline-block;margin:-4px 0 12px;color:#1565c0' }, T.tokenLink),
      el('label', null, T.owner), owner,
      el('label', null, T.prefix), prefix);
    let close;
    const done = (saved) => { close(); resolve(saved); };
    close = modal(T.title, body, [
      s.token ? button(T.forget, () => { store({ owner: s.owner, prefix: s.prefix }); done(false); }) : null,
      button(T.cancel, () => done(false)),
      button(T.save, () => {
        store({ token: token.value.trim(), owner: owner.value.trim(), prefix: prefix.value.trim() || 'ai-app-' });
        done(!!token.value.trim());
      }, true),
    ]);
    token.focus();
  });
}

// A Java package with at least two parts, each a valid identifier.
const PACKAGE_RE = /^[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)+$/;

// Applies the package name set in Project Properties (packagename in project.properties):
// moves the screens to the new package folder and renames the package in main and the
// .yail files, which is where the build server reads it from.
async function applyPackageName(bytes) {
  const zip = await window.JSZip.loadAsync(bytes);
  const propsFile = zip.file('youngandroidproject/project.properties');
  if (!propsFile) return bytes;
  const props = await propsFile.async('string');
  const pm = props.match(/^packagename=(.*)$/m);
  const pkg = pm ? pm[1].trim() : '';
  if (!pkg) return bytes;
  if (!PACKAGE_RE.test(pkg)) throw new Error(fmt(T.badPackage, { pkg }));
  const mm = props.match(/^main=(.*)$/m);
  if (!mm) return bytes;
  const main = mm[1].trim();
  const oldPkg = main.slice(0, main.lastIndexOf('.'));
  if (oldPkg === pkg) return bytes;
  const oldDir = 'src/' + oldPkg.replace(/\./g, '/') + '/';
  const newDir = 'src/' + pkg.replace(/\./g, '/') + '/';
  const oldRe = new RegExp(oldPkg.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '\\.', 'g');
  const moves = [];
  zip.forEach((path, file) => { if (!file.dir && path.startsWith(oldDir)) moves.push(path); });
  for (const path of moves) {
    const target = newDir + path.slice(oldDir.length);
    if (path.endsWith('.yail')) {
      const text = await zip.file(path).async('string');
      zip.file(target, text.replace(oldRe, pkg + '.'), { createFolders: false });
    } else {
      zip.file(target, await zip.file(path).async('uint8array'), { createFolders: false });
    }
    zip.remove(path);
  }
  zip.file('youngandroidproject/project.properties',
    props.replace(/^main=.*$/m, 'main=' + pkg + main.slice(oldPkg.length)), { createFolders: false });
  return zip.generateAsync({ type: 'uint8array', compression: 'DEFLATE' });
}

function slug(name) {
  return String(name || 'app').replace(/[^A-Za-z0-9._-]+/g, '-').replace(/^-+|-+$/g, '').toLowerCase() || 'app';
}

async function start(projectId, isAab, isIos) {
  let s = load();
  if (!s.token) {
    if (!(await openSettings())) throw new Error(T.needToken);
    s = load();
  }
  if (isIos) {
    const files = window.AILocal.listFiles(projectId);
    if (!files.some((f) => /^assets\/.*\.mobileprovision$/i.test(f))) throw new Error(T.needProfile);
    if (!window.AILocal.kvGet('userfile:android.keystore')) throw new Error(T.needKey);
  }
  const project = window.AILocal.getProject(projectId);
  const name = project ? project.name : 'App';
  const b = builds[projectId] = { state: 'running', progress: 3, message: '', outputs: null,
    format: isIos ? 'ipa' : isAab ? 'aab' : 'apk' };
  await window.AILocal.whenSaved();
  const aia = await applyPackageName(await window.AILocal.exportProject(projectId, true));
  const cf = new CapForge({ token: s.token, owner: s.owner || undefined, repo: (s.prefix || 'ai-app-') + slug(name) });
  // Runs in the background; the editor polls status().
  (async () => {
    let ticks = 0;
    try {
      const result = await cf.compileAppInventor(aia, {
        formats: [b.format],
        private: true,
        outputName: name,
        outputBranch: OUTPUT_BRANCH,
        onProgress: (p) => {
          if (p.stage === 'repo') b.progress = 5;
          else if (p.stage === 'upload') b.progress = 10;
          else if (p.stage === 'dispatch') b.progress = 15;
          else if (p.stage === 'running') {
            ticks++;
            b.progress = Math.min(84, 16 + ticks * 2);
            if (p.run && p.run.html_url) b.runUrl = p.run.html_url;
            if (p.html_url) b.runUrl = p.html_url;
          }
        },
      });
      b.runUrl = result.runUrl || b.runUrl;
      b.repoUrl = `https://github.com/${cf.slug}`;
      if (!result.success) {
        let detail = '';
        try {
          const jobs = await cf.request('GET', `/repos/${cf.slug}/actions/runs/${result.run.id}/jobs`);
          const failed = (jobs.jobs || []).find((j) => j.conclusion === 'failure');
          if (failed) {
            const log = await cf.getJobLog(failed.id);
            detail = log.split('\n').filter((l) => /##\[error\]|ERROR|Error:/i.test(l)).slice(-6)
              .map((l) => l.replace(/^\S+Z\s/, '')).join('\n');
          }
        } catch (e) { /* the log is optional */ }
        throw new Error('GitHub Actions: ' + (result.run.conclusion || 'failed') +
          (detail ? '\n' + detail : '') + (b.runUrl ? '\n' + b.runUrl : ''));
      }
      b.progress = 90;
      b.outputs = await cf.downloadOutputs(result.buildId, { branch: OUTPUT_BRANCH });
      b.progress = 100;
      b.state = 'done';
    } catch (e) {
      b.state = 'error';
      b.message = (e && e.message) ? e.message : String(e);
      console.error('CapForge build failed', e);
    }
  })();
}

function status(projectId) {
  return builds[projectId] || { state: 'error', message: T.noBuild };
}

function saveOutputs(projectId) {
  const b = builds[projectId];
  if (!b || !b.outputs) return;
  b.outputs.forEach((o) => window.AILocal.saveAs(new Uint8Array(o.data), o.name,
    o.name.endsWith('.apk') ? 'application/vnd.android.package-archive' : 'application/octet-stream'));
}

function showResult(projectId) {
  const b = builds[projectId];
  if (!b || !b.outputs) return;
  const link = (href, label) => href ? el('a', { href, target: '_blank', rel: 'noopener',
    style: 'display:block;margin:6px 0;color:#1565c0' }, label) : null;
  const body = el('div', null,
    b.outputs.map((o) => el('div', { style: 'display:flex;align-items:center;justify-content:space-between;' +
      'gap:10px;margin:6px 0' }, el('span', null, `${o.name} (${(o.size / 1048576).toFixed(1)} MB)`),
      button(T.download, () => saveOutputs(projectId), true))),
    el('p', { style: 'font-size:12px;color:#555' }, b.format === 'ipa' ? T.phoneIos : T.phone),
    el('p', { style: 'font-size:12px;color:#555' }, T.keystore),
    link(b.runUrl, T.run), link(b.repoUrl, T.repo));
  let close;
  close = modal(T.doneTitle, body, [button(T.settings, () => { close(); openSettings(); }),
    button(T.close, () => close())]);
}

window.AICapForge = { start, status, saveOutputs, showResult, openSettings,
  isConfigured: () => !!load().token, _builds: builds };
