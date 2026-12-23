// -*- mode: javascript; js-indent-level: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

/**
 * Examples gallery (Projects > Examples).
 *
 * New project opens the same gallery first, with a "Blank project" card that
 * goes on to the usual name dialog (CapForgeExamples.openNew).
 *
 * static/examples/examples.json holds every example as a Screen1.scm and
 * Screen1.bky template with {{key}} placeholders, plus the strings for every
 * language. Opening an example fills the placeholders in the user's language,
 * zips a normal .aia project in the browser and imports it like a dropped file.
 */
(function(global) {
  'use strict';

  var data = null;
  var forced = '';
  var loading = null;

  function lang() {
    var l = forced;
    var m = !l && /[?&]locale=([a-zA-Z_]+)/.exec(location.search);
    if (m) l = m[1];
    if (!l) { try { l = localStorage.getItem('capforge.help.lang') || ''; } catch (e) {} }
    if (!l) l = document.documentElement.lang || navigator.language || 'en';
    l = l.replace('-', '_');
    if (l === 'default') l = 'en';
    var langs = (data && data.langs) || [];
    if (/^zh/i.test(l)) return /tw|hk|hant/i.test(l) ? 'zh_TW' : 'zh_CN';
    if (/^pt_?br$/i.test(l)) return 'pt_BR';
    var base = l.slice(0, 2).toLowerCase();
    return langs.indexOf(base) >= 0 ? base : 'en';
  }

  function load() {
    if (data) return Promise.resolve(data);
    if (!loading) {
      loading = fetch('static/examples/examples.json', {cache: 'no-cache'})
        .then(function(r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
        .then(function(d) { data = d; return d; }, function(e) { loading = null; throw e; });
    }
    return loading;
  }

  function str(key) {
    var l = lang();
    return (data.strings[l] && data.strings[l][key]) || data.strings.en[key] || key;
  }

  function fill(tpl, escape) {
    return tpl.replace(/\{\{([\w.]+)\}\}/g, function(_, k) { return escape(str(k)); });
  }

  function jsonEsc(s) { return JSON.stringify(s).slice(1, -1); }
  function xmlEsc(s) {
    return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  function properties(ex) {
    var name = ex.id;
    return [
      '#', '#' + new Date().toUTCString(),
      'main=appinventor.ai_local.' + name + '.Screen1',
      'name=' + name,
      'assets=../assets', 'source=../src', 'build=../build',
      'versioncode=1', 'versionname=1.0',
      'useslocation=' + (/WhereAmI|MapMarker|MapStyles/.test(name) ? 'True' : 'False'),
      'aname=' + name, 'sizing=Responsive', 'showlistsasjson=True',
      'theme=AppTheme.Light.DarkActionBar', 'actionbar=True', 'color.primary=&HFF4F46E5', 'color.primary.dark=&HFF3730A3',
      'color.accent=&HFFF97316', ''
    ].join('\n');
  }

  function buildAia(ex) {
    var zip = new global.JSZip();
    var dir = 'src/appinventor/ai_local/' + ex.id + '/';
    zip.file('youngandroidproject/project.properties', properties(ex));
    zip.file(dir + 'Screen1.scm', fill(ex.scm, jsonEsc));
    zip.file(dir + 'Screen1.bky', fill(ex.bky, xmlEsc));
    (ex.screens || []).forEach(function(sc) {
      zip.file(dir + sc.name + '.scm', fill(sc.scm, jsonEsc));
      zip.file(dir + sc.name + '.bky', fill(sc.bky, xmlEsc));
    });
    var assets = zip.folder('assets');
    // Games ship their own pictures, kept beside examples.json.
    var files = (ex.assets || []).map(function(name) {
      return fetch('static/examples/assets/' + ex.id + '/' + name)
        .then(function(r) { if (!r.ok) throw new Error(name + ': HTTP ' + r.status); return r.blob(); })
        .then(function(b) { assets.file(name, b); });
    });
    return Promise.all(files).then(function() {
      return zip.generateAsync({type: 'blob'});
    }).then(function(blob) {
      return new File([blob], ex.id + '.aia', {type: 'application/zip'});
    });
  }

  function open(ex, status) {
    status.textContent = str('ui.opening');
    return buildAia(ex).then(function(file) {
      if (!top.HTML5DragDrop_importProject) throw new Error('import not ready');
      close();
      top.HTML5DragDrop_importProject(file);
    }).catch(function(e) {
      status.textContent = str('ui.error') + ' ' + (e && e.message || '');
    });
  }

  // ---- gallery UI ----
  var overlay = null;
  var lastFocus = null;

  function isDark() {
    var c = getComputedStyle(document.body).backgroundColor || '';
    var m = /rgba?\((\d+),\s*(\d+),\s*(\d+)/.exec(c);
    return !!m && (0.299 * m[1] + 0.587 * m[2] + 0.114 * m[3]) < 110;
  }

  function css() {
    if (document.getElementById('cf-ex-css')) return;
    var st = document.createElement('style');
    st.id = 'cf-ex-css';
    st.textContent = [
      '.cf-ex-ov{position:fixed;inset:0;z-index:100000;background:rgba(10,12,20,.55);display:flex;align-items:center;justify-content:center;padding:16px}',
      '.cf-ex{--bg:#fff;--fg:#1d2130;--mut:#5b6275;--card:#f6f7fb;--bd:#e3e6ef;background:var(--bg);color:var(--fg);border-radius:14px;width:min(980px,100%);max-height:min(88vh,900px);display:flex;flex-direction:column;box-shadow:0 20px 60px rgba(0,0,0,.35);font-family:inherit}',
      '.cf-ex.dark{--bg:#1b1e27;--fg:#eef0f6;--mut:#a9afc2;--card:#252935;--bd:#343949}',
      '.cf-ex.dark .cf-ex-card .ic{color:#a5b4fc}',
      '.cf-ex-hd{display:flex;align-items:center;gap:12px;padding:16px 18px 8px}',
      '.cf-ex-hd h2{margin:0;font-size:20px;flex:1}',
      '.cf-ex-x{border:0;background:transparent;color:var(--fg);font-size:22px;cursor:pointer;line-height:1;padding:4px 8px;border-radius:8px}',
      '.cf-ex-x:hover{background:var(--card)}',
      '.cf-ex-tools{display:flex;flex-wrap:wrap;gap:8px;padding:4px 18px 10px;align-items:center}',
      '.cf-ex-q{flex:1 1 220px;min-width:180px;padding:8px 12px;border-radius:10px;border:1px solid var(--bd);background:var(--card);color:var(--fg);font-size:14px}',
      '.cf-ex-chip{border:1px solid var(--bd);background:var(--card);color:var(--fg);border-radius:999px;padding:5px 12px;font-size:13px;cursor:pointer}',
      '.cf-ex-chip[aria-pressed=true]{background:#4f46e5;border-color:#4f46e5;color:#fff}',
      '.cf-ex-grid{overflow:auto;padding:6px 18px 12px;display:grid;grid-template-columns:repeat(auto-fill,minmax(210px,1fr));gap:12px}',
      '.cf-ex-card{background:var(--card);border:1px solid var(--bd);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:6px}',
      '.cf-ex-card .ic{font-size:32px;color:#4f46e5;font-family:\'Material Symbols Rounded\';font-weight:normal;font-style:normal;line-height:1;letter-spacing:normal;text-transform:none;white-space:nowrap;font-feature-settings:\'liga\';-webkit-font-smoothing:antialiased}',
      '.cf-ex-ms{font-size:20px;font-family:\'Material Symbols Rounded\';font-weight:normal;font-style:normal;line-height:1;letter-spacing:normal;text-transform:none;white-space:nowrap;font-feature-settings:\'liga\';-webkit-font-smoothing:antialiased}',
      '.cf-ex-card b{font-size:15px}',
      '.cf-ex-card p{margin:0;color:var(--mut);font-size:13px;flex:1}',
      '.cf-ex-card .cat{font-size:11px;color:var(--mut);text-transform:uppercase;letter-spacing:.04em}',
      '.cf-ex-open{margin-top:6px;border:0;border-radius:9px;padding:8px 10px;background:#4f46e5;color:#fff;font-weight:600;cursor:pointer;font-size:14px}',
      '.cf-ex-open:hover{background:#4338ca}',
      '.cf-ex-st{padding:0 18px 14px;min-height:18px;color:var(--mut);font-size:13px}',
      '.cf-ex-sub{margin:0;padding:0 18px 8px;color:var(--mut);font-size:14px}',
      '.cf-ex-card.blank{border:2px dashed #4f46e5;background:transparent}',
      '.cf-ex-card.blank .cf-ex-open{background:#f97316}',
      '.cf-ex-card.blank .cf-ex-open:hover{background:#ea580c}'
    ].join('\n');
    document.head.appendChild(st);
  }

  function close() {
    if (!overlay) return;
    overlay.remove();
    overlay = null;
    blankFn = null;
    document.removeEventListener('keydown', onKey, true);
    if (lastFocus && lastFocus.focus) try { lastFocus.focus(); } catch (e) {}
  }

  function onKey(e) {
    if (e.key === 'Escape') { e.stopPropagation(); close(); }
  }

  // In New project mode: the function that shows the blank project dialog.
  var blankFn = null;

  function startBlank() {
    var fn = blankFn;
    close();
    if (fn) fn();
  }

  function render() {
    css();
    lastFocus = document.activeElement;
    overlay = document.createElement('div');
    overlay.className = 'cf-ex-ov';
    overlay.addEventListener('mousedown', function(e) { if (e.target === overlay) close(); });
    var box = document.createElement('div');
    box.className = 'cf-ex' + (isDark() ? ' dark' : '');
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-modal', 'true');
    box.setAttribute('aria-labelledby', 'cf-ex-title');
    box.dir = 'auto';

    var hd = document.createElement('div');
    hd.className = 'cf-ex-hd';
    var h = document.createElement('h2');
    h.id = 'cf-ex-title';
    h.textContent = str(blankFn ? 'ui.newTitle' : 'ui.title');
    var x = document.createElement('button');
    x.className = 'cf-ex-x';
    x.type = 'button';
    x.setAttribute('aria-label', 'Close');
    x.innerHTML = '<span class="cf-ex-ms" aria-hidden="true">close</span>';
    x.onclick = close;
    hd.appendChild(h); hd.appendChild(x);

    var tools = document.createElement('div');
    tools.className = 'cf-ex-tools';
    var q = document.createElement('input');
    q.className = 'cf-ex-q';
    q.type = 'search';
    q.style.setProperty('font-size', '15px', 'important');
    q.style.setProperty('height', '40px', 'important');
    q.style.setProperty('padding', '0 14px', 'important');
    q.style.setProperty('box-sizing', 'border-box', 'important');
    q.placeholder = str('ui.search');
    q.setAttribute('aria-label', str('ui.search'));
    tools.appendChild(q);
    var cats = [];
    data.examples.forEach(function(e) { if (cats.indexOf(e.cat) < 0) cats.push(e.cat); });
    var current = '';
    var chips = [];
    ['', ].concat(cats).forEach(function(c) {
      var b = document.createElement('button');
      b.type = 'button';
      b.className = 'cf-ex-chip';
      b.textContent = c ? str('cat.' + c) : str('ui.all');
      b.setAttribute('aria-pressed', c === current ? 'true' : 'false');
      b.onclick = function() {
        current = c;
        chips.forEach(function(o) { o.b.setAttribute('aria-pressed', o.c === c ? 'true' : 'false'); });
        draw();
      };
      chips.push({b: b, c: c});
      tools.appendChild(b);
    });

    var grid = document.createElement('div');
    grid.className = 'cf-ex-grid';
    var status = document.createElement('div');
    status.className = 'cf-ex-st';
    status.setAttribute('role', 'status');

    function draw() {
      var term = q.value.trim().toLowerCase();
      grid.innerHTML = '';
      if (blankFn && !current &&
          (!term || (str('ui.blank') + ' ' + str('ui.blankDesc') + ' blank').toLowerCase().indexOf(term) >= 0)) {
        var bc = document.createElement('div');
        bc.className = 'cf-ex-card blank';
        var bi = document.createElement('div'); bi.className = 'ic'; bi.textContent = 'note_add';
        var bk = document.createElement('div'); bk.className = 'cat'; bk.textContent = str('ui.start');
        var bt = document.createElement('b'); bt.textContent = str('ui.blank');
        var bp = document.createElement('p'); bp.textContent = str('ui.blankDesc');
        var bb = document.createElement('button');
        bb.type = 'button'; bb.className = 'cf-ex-open'; bb.textContent = str('ui.blankBtn');
        bb.setAttribute('data-example', 'blank');
        bb.onclick = startBlank;
        bc.appendChild(bi); bc.appendChild(bk); bc.appendChild(bt); bc.appendChild(bp); bc.appendChild(bb);
        grid.appendChild(bc);
      }
      data.examples.forEach(function(e) {
        if (current && e.cat !== current) return;
        var title = str(e.id + '.t'), desc = str(e.id + '.d');
        if (term && (title + ' ' + desc + ' ' + e.id).toLowerCase().indexOf(term) < 0) return;
        var card = document.createElement('div');
        card.className = 'cf-ex-card';
        var ic = document.createElement('div'); ic.className = 'ic'; ic.textContent = e.icon;
        var cat = document.createElement('div'); cat.className = 'cat'; cat.textContent = str('cat.' + e.cat);
        var b = document.createElement('b'); b.textContent = title;
        var p = document.createElement('p'); p.textContent = desc;
        var o = document.createElement('button');
        o.type = 'button'; o.className = 'cf-ex-open'; o.textContent = str('ui.open');
        o.setAttribute('data-example', e.id);
        o.setAttribute('aria-label', str('ui.open') + ': ' + title);
        o.onclick = function() { open(e, status); };
        card.appendChild(ic); card.appendChild(cat); card.appendChild(b); card.appendChild(p); card.appendChild(o);
        grid.appendChild(card);
      });
    }
    q.oninput = draw;
    draw();

    box.appendChild(hd);
    if (blankFn) {
      var sub = document.createElement('p');
      sub.className = 'cf-ex-sub';
      sub.textContent = str('ui.newSub');
      box.appendChild(sub);
    }
    box.appendChild(tools); box.appendChild(grid); box.appendChild(status);
    overlay.appendChild(box);
    document.body.appendChild(overlay);
    document.addEventListener('keydown', onKey, true);
    q.focus();
  }

  global.CapForgeExamples = {
    open: function(locale) {
      if (locale) forced = String(locale);
      if (overlay) return;
      load().then(render, function(e) { alert('Examples: ' + (e && e.message || e)); });
    },
    // New project: examples plus a "Blank project" card that calls blank().
    // If the examples can't be loaded, blank() runs at once.
    openNew: function(locale, blank) {
      if (locale) forced = String(locale);
      if (overlay) return;
      load().then(function() {
        if (overlay) return;
        blankFn = blank || null;
        render();
      }, function() { if (blank) blank(); });
    },
    // For tests and tools: build one example's .aia in a language.
    build: function(id) {
      return load().then(function(d) {
        var ex = d.examples.filter(function(e) { return e.id === id; })[0];
        if (!ex) throw new Error('no example ' + id);
        return buildAia(ex);
      });
    },
    list: function() { return load().then(function(d) { return d.examples.map(function(e) { return e.id; }); }); }
  };
})(window);
