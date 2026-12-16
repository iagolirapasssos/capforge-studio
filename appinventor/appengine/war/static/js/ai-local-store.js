// -*- mode: javascript; js-indent-level: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

/**
 * Browser storage for App Inventor when it runs without a server.
 *
 * Projects, their files and user data are kept in IndexedDB. The page keeps a
 * copy of everything in memory so that the GWT client can read it without
 * waiting. Every change is written through to IndexedDB. The service worker
 * (ai-local-sw.js) loads this same file to serve project files by URL.
 *
 * IndexedDB layout (database "appinventor-local"):
 *   projects: key = project id, value = {id, name, type, created, modified, built}
 *   files:    key = "<projectId>/<path>", value = {pid, path, data: Uint8Array, modified}
 *   kv:       key = string, value = any (user settings, backpack, user files)
 */
(function(global) {
  'use strict';

  var DB_NAME = 'appinventor-local';
  var DB_VERSION = 1;

  function openDb() {
    return new Promise(function(resolve, reject) {
      var req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = function() {
        var db = req.result;
        if (!db.objectStoreNames.contains('projects')) db.createObjectStore('projects', {keyPath: 'id'});
        if (!db.objectStoreNames.contains('files')) db.createObjectStore('files');
        if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
      };
      req.onsuccess = function() { resolve(req.result); };
      req.onerror = function() { reject(req.error); };
    });
  }

  var dbPromise = null;
  function db() {
    if (!dbPromise) dbPromise = openDb();
    return dbPromise;
  }

  function tx(store, mode, fn) {
    return db().then(function(d) {
      return new Promise(function(resolve, reject) {
        var t = d.transaction(store, mode);
        var result;
        t.oncomplete = function() { resolve(result); };
        t.onerror = function() { reject(t.error); };
        t.onabort = function() { reject(t.error); };
        result = fn(t.objectStore(store));
      });
    });
  }

  function reqPromise(req) {
    return new Promise(function(resolve, reject) {
      req.onsuccess = function() { resolve(req.result); };
      req.onerror = function() { reject(req.error); };
    });
  }

  function fileKey(pid, path) { return String(pid) + '/' + path; }

  var encoder = typeof TextEncoder !== 'undefined' ? new TextEncoder() : null;
  var decoder = typeof TextDecoder !== 'undefined' ? new TextDecoder('utf-8') : null;

  function toBytes(data) {
    if (data == null) return new Uint8Array(0);
    if (typeof data === 'string') return encoder.encode(data);
    if (data instanceof Uint8Array) return data;
    if (data instanceof ArrayBuffer) return new Uint8Array(data);
    if (data.buffer instanceof ArrayBuffer) return new Uint8Array(data.buffer, data.byteOffset, data.byteLength);
    return encoder.encode(String(data));
  }

  var MIME = {
    png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', gif: 'image/gif', bmp: 'image/bmp',
    webp: 'image/webp', svg: 'image/svg+xml', ico: 'image/x-icon',
    mp3: 'audio/mpeg', wav: 'audio/wav', ogg: 'audio/ogg', m4a: 'audio/mp4',
    mp4: 'video/mp4', webm: 'video/webm', '3gp': 'video/3gpp',
    json: 'application/json', txt: 'text/plain', csv: 'text/csv', html: 'text/html',
    htm: 'text/html', js: 'text/javascript', css: 'text/css', ttf: 'font/ttf', otf: 'font/otf',
    woff: 'font/woff', woff2: 'font/woff2', pdf: 'application/pdf'
  };

  function mimeType(path) {
    var dot = path.lastIndexOf('.');
    var ext = dot >= 0 ? path.substring(dot + 1).toLowerCase() : '';
    return MIME[ext] || 'application/octet-stream';
  }

  // ---------------------------------------------------------------------------
  // Page side: in-memory mirror plus write-through
  // ---------------------------------------------------------------------------

  var projects = {};      // id -> project record
  var files = {};         // id -> {path -> {data: Uint8Array, modified}}
  var kv = {};            // key -> value
  var pending = [];       // outstanding writes, so callers can wait for them

  function track(p) {
    pending.push(p);
    var remove = function() {
      var i = pending.indexOf(p);
      if (i >= 0) pending.splice(i, 1);
    };
    p.then(remove, function(e) {
      remove();
      console.error('App Inventor local storage write failed', e);
    });
    return p;
  }

  function loadAll() {
    return Promise.all([
      tx('projects', 'readonly', function(s) { return reqPromise(s.getAll()); }),
      db().then(function(d) {
        return new Promise(function(resolve, reject) {
          var t = d.transaction('files', 'readonly');
          var req = t.objectStore('files').openCursor();
          var out = [];
          req.onsuccess = function() {
            var c = req.result;
            if (c) { out.push(c.value); c.continue(); } else { resolve(out); }
          };
          req.onerror = function() { reject(req.error); };
        });
      }),
      db().then(function(d) {
        return new Promise(function(resolve, reject) {
          var t = d.transaction('kv', 'readonly');
          var req = t.objectStore('kv').openCursor();
          var out = {};
          req.onsuccess = function() {
            var c = req.result;
            if (c) { out[c.key] = c.value; c.continue(); } else { resolve(out); }
          };
          req.onerror = function() { reject(req.error); };
        });
      })
    ]).then(function(results) {
      results[0].forEach(function(p) { projects[p.id] = p; files[p.id] = files[p.id] || {}; });
      results[1].forEach(function(f) {
        files[f.pid] = files[f.pid] || {};
        files[f.pid][f.path] = {data: toBytes(f.data), modified: f.modified || 0};
      });
      kv = results[2];
      return true;
    });
  }

  var AILocal = {
    ready: null,

    whenSaved: function() { return Promise.all(pending.slice()); },

    nextProjectId: function() {
      var id = Date.now();
      while (projects[id]) id++;
      return id;
    },

    listProjects: function() {
      return Object.keys(projects).map(function(k) { return projects[k]; });
    },

    getProject: function(id) { return projects[id] || null; },

    putProject: function(p) {
      var copy = {id: Number(p.id), name: p.name, type: p.type || 'YoungAndroid',
        created: p.created || Date.now(), modified: p.modified || Date.now(),
        built: p.built || 0, trash: !!p.trash};
      projects[copy.id] = copy;
      files[copy.id] = files[copy.id] || {};
      return track(tx('projects', 'readwrite', function(s) { s.put(copy); }));
    },

    removeProject: function(id) {
      id = Number(id);
      var paths = Object.keys(files[id] || {});
      delete projects[id];
      delete files[id];
      return track(Promise.all([
        tx('projects', 'readwrite', function(s) { s['delete'](id); }),
        tx('files', 'readwrite', function(s) {
          paths.forEach(function(p) { s['delete'](fileKey(id, p)); });
        })
      ]));
    },

    touch: function(id, when) {
      var p = projects[id];
      if (!p) return;
      p.modified = when || Date.now();
      track(tx('projects', 'readwrite', function(s) { s.put(p); }));
    },

    listFiles: function(id) { return Object.keys(files[id] || {}); },

    hasFile: function(id, path) { return !!(files[id] && files[id][path]); },

    getBytes: function(id, path) {
      var f = files[id] && files[id][path];
      return f ? f.data : null;
    },

    getText: function(id, path) {
      var b = AILocal.getBytes(id, path);
      return b ? decoder.decode(b) : null;
    },

    getBase64: function(id, path) {
      var b = AILocal.getBytes(id, path);
      if (!b) return null;
      var s = '';
      for (var i = 0; i < b.length; i += 0x8000) {
        s += String.fromCharCode.apply(null, b.subarray(i, i + 0x8000));
      }
      return btoa(s);
    },

    modified: function(id, path) {
      var f = files[id] && files[id][path];
      return f ? f.modified : 0;
    },

    putFile: function(id, path, data) {
      id = Number(id);
      var bytes = toBytes(data);
      var now = Date.now();
      files[id] = files[id] || {};
      files[id][path] = {data: bytes, modified: now};
      if (projects[id]) {
        projects[id].modified = now;
      }
      var p = track(Promise.all([
        tx('files', 'readwrite', function(s) {
          s.put({pid: id, path: path, data: bytes, modified: now}, fileKey(id, path));
        }),
        projects[id] ? tx('projects', 'readwrite', function(s) { s.put(projects[id]); }) : null
      ]));
      return {modified: now, saved: p};
    },

    putText: function(id, path, text) { return AILocal.putFile(id, path, text).modified; },

    deleteFile: function(id, path) {
      id = Number(id);
      if (files[id]) delete files[id][path];
      AILocal.touch(id);
      return track(tx('files', 'readwrite', function(s) { s['delete'](fileKey(id, path)); }));
    },

    kvGet: function(key) { return kv.hasOwnProperty(key) ? kv[key] : null; },

    kvPut: function(key, value) {
      kv[key] = value;
      return track(tx('kv', 'readwrite', function(s) { s.put(value, key); }));
    },

    kvClear: function() {
      Object.keys(kv).forEach(function(k) { delete kv[k]; });
      return track(tx('kv', 'readwrite', function(s) { s.clear(); }));
    },

    kvDelete: function(key) {
      delete kv[key];
      return track(tx('kv', 'readwrite', function(s) { s['delete'](key); }));
    },

    // Builds a .aia (zip) Blob for one project.
    exportProject: function(id, includeKeystore) {
      var zip = new JSZip();
      AILocal.listFiles(id).forEach(function(path) {
        if (path.indexOf('build/') === 0) return;
        // No folder entries: the build server would extract them as files.
        zip.file(path, AILocal.getBytes(id, path), {createFolders: false});
      });
      if (includeKeystore) {
        var ks = AILocal.kvGet('userfile:android.keystore');
        if (ks) zip.file('android.keystore', toBytes(ks), {createFolders: false});
      }
      return zip.generateAsync({type: 'uint8array', compression: 'DEFLATE'});
    },

    // Builds a zip of several projects, as the server's "all projects" export does.
    exportProjects: function(ids) {
      var zip = new JSZip();
      var used = {};
      return Promise.all(ids.map(function(id) {
        return AILocal.exportProject(id, false).then(function(bytes) {
          var p = projects[id];
          var name = (p ? p.name : 'Project' + id);
          var file = name + '.aia', n = 1;
          while (used[file]) file = name + '_' + (n++) + '.aia';
          used[file] = true;
          zip.file(file, bytes, {createFolders: false});
        });
      })).then(function() {
        return zip.generateAsync({type: 'uint8array', compression: 'DEFLATE'});
      });
    },

    saveAs: function(bytes, fileName, type) {
      var blob = new Blob([bytes], {type: type || 'application/octet-stream'});
      var url = URL.createObjectURL(blob);
      var a = document.createElement('a');
      a.href = url;
      a.download = fileName;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      setTimeout(function() { URL.revokeObjectURL(url); }, 60000);
    },

    readFile: function(fileInput) {
      return new Promise(function(resolve, reject) {
        if (!fileInput || !fileInput.files || !fileInput.files[0]) {
          reject(new Error('No file selected'));
          return;
        }
        var reader = new FileReader();
        reader.onload = function() { resolve(new Uint8Array(reader.result)); };
        reader.onerror = function() { reject(reader.error); };
        reader.readAsArrayBuffer(fileInput.files[0]);
      });
    },

    unzip: function(bytes) {
      // Bytes made in the GWT frame are a Uint8Array of another window, which
      // JSZip does not recognize. Copy them into this window's type.
      if (bytes && typeof bytes.length === 'number' && !(bytes instanceof Uint8Array)) {
        var copy = new Uint8Array(bytes.length);
        copy.set(bytes);
        bytes = copy;
      }
      return JSZip.loadAsync(bytes).then(function(zip) {
        var names = [];
        zip.forEach(function(name, entry) { if (!entry.dir) names.push(name); });
        return Promise.all(names.map(function(n) {
          return zip.file(n).async('uint8array');
        })).then(function(datas) {
          var out = {};
          names.forEach(function(n, i) { out[n] = datas[i]; });
          return out;
        });
      });
    },

    fetchBytes: function(url) {
      return fetch(url).then(function(r) {
        if (!r.ok) throw new Error('HTTP ' + r.status + ' for ' + url);
        return r.arrayBuffer();
      }).then(function(b) { return new Uint8Array(b); });
    },

    // Imports an extension (.aix) into a project, as the server's
    // ComponentServiceImpl.importComponentToProject does.
    importExtension: function(id, bytes, folderPath) {
      id = Number(id);
      var basepath = (folderPath || 'assets') + '/external_comps/';
      return AILocal.unzip(bytes).then(function(contents) {
        var nameMap = {};
        Object.keys(contents).forEach(function(n) {
          nameMap[n.substring(n.lastIndexOf('/') + 1)] = n;
        });
        function readComponents(b) {
          var text = decoder.decode(b).trim();
          if (text.charAt(0) === '{') return [JSON.parse(text)];
          if (text.charAt(0) === '[') return JSON.parse(text);
          throw new Error('Content was not a valid component descriptor file');
        }
        function upgradeName(oldName, newName) {
          if (nameMap[newName]) {
            if (nameMap[oldName]) { delete contents[nameMap[oldName]]; delete nameMap[oldName]; }
            return readComponents(contents[nameMap[newName]]);
          } else if (nameMap[oldName]) {
            var oldPath = nameMap[oldName];
            delete nameMap[oldName];
            var newPath = oldPath.replace(oldName, newName);
            nameMap[newName] = newPath;
            var c = readComponents(contents[oldPath]);
            delete contents[oldPath];
            contents[newPath] = encoder.encode(JSON.stringify(c));
            return c;
          }
          return null;
        }
        if (!nameMap['component.json'] && !nameMap['components.json']) {
          return {status: 'FAILED', message: 'Uploaded file does not contain any component definition files.'};
        }
        upgradeName('component_build_info.json', 'component_build_infos.json');
        var comps = upgradeName('component.json', 'components.json');
        if (!comps || !comps.length) {
          return {status: 'FAILED', message: 'No valid component descriptors found in the extension.'};
        }
        var newTypes = {};
        comps.forEach(function(c) { newTypes[c.type] = c; });
        // Existing extensions in the project, by folder name.
        var existing = {};
        AILocal.listFiles(id).forEach(function(f) {
          if (f.indexOf(basepath) !== 0) return;
          var folder = f.substring(basepath.length).split('/')[0];
          (existing[folder] = existing[folder] || []).push(f);
        });
        var status = 'IMPORTED';
        var replaced = [];
        Object.keys(existing).forEach(function(folder) {
          var desc = existing[folder].filter(function(f) {
            return /\/components?\.json$/.test(f) && f.split('/').length === basepath.split('/').length + 1;
          })[0];
          if (!desc) return;
          var old;
          try { old = readComponents(AILocal.getBytes(id, desc)); } catch (e) { return; }
          var overlap = old.filter(function(o) { return newTypes[o.type]; });
          if (!overlap.length) return;
          if (overlap.length < old.length) {
            var missing = old.filter(function(o) { return !newTypes[o.type]; })[0];
            throw new Error('Cannot downgrade to extension missing previously defined type ' + missing.type);
          }
          old.forEach(function(o) { if (newTypes[o.type]) newTypes[o.type].name = o.name; });
          status = 'UPGRADED';
          replaced.push(folder);
        });
        if (status === 'UPGRADED') {
          contents[nameMap['components.json']] = encoder.encode(JSON.stringify(comps));
        }
        var written = [];
        var saves = [];
        Object.keys(contents).forEach(function(n) {
          var dest = basepath + n;
          saves.push(AILocal.putFile(id, dest, contents[n]).saved);
          written.push(dest);
        });
        replaced.forEach(function(folder) {
          existing[folder].forEach(function(f) {
            if (written.indexOf(f) < 0) saves.push(AILocal.deleteFile(id, f));
          });
        });
        var types = {};
        comps.forEach(function(c) { types[c.type] = c.name; });
        return Promise.all(saves).then(function() {
          return {status: status, types: types, files: written};
        });
      })['catch'](function(e) {
        return {status: /downgrade/.test(String(e && e.message)) ? 'BUNDLE_DOWNGRADE' : 'FAILED',
          message: String(e && e.message ? e.message : e)};
      });
    },

    mimeType: mimeType,
    toBytes: toBytes
  };

  // ---------------------------------------------------------------------------
  // Service worker side: read a single file straight from IndexedDB
  // ---------------------------------------------------------------------------

  AILocal.readFileFromDb = function(pid, path) {
    return tx('files', 'readonly', function(s) {
      var out = {};
      s.get(fileKey(pid, path)).onsuccess = function(e) { out.value = e.target.result; };
      return out;
    }).then(function(out) { return out.value ? toBytes(out.value.data) : null; });
  };

  AILocal.readKvFromDb = function(key) {
    return tx('kv', 'readonly', function(s) {
      var out = {};
      s.get(key).onsuccess = function(e) { out.value = e.target.result; };
      return out;
    }).then(function(out) { return out.value; });
  };

  if (typeof window !== 'undefined') {
    AILocal.ready = loadAll();
  }

  global.AILocal = AILocal;
})(typeof self !== 'undefined' ? self : this);
