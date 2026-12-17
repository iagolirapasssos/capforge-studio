// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
//
// Extension editor of the browser-only App Inventor. An extension has one Java
// class for Android and, optionally, one Swift class for iOS with the same name and
// the same blocks. CapForge compiles it on GitHub Actions, in a private repository of
// the user, into an .aix that carries both; the iOS code is built into the app when
// an IPA is made. The Java side is compiled either with App Inventor's own build or
// with CapForge CLI (based on Rush), which adds Maven libraries and R8. With CapForge
// CLI the extension is a whole project, as `capforge create` makes it: capforge.yml,
// the manifest, ProGuard rules, assets such as the icon, and local libraries.

import { CapForge } from './capforge/capforge.js';
import { EXAMPLES } from './ai-extension-examples.js';
import * as P from './ai-extension-project.js';
import { strings, fmt, localeCode } from './ai-i18n.js';
import './ai-capforge.js';

const T = strings();
const STORE = 'capforge.extensions';
const CURRENT = 'capforge.extensions.current';
const SETTINGS = 'capforge.settings';
const OUTPUT_BRANCH = 'capforge-output';
const PKG_RE = /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/;
const CLASS_RE = /^[A-Z][A-Za-z0-9_]*$/;
const DEP_RE = /^[A-Za-z0-9_.-]+:[A-Za-z0-9_.-]+:[A-Za-z0-9_.+-]+$/;
const CLI = 'capforge-cli';

const $ = (id) => document.getElementById(id);
let ext = null;          // the extension being edited
let tab = 'java';
let building = false;
let lastAix = null;      // {name, data}

// ---------- storage ----------
function all() {
  try { return JSON.parse(localStorage.getItem(STORE)) || {}; } catch (e) { return {}; }
}
function saveAll(map) { localStorage.setItem(STORE, JSON.stringify(map)); }
function save() {
  if (!ext) return;
  readForm();
  const map = all();
  ext.updated = Date.now();
  map[ext.id] = ext;
  saveAll(map);
  localStorage.setItem(CURRENT, ext.id);
  renderList();
}
function newId() { return Date.now().toString(36) + Math.random().toString(36).slice(2, 6); }

// ---------- templates ----------
// CapForge CLI (like Rush) marks the class with @Extension. App Inventor's own
// compiler needs @DesignerComponent and @SimpleObject(external = true).
function javaTemplate(pkg, cls, desc, compiler) {
  const d = desc.replace(/"/g, '\\"');
  const head = compiler === CLI
    ? `import com.google.appinventor.components.annotations.Extension;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;

@Extension(description = "${d}")`
    : `import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;

@DesignerComponent(version = 1,
    description = "${d}",
    category = ComponentCategory.EXTENSION,
    nonVisible = true,
    iconName = "images/extension.png")
@SimpleObject(external = true)`;
  return `package ${pkg};

${head}
public class ${cls} extends AndroidNonvisibleComponent {

  public ${cls}(ComponentContainer container) {
    super(container.$form());
  }

  @SimpleFunction(description = "Returns a greeting.")
  public String Hello(String name) {
    String text = "Hello, " + name + "!";
    Greeted(text);
    return text;
  }

  @SimpleEvent(description = "Raised after Hello.")
  public void Greeted(String text) {
    EventDispatcher.dispatchEvent(this, "Greeted", text);
  }
}
`;
}

const ANN = 'import com.google.appinventor.components.annotations.';

/** The text of a string argument, such as description = "...", inside an annotation. */
function annArg(args, name) {
  const m = args.match(new RegExp('\\b' + name + '\\s*=\\s*("(?:[^"\\\\]|\\\\.)*")'));
  return m ? m[1] : '';
}

/** The annotation that starts at index i, with its arguments: [text, args]. */
function annAt(src, i) {
  const open = src.indexOf('(', i);
  let depth = 0, inStr = false;
  for (let k = open; k < src.length; k++) {
    const c = src[k];
    if (inStr) { if (c === '\\') k++; else if (c === '"') inStr = false; continue; }
    if (c === '"') inStr = true;
    else if (c === '(') depth++;
    else if (c === ')' && --depth === 0) return [src.slice(i, k + 1), src.slice(open + 1, k)];
  }
  return null;
}

/** App Inventor's style (@DesignerComponent and @SimpleObject) to @Extension. */
export function toExtensionStyle(java) {
  let src = java || '';
  const i = src.search(/@DesignerComponent\s*\(/);
  if (i < 0 || /@Extension\b/.test(src)) return src;
  const found = annAt(src, i);
  if (!found) return src;
  const desc = annArg(found[1], 'description') || '""';
  const icon = annArg(found[1], 'iconName');
  const iconArg = /^"https?:/.test(icon) ? `, icon = ${icon}` : '';
  src = src.replace(found[0], `@Extension(description = ${desc}${iconArg})`);
  src = src.replace(/[ \t]*@SimpleObject\s*\(\s*external\s*=\s*true\s*\)[ \t]*\r?\n?/, '');
  src = src.replace(new RegExp(ANN.replace(/\./g, '\\.') + '(DesignerComponent|SimpleObject)\\s*;[ \\t]*\\r?\\n'), (m) => m.includes('DesignerComponent') ? ANN + 'Extension;\n' : '');
  src = src.replace(new RegExp(ANN.replace(/\./g, '\\.') + 'SimpleObject\\s*;[ \\t]*\\r?\\n'), '');
  if (!/@SimpleObject|ComponentCategory\./.test(src)) {
    src = src.replace(/import com\.google\.appinventor\.components\.common\.ComponentCategory\s*;[ \t]*\r?\n/, '');
  }
  if (!src.includes(ANN + 'Extension;')) src = src.replace(/(package\s+[\w.]+\s*;[ \t]*\r?\n)\s*/, `$1\n${ANN}Extension;\n`);
  return src;
}

/** @Extension to App Inventor's style, which its own compiler needs. */
export function toAppInventorStyle(java, version) {
  let src = java || '';
  const i = src.search(/@Extension\s*\(/);
  if (i < 0 || /@DesignerComponent\b/.test(src)) return src;
  const found = annAt(src, i);
  if (!found) return src;
  const desc = annArg(found[1], 'description') || '""';
  const icon = annArg(found[1], 'icon');
  src = src.replace(found[0], `@DesignerComponent(version = ${version || 1},
    description = ${desc},
    category = ComponentCategory.EXTENSION,
    nonVisible = true,
    iconName = ${/^"https?:/.test(icon) ? icon : '"images/extension.png"'})
@SimpleObject(external = true)`);
  const imports = [ANN + 'DesignerComponent;', ANN + 'SimpleObject;',
    'import com.google.appinventor.components.common.ComponentCategory;'].filter((x) => !src.includes(x));
  src = src.replace(/import com\.google\.appinventor\.components\.annotations\.Extension\s*;[ \t]*\r?\n/, '');
  src = src.replace(/(package\s+[\w.]+\s*;[ \t]*\r?\n)\s*/, `$1\n${imports.join('\n')}\n`);
  return src;
}

// ---------- Java parsing, for the checks and the Swift skeleton ----------
const SWIFT_TYPES = {
  String: 'String', int: 'Int32', Integer: 'Int32', long: 'Int64', Long: 'Int64', short: 'Int32',
  float: 'Double', double: 'Double', Float: 'Double', Double: 'Double', boolean: 'Bool',
  Boolean: 'Bool', YailList: 'YailList', YailDictionary: 'YailDictionary', Object: 'AnyObject',
  Component: 'Component', void: '',
};
const SWIFT_DEFAULTS = { String: '""', Int32: '0', Int64: '0', Double: '0', Bool: 'false',
  YailList: 'YailList()', YailDictionary: 'YailDictionary()', AnyObject: '"" as AnyObject' };

function stripComments(src) {
  return src.replace(/\/\*[\s\S]*?\*\//g, '').replace(/\/\/[^\n]*/g, '');
}

/** The blocks a Java extension declares: {functions, events, getters, setters, cls, pkg}. */
export function parseJava(src) {
  const code = stripComments(src || '');
  const pkg = (code.match(/^\s*package\s+([\w.]+)\s*;/m) || [])[1] || '';
  const cls = (code.match(/public\s+(?:final\s+)?class\s+(\w+)/) || [])[1] || '';
  const out = { pkg, cls, functions: [], events: [], getters: [], setters: [] };
  const re = /@(SimpleFunction|SimpleEvent|SimpleProperty)\b(\s*\([^)]*\))?([\s\S]*?)public\s+([\w<>\[\]]+)\s+(\w+)\s*\(([^)]*)\)/g;
  let m;
  while ((m = re.exec(code))) {
    const kind = m[1];
    const between = m[3];
    if (/@Simple(Function|Event|Property)/.test(between)) {
      re.lastIndex = m.index + 1;   // an annotation without a method; skip it
      continue;
    }
    const params = m[6].trim() ? m[6].split(',').map((p) => {
      const parts = p.trim().replace(/final\s+/, '').split(/\s+/);
      return { type: parts.slice(0, -1).join(' '), name: parts[parts.length - 1] };
    }) : [];
    const item = { name: m[5], ret: m[4], params };
    if (kind === 'SimpleFunction') out.functions.push(item);
    else if (kind === 'SimpleEvent') out.events.push(item);
    else if (params.length === 0 && m[4] !== 'void') out.getters.push(item);
    else out.setters.push(item);
  }
  return out;
}

/** Names declared @objc in a Swift class: functions and vars. */
export function parseSwift(src) {
  const code = stripComments(src || '');
  const cls = (code.match(/class\s+(\w+)\s*:/) || [])[1] || '';
  const funcs = [...code.matchAll(/@objc[^\n]*?\bfunc\s+(\w+)/g)].map((x) => x[1]);
  const vars = [...code.matchAll(/@objc[^\n]*?\bvar\s+(\w+)/g)].map((x) => x[1]);
  return { cls, funcs, vars };
}

function swiftType(t) {
  const clean = String(t).replace(/<.*>/, '').trim();
  return clean in SWIFT_TYPES ? SWIFT_TYPES[clean] : 'AnyObject';
}

/** A Swift class with the same blocks as the Java class, for the developer to fill in. */
export function swiftSkeleton(javaSrc) {
  const j = parseJava(javaSrc);
  const cls = j.cls || 'MyExtension';
  const lines = ['import Foundation', 'import UIKit', '',
    `/// iOS side of ${cls}. Keep the class name and every block name the same as in Java.`,
    `@objc public class ${cls}: NonvisibleComponent {`, '',
    '  @objc public override init(_ container: ComponentContainer) {',
    '    super.init(container)', '  }'];
  const setterNames = new Set(j.setters.map((s) => s.name));
  const getterNames = new Set(j.getters.map((g) => g.name));
  j.getters.forEach((g) => {
    const t = swiftType(g.ret);
    const store = '_' + g.name.charAt(0).toLowerCase() + g.name.slice(1);
    lines.push('');
    if (setterNames.has(g.name)) {
      lines.push(`  private var ${store}: ${t} = ${SWIFT_DEFAULTS[t] || '""'}`,
        `  @objc public var ${g.name}: ${t} {`, `    get { return ${store} }`,
        `    set { ${store} = newValue }`, '  }');
    } else {
      lines.push(`  @objc public var ${g.name}: ${t} {`, '    // TODO', `    return ${SWIFT_DEFAULTS[t] || '""'}`, '  }');
    }
  });
  j.setters.filter((s) => !getterNames.has(s.name)).forEach((s) => {
    const t = swiftType(s.params[0] ? s.params[0].type : 'String');
    lines.push('', `  @objc public var ${s.name}: ${t} = ${SWIFT_DEFAULTS[t] || '""'}`);
  });
  const sig = (f) => f.params.map((p) => `_ ${p.name}: ${swiftType(p.type)}`).join(', ');
  j.functions.forEach((f) => {
    const r = swiftType(f.ret);
    lines.push('', `  @objc public func ${f.name}(${sig(f)})${r ? ' -> ' + r : ''} {`, '    // TODO');
    if (r) lines.push(`    return ${SWIFT_DEFAULTS[r] || '""'}`);
    lines.push('  }');
  });
  j.events.forEach((e) => {
    const args = e.params.map((p) => `${p.name} as AnyObject`).join(', ');
    lines.push('', `  @objc public func ${e.name}(${sig(e)}) {`,
      `    EventDispatcher.dispatchEvent(of: self, called: "${e.name}"${args ? ', arguments: ' + args : ''})`, '  }');
  });
  lines.push('}', '');
  return lines.join('\n');
}

/** Problems that would stop the build or break the extension on one platform. */
export function check(e) {
  const issues = [];
  const add = (level, text) => issues.push({ level, text });
  if (!CLASS_RE.test(e.className || '')) add('error', T.ext_badClass);
  if (!PKG_RE.test(e.package || '')) add('error', T.ext_badPackage);
  const kotlin = e.language === 'kotlin';
  const j = kotlin ? parseKotlin(e.java) : parseJava(e.java);
  if (!j.cls) add('error', T.ext_noJavaClass);
  else if (j.cls !== e.className) add('error', fmt(T.ext_javaClassName, { a: j.cls, b: e.className }));
  if (j.pkg !== e.package) add('error', fmt(T.ext_javaPackage, { a: j.pkg || '-', b: e.package }));
  if (e.compiler === CLI) {
    // CapForge CLI reads @Extension, and turns App Inventor's own annotations into it.
    if (!/@(Extension|DesignerComponent)\b/.test(e.java || '')) add('error', T.ext_needAnnotation);
    projectIssues(e).forEach((i) => add(i.level, i.text));
  } else if (!/@SimpleObject\s*\(\s*external\s*=\s*true\s*\)/.test(e.java || '')) {
    add('error', T.ext_noExternal);
  }
  if (e.compiler !== CLI) j.getters.forEach((g) => {
    const before = (e.java || '').split(new RegExp('public\\s+[\\w<>\\[\\]]+\\s+' + g.name + '\\s*\\(\\s*\\)'))[0];
    const ann = before.slice(before.lastIndexOf('@SimpleProperty'));
    if (!/category\s*=/.test(ann)) add('error', fmt(T.ext_needCategory, { name: g.name }));
  });
  const blocks = [...j.functions, ...j.events].map((f) => f.name);
  const props = [...new Set([...j.getters, ...j.setters].map((p) => p.name))];
  if (!blocks.length && !props.length) add('warn', T.ext_noBlocks);
  if (!(e.swift || '').trim()) {
    add('warn', T.ext_noSwift);
  } else {
    const s = parseSwift(e.swift);
    if (s.cls !== e.className) add('error', fmt(T.ext_swiftClassName, { a: s.cls || '-', b: e.className }));
    const missing = blocks.filter((b) => !s.funcs.includes(b)).concat(props.filter((p) => !s.vars.includes(p)));
    if (missing.length) add('warn', fmt(T.ext_missingIos, { names: missing.join(', ') }));
  }
  return { issues, blocks: blocks.length + props.length };
}

/** Kotlin: only the class and package, for the checks. */
function parseKotlin(src) {
  const code = stripComments(src || '');
  return { pkg: (code.match(/^\s*package\s+([\w.]+)/m) || [])[1] || '',
    cls: (code.match(/\bclass\s+(\w+)/) || [])[1] || '', functions: [], events: [], getters: [], setters: [] };
}

/** Problems in the files of a CapForge CLI project. */
function projectIssues(e) {
  const out = [];
  const add = (level, text) => out.push({ level, text });
  const files = e.files || {};
  const yml = (files['capforge.yml'] || {}).text || '';
  if (!files['capforge.yml']) { add('error', T.ext_noConfig); return out; }
  if (!P.ymlValue(yml, 'version')) add('error', T.ext_noVersion);
  if (!files['src/AndroidManifest.xml']) add('error', fmt(T.ext_missingFile, { name: 'src/AndroidManifest.xml' }));
  P.ymlList(yml, 'dependencies').forEach((d) => {
    if (/\.(jar|aar)$/i.test(d)) {
      if (!files['deps/' + d]) add('error', fmt(T.ext_missingDep, { name: d }));
    } else if (!DEP_RE.test(d)) {
      add('error', fmt(T.ext_badDep, { dep: d }));
    }
  });
  const assets = P.ymlList(yml, 'assets');
  assets.forEach((a) => { if (!files['assets/' + a]) add('error', fmt(T.ext_missingAsset, { name: a })); });
  const icon = P.extensionIcon(e.java);
  if (icon && !/^https?:/.test(icon) && !files['assets/' + icon]) add('error', fmt(T.ext_missingIcon, { name: icon }));
  Object.keys(files).filter((f) => f.startsWith('assets/')).map((f) => f.slice(7))
    .filter((a) => a !== icon && !assets.includes(a))
    .forEach((a) => add('warn', fmt(T.ext_unlistedAsset, { name: a })));
  const deps = P.ymlList(yml, 'dependencies');
  Object.keys(files).filter((f) => /^deps\/.+\.(jar|aar)$/i.test(f)).map((f) => f.slice(5))
    .filter((d) => !deps.includes(d))
    .forEach((d) => add('warn', fmt(T.ext_unlistedDep, { name: d })));
  return out;
}

// ---------- UI ----------
function el(tag, attrs, ...kids) {
  const e = document.createElement(tag);
  Object.entries(attrs || {}).forEach(([k, v]) => {
    if (k === 'class') e.className = v;
    else if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
    else e.setAttribute(k, v);
  });
  kids.flat().forEach((k) => k != null && e.append(k));
  return e;
}

function readForm() {
  if (!ext) return;
  ext.className = $('f-class').value.trim();
  const pkg = $('f-package').value.trim();
  if (ext.package && pkg !== ext.package && ext.files && ext.files['src/AndroidManifest.xml']) {
    // The manifest names the package too.
    const m = ext.files['src/AndroidManifest.xml'];
    m.text = m.text.replace(`package="${ext.package}"`, `package="${pkg}"`);
  }
  ext.package = pkg;
  ext.version = parseInt($('f-version').value, 10) || 1;
  ext.description = $('f-desc').value;
  ext.compiler = $('f-compiler').value === CLI ? CLI : 'appinventor';
  ext.dependencies = $('f-deps').value.split(/[\s,;]+/).map((d) => d.trim()).filter(Boolean);
  if (!$('code').hidden) {
    if (tab === 'java' || tab === 'swift') ext[tab] = $('code').value;
    else if (ext.files && ext.files[tab] && ext.files[tab].text != null) ext.files[tab].text = $('code').value;
  }
}

function fillForm() {
  $('f-class').value = ext.className || '';
  $('f-package').value = ext.package || '';
  $('f-version').value = ext.version || 1;
  $('f-desc').value = ext.description || '';
  $('f-compiler').value = ext.compiler === CLI ? CLI : 'appinventor';
  $('f-deps').value = (ext.dependencies || []).join(', ');
  showMode();
  showTab(tab, true);
  renderChecks();
}

/** Shows what each compiler uses: a whole project with CapForge CLI. */
function showMode() {
  const cli = ext.compiler === CLI;
  if (cli) ensureProject(ext);
  $('l-version').hidden = cli;
  $('l-deps').hidden = cli;
  ['add-file', 'upload', 'set-icon', 'add-lib'].forEach((id) => { $(id).hidden = !cli; });
  if (!cli && tab !== 'java' && tab !== 'swift') tab = 'java';
}

/** Gives an extension the files of a CapForge CLI project, once. */
function ensureProject(e) {
  if (e.files && e.files['capforge.yml']) return;
  e.files = Object.assign(P.projectFiles(e.package, e.className), e.files || {});
  let yml = e.files['capforge.yml'].text;
  (e.dependencies || []).forEach((d) => { yml = P.ymlAdd(yml, 'dependencies', d); });
  e.files['capforge.yml'].text = yml;
  if (!P.extensionIcon(e.java) && /@Extension\b/.test(e.java || '')) e.java = P.setExtensionIcon(e.java, 'icon.png');
}

function pathOf(key) {
  if (key === 'java') return ext.compiler === CLI ? P.javaPath(ext) : `${ext.className}.java`;
  if (key === 'swift') return ext.compiler === CLI ? P.swiftPath(ext) : `${ext.className}.swift`;
  return key;
}

const MIME = { png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', gif: 'image/gif', webp: 'image/webp',
  svg: 'image/svg+xml', bmp: 'image/bmp', ico: 'image/x-icon' };

function fileIcon(path) {
  if (/\.(java|kt)$/.test(path)) return 'code';
  if (/\.swift$/.test(path)) return 'phone_iphone';
  if (/\.ya?ml$/.test(path)) return 'settings';
  if (/AndroidManifest\.xml$/.test(path)) return 'android';
  if (/\.pro$/.test(path)) return 'shield';
  if (/\.(png|jpe?g|gif|webp|svg|bmp|ico)$/i.test(path)) return 'image';
  if (/\.(jar|aar)$/i.test(path)) return 'inventory_2';
  if (/\.md$/.test(path)) return 'description';
  return 'draft';
}

const KEEP = ['capforge.yml', 'src/AndroidManifest.xml', 'src/proguard-rules.pro'];

function renderTree() {
  const tree = $('tree');
  tree.textContent = '';
  const keys = ['java', 'swift'];
  if (ext.compiler === CLI && ext.files) {
    const order = (p) => (p === 'capforge.yml' ? 0 : p.startsWith('src/') ? 1 : p.startsWith('assets/') ? 3 : p.startsWith('deps/') ? 4 : 5);
    keys.push(...Object.keys(ext.files).filter((p) => !p.endsWith('/.placeholder'))
      .sort((a, b) => order(a) - order(b) || a.localeCompare(b)));
  }
  keys.forEach((key) => {
    const path = pathOf(key);
    const removable = key !== 'java' && key !== 'swift' && !KEEP.includes(key);
    tree.append(el('li', { class: key === tab ? 'on' : '' },
      el('button', { class: 'open', type: 'button', title: path, onclick: () => showTab(key) },
        el('span', { class: 'ms' }, fileIcon(path)), el('span', { class: 'name' }, path)),
      removable ? el('button', { class: 'del', type: 'button', title: T.ext_deleteFile, 'aria-label': T.ext_deleteFile,
        onclick: () => removeFile(key) }, 'delete') : null));
  });
}

function showTab(name, noRead) {
  if (!noRead) readForm();
  if (name !== 'java' && name !== 'swift' && !(ext.files && ext.files[name])) name = 'java';
  tab = name;
  const f = name === 'java' || name === 'swift' ? { text: ext[name] || '' } : ext.files[name];
  const binary = f.b64 != null;
  $('editorbox').hidden = binary;
  $('code').hidden = binary;
  $('binary').hidden = !binary;
  $('path').textContent = pathOf(name);
  if (binary) {
    showBinary(name, f);
  } else {
    $('code').value = f.text || '';
    $('code').dataset.lang = name;
    $('code').placeholder = name === 'swift' ? T.ext_swiftPlaceholder : '';
    updateGutter();
  }
  $('skeleton').hidden = name !== 'swift' && name !== 'java';
  renderTree();
}

function showBinary(path, f) {
  const box = $('binary');
  box.textContent = '';
  const extn = (path.split('.').pop() || '').toLowerCase();
  const bytes = P.b64ToBytes(f.b64);
  if (MIME[extn]) box.append(el('div', { class: 'preview' }, el('img', { src: `data:${MIME[extn]};base64,${f.b64}`, alt: path })));
  box.append(el('p', null, fmt(T.ext_binary, { kb: (bytes.length / 1024).toFixed(1) })),
    el('div', { class: 'actions' },
      el('button', { type: 'button', onclick: () => download(path.split('/').pop(), bytes) }, T.ext_downloadFile),
      el('button', { type: 'button', onclick: () => pickFiles({ accept: MIME[extn] ? 'image/*' : '', multiple: false },
        async (list) => { ext.files[path] = { b64: P.bytesToB64(new Uint8Array(await list[0].arrayBuffer())) }; save(); showTab(path, true); }) }, T.ext_replaceFile),
      KEEP.includes(path) ? null : el('button', { type: 'button', onclick: () => removeFile(path) }, T.ext_deleteFile)));
}

function removeFile(path) {
  if (!confirm(fmt(T.ext_confirmDeleteFile, { name: path }))) return;
  readForm();
  delete ext.files[path];
  const yml = ext.files['capforge.yml'];
  if (yml && path.startsWith('assets/')) yml.text = P.ymlRemove(yml.text, 'assets', path.slice(7));
  if (yml && path.startsWith('deps/')) yml.text = P.ymlRemove(yml.text, 'dependencies', path.slice(5));
  if (tab === path) tab = 'java';
  save();
  showTab(tab, true);
  renderChecks();
}

/** Opens the file picker and calls back with the files chosen. */
function pickFiles({ accept = '', multiple = true } = {}, done) {
  const input = $('upfile');
  input.accept = accept;
  input.multiple = multiple;
  input.onchange = () => { const list = Array.from(input.files); input.value = ''; if (list.length) done(list); };
  input.click();
}

const PATH_RE = /^(?!\/)(?!.*\.\.)[A-Za-z0-9_.\/ -]+$/;

/** Adds files to the project: libraries to deps/, other files to assets/ (or where asked). */
async function addFiles(list, folder) {
  readForm();
  const yml = ext.files['capforge.yml'];
  let last = null;
  for (const file of list) {
    const lib = /\.(jar|aar)$/i.test(file.name);
    const dir = lib ? 'deps' : folder || 'assets';
    const path = `${dir}/${file.name}`;
    if (ext.files[path] && !confirm(fmt(T.ext_fileExists, { name: path }))) continue;
    ext.files[path] = P.isText(path) && !lib ? { text: await file.text() }
      : { b64: P.bytesToB64(new Uint8Array(await file.arrayBuffer())) };
    if (dir === 'assets') yml.text = P.ymlAdd(yml.text, 'assets', file.name);
    if (dir === 'deps') yml.text = P.ymlAdd(yml.text, 'dependencies', file.name);
    last = path;
  }
  save();
  if (last) showTab(last, true);
  renderChecks();
}

function newFile() {
  readForm();
  const path = (prompt(T.ext_newFilePrompt, 'assets/data.json') || '').trim().replace(/^\.?\/+/, '');
  if (!path) return;
  if (!PATH_RE.test(path) || path.endsWith('/')) { alert(T.ext_badPath); return; }
  if (path === pathOf('java') || path === pathOf('swift') || ext.files[path]) { alert(fmt(T.ext_fileExists, { name: path })); return; }
  ext.files[path] = { text: '' };
  if (path.startsWith('assets/')) {
    ext.files['capforge.yml'].text = P.ymlAdd(ext.files['capforge.yml'].text, 'assets', path.slice(7));
  }
  save();
  showTab(path, true);
  renderChecks();
}

function changeIcon() {
  pickFiles({ accept: 'image/png,image/jpeg,image/gif,image/webp,image/svg+xml', multiple: false }, async (list) => {
    readForm();
    const name = list[0].name.replace(/[^A-Za-z0-9_.-]/g, '_');
    ext.files['assets/' + name] = { b64: P.bytesToB64(new Uint8Array(await list[0].arrayBuffer())) };
    ext.java = P.setExtensionIcon(ext.java, name);
    save();
    showTab('assets/' + name, true);
    renderChecks();
  });
}

function addLibrary() {
  readForm();
  const answer = prompt(T.ext_libPrompt, '');
  if (answer === null) return;
  const dep = answer.trim();
  if (!dep) { pickFiles({ accept: '.jar,.aar' }, (list) => addFiles(list, 'deps')); return; }
  if (!DEP_RE.test(dep)) { alert(fmt(T.ext_badDep, { dep })); return; }
  const yml = ext.files['capforge.yml'];
  yml.text = P.ymlAdd(yml.text, 'dependencies', dep);
  save();
  showTab('capforge.yml', true);
  renderChecks();
}

function updateGutter() {
  const n = $('code').value.split('\n').length;
  let s = '';
  for (let i = 1; i <= n; i++) s += i + '\n';
  $('gutter').textContent = s;
  $('gutter').scrollTop = $('code').scrollTop;
}

function renderChecks() {
  readForm();
  const { issues, blocks } = check(ext);
  const box = $('checks');
  box.textContent = '';
  if (!issues.length) {
    box.append(el('div', { class: 'ok' }, fmt(T.ext_allGood, { n: blocks })));
  }
  issues.forEach((i) => box.append(el('div', { class: i.level }, i.text)));
  return issues;
}

function renderList() {
  const list = $('mine');
  list.textContent = '';
  const items = Object.values(all()).sort((a, b) => (b.updated || 0) - (a.updated || 0));
  if (!items.length) list.append(el('li', { class: 'empty' }, T.ext_none));
  items.forEach((x) => {
    const li = el('li', { class: ext && ext.id === x.id ? 'on' : '' },
      el('button', { class: 'open', type: 'button', onclick: () => { save(); open(x.id); } },
        el('b', null, x.className || '?'), el('small', null, x.package || '')),
      el('button', { class: 'del', type: 'button', title: T.ext_delete, 'aria-label': T.ext_delete,
        onclick: () => remove(x.id) }, 'delete'));
    list.append(li);
  });
  const ex = $('examples');
  ex.textContent = '';
  EXAMPLES.forEach((x) => ex.append(el('li', null, el('button', { class: 'open', type: 'button',
    onclick: () => fromExample(x) }, el('b', null, x.className), el('small', null, x.description)))));
}

function open(id) {
  const x = all()[id];
  if (!x) return;
  ext = x;
  tab = 'java';
  fillForm();
  renderList();
  localStorage.setItem(CURRENT, id);
  setBuild('');
}

function remove(id) {
  const x = all()[id];
  if (!x || !confirm(fmt(T.ext_confirmDelete, { name: x.className }))) return;
  const map = all();
  delete map[id];
  saveAll(map);
  if (ext && ext.id === id) {
    const rest = Object.keys(map);
    if (rest.length) open(rest[0]); else createNew();
  } else {
    renderList();
  }
}

function createNew() {
  const cls = 'MyExtension';
  const pkg = 'com.example.myextension';
  const desc = fmt(T.ext_defaultDescCli, { name: cls });
  const java = P.javaSource(pkg, cls, desc);
  ext = { id: newId(), className: cls, package: pkg, version: 1, description: desc, compiler: CLI,
    language: 'java', dependencies: [], java, swift: P.swiftSource(cls), files: P.projectFiles(pkg, cls) };
  tab = 'java';
  fillForm();
  save();
  setBuild('');
}

function fromExample(x) {
  save();
  ext = { id: newId(), className: x.className, package: x.package, version: x.version || 1,
    description: x.description, compiler: CLI, language: 'java', dependencies: [],
    java: P.setExtensionIcon(toExtensionStyle(x.java), 'icon.png'), swift: x.swift };
  ensureProject(ext);
  tab = 'java';
  fillForm();
  save();
  setBuild('');
}

function download(name, data, type) {
  const url = URL.createObjectURL(new Blob([data], { type: type || 'application/octet-stream' }));
  const a = el('a', { href: url, download: name });
  document.body.append(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}

async function exportSources() {
  save();
  if (ext.compiler === CLI) {
    // The project as capforge create makes it, ready for `capforge build`.
    const zip = new window.JSZip();
    const root = zip.folder(ext.className);
    P.projectEntries(ext).forEach((f) => root.file(f.path, f.content));
    download(`${ext.className}.zip`, await zip.generateAsync({ type: 'uint8array' }), 'application/zip');
    return;
  }
  const data = { format: 'capforge-extension', version: 1, extension: {
    className: ext.className, package: ext.package, version: ext.version,
    description: ext.description, java: ext.java, swift: ext.swift,
    compiler: ext.compiler || 'appinventor', dependencies: ext.dependencies || [] } };
  download(`${ext.className}.aiext.json`, JSON.stringify(data, null, 2), 'application/json');
}

async function importSources(file) {
  try {
    let x;
    if (/\.zip$/i.test(file.name)) {
      const p = await P.readProjectZip(await file.arrayBuffer(), window.JSZip);
      const desc = (p.java.match(/description\s*=\s*"((?:[^"\\]|\\.)*)"/) || [])[1] || '';
      x = Object.assign(p, { version: 1, description: desc, compiler: CLI, dependencies: [] });
    } else {
      const text = await file.text();
      if (/\.(java|kt)$/i.test(file.name)) {
        const kotlin = /\.kt$/i.test(file.name);
        const j = kotlin ? parseKotlin(text) : parseJava(text);
        x = { className: j.cls, package: j.pkg, version: 1, description: '', java: text,
          language: kotlin ? 'kotlin' : 'java', compiler: kotlin || /@Extension\b/.test(text) ? CLI : 'appinventor',
          swift: kotlin ? '' : swiftSkeleton(text) };
      } else if (/\.swift$/i.test(file.name)) {
        if (!ext) createNew();
        ext.swift = text;
        tab = 'swift';
        fillForm();
        save();
        return;
      } else {
        const data = JSON.parse(text);
        x = data.extension || data;
        if (!x.java) throw new Error(T.ext_badFile);
      }
    }
    save();
    ext = Object.assign({ id: newId(), version: 1 }, x);
    tab = 'java';
    fillForm();
    save();
  } catch (e) {
    alert(T.ext_badFile + '\n' + (e.message || e));
  }
}

function setBuild(state, text, extra) {
  const b = $('build');
  b.className = 'build ' + state;
  b.textContent = '';
  if (!state) return;
  b.append(el('div', null, text || ''));
  if (extra) b.append(extra);
}

function settings() {
  try { return JSON.parse(localStorage.getItem(SETTINGS)) || {}; } catch (e) { return {}; }
}

async function compile() {
  if (building) return;
  save();
  if (renderChecks().some((i) => i.level === 'error')) {
    setBuild('error', T.ext_fixFirst);
    return;
  }
  let s = settings();
  if (!s.token) {
    if (!(await window.AICapForge.openSettings())) return;
    s = settings();
  }
  building = true;
  $('compile').disabled = true;
  const bar = el('progress', { max: '100', value: '3' });
  setBuild('running', T.ext_building, bar);
  let ticks = 0;
  let runUrl = '';
  const cf = new CapForge({ token: s.token, owner: s.owner || undefined,
    repo: (s.prefix || 'ai-app-') + 'ext-' + ext.package.replace(/\./g, '-') });
  try {
    const result = await cf.compileAppInventorExtension({
      package: ext.package, className: ext.className, java: ext.java, swift: ext.swift,
      description: ext.description, version: ext.version,
      compiler: ext.compiler, dependencies: ext.dependencies, language: ext.language,
      files: ext.compiler === CLI ? P.projectEntries(ext) : undefined,
    }, {
      private: true,
      outputBranch: OUTPUT_BRANCH,
      onProgress: (p) => {
        if (p.stage === 'repo') bar.value = 6;
        else if (p.stage === 'upload') bar.value = 12;
        else if (p.stage === 'dispatch') bar.value = 18;
        else if (p.stage === 'running') {
          ticks++;
          bar.value = Math.min(88, 20 + ticks * 3);
          if (p.run && p.run.html_url) runUrl = p.run.html_url;
        }
      },
    });
    runUrl = result.runUrl || runUrl;
    if (!result.success) {
      let detail = '';
      try {
        const jobs = await cf.request('GET', `/repos/${cf.slug}/actions/runs/${result.run.id}/jobs`);
        const failed = (jobs.jobs || []).find((j) => j.conclusion === 'failure');
        if (failed) {
          const log = await cf.getJobLog(failed.id);
          detail = log.split('\n').filter((l) => /error:|##\[error\]|ERROR|\.(java|kt):\d+|│ error/i.test(l)).slice(-12)
            .map((l) => l.replace(/^\S+Z\s/, '')).join('\n');
        }
      } catch (e) { /* the log is optional */ }
      throw new Error(T.ext_failed + (detail ? '\n\n' + detail : ''));
    }
    bar.value = 94;
    const outputs = await cf.downloadOutputs(result.buildId, { branch: OUTPUT_BRANCH });
    const aix = outputs.find((o) => /\.aix$/.test(o.name));
    if (!aix) throw new Error(T.ext_noAix);
    lastAix = aix;
    const box = el('div', { class: 'done' },
      el('button', { type: 'button', class: 'primary', onclick: () => download(aix.name, aix.data) },
        fmt(T.ext_downloadAix, { name: aix.name })),
      el('p', null, T.ext_howToUse),
      el('p', null, ext.swift && ext.swift.trim() ? T.ext_iosNote : T.ext_androidOnly),
      runUrl ? el('a', { href: runUrl, target: '_blank', rel: 'noopener' }, T.ext_seeRun) : null);
    setBuild('ok', fmt(T.ext_ready, { kb: (aix.size / 1024).toFixed(1) }), box);
  } catch (e) {
    const pre = el('pre', null, (e && e.message) || String(e));
    setBuild('error', T.ext_failedTitle, el('div', null, pre,
      runUrl ? el('a', { href: runUrl, target: '_blank', rel: 'noopener' }, T.ext_seeRun) : null));
  } finally {
    building = false;
    $('compile').disabled = false;
  }
}

function translatePage() {
  document.documentElement.lang = localeCode().replace('_', '-');
  document.title = T.ext_title;
  document.querySelectorAll('[data-t]').forEach((n) => { n.textContent = T[n.dataset.t] || n.textContent; });
  document.querySelectorAll('[data-t-title]').forEach((n) => { n.title = T[n.dataset.tTitle] || n.title; });
  const back = $('back');
  const loc = new URLSearchParams(location.search).get('locale');
  back.href = './' + (loc ? '?locale=' + encodeURIComponent(loc) : '');
}

function init() {
  translatePage();
  const code = $('code');
  code.addEventListener('input', () => { updateGutter(); clearTimeout(code._t); code._t = setTimeout(() => { save(); renderChecks(); }, 600); });
  code.addEventListener('scroll', () => { $('gutter').scrollTop = code.scrollTop; });
  code.addEventListener('keydown', (e) => {
    if (e.key === 'Tab' && !e.ctrlKey && !e.altKey && !e.metaKey) {
      e.preventDefault();
      const { selectionStart: a, selectionEnd: b, value } = code;
      code.value = value.slice(0, a) + '  ' + value.slice(b);
      code.selectionStart = code.selectionEnd = a + 2;
      updateGutter();
    } else if ((e.ctrlKey || e.metaKey) && e.key === 's') {
      e.preventDefault();
      save();
      renderChecks();
    }
  });
  ['f-class', 'f-package', 'f-version', 'f-desc', 'f-compiler', 'f-deps'].forEach((id) =>
    $(id).addEventListener('change', () => {
      const before = ext.compiler;
      save();
      if (id === 'f-compiler' && ext.compiler !== before) {
        // Each compiler has its own annotation, so the Java code follows the choice.
        ext.java = ext.compiler === CLI ? toExtensionStyle(ext.java) : toAppInventorStyle(ext.java, ext.version);
        showMode();
        showTab(tab, true);
        save();
      }
      renderTree();
      renderChecks();
    }));
  $('new').addEventListener('click', () => { save(); createNew(); });
  $('skeleton').addEventListener('click', () => {
    readForm();
    if ((ext.swift || '').trim() && !confirm(T.ext_replaceSwift)) return;
    ext.swift = swiftSkeleton(ext.java);
    tab = 'swift';
    fillForm();
    save();
  });
  $('export').addEventListener('click', exportSources);
  $('add-file').addEventListener('click', newFile);
  $('upload').addEventListener('click', () => pickFiles({}, (list) => addFiles(list)));
  $('set-icon').addEventListener('click', changeIcon);
  $('add-lib').addEventListener('click', addLibrary);
  $('import').addEventListener('click', () => $('file').click());
  $('file').addEventListener('change', (e) => { if (e.target.files[0]) importSources(e.target.files[0]); e.target.value = ''; });
  $('compile').addEventListener('click', compile);
  $('token').addEventListener('click', () => window.AICapForge.openSettings());
  window.addEventListener('beforeunload', save);

  const id = localStorage.getItem(CURRENT);
  if (id && all()[id]) open(id);
  else if (Object.keys(all()).length) open(Object.keys(all())[0]);
  else createNew();
  renderList();
}

window.AIExtensions = { parseJava, parseSwift, swiftSkeleton, check, get current() { return ext; }, get lastAix() { return lastAix; } };
init();
