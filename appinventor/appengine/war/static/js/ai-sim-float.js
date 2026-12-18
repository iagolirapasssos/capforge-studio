// Copyright 2026 the CapForge Studio contributors. Apache License 2.0.
// Floating window with the web simulator inside the editor. The editor calls
// CapForgeSimFloat.open(url); the window can be moved, resized, reloaded,
// opened in a new tab or closed.
(function () {
  'use strict';
  var T = {
    pt: { title: 'Simulador web', reload: 'Recarregar', tab: 'Abrir em nova aba', log: 'Avisos', close: 'Fechar' },
    es: { title: 'Simulador web', reload: 'Recargar', tab: 'Abrir en una pestaña nueva', log: 'Avisos', close: 'Cerrar' },
    en: { title: 'Web simulator', reload: 'Reload', tab: 'Open in a new tab', log: 'Messages', close: 'Close' }
  };
  function tr() {
    var l = (document.documentElement.lang || navigator.language || 'en').toLowerCase();
    var m = /[?&]locale=([a-z]{2})/i.exec(location.search);
    if (m) l = m[1].toLowerCase();
    return T[l.slice(0, 2)] || T.en;
  }
  var box = null, frame = null, current = '';

  function css() {
    if (document.getElementById('cf-simfloat-css')) return;
    var st = document.createElement('style');
    st.id = 'cf-simfloat-css';
    st.textContent =
      '#cf-simfloat{position:fixed;right:24px;top:84px;width:420px;height:min(860px,calc(100vh - 110px));' +
      'min-width:300px;min-height:420px;z-index:2000;display:flex;flex-direction:column;resize:both;overflow:hidden;' +
      'background:var(--cf-sim-bg,#f4f6fb);border:1px solid rgba(127,127,127,.3);border-radius:16px;' +
      'box-shadow:0 18px 50px rgba(0,0,0,.28);font:14px/1.3 Poppins,system-ui,sans-serif;}' +
      '.dark-theme #cf-simfloat,body.dark #cf-simfloat{--cf-sim-bg:#1b1e27;color:#e8eaf2;}' +
      '#cf-simfloat .hd{display:flex;align-items:center;gap:6px;padding:8px 10px;cursor:move;user-select:none;' +
      'border-bottom:1px solid rgba(127,127,127,.25);}' +
      '#cf-simfloat .hd b{flex:1;font-weight:600;}' +
      '#cf-simfloat .hd button{border:0;background:rgba(127,127,127,.14);color:inherit;border-radius:8px;' +
      'width:30px;height:30px;cursor:pointer;font-size:15px;line-height:1;}' +
      '#cf-simfloat .hd button:hover{background:rgba(127,127,127,.28);}' +
      '#cf-simfloat iframe{flex:1;border:0;width:100%;background:transparent;}' +
      '#cf-simfloat.drag iframe{pointer-events:none;}';
    document.head.appendChild(st);
  }

  function btn(label, text, fn) {
    var b = document.createElement('button');
    b.type = 'button'; b.title = label; b.setAttribute('aria-label', label);
    var ic = document.createElement('span'); ic.setAttribute('aria-hidden', 'true'); ic.textContent = text;
    ic.style.cssText = "font-family:'Material Symbols Rounded';font-size:18px;line-height:1;font-feature-settings:'liga';-webkit-font-feature-settings:'liga';vertical-align:middle";
    b.appendChild(ic);
    b.addEventListener('click', fn);
    return b;
  }

  function build() {
    css();
    var t = tr();
    box = document.createElement('div');
    box.id = 'cf-simfloat';
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-label', t.title);
    var hd = document.createElement('div');
    hd.className = 'hd';
    var b = document.createElement('b');
    b.textContent = t.title;
    hd.appendChild(b);
    hd.appendChild(btn(t.log, 'info', function () {
      try { frame.contentDocument.body.classList.toggle('showlog'); } catch (e) {}
    }));
    hd.appendChild(btn(t.reload, 'refresh', function () { reload(); }));
    hd.appendChild(btn(t.tab, 'open_in_new', function () {
      window.open(current.replace(/([?&])embed=1&?/, '$1').replace(/[?&]$/, ''), '_blank');
    }));
    hd.appendChild(btn(t.close, 'close', close));
    frame = document.createElement('iframe');
    frame.title = t.title;
    box.appendChild(hd);
    box.appendChild(frame);
    document.body.appendChild(box);
    drag(hd);
  }

  function drag(handle) {
    var sx, sy, ox, oy;
    handle.addEventListener('pointerdown', function (e) {
      if (e.target.closest && e.target.closest('button')) return;
      var r = box.getBoundingClientRect();
      sx = e.clientX; sy = e.clientY; ox = r.left; oy = r.top;
      box.classList.add('drag');
      handle.setPointerCapture(e.pointerId);
    });
    handle.addEventListener('pointermove', function (e) {
      if (!box.classList.contains('drag')) return;
      var x = Math.min(Math.max(0, ox + e.clientX - sx), window.innerWidth - 80);
      var y = Math.min(Math.max(0, oy + e.clientY - sy), window.innerHeight - 40);
      box.style.left = x + 'px'; box.style.top = y + 'px'; box.style.right = 'auto';
    });
    function end() { box.classList.remove('drag'); }
    handle.addEventListener('pointerup', end);
    handle.addEventListener('pointercancel', end);
  }

  function reload() {
    var go = function () { frame.src = current; };
    if (window.AILocal && window.AILocal.whenSaved) window.AILocal.whenSaved().then(go, go); else go();
  }

  function open(url) {
    current = url + (url.indexOf('?') < 0 ? '?' : '&') + 'embed=1';
    if (!box) build();
    box.style.display = 'flex';
    frame.src = 'about:blank';
    reload();
  }

  function close() {
    if (!box) return;
    box.style.display = 'none';
    frame.src = 'about:blank';
  }

  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && box && box.style.display !== 'none' && document.activeElement === document.body) close();
  });

  // The simulator tells us when its screen turns sideways, so the window widens to fit it.
  var portraitSize = null;
  window.addEventListener('message', function (e) {
    var d = e.data;
    if (!box || !frame || e.source !== frame.contentWindow || !d || d.cfSim !== 'orientation') return;
    var r = box.getBoundingClientRect();
    if (d.landscape) {
      if (!portraitSize) portraitSize = { w: box.style.width, h: box.style.height };
      var w = Math.max(420, Math.min(940, window.innerWidth - 48));
      var h = Math.min(Math.round(w / 2.05) + 110, window.innerHeight - 40);
      box.style.width = w + 'px';
      box.style.height = h + 'px';
      var left = Math.max(8, Math.min(r.left, window.innerWidth - w - 8));
      var top = Math.max(8, Math.min(r.top, window.innerHeight - h - 8));
      box.style.left = left + 'px'; box.style.top = top + 'px'; box.style.right = 'auto';
    } else if (portraitSize) {
      box.style.width = portraitSize.w;
      box.style.height = portraitSize.h;
      portraitSize = null;
      var r2 = box.getBoundingClientRect();
      if (r2.right > window.innerWidth) { box.style.left = Math.max(8, window.innerWidth - r2.width - 8) + 'px'; box.style.right = 'auto'; }
    }
  });

  window.CapForgeSimFloat = { open: open, close: close };
})();
