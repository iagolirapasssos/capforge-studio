/*!
 * CapForge — compile web apps to Android (APK/AAB) and iOS (IPA) from JavaScript,
 * using GitHub Actions as the build machine. No SDKs to install, no servers.
 * MIT License — https://github.com/iagolirapasssos/capforge
 */
import { WORKFLOW_YAML, WORKFLOW_FILE } from './workflow.js';
import { AI_WORKFLOW_YAML, AI_WORKFLOW_FILE, AI_BUILDSERVER_URL } from './appinventor-workflow.js';
import { AI_EXT_WORKFLOW_YAML, AI_EXT_WORKFLOW_FILE } from './appinventor-extension-workflow.js';

export { WORKFLOW_YAML, WORKFLOW_FILE, AI_WORKFLOW_YAML, AI_WORKFLOW_FILE, AI_BUILDSERVER_URL,
  AI_EXT_WORKFLOW_YAML, AI_EXT_WORKFLOW_FILE };
export const VERSION = '0.2.0';

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

/** Error thrown for GitHub API failures, with a human friendly hint. */
export class CapForgeError extends Error {
  constructor(message, { status, response, hint } = {}) {
    super(hint ? `${message}\nHint: ${hint}` : message);
    this.name = 'CapForgeError';
    this.status = status;
    this.response = response;
    this.hint = hint;
  }
}

/** True when a zip (as bytes) has an entry with this exact name (reads the central directory). */
function zipHasEntry(bytes, name) {
  const dv = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  for (let i = bytes.length - 22; i >= Math.max(0, bytes.length - 65557); i--) {
    if (dv.getUint32(i, true) !== 0x06054b50) continue;
    let p = dv.getUint32(i + 16, true);
    const count = dv.getUint16(i + 10, true);
    const dec = new TextDecoder();
    for (let n = 0; n < count && p + 46 <= bytes.length; n++) {
      if (dv.getUint32(p, true) !== 0x02014b50) break;
      const len = dv.getUint16(p + 28, true), extra = dv.getUint16(p + 30, true), com = dv.getUint16(p + 32, true);
      if (dec.decode(bytes.subarray(p + 46, p + 46 + len)) === name) return true;
      p += 46 + len + extra + com;
    }
    return false;
  }
  return false;
}

function toBase64(bytes) {
  if (typeof Buffer !== 'undefined') return Buffer.from(bytes).toString('base64');
  let bin = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    bin += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
  }
  return btoa(bin);
}

async function toBytes(content) {
  if (content == null) return new Uint8Array();
  if (typeof content === 'string') return new TextEncoder().encode(content);
  if (content instanceof Uint8Array) return content;
  if (content instanceof ArrayBuffer) return new Uint8Array(content);
  if (ArrayBuffer.isView(content)) return new Uint8Array(content.buffer, content.byteOffset, content.byteLength);
  if (typeof content.arrayBuffer === 'function') return new Uint8Array(await content.arrayBuffer()); // Blob / File
  throw new TypeError('Unsupported file content type');
}

function normalizeFiles(files) {
  const list = Array.isArray(files)
    ? files
    : Object.entries(files || {}).map(([path, content]) => ({ path, content }));
  return list
    .map((f) => ({ path: String(f.path).replace(/\\/g, '/').replace(/^\.?\/+/, ''), content: f.content }))
    .filter((f) => f.path && !f.path.split('/').some((p) => p === '..' || p === '.git' || p === 'node_modules'));
}

async function mapLimit(items, limit, fn) {
  const out = new Array(items.length);
  let i = 0;
  const workers = Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (i < items.length) {
      const idx = i++;
      out[idx] = await fn(items[idx], idx);
    }
  });
  await Promise.all(workers);
  return out;
}

export class CapForge {
  /**
   * @param {object} opts
   * @param {string} opts.token  GitHub token (fine-grained: Contents, Actions, Workflows = read/write; classic: repo + workflow)
   * @param {string} [opts.owner] Account or organization that owns the build repository (defaults to the token's user)
   * @param {string} opts.repo   Repository used as the build "project" (created if missing)
   * @param {string} [opts.branch='main']
   * @param {string} [opts.apiBase='https://api.github.com'] Use your GitHub Enterprise API URL if needed
   * @param {Function} [opts.fetch] Custom fetch implementation
   */
  constructor({ token, owner, repo, branch = 'main', apiBase = 'https://api.github.com', fetch: f } = {}) {
    if (!token) throw new CapForgeError('A GitHub token is required');
    if (!repo) throw new CapForgeError('A repository name is required');
    this.token = token;
    this.owner = owner || null;
    this.repo = repo;
    this.branch = branch;
    this.apiBase = apiBase.replace(/\/$/, '');
    this._fetch = f || globalThis.fetch.bind(globalThis);
  }

  // ---------- low level ----------

  async request(method, path, body, { accept, raw } = {}) {
    const url = path.startsWith('http') ? path : `${this.apiBase}${path}`;
    const res = await this._fetch(url, {
      method,
      headers: {
        Authorization: `Bearer ${this.token}`,
        Accept: accept || 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28',
        ...(body ? { 'Content-Type': 'application/json' } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    });
    if (raw) return res;
    if (res.status === 204) return null;
    const text = await res.text();
    const data = text ? (() => { try { return JSON.parse(text); } catch { return text; } })() : null;
    if (!res.ok) {
      const msg = (data && data.message) || res.statusText;
      let hint;
      if (res.status === 401) hint = 'The token is invalid or expired.';
      else if (res.status === 403 || res.status === 404) {
        if (/workflow/i.test(msg)) hint = 'Your token needs the "workflow" scope (classic) or "Workflows: write" (fine-grained) to push the build workflow.';
        else hint = 'Check the token permissions (Contents, Actions and Workflows: read/write) and the owner/repo names.';
      } else if (res.status === 422 && /workflow_dispatch|not have/i.test(msg)) {
        hint = 'GitHub has not indexed the workflow yet. Wait a few seconds and try again.';
      }
      throw new CapForgeError(`GitHub API ${method} ${path} failed (${res.status}): ${msg}`, { status: res.status, response: data, hint });
    }
    return data;
  }

  get slug() {
    return `${this.owner}/${this.repo}`;
  }

  async _resolveOwner() {
    if (!this.owner) {
      const me = await this.request('GET', '/user');
      this.owner = me.login;
    }
    return this.owner;
  }

  // ---------- repository ----------

  /**
   * Make sure the build repository exists (creates it when missing).
   * Public repositories get free, unlimited Actions minutes (including macOS).
   */
  async ensureRepo({ private: isPrivate = false, description = 'App built with CapForge' } = {}) {
    await this._resolveOwner();
    try {
      const repo = await this.request('GET', `/repos/${this.slug}`);
      if (repo.default_branch) this.branch = repo.default_branch;
      return repo;
    } catch (e) {
      if (e.status !== 404) throw e;
    }
    const me = await this.request('GET', '/user');
    const path = me.login.toLowerCase() === this.owner.toLowerCase() ? '/user/repos' : `/orgs/${this.owner}/repos`;
    const repo = await this.request('POST', path, {
      name: this.repo,
      private: isPrivate,
      description,
      auto_init: true,
    });
    this.branch = repo.default_branch || this.branch;
    // GitHub needs a moment before the initial commit is readable
    for (let i = 0; i < 10; i++) {
      try {
        await this.request('GET', `/repos/${this.slug}/git/ref/heads/${this.branch}`);
        break;
      } catch { await sleep(1500); }
    }
    return repo;
  }

  /**
   * Upload files as a single commit (Git Data API).
   * @param {Array<{path:string, content:string|Uint8Array|ArrayBuffer|Blob}> | Record<string, any>} files
   * @param {object} [opts]
   * @param {string} [opts.message]
   * @param {boolean} [opts.replace=false] Replace the whole repository content (keeps the build workflow)
   * @param {boolean} [opts.includeWorkflow=true] Also write the build workflow
   * @param {{file:string, yaml:string}} [opts.workflow] Which workflow to write (default: the Capacitor one)
   * @param {(info:{done:number,total:number,path:string})=>void} [opts.onProgress]
   */
  async pushFiles(files, { message = 'Update app (CapForge)', replace = false, includeWorkflow = true, workflow, onProgress } = {}) {
    await this._resolveOwner();
    const list = normalizeFiles(files);
    if (includeWorkflow) {
      const wf = workflow || { file: WORKFLOW_FILE, yaml: WORKFLOW_YAML };
      const filtered = list.filter((f) => f.path !== wf.file);
      filtered.push({ path: wf.file, content: wf.yaml });
      list.length = 0; list.push(...filtered);
    }
    const ref = await this._getOrInitRef();
    const parentSha = ref.object.sha;
    const parent = await this.request('GET', `/repos/${this.slug}/git/commits/${parentSha}`);

    let done = 0;
    const tree = await mapLimit(list, 6, async (f) => {
      const bytes = await toBytes(f.content);
      const blob = await this.request('POST', `/repos/${this.slug}/git/blobs`, {
        content: toBase64(bytes),
        encoding: 'base64',
      });
      done++;
      onProgress && onProgress({ done, total: list.length, path: f.path });
      return { path: f.path, mode: '100644', type: 'blob', sha: blob.sha };
    });

    const newTree = await this.request('POST', `/repos/${this.slug}/git/trees`, {
      ...(replace ? {} : { base_tree: parent.tree.sha }),
      tree,
    });
    const commit = await this.request('POST', `/repos/${this.slug}/git/commits`, {
      message,
      tree: newTree.sha,
      parents: [parentSha],
    });
    await this.request('PATCH', `/repos/${this.slug}/git/refs/heads/${this.branch}`, { sha: commit.sha });
    return commit;
  }

  async _getOrInitRef() {
    try {
      return await this.request('GET', `/repos/${this.slug}/git/ref/heads/${this.branch}`);
    } catch (e) {
      if (e.status !== 404 && e.status !== 409) throw e;
      // Empty repository: create a first commit so the Git Data API can be used
      await this.request('PUT', `/repos/${this.slug}/contents/.capforge`, {
        message: 'Initialize CapForge',
        content: toBase64(new TextEncoder().encode('Built with CapForge\n')),
        branch: this.branch,
      });
      return this.request('GET', `/repos/${this.slug}/git/ref/heads/${this.branch}`);
    }
  }

  /** Only (re)install the build workflow in the repository. */
  installWorkflow() {
    return this.pushFiles([], { message: 'Add CapForge build workflow' });
  }

  // ---------- builds ----------

  /**
   * Start a build. Resolves as soon as the GitHub Actions run is found.
   * @param {object} o
   * @param {Array<'android'|'ios'>} [o.platforms=['android','ios']]
   * @param {Array<'apk'|'aab'>} [o.androidFormats=['apk','aab']]
   * @param {'release'|'debug'} [o.buildType='release']
   * @param {string} [o.appId]   e.g. 'com.example.app'
   * @param {string} [o.appName]
   * @param {string} [o.projectDir='.']
   * @param {string} [o.webDir]  auto-detected when empty
   * @param {string} [o.capacitorVersion='latest']
   * @param {string} [o.releaseTag] publish binaries as a GitHub Release
   * @returns {Promise<{buildId:string, run:object}>}
   */
  async build(o = {}) {
    await this._resolveOwner();
    const buildId = `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
    const inputs = {
      build_id: buildId,
      platforms: (o.platforms || ['android', 'ios']).join(','),
      android_formats: (o.androidFormats || ['apk', 'aab']).join(','),
      build_type: o.buildType || 'release',
      app_id: o.appId || '',
      app_name: o.appName || '',
      project_dir: o.projectDir || '.',
      web_dir: o.webDir || '',
      capacitor_version: o.capacitorVersion || 'latest',
      release_tag: o.releaseTag || '',
    };
    const run = await this._dispatch(WORKFLOW_FILE, inputs);
    return { buildId, run };
  }

  /** Start a workflow_dispatch run and find it by its build_id. @private */
  async _dispatch(workflowFile, inputs) {
    const buildId = inputs.build_id;
    const wf = workflowFile.split('/').pop();
    // Right after a push GitHub may not know the workflow yet: retry a few times
    for (let attempt = 0; ; attempt++) {
      try {
        await this.request('POST', `/repos/${this.slug}/actions/workflows/${wf}/dispatches`, { ref: this.branch, inputs });
        break;
      } catch (e) {
        if (attempt >= 8 || (e.status !== 404 && e.status !== 422)) throw e;
        await sleep(3000);
      }
    }
    for (let i = 0; i < 40; i++) {
      await sleep(i === 0 ? 2000 : 3000);
      const runs = await this.request('GET', `/repos/${this.slug}/actions/workflows/${wf}/runs?event=workflow_dispatch&per_page=30`);
      const run = (runs.workflow_runs || []).find((r) => (r.display_title || r.name || '').includes(buildId));
      if (run) return run;
    }
    throw new CapForgeError('The build was requested but its run did not show up. Check the Actions tab of the repository.');
  }

  getRun(runId) {
    return this.request('GET', `/repos/${this.slug}/actions/runs/${runId}`);
  }

  async getJobs(runId) {
    const r = await this.request('GET', `/repos/${this.slug}/actions/runs/${runId}/jobs?per_page=50`);
    return r.jobs || [];
  }

  /**
   * Poll a run until it completes.
   * @param {number} runId
   * @param {{onProgress?:(s:{run:object,jobs:object[]})=>void, interval?:number, timeout?:number, signal?:AbortSignal}} [opts]
   */
  async waitForRun(runId, { onProgress, interval = 10000, timeout = 2 * 60 * 60 * 1000, signal } = {}) {
    const start = Date.now();
    for (;;) {
      if (signal && signal.aborted) throw new CapForgeError('Aborted');
      const [run, jobs] = await Promise.all([this.getRun(runId), this.getJobs(runId)]);
      onProgress && onProgress({ run, jobs });
      if (run.status === 'completed') return run;
      if (Date.now() - start > timeout) throw new CapForgeError('Timed out waiting for the build');
      await sleep(interval);
    }
  }

  cancelRun(runId) {
    return this.request('POST', `/repos/${this.slug}/actions/runs/${runId}/cancel`);
  }

  async listArtifacts(runId) {
    const r = await this.request('GET', `/repos/${this.slug}/actions/runs/${runId}/artifacts`);
    return (r.artifacts || []).map((a) => ({
      ...a,
      // Page where a signed-in user can download the zip in the browser
      page_url: `https://github.com/${this.slug}/actions/runs/${runId}/artifacts/${a.id}`,
    }));
  }

  /**
   * Download an artifact zip (works in Node; browsers usually block it with CORS,
   * use `page_url` or a release instead).
   * @returns {Promise<ArrayBuffer>}
   */
  async downloadArtifact(artifactId) {
    const res = await this.request('GET', `/repos/${this.slug}/actions/artifacts/${artifactId}/zip`, null, { raw: true });
    if (!res.ok) throw new CapForgeError(`Artifact download failed (${res.status})`, { status: res.status });
    return res.arrayBuffer();
  }

  /** Read a release (created when `releaseTag` was used) with direct download links. */
  async getRelease(tag) {
    const rel = await this.request('GET', `/repos/${this.slug}/releases/tags/${encodeURIComponent(tag)}`);
    return {
      ...rel,
      files: (rel.assets || []).map((a) => ({ name: a.name, size: a.size, url: a.browser_download_url })),
    };
  }

  /** Fetch the plain text log of a job (useful to show build errors). */
  async getJobLog(jobId) {
    const res = await this.request('GET', `/repos/${this.slug}/actions/jobs/${jobId}/logs`, null, { raw: true });
    return res.ok ? res.text() : '';
  }

  /**
   * One call does it all: create repo -> upload -> build -> wait -> results.
   * @param {Array|object} files
   * @param {object} [options] same as build(), plus `private`, `replace`, `onProgress`, `onUpload`
   */
  async compile(files, options = {}) {
    const { onProgress, onUpload, private: isPrivate, replace, ...buildOpts } = options;
    const say = (stage, extra = {}) => onProgress && onProgress({ stage, ...extra });
    say('repo');
    await this.ensureRepo({ private: isPrivate });
    say('upload');
    await this.pushFiles(files, { replace, onProgress: onUpload });
    say('dispatch');
    const { run, buildId } = await this.build(buildOpts);
    return this._follow(run, buildId, buildOpts.releaseTag, say);
  }

  /** Wait for a run and collect artifacts and release. @private */
  async _follow(run, buildId, releaseTag, say) {
    say('running', { run });
    const final = await this.waitForRun(run.id, { onProgress: (s) => say('running', s) });
    const artifacts = await this.listArtifacts(run.id);
    let release = null;
    if (releaseTag && final.conclusion === 'success') {
      for (let i = 0; i < 10 && !release; i++) {
        try { release = await this.getRelease(releaseTag); } catch { await sleep(3000); }
      }
    }
    const result = { buildId, run: final, success: final.conclusion === 'success', artifacts, release, runUrl: final.html_url };
    say('done', result);
    return result;
  }

  // ---------- MIT App Inventor ----------

  /**
   * Start a native build of an App Inventor project already in the repository
   * (see compileAppInventor). Uses the App Inventor build server on GitHub Actions.
   * @param {object} [o]
   * @param {string[]} [o.formats=['apk']]  'apk' and/or 'aab'
   * @param {string} [o.projectFile='project.aia']
   * @param {string} [o.outputName]  file name without extension
   * @param {string} [o.releaseTag]
   * @param {string} [o.buildserverUrl]  where BuildServer.tar.gz is downloaded from
   * @param {string} [o.outputBranch]  also save the binaries on this branch, so a browser
   *   can download them with downloadOutputs() (releases and artifacts are blocked by CORS)
   */
  async buildAppInventor(o = {}) {
    await this._resolveOwner();
    const buildId = `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
    const inputs = {
      build_id: buildId,
      formats: (o.formats || ['apk']).join(','),
      project_file: o.projectFile || 'project.aia',
      output_name: o.outputName || '',
      buildserver_url: o.buildserverUrl || AI_BUILDSERVER_URL,
      release_tag: o.releaseTag || '',
      output_branch: o.outputBranch || '',
    };
    const run = await this._dispatch(AI_WORKFLOW_FILE, inputs);
    return { buildId, run };
  }

  /**
   * Compile an MIT App Inventor project (.aia, or the build zip that App Inventor
   * exports with the project's android.keystore) into a native APK and/or AAB.
   * When the zip holds a keystore the repository is always created private.
   * @param {Blob|ArrayBuffer|Uint8Array} aia
   * @param {object} [options] same as buildAppInventor(), plus `private`, `onProgress`, `onUpload`
   */
  async compileAppInventor(aia, options = {}) {
    const { onProgress, onUpload, private: isPrivate, ...buildOpts } = options;
    const say = (stage, extra = {}) => onProgress && onProgress({ stage, ...extra });
    const projectFile = buildOpts.projectFile || 'project.aia';
    const bytes = await toBytes(aia);
    const hasKeystore = zipHasEntry(bytes, 'android.keystore');
    say('repo');
    await this.ensureRepo({ private: hasKeystore ? true : isPrivate, description: 'App Inventor app built with CapForge' });
    say('upload');
    await this.pushFiles([{ path: projectFile, content: bytes }], {
      message: 'Update App Inventor project (CapForge)',
      workflow: { file: AI_WORKFLOW_FILE, yaml: AI_WORKFLOW_YAML },
      onProgress: onUpload,
    });
    say('dispatch');
    const { run, buildId } = await this.buildAppInventor({ ...buildOpts, projectFile });
    return this._follow(run, buildId, buildOpts.releaseTag, say);
  }

  /**
   * Compile an App Inventor extension (.aix) that works on Android and iOS.
   * The Java class is compiled with the App Inventor sources; the Swift class
   * (same name) is packed into the .aix as <package>/ios/*.swift and is built
   * into the iOS app when a project that uses the extension is compiled to IPA.
   * @param {object} ext
   * @param {string} ext.package       e.g. 'com.example.tools'
   * @param {string} ext.className     e.g. 'Tools'
   * @param {string} ext.java          Java source of the component
   * @param {string} [ext.swift]       Swift source of the iOS class
   * @param {string} [ext.compiler]    'appinventor' (default) or 'capforge-cli'
   *   (CapForge CLI, based on Rush: Kotlin, Maven dependencies, R8)
   * @param {string} [ext.language]    'java' (default) or 'kotlin' (capforge-cli only);
   *   the Kotlin source goes in ext.java
   * @param {string[]} [ext.dependencies] Maven coordinates (capforge-cli only)
   * @param {Array<{path: string, content: string|Uint8Array|ArrayBuffer}>} [ext.files] a whole
   *   CapForge CLI project (capforge.yml, src/, assets/, deps/, ios/); capforge-cli only
   * @param {object} [options] `private`, `outputBranch` (default 'capforge-output'),
   *   `appinventorSources`, `appinventorRef`, `cliVersion`, `onProgress`, `onUpload`
   * @returns {Promise<object>} like compileAppInventor(); download the .aix with downloadOutputs()
   */
  async compileAppInventorExtension(ext, options = {}) {
    const { onProgress, onUpload, private: isPrivate = true } = options;
    const say = (stage, extra = {}) => onProgress && onProgress({ stage, ...extra });
    if (!ext || !ext.package || !ext.className || !ext.java) {
      throw new CapForgeError('An extension needs package, className and java');
    }
    const compiler = ext.compiler === 'capforge-cli' ? 'capforge-cli' : 'appinventor';
    const kotlin = compiler === 'capforge-cli' && ext.language === 'kotlin';
    const info = { package: ext.package, className: ext.className, compiler,
      description: ext.description || '', version: ext.version || 1 };
    if (compiler === 'capforge-cli') {
      info.dependencies = (ext.dependencies || []).map((d) => String(d).trim()).filter(Boolean);
      if (ext.minSdk) info.minSdk = ext.minSdk;
    }
    const files = [{ path: 'extension.json', content: JSON.stringify(info, null, 2) + '\n' }];
    const project = compiler === 'capforge-cli' && Array.isArray(ext.files) && ext.files.length > 0;
    if (project) {
      // A whole CapForge CLI project (capforge.yml, src/, assets/, deps/, ios/) at the root.
      for (const f of ext.files) {
        const path = String(f.path || '').replace(/^\/+/, '');
        if (!path || path === 'extension.json' || path.split('/').includes('..')) continue;
        files.push({ path, content: f.content });
      }
    } else {
      files.push({ path: `android/${ext.className}.${kotlin ? 'kt' : 'java'}`, content: ext.java });
      if (ext.swift && ext.swift.trim()) files.push({ path: `ios/${ext.className}.swift`, content: ext.swift });
    }
    say('repo');
    await this.ensureRepo({ private: isPrivate, description: 'App Inventor extension built with CapForge' });
    say('upload');
    await this.pushFiles(files, {
      message: 'Update App Inventor extension (CapForge)',
      replace: true,
      workflow: { file: AI_EXT_WORKFLOW_FILE, yaml: AI_EXT_WORKFLOW_YAML },
      onProgress: onUpload,
    });
    say('dispatch');
    await this._resolveOwner();
    const buildId = `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
    const run = await this._dispatch(AI_EXT_WORKFLOW_FILE, {
      build_id: buildId,
      appinventor_sources: options.appinventorSources || 'iagolirapasssos/capforge-studio',
      appinventor_ref: options.appinventorRef || 'master',
      output_branch: options.outputBranch || 'capforge-output',
      compiler,
      cli_version: options.cliVersion || 'latest',
    });
    return this._follow(run, buildId, '', say);
  }

  /**
   * Download the binaries a build saved on its output branch (see `outputBranch`).
   * Works in the browser, also for private repositories.
   * @param {string} [buildId]  when given, fail unless the branch holds this build
   * @param {object} [o]
   * @param {string} [o.branch='capforge-output']
   * @returns {Promise<Array<{name: string, size: number, data: ArrayBuffer}>>}
   */
  async downloadOutputs(buildId, { branch = 'capforge-output' } = {}) {
    await this._resolveOwner();
    const tree = await this.request('GET', `/repos/${this.slug}/git/trees/${encodeURIComponent(branch)}`);
    const blobs = Object.fromEntries((tree.tree || []).filter((e) => e.type === 'blob').map((e) => [e.path, e]));
    // Big files come in parts (see the workflow) and each part is retried,
    // because a browser download of a large blob can be cut off.
    const raw = async (entry) => {
      let last;
      for (let attempt = 0; attempt < 4; attempt++) {
        if (attempt) await new Promise((r) => setTimeout(r, 1500 * attempt));
        try {
          const res = await this.request('GET', `/repos/${this.slug}/git/blobs/${entry.sha}`, null,
            { accept: 'application/vnd.github.raw', raw: true });
          if (res.ok) return await res.arrayBuffer();
          last = new CapForgeError(`Download of ${entry.path} failed (${res.status})`, { status: res.status });
          if (res.status < 500 && res.status !== 429) throw last;
        } catch (e) {
          if (e instanceof CapForgeError && e.status && e.status < 500 && e.status !== 429) throw e;
          last = e;
        }
      }
      throw new CapForgeError(`Download of ${entry.path} failed: ${(last && last.message) || last}`);
    };
    if (!blobs['build.json']) throw new CapForgeError(`The branch ${branch} has no build.json`);
    const info = JSON.parse(new TextDecoder().decode(await raw(blobs['build.json'])));
    if (buildId && info.build_id !== buildId) {
      throw new CapForgeError(`The branch ${branch} holds build ${info.build_id}, not ${buildId}`);
    }
    const out = [];
    const parts = info.parts || {};
    for (const name of info.files || []) {
      if (parts[name]) {
        const missing = parts[name].filter((p) => !blobs[p]);
        if (missing.length) throw new CapForgeError(`The branch ${branch} is missing ${missing.join(', ')}`);
        const chunks = [];
        for (const p of parts[name]) chunks.push(new Uint8Array(await raw(blobs[p])));
        const size = chunks.reduce((n, c) => n + c.length, 0);
        const data = new Uint8Array(size);
        let at = 0;
        for (const c of chunks) { data.set(c, at); at += c.length; }
        out.push({ name, size, data: data.buffer });
        continue;
      }
      if (!blobs[name]) continue;
      out.push({ name, size: blobs[name].size, data: await raw(blobs[name]) });
    }
    return out;
  }

  // ---------- helpers to collect files ----------

  /**
   * Convert a FileList from <input type="file" webkitdirectory> (or drag & drop)
   * into CapForge files. The top folder name is removed.
   */
  static async filesFromFileList(fileList) {
    const arr = Array.from(fileList);
    const paths = arr.map((f) => f.webkitRelativePath || f.name);
    const first = paths[0] && paths[0].split('/')[0];
    const strip = first && paths.every((p) => p.startsWith(first + '/'));
    return arr.map((file, i) => ({ path: strip ? paths[i].slice(first.length + 1) : paths[i], content: file }));
  }

  /** Node.js only: read a folder from disk (skips node_modules, .git, android, ios). */
  static async filesFromDirectory(dir) {
    const fs = await import('node:fs/promises');
    const pathMod = await import('node:path');
    const skip = new Set(['node_modules', '.git', 'android', 'ios']);
    const out = [];
    async function walk(abs, rel) {
      for (const ent of await fs.readdir(abs, { withFileTypes: true })) {
        if (skip.has(ent.name)) continue;
        const a = pathMod.join(abs, ent.name);
        const r = rel ? `${rel}/${ent.name}` : ent.name;
        if (ent.isDirectory()) await walk(a, r);
        else if (ent.isFile()) out.push({ path: r, content: await fs.readFile(a) });
      }
    }
    await walk(dir, '');
    return out;
  }
}

export default CapForge;
