// -*- mode: javascript; js-indent-level: 2; -*-
// Copyright 2026 the App Inventor CapForge edition contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

/**
 * Web simulator for CapForge Studio.
 *
 * Reads a project's screens (.scm) and blocks (.bky) from the browser storage
 * kept by ai-local-store.js, draws the components with HTML and runs the
 * blocks with a small interpreter. It covers the common blocks (control,
 * logic, math, text, lists, colors, variables, procedures) and the most used
 * components. Anything else is reported in the side panel instead of failing.
 */
(function() {
  'use strict';

  // ---------------------------------------------------------------- i18n
  var LANG = (function() {
    var l = (new URLSearchParams(location.search).get('locale') || navigator.language || 'en').toLowerCase();
    if (l.indexOf('pt') === 0) return 'pt';
    if (l.indexOf('es') === 0) return 'es';
    return 'en';
  })();
  var T = {
    pt: {
      title: 'Simulador web', screen: 'Tela', restart: 'Reiniciar', rotate: 'Girar', warnings: 'Avisos',
      help: 'O simulador mostra as telas e roda os blocos mais comuns. Sensores, Bluetooth, câmera e extensões só funcionam no CapForge Companion.',
      noProject: 'Abra o simulador pelo menu Conectar do CapForge Studio, com um projeto aberto.',
      notFound: 'Projeto não encontrado neste navegador.',
      noScreen: 'A tela "%s" não foi encontrada.',
      unsupportedBlock: 'O bloco "%s" ainda não roda no simulador.',
      unsupportedComp: '%s (%s) não é simulado. Use o CapForge Companion para testá-lo.',
      unsupportedMethod: 'O método %s.%s ainda não roda no simulador.',
      runtimeError: 'Erro ao rodar os blocos: %s',
      loopLimit: 'Um laço passou de 100 mil repetições e foi interrompido.',
      ok: 'OK', cancel: 'Cancelar', started: 'App iniciado na tela %s.', none: 'Nenhum aviso.',
      vision: 'A visão computacional roda no app compilado (APK, AAB ou IPA), não no simulador.',
      chatImage: 'Criar imagens no ChatBot funciona no app compilado (APK, AAB ou IPA), não no simulador.',
      imageEdit: 'Editar imagens com o ImageBot funciona no app compilado (APK, AAB ou IPA). No simulador, só CreateImage.'
    },
    es: {
      title: 'Simulador web', screen: 'Pantalla', restart: 'Reiniciar', rotate: 'Girar', warnings: 'Avisos',
      help: 'El simulador muestra las pantallas y ejecuta los bloques más comunes. Sensores, Bluetooth, cámara y extensiones solo funcionan en CapForge Companion.',
      noProject: 'Abre el simulador desde el menú Conectar de CapForge Studio, con un proyecto abierto.',
      notFound: 'Proyecto no encontrado en este navegador.',
      noScreen: 'No se encontró la pantalla "%s".',
      unsupportedBlock: 'El bloque "%s" todavía no funciona en el simulador.',
      unsupportedComp: '%s (%s) no se simula. Usa CapForge Companion para probarlo.',
      unsupportedMethod: 'El método %s.%s todavía no funciona en el simulador.',
      runtimeError: 'Error al ejecutar los bloques: %s',
      loopLimit: 'Un bucle superó 100 mil repeticiones y se detuvo.',
      ok: 'OK', cancel: 'Cancelar', started: 'App iniciada en la pantalla %s.', none: 'Sin avisos.',
      vision: 'La visión artificial funciona en la app compilada (APK, AAB o IPA), no en el simulador.',
      chatImage: 'Crear imágenes con el ChatBot funciona en la app compilada (APK, AAB o IPA), no en el simulador.',
      imageEdit: 'Editar imágenes con ImageBot funciona en la app compilada (APK, AAB o IPA). En el simulador, solo CreateImage.'
    },
    en: {
      title: 'Web simulator', screen: 'Screen', restart: 'Restart', rotate: 'Rotate', warnings: 'Notes',
      help: 'The simulator shows your screens and runs the common blocks. Sensors, Bluetooth, the camera and extensions only work in the CapForge Companion.',
      noProject: 'Open the simulator from the Connect menu of CapForge Studio, with a project open.',
      notFound: 'Project not found in this browser.',
      noScreen: 'Screen "%s" was not found.',
      unsupportedBlock: 'The "%s" block does not run in the simulator yet.',
      unsupportedComp: '%s (%s) is not simulated. Use the CapForge Companion to test it.',
      unsupportedMethod: 'The %s.%s method does not run in the simulator yet.',
      runtimeError: 'Error while running the blocks: %s',
      loopLimit: 'A loop went past 100,000 repetitions and was stopped.',
      ok: 'OK', cancel: 'Cancel', started: 'App started on screen %s.', none: 'No notes.',
      vision: 'Computer Vision runs in the built app (APK, AAB or IPA), not in the simulator.',
      chatImage: 'Making pictures with ChatBot works in the built app (APK, AAB or IPA), not in the simulator.',
      imageEdit: 'Editing pictures with ImageBot works in the built app (APK, AAB or IPA). The simulator only runs CreateImage.'
    }
  }[LANG];
  function fmt(s) {
    var args = Array.prototype.slice.call(arguments, 1);
    return s.replace(/%s/g, function() { return String(args.shift()); });
  }

  // ---------------------------------------------------------------- page
  var $ = function(id) { return document.getElementById(id); };
  $('title').textContent = T.title;
  $('screenLbl').textContent = T.screen;
  $('restart').textContent = T.restart;
  $('rotate').textContent = T.rotate;
  $('logTitle').textContent = T.warnings;
  $('logHelp').textContent = T.help;
  document.title = T.title + ' · CapForge Studio';
  try {
    var theme = localStorage.getItem('capforge.sim.theme');
    if (theme) document.documentElement.setAttribute('data-theme', theme);
  } catch (e) {}

  var warned = {};
  function log(msg, warn) {
    var key = (warn ? 'w:' : 'i:') + msg;
    if (warn && warned[key]) return;
    warned[key] = true;
    var d = document.createElement('div');
    if (warn) d.className = 'warn';
    d.textContent = msg;
    $('log').appendChild(d);
  }

  var params = new URLSearchParams(location.search);
  var pid = params.get('project');
  var assetUrls = {};
  var project = null;
  var screens = {};   // name -> {scm, bky}
  var screenStack = [];
  var current = null; // running screen state

  // ---------------------------------------------------------------- values
  function isList(v) { return Array.isArray(v); }
  function toNum(v) {
    if (typeof v === 'number') return v;
    if (typeof v === 'boolean') return v ? 1 : 0;
    var s = String(v).trim();
    if (s === '') return NaN;
    var n = Number(s);
    return n;
  }
  function num(v) {
    var n = toNum(v);
    if (isNaN(n)) throw new SimError('"' + show(v) + '" ≠ número');
    return n;
  }
  function bool(v) {
    if (typeof v === 'boolean') return v;
    if (typeof v === 'string') return v.toLowerCase() === 'true';
    return !!v;
  }
  function show(v) {
    if (v === undefined || v === null) return '';
    if (typeof v === 'boolean') return v ? 'true' : 'false';
    if (typeof v === 'number') {
      if (Number.isInteger(v)) return String(v);
      return String(Math.round(v * 1e6) / 1e6);
    }
    if (isList(v)) return '(' + v.map(function(x) {
      return isList(x) ? show(x) : (typeof x === 'string' && /\s/.test(x) ? '"' + x + '"' : show(x));
    }).join(' ') + ')';
    if (v && v.__component) return v.name;
    if (isDict(v)) return '{' + Object.keys(v.map).map(function(k) {
      return JSON.stringify(k) + ':' + JSON.stringify(isDict(v.map[k]) || isList(v.map[k]) ? show(v.map[k]) : v.map[k]);
    }).join(',') + '}';
    return String(v);
  }
  function str(v) { return show(v); }
  function isDict(v) { return !!(v && v.__dict); }
  function newDict() { return {__dict: true, map: {}}; }
  function equal(a, b) {
    var na = toNum(a), nb = toNum(b);
    if (typeof a !== 'boolean' && typeof b !== 'boolean' && !isNaN(na) && !isNaN(nb) &&
        !isList(a) && !isList(b)) return na === nb;
    if (isList(a) && isList(b)) {
      if (a.length !== b.length) return false;
      for (var i = 0; i < a.length; i++) if (!equal(a[i], b[i])) return false;
      return true;
    }
    if (a && a.__component) return a === b;
    return show(a) === show(b);
  }
  function SimError(msg) { this.message = msg; }
  function StopLoop() {}
  function ReturnSignal(v) { this.value = v; }

  // Colors are ARGB integers, like on the phone.
  function parseColor(s) {
    if (s === undefined || s === null || s === '') return null;
    if (typeof s === 'number') return s;
    s = String(s);
    if (s.indexOf('&H') === 0) return parseInt(s.substring(2), 16) | 0;
    if (s.charAt(0) === '#') {
      var h = s.substring(1);
      if (h.length === 6) h = 'FF' + h;
      else if (h.length === 8) h = h.substring(6) + h.substring(0, 6);
      return parseInt(h, 16) | 0;
    }
    var n = toNum(s);
    return isNaN(n) ? null : (n | 0);
  }
  function css(c) {
    if (c === null || c === undefined) return '';
    c = c >>> 0;
    var a = (c >>> 24) & 255, r = (c >>> 16) & 255, g = (c >>> 8) & 255, b = c & 255;
    return 'rgba(' + r + ',' + g + ',' + b + ',' + (a / 255).toFixed(3) + ')';
  }
  function isNone(c) { return c === null || c === undefined || ((c >>> 24) === 0 && c !== -16777216 && (c >>> 0) === 0); }

  // ---------------------------------------------------------------- load
  function fail(msg) {
    $('screen').innerHTML = '';
    var d = document.createElement('div');
    d.className = 'empty';
    d.textContent = msg;
    $('screen').appendChild(d);
  }

  function assetUrl(name) {
    if (!name) return '';
    name = String(name);
    if (/^(https?:|data:|blob:)/.test(name)) return name;
    if (assetUrls[name]) return assetUrls[name];
    var bytes = window.AILocal.getBytes(pid, 'assets/' + name);
    if (!bytes) return '';
    var url = URL.createObjectURL(new Blob([bytes], {type: window.AILocal.mimeType ? window.AILocal.mimeType(name) : ''}));
    assetUrls[name] = url;
    return url;
  }

  function parseScm(text) {
    var start = text.indexOf('{');
    var end = text.lastIndexOf('}');
    return JSON.parse(text.substring(start, end + 1));
  }

  function load() {
    if (!pid) { fail(T.noProject); return; }
    window.AILocal.ready.then(function() {
      project = window.AILocal.getProject(pid) || window.AILocal.getProject(Number(pid));
      if (!project) { fail(T.notFound); return; }
      pid = project.id;
      $('projName').textContent = project.name;
      window.AILocal.listFiles(pid).forEach(function(path) {
        var m = /(?:^|\/)([^\/]+)\.(scm|bky)$/.exec(path);
        if (!m || path.indexOf('src/') !== 0) return;
        screens[m[1]] = screens[m[1]] || {};
        screens[m[1]][m[2]] = window.AILocal.getText(pid, path);
      });
      var names = Object.keys(screens).filter(function(n) { return screens[n].scm; });
      names.sort(function(a, b) { return a === 'Screen1' ? -1 : b === 'Screen1' ? 1 : a.localeCompare(b); });
      var sel = $('screenSel');
      names.forEach(function(n) {
        var o = document.createElement('option');
        o.value = o.textContent = n;
        sel.appendChild(o);
      });
      var first = params.get('screen');
      if (!first || !screens[first]) first = names[0];
      sel.value = first;
      sel.onchange = function() { screenStack = []; openScreen(sel.value, ''); };
      $('restart').onclick = function() { screenStack = []; openScreen(sel.value, ''); };
      openScreen(first, '');
      log(fmt(T.started, first));
    }).catch(function(e) { fail(String(e && e.message || e)); });
  }

  // ---------------------------------------------------------------- screen
  function openScreen(name, startValue) {
    var s = screens[name];
    if (!s || !s.scm) { log(fmt(T.noScreen, name), true); return; }
    if (current) stopScreen(current);
    $('screenSel').value = name;
    var form = parseScm(s.scm).Properties;
    var st = {
      name: name, startValue: startValue, comps: {}, events: {}, procs: {}, globals: {},
      timers: [], root: null, form: null
    };
    current = st;
    buildUi(st, form);
    if (s.bky) {
      try { loadBlocks(st, s.bky); } catch (e) { log(fmt(T.runtimeError, e.message || e), true); }
    }
    fire(st.form, 'Initialize', []);
    st.comps && Object.keys(st.comps).forEach(function(k) {
      var c = st.comps[k];
      if (c.type === 'Clock') c.syncTimer();
      if (c.type === 'Internet') watchInternet(c);
      if (c.type === 'DeviceInfo') watchDevice(st, c);
      if (c.type === 'AppTranslator') startTranslator(st, c);
    });
  }

  function watchInternet(c) {
    var last = internetGet('IsConnected') + '|' + internetGet('ConnectionType');
    var check = function() {
      var now = internetGet('IsConnected') + '|' + internetGet('ConnectionType');
      if (now === last || c.props.MonitorChanges === false || c.props.MonitorChanges === 'False') return;
      last = now;
      fire(c, 'ConnectionChanged', [internetGet('IsConnected'), internetGet('ConnectionType')]);
    };
    window.addEventListener('online', check);
    window.addEventListener('offline', check);
    var prev = c.stop;
    c.stop = function() {
      window.removeEventListener('online', check);
      window.removeEventListener('offline', check);
      if (prev) prev();
    };
  }
  function watchDevice(st, c) {
    if (c.props.ScreenBrightness !== undefined) applyBrightness(st, c.props.ScreenBrightness);
    if (!navigator.getBattery) return;
    navigator.getBattery().then(function(b) {
      c.battery = b;
      var send = function() {
        if (c.props.MonitorBattery === false || c.props.MonitorBattery === 'False') return;
        fire(c, 'BatteryChanged', [Math.round(b.level * 100), !!b.charging]);
      };
      b.addEventListener('levelchange', send);
      b.addEventListener('chargingchange', send);
      var prev = c.stop;
      c.stop = function() {
        b.removeEventListener('levelchange', send);
        b.removeEventListener('chargingchange', send);
        if (prev) prev();
      };
    }, function() {});
  }
  function applyBrightness(st, v) {
    var n = num(v);
    if (st.root) st.root.style.filter = n < 0 ? '' : 'brightness(' + Math.max(0.05, Math.min(1, n / 100)) + ')';
  }

  function stopScreen(st) {
    Object.keys(st.comps).forEach(function(k) {
      var c = st.comps[k];
      if (c.stop) c.stop();
    });
  }

  function lengthCss(v, horizontal) {
    if (v === undefined || v === null || v === '') return null;
    var n = Number(v);
    if (n === -1) return null; // automatic
    if (n === -2) return 'fill';
    if (n <= -1000) return (-n - 1000) + '%';
    if (n >= 0) return n + 'px';
    return null;
  }

  function applySize(c) {
    var el = c.el, p = c.props, parentDir = c.parent ? c.parent.dir : 'v';
    var w = lengthCss(p.Width), h = lengthCss(p.Height);
    if (!w && (c.type === 'ListView' || c.type === 'WebViewer')) w = 'fill';
    el.style.flex = '';
    el.style.alignSelf = '';
    if (w === 'fill') {
      if (parentDir === 'h') { el.style.flex = '1 1 0'; el.style.minWidth = '0'; }
      else el.style.alignSelf = 'stretch';
      el.style.width = '';
    } else {
      el.style.width = w ? 'calc(' + w + ' - 8px)' : '';
      if (w && w.indexOf('%') < 0) el.style.width = w;
    }
    if (h === 'fill') {
      if (parentDir === 'v') { el.style.flex = (el.style.flex ? el.style.flex : '1 1 0'); el.style.minHeight = '0'; }
      else el.style.alignSelf = 'stretch';
      el.style.height = '';
    } else {
      el.style.height = h || '';
    }
  }

  function applyDecoration(c) {
    var p = c.props, el = c.el;
    var r = Number(p.CornerRadius || 0), bw = Number(p.BorderWidth || 0), e = Number(p.Elevation || 0);
    if (r > 0) { el.style.borderRadius = r + 'px'; el.style.overflow = 'hidden'; }
    else if (c.decorated) { el.style.borderRadius = ''; }
    if (bw > 0) {
      var bc = parseColor(p.BorderColor);
      el.style.boxShadow = 'inset 0 0 0 ' + bw + 'px ' + css(bc === null ? 0xFF444444 | 0 : bc) +
        (e > 0 ? ', 0 ' + (e / 2) + 'px ' + (2 * e) + 'px rgba(0,0,0,.28)' : '');
    } else if (e > 0) {
      el.style.boxShadow = '0 ' + (e / 2) + 'px ' + (2 * e) + 'px rgba(0,0,0,.28)';
    } else if (c.decorated) {
      el.style.boxShadow = '';
    }
    c.decorated = r > 0 || bw > 0 || e > 0;
    // ZIndex: stacking order among components of the same arrangement.
    var z = parseInt(p.ZIndex, 10) || 0;
    if (z !== 0) {
      el.style.zIndex = String(z);
      if (!el.style.position) el.style.position = 'relative';
    } else if (el.style.zIndex) {
      el.style.zIndex = '';
    }
  }

  function applyFont(c, el) {
    var p = c.props;
    el = el || c.el;
    if (p.FontSize !== undefined) el.style.fontSize = (Number(p.FontSize) || 14) + 'px';
    el.style.fontWeight = bool(p.FontBold) ? '700' : '';
    el.style.fontStyle = bool(p.FontItalic) ? 'italic' : '';
    var tc = parseColor(p.TextColor);
    el.style.color = (tc !== null && (tc >>> 0) !== 0) ? css(tc) : '';
    var ta = p.TextAlignment;
    if (ta !== undefined) el.style.textAlign = ({'0': 'left', '1': 'center', '2': 'right'})[String(ta)] || '';
  }

  function applyBackground(c) {
    var bg = parseColor(c.props.BackgroundColor);
    if (bg !== null && (bg >>> 0) !== 0) c.el.style.backgroundColor = css(bg);
    else c.el.style.backgroundColor = '';
  }

  function applyArrangementAlign(c) {
    var p = c.props, el = c.inner || c.el;
    var ah = String(p.AlignHorizontal || '1'), av = String(p.AlignVertical || '1');
    var hmap = {'1': 'flex-start', '3': 'center', '2': 'flex-end'};
    var vmap = {'1': 'flex-start', '2': 'center', '3': 'flex-end'};
    if (c.dir === 'h') { el.style.justifyContent = hmap[ah] || ''; el.style.alignItems = vmap[av] || ''; }
    else { el.style.alignItems = hmap[ah] || ''; el.style.justifyContent = vmap[av] || ''; }
  }

  var VISIBLE = {
    Button: 1, Label: 1, TextBox: 1, PasswordTextBox: 1, EmailPicker: 1, CheckBox: 1, Switch: 1,
    Slider: 1, Image: 1, HorizontalArrangement: 1, VerticalArrangement: 1,
    HorizontalScrollArrangement: 1, VerticalScrollArrangement: 1, TableArrangement: 1,
    ListView: 1, ListPicker: 1, Spinner: 1, WebViewer: 1, Canvas: 1, MenuBar: 1, DropdownMenu: 1, ChatBot: 1,
    CardView: 1, PdfViewer: 1, YouTubePlayer: 1, DashboardChart: 1, LatexViewer: 1
  };
  var NONVISIBLE = {Notifier: 1, TinyDB: 1, Clock: 1, Sound: 1, Player: 1, TextToSpeech: 1, PhysicsWorld: 1,
    OptionsMenu: 1, PopupMenu: 1, BottomSheetMenu: 1, SideMenu: 1,
    TextRecognizer: 1, FaceDetector: 1, BarcodeDetector: 1, ImageLabeler: 1, DynamicComponents: 1,
    ImageBot: 1, Internet: 1, DeviceInfo: 1, Imgur: 1, AppTranslator: 1, FloatingWindow: 1, TileMap: 1,
    ParallaxLayer: 1, FirebaseDB: 1, Translator: 1, EnhancedDB: 1,
    Regression: 1, AnomalyDetection: 1, Arduino: 1, PlayGames: 1};
  var VISION = {TextRecognizer: 1, FaceDetector: 1, BarcodeDetector: 1, ImageLabeler: 1};
  var MENUS = {OptionsMenu: 1, PopupMenu: 1, BottomSheetMenu: 1, SideMenu: 1, MenuBar: 1, DropdownMenu: 1};

  function buildUi(st, form) {
    var screen = $('screen');
    screen.innerHTML = '';
    var status = document.createElement('div');
    status.className = 'statusbar';
    status.innerHTML = '<span>9:41</span><span>●●●</span>';
    screen.appendChild(status);
    var titleBar = document.createElement('div');
    titleBar.className = 'titlebar';
    screen.appendChild(titleBar);
    var content = document.createElement('div');
    content.className = 'content';
    screen.appendChild(content);

    var formComp = makeComponent(st, form, null);
    formComp.el = content;
    formComp.inner = content;
    formComp.dir = 'v';
    formComp.titleBar = titleBar;
    formComp.statusBar = status;
    st.form = formComp;
    st.root = screen;
    refreshForm(formComp);
    (form.$Components || []).forEach(function(child) { addChild(st, formComp, child); });
  }

  function refreshForm(f) {
    var p = f.props;
    var primary = parseColor(p.PrimaryColor);
    if (primary === null || (primary >>> 0) === 0) primary = 0xFF3B6CF6 | 0;
    f.titleBar.style.background = css(primary);
    f.statusBar.style.background = css(parseColor(p.PrimaryColorDark) || primary);
    f.statusBar.style.color = '#fff';
    f.titleBar.textContent = p.Title !== undefined ? p.Title : f.name;
    f.titleBar.style.display = (p.TitleVisible === 'False' || p.TitleVisible === false) ? 'none' : '';
    var bg = parseColor(p.BackgroundColor);
    f.el.style.backgroundColor = (bg !== null && (bg >>> 0) !== 0) ? css(bg) : '#ffffff';
    if (p.BackgroundImage) {
      f.el.style.backgroundImage = 'url("' + assetUrl(p.BackgroundImage) + '")';
      f.el.style.backgroundSize = 'cover';
    } else f.el.style.backgroundImage = '';
    applyArrangementAlign(f);
    if (p.Scrollable === 'True' || p.Scrollable === true) f.el.style.overflowY = 'auto';
    renderTitleMenus(f);
    applyOrientation(p.ScreenOrientation);
  }

  // Landscape screens turn the phone sideways. Screens that follow the sensor can be turned
  // with the Rotate button.
  var rotated = false;
  function applyOrientation(v) {
    var s = String(v === undefined || v === null ? '' : v).toLowerCase();
    var fixedLand = s.indexOf('landscape') >= 0;
    var fixedPort = s.indexOf('portrait') >= 0;
    var land = fixedLand || (!fixedPort && rotated);
    var phone = document.querySelector('.phone');
    if (!phone) return;
    var was = phone.classList.contains('landscape');
    phone.classList.toggle('landscape', land);
    $('rotate').style.display = fixedLand || fixedPort ? 'none' : '';
    if (was !== land && window.parent && window.parent !== window) {
      try { window.parent.postMessage({cfSim: 'orientation', landscape: land}, '*'); } catch (e) {}
    }
    if (was !== land && current && current.form) {
      setTimeout(function() { if (current && current.form) fire(current.form, 'ScreenOrientationChanged', []); }, 0);
    }
  }
  $('rotate').onclick = function() {
    rotated = !rotated;
    if (current && current.form) applyOrientation(current.form.props.ScreenOrientation);
  };

  // ---------------------------------------------------------------- menus
  function menuItems(c) {
    if (isList(c.menuItems)) return c.menuItems;
    var s = c.props.ItemsFromString;
    if (s === undefined) {
      s = c.type === 'MenuBar' ? 'Home,Search,Profile' : (c.type === 'DropdownMenu' ? 'Option 1,Option 2,Option 3' : '');
    }
    if (!s) return [];
    return String(s).split(',').map(function(x) { return x.trim(); }).filter(function(x) { return x; });
  }

  // The OptionsMenu items: the first ActionCount as buttons, the rest behind a menu button.
  function renderTitleMenus(f, st) {
    var bar = f.titleBar;
    st = st || current;
    if (!bar || !st || !st.comps) return;
    var old = bar.querySelector('.sim-menus');
    if (old) old.remove();
    var box = document.createElement('span');
    box.className = 'sim-menus';
    box.style.cssText = 'float:right;display:flex;gap:10px;align-items:center;font-weight:500;font-size:14px';
    Object.keys(st.comps).forEach(function(name) {
      var c = st.comps[name];
      if (!c || c.type !== 'OptionsMenu' || c.props.Visible === 'False') return;
      var items = menuItems(c), n = Math.max(0, num(c.props.ActionCount || 0));
      items.forEach(function(item, i) {
        if (i >= n) return;
        var b = document.createElement('span');
        b.textContent = str(item);
        b.style.cursor = 'pointer';
        b.onclick = function() { fire(c, 'ItemSelected', [i + 1, item]); };
        box.appendChild(b);
      });
      if (items.length > n) {
        var more = document.createElement('span');
        more.textContent = '\u22EE';
        more.style.cssText = 'cursor:pointer;font-size:20px;padding:0 4px';
        more.onclick = function() {
          openMenu(c, 'popup', items.slice(n).map(function(x, k) { return {index: n + k + 1, text: x}; }));
        };
        box.appendChild(more);
      }
    });
    if (box.childNodes.length) bar.appendChild(box);
  }

  // style: popup (a list in the middle), sheet (from the bottom), side (a drawer).
  function openMenu(c, style, entries) {
    var p = c.props;
    entries = entries || menuItems(c).map(function(x, i) { return {index: i + 1, text: x}; });
    var back = document.createElement('div');
    back.className = 'dialog-back';
    var box = document.createElement('div');
    box.className = 'dialog';
    box.style.overflow = 'auto';
    var bgc = parseColor(p.BackgroundColor), txc = parseColor(p.TextColor);
    if (style !== 'popup') {
      if (bgc !== null && (bgc >>> 0) !== 0) box.style.background = css(bgc);
      if (txc !== null && (txc >>> 0) !== 0) box.style.color = css(txc);
    }
    if (style === 'sheet') {
      back.style.alignItems = 'flex-end';
      box.style.cssText += ';width:100%;border-radius:18px 18px 0 0;max-height:70%';
    } else if (style === 'side') {
      back.style.justifyContent = bool(p.FromRight) ? 'flex-end' : 'flex-start';
      back.style.alignItems = 'stretch';
      var w = p.WidthPercent === undefined ? 75 : Math.max(20, Math.min(100, num(p.WidthPercent)));
      box.style.cssText += ';width:' + w + '%;border-radius:0;padding:0;max-height:none';
    } else {
      box.style.maxHeight = '80%';
    }
    var done = false;
    function close(chosen) {
      back.remove();
      c.closeMenu = null;
      if (style === 'side') { c.open = false; fire(c, 'Closed', []); }
      if (!chosen && !done) {
        if (style === 'sheet') fire(c, 'Canceled', []);
        else if (c.type === 'PopupMenu') fire(c, 'Dismissed', []);
      }
      done = true;
    }
    if (p.Title) {
      var h = document.createElement('h3');
      h.textContent = p.Title;
      if (style === 'side') {
        var hc = parseColor(p.HeaderColor), htc = parseColor(p.HeaderTextColor);
        h.style.cssText = 'margin:0;padding:32px 20px 20px;background:' + css(hc === null ? (0xFF3F51B5 | 0) : hc) +
            ';color:' + css(htc === null ? (0xFFFFFFFF | 0) : htc);
      }
      box.appendChild(h);
    }
    var ul = document.createElement('ul');
    ul.className = 'lv';
    entries.forEach(function(e) {
      var li = document.createElement('li');
      li.textContent = str(e.text);
      if (p.FontSize) li.style.fontSize = num(p.FontSize) + 'px';
      li.onclick = function() {
        close(true); done = true;
        if (c.type === 'DropdownMenu') { p.SelectionIndex = e.index; p.Selection = e.text; refresh(c); }
        fire(c, 'ItemSelected', [e.index, e.text]);
      };
      ul.appendChild(li);
    });
    box.appendChild(ul);
    if (style === 'sheet' && p.CancelText !== '') {
      var cancel = document.createElement('div');
      cancel.textContent = p.CancelText === undefined ? T.cancel : p.CancelText;
      cancel.style.cssText = 'padding:12px 4px;cursor:pointer;opacity:.8';
      cancel.onclick = function() { close(false); };
      box.appendChild(cancel);
    }
    back.appendChild(box);
    back.addEventListener('click', function(ev) { if (ev.target === back) close(false); });
    current.root.appendChild(back);
    c.closeMenu = close;
    if (style === 'side') { c.open = true; fire(c, 'Opened', []); }
  }

  // DynamicComponents: creates and removes components while the app runs.
  function dynamicMethod(st, c, method, a) {
    var dyn = c.dyn || (c.dyn = {});
    function byRef(v) { return v && v.__component ? v : st.comps[str(v)]; }
    function idOf(comp) { for (var k in dyn) if (dyn[k] === comp) return k; return comp ? comp.name : ''; }
    function fail(fn, msg) { fire(c, 'ErrorOccurred', [fn, msg]); return undefined; }
    function apply(comp, props) {
      if (!isDict(props)) return;
      Object.keys(props.map).forEach(function(k) { setProperty(st, comp, k, props.map[k]); });
    }
    function remove(id) {
      var comp = dyn[id];
      if (!comp) return false;
      if (comp.el && comp.el.parentNode) comp.el.parentNode.removeChild(comp.el);
      delete dyn[id]; delete st.comps[comp.name];
      fire(c, 'Removed', [id]);
      return true;
    }
    switch (method) {
      case 'Create': case 'Copy': {
        var parent = byRef(a[0]), type, id, props;
        if (method === 'Create') { type = str(a[1]).split('.').pop(); id = str(a[2]); props = a[3]; }
        else { var src = byRef(a[0]); parent = byRef(a[1]); type = src && src.type; id = str(a[2]); props = a[3]; }
        if (!parent) return fail(method, 'container');
        if (!id) id = type + '_' + (Object.keys(dyn).length + 1);
        if (dyn[id]) return fail(method, id);
        if (!VISIBLE[type]) return fail(method, type);
        var def = {$Type: type, $Name: '__dyn_' + id};
        if (method === 'Copy') Object.keys(src.props).forEach(function(k) { def[k] = src.props[k]; });
        var made = addChild(st, parent, def);
        dyn[id] = made;
        apply(made, props); refresh(made);
        fire(c, 'Created', [id, made, type]);
        return made;
      }
      case 'SetProperties': { var sp = byRef(a[0]); if (sp) { apply(sp, a[1]); refresh(sp); } return undefined; }
      case 'SetProperty': { var s1 = byRef(a[0]); if (s1) { setProperty(st, s1, str(a[1]), a[2]); refresh(s1); } return undefined; }
      case 'GetProperty': { var g1 = byRef(a[0]); return g1 ? getProperty(st, g1, str(a[1])) : ''; }
      case 'GetComponent': return dyn[str(a[0])] || st.comps[str(a[0])] || '';
      case 'GetId': return idOf(byRef(a[0]));
      case 'Exists': return !!dyn[str(a[0])];
      case 'TypeOf': { var tc = byRef(a[0]); return tc ? tc.type : ''; }
      case 'IdsIn': { var pc = byRef(a[0]); return Object.keys(dyn).filter(function(k) { return dyn[k].parent === pc; }); }
      case 'Remove': return remove(str(a[0])), undefined;
      case 'RemoveComponent': return remove(idOf(byRef(a[0]))), undefined;
      case 'RemoveAll': Object.keys(dyn).forEach(remove); return undefined;
      case 'Move': {
        var mc = byRef(a[0]), mp = byRef(a[1]);
        if (mc && mp && mc.el) { (mp.inner || mp.el).appendChild(mc.el); mc.parent = mp; }
        return undefined;
      }
      case 'PropertiesOf': { var pd = newDict(); pd.map.Width = 'auto'; pd.map.Height = 'auto'; return pd; }
      case 'CallMethod': return fail(method, str(a[1]));
    }
    return null;
  }

  function menuMethod(st, c, method, a) {
    if (!MENUS[c.type]) return null;
    var list;
    switch (method) {
      case 'AddItem':
        list = menuItems(c).slice(); if (str(a[0]).trim()) list.push(str(a[0]).trim());
        c.menuItems = list; break;
      case 'RemoveItem':
        list = menuItems(c).slice(); var i = list.indexOf(str(a[0])); if (i >= 0) list.splice(i, 1);
        c.menuItems = list; break;
      case 'Clear': c.menuItems = []; break;
      case 'Show':
        if (c.type === 'PopupMenu') openMenu(c, 'popup');
        else if (c.type === 'BottomSheetMenu') { if (c.closeMenu) c.closeMenu(false); openMenu(c, 'sheet'); }
        break;
      case 'Hide': if (c.closeMenu) c.closeMenu(false); break;
      case 'Open':
        if (c.type === 'DropdownMenu') openMenu(c, 'popup');
        else if (!c.open) openMenu(c, 'side');
        break;
      case 'Close': if (c.open && c.closeMenu) c.closeMenu(false); break;
      case 'Toggle': if (c.open) { if (c.closeMenu) c.closeMenu(false); } else openMenu(c, 'side'); break;
      default: return null;
    }
    if (c.type === 'OptionsMenu' && st.form) renderTitleMenus(st.form, st);
    if (c.el && (c.type === 'MenuBar' || c.type === 'DropdownMenu')) {
      if (method === 'Clear' && c.type === 'DropdownMenu') { c.props.Selection = ''; c.props.SelectionIndex = 0; }
      refresh(c);
    }
    return undefined;
  }

  function makeComponent(st, def, parent) {
    var props = {};
    Object.keys(def).forEach(function(k) { if (k.charAt(0) !== '$') props[k] = def[k]; });
    var c = {__component: true, name: def.$Name, type: def.$Type, props: props, parent: parent};
    st.comps[c.name] = c;
    return c;
  }

  function addChild(st, parent, def) {
    var c = makeComponent(st, def, parent);
    var type = c.type;
    if (NONVISIBLE[type]) {
      setupNonVisible(st, c);
      if (type === 'Arduino' && c.el) (parent.inner || parent.el).appendChild(c.el);
      return c;
    }
    if (SPRITES[type] && parent.type === 'Canvas') { setupSprite(st, c, parent); return c; }
    if (!VISIBLE[type]) {
      var u = document.createElement('div');
      u.className = 'unsupported c';
      u.textContent = c.name + ' · ' + type;
      c.el = u;
      (parent.inner || parent.el).appendChild(u);
      if (def.$Components) log(fmt(T.unsupportedComp, c.name, type), true);
      else log(fmt(T.unsupportedComp, c.name, type), true);
      return c;
    }
    buildVisible(st, c);
    (parent.inner || parent.el).appendChild(c.el);
    (def.$Components || []).forEach(function(child) { addChild(st, c, child); });
    refresh(c);
    return c;
  }

  function buildVisible(st, c) {
    var t = c.type, el;
    if (t === 'Canvas') { buildCanvas(st, c); return; }
    switch (t) {
      case 'Button':
      case 'ListPicker':
        el = document.createElement('button');
        el.className = 'btn c';
        el.addEventListener('click', function() {
          if (t === 'ListPicker') { fire(c, 'BeforePicking', []); openPicker(c); }
          else fire(c, 'Click', []);
        });
        el.addEventListener('contextmenu', function(e) { e.preventDefault(); fire(c, 'LongClick', []); });
        el.addEventListener('pointerdown', function() { fire(c, 'TouchDown', []); });
        el.addEventListener('pointerup', function() { fire(c, 'TouchUp', []); });
        break;
      case 'Label':
        el = document.createElement('div');
        el.className = 'lbl c';
        break;
      case 'TextBox':
      case 'PasswordTextBox':
      case 'EmailPicker':
        el = document.createElement(t === 'TextBox' && bool(c.props.MultiLine) ? 'textarea' : 'input');
        if (el.tagName === 'INPUT') el.type = t === 'PasswordTextBox' ? 'password' : (t === 'EmailPicker' ? 'email' : 'text');
        el.className = 'tb c';
        el.addEventListener('focus', function() { fire(c, 'GotFocus', []); });
        el.addEventListener('blur', function() { fire(c, 'LostFocus', []); });
        el.addEventListener('input', function() { c.props.Text = el.value; fire(c, 'TextChanged', []); });
        break;
      case 'CheckBox':
        el = document.createElement('label');
        el.className = 'chk c';
        c.box = document.createElement('input');
        c.box.type = 'checkbox';
        c.text = document.createElement('span');
        el.appendChild(c.box);
        el.appendChild(c.text);
        c.box.addEventListener('change', function() { c.props.Checked = c.box.checked ? 'True' : 'False'; fire(c, 'Changed', []); });
        break;
      case 'Switch':
        el = document.createElement('div');
        el.className = 'sw c';
        c.text = document.createElement('span');
        var track = document.createElement('span');
        track.className = 'track';
        el.appendChild(c.text);
        el.appendChild(track);
        el.addEventListener('click', function() {
          if (!bool(c.props.Enabled === undefined ? true : c.props.Enabled)) return;
          c.props.On = bool(c.props.On) ? 'False' : 'True';
          refresh(c);
          fire(c, 'Changed', []);
        });
        break;
      case 'Slider':
        el = document.createElement('input');
        el.type = 'range';
        el.step = 'any';
        el.className = 'sld c';
        el.addEventListener('input', function() {
          c.props.ThumbPosition = Number(el.value);
          fire(c, 'PositionChanged', [Number(el.value)]);
        });
        break;
      case 'Image':
        el = document.createElement('img');
        el.className = 'img c';
        el.alt = '';
        el.addEventListener('click', function() { fire(c, 'Click', []); });
        break;
      case 'HorizontalArrangement':
      case 'HorizontalScrollArrangement':
      case 'VerticalArrangement':
      case 'VerticalScrollArrangement':
      case 'TableArrangement':
      case 'CardView':
        el = document.createElement('div');
        c.dir = t.indexOf('Horizontal') === 0 ? 'h' : 'v';
        if (t === 'CardView') {
          ['BackgroundColor', '&HFFFFFFFF', 'CornerRadius', 16, 'Elevation', 4].forEach(function(v, i, l) {
            if (i % 2 === 0 && c.props[v] === undefined) c.props[v] = l[i + 1];
          });
        }
        el.className = 'arr c ' + c.dir + (t.indexOf('Scroll') > 0 ? ' scroll' : '');
        if (t === 'TableArrangement') { el.style.flexWrap = 'wrap'; c.dir = 'h'; el.className = 'arr c h'; }
        c.inner = el;
        break;
      case 'ListView':
        el = document.createElement('div');
        el.className = 'c';
        el.style.display = 'flex';
        el.style.flexDirection = 'column';
        c.filter = document.createElement('input');
        c.filter.className = 'tb filter';
        c.filter.addEventListener('input', function() { refresh(c); });
        c.list = document.createElement('ul');
        c.list.className = 'lv';
        el.appendChild(c.filter);
        el.appendChild(c.list);
        break;
      case 'Spinner':
        el = document.createElement('select');
        el.className = 'tb c';
        el.addEventListener('change', function() {
          c.props.Selection = el.value;
          fire(c, 'AfterSelecting', [el.value]);
        });
        break;
      case 'MenuBar':
        el = document.createElement('div');
        el.className = 'c';
        el.style.cssText = 'display:flex;align-items:center;overflow-x:auto;width:100%;box-sizing:border-box';
        break;
      case 'ChatBot':
        el = document.createElement('div');
        el.className = 'c';
        el.style.cssText = 'display:flex;flex-direction:column;width:100%;min-height:220px;flex:1;box-sizing:border-box';
        c.log = document.createElement('div');
        c.log.style.cssText = 'flex:1;overflow-y:auto;padding:8px;display:flex;flex-direction:column;gap:6px';
        c.row = document.createElement('div');
        c.row.style.cssText = 'display:flex;gap:6px;padding:6px 8px;border-top:1px solid rgba(100,116,139,.25)';
        c.input = document.createElement('input');
        c.input.className = 'tb';
        c.input.style.cssText = 'flex:1;border-radius:20px;padding:8px 12px';
        c.sendBtn = document.createElement('button');
        c.sendBtn.className = 'btn';
        c.sendBtn.style.borderRadius = '20px';
        c.sendBtn.addEventListener('click', function() { chatSend(c); });
        c.input.addEventListener('keydown', function(e) { if (e.key === 'Enter') chatSend(c); });
        c.attach = document.createElement('button');
        c.attach.className = 'btn';
        c.attach.textContent = '+';
        c.attach.title = 'Image';
        c.attach.style.cssText = 'border-radius:20px;min-width:38px;font-size:20px;padding:0 10px';
        c.file = document.createElement('input');
        c.file.type = 'file';
        c.file.accept = 'image/*';
        c.file.style.display = 'none';
        c.attach.addEventListener('click', function() { c.file.click(); });
        c.file.addEventListener('change', function() {
          var f = c.file.files && c.file.files[0];
          c.file.value = '';
          if (!f) return;
          var rd = new FileReader();
          rd.onload = function() { chatSetPicked(c, rd.result); fire(c, 'ImagePicked', []); };
          rd.readAsDataURL(f);
        });
        c.preview = document.createElement('div');
        c.preview.style.cssText = 'display:none;padding:6px 8px 0;align-items:center;gap:8px';
        c.row.appendChild(c.attach);
        c.row.appendChild(c.file);
        c.row.appendChild(c.input);
        c.row.appendChild(c.sendBtn);
        el.appendChild(c.log);
        el.appendChild(c.preview);
        el.appendChild(c.row);
        c.turns = [];
        c.props.Busy = false;
        c.props.Conversation = [];
        break;
      case 'DropdownMenu':
        el = document.createElement('button');
        el.className = 'btn c';
        el.addEventListener('click', function() {
          if (c.props.Enabled === undefined || bool(c.props.Enabled)) openMenu(c, 'popup');
        });
        break;
      case 'PdfViewer':
        el = document.createElement('div');
        el.className = 'web c';
        el.style.background = '#e5e7eb';
        el.style.position = 'relative';
        el.style.overflow = 'hidden';
        el.style.perspective = '1600px';
        c.frame = document.createElement('iframe');
        c.frame.style.cssText = 'border:0;width:100%;height:100%;display:block';
        el.appendChild(c.frame);
        c.book = document.createElement('div');
        c.book.style.cssText = 'position:absolute;inset:0;display:none;touch-action:pan-y;user-select:none';
        c.under = document.createElement('img');
        c.over = document.createElement('img');
        c.shade = document.createElement('div');
        c.shade.style.cssText = 'position:absolute;inset:0;background:#000;opacity:0;pointer-events:none';
        [c.under, c.over].forEach(function(im) {
          im.draggable = false;
          im.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;object-fit:contain;'
              + 'transform-origin:left center;backface-visibility:hidden';
        });
        c.book.appendChild(c.under);
        c.book.appendChild(c.shade);
        c.book.appendChild(c.over);
        el.appendChild(c.book);
        pdfGestures(c);
        c.props.CurrentPage = 0;
        c.props.PageCount = 0;
        break;
      case 'LatexViewer':
        el = document.createElement('iframe');
        el.className = 'web c';
        el.style.border = '0';
        el.style.background = 'transparent';
        break;
      case 'DashboardChart':
        el = document.createElement('iframe');
        el.className = 'web c';
        el.style.background = 'transparent';
        el.style.border = '0';
        c.dash = {labels: [], names: [], values: [], colors: [], kpi: null};
        el.addEventListener('load', function() { c.dashLoaded = true; renderDashboard(c); });
        el.src = 'static/dashboard/dashboard.html';
        dashWatch();
        break;
      case 'YouTubePlayer':
        el = document.createElement('iframe');
        el.className = 'web c';
        el.style.background = '#000';
        el.setAttribute('allow', 'autoplay; encrypted-media; picture-in-picture; fullscreen');
        el.setAttribute('allowfullscreen', '');
        c.props.State = 'unstarted';
        el.addEventListener('load', function() {
          if (c.ytLoaded === el.src) return;
          c.ytLoaded = el.src;
          setTimeout(function() { fire(c, 'Ready', []); }, 300);
        });
        break;
      case 'WebViewer':
        el = document.createElement('iframe');
        el.className = 'web c';
        el.setAttribute('sandbox', 'allow-scripts allow-forms allow-popups');
        el.setAttribute('referrerpolicy', 'no-referrer');
        break;
    }
    c.el = el;
  }

  // CardView, PdfViewer and YouTubePlayer.
  function applyCard(c) {
    var p = c.props;
    c.el.style.padding = (p.Padding === undefined ? 12 : num(p.Padding)) + 'px';
    c.el.style.boxSizing = 'border-box';
    c.el.style.margin = '4px';
  }

  // PdfViewer: Scroll uses the browser's own PDF view; Book and Slide draw each page with
  // pdf.js (static/pdfjs) and turn it like paper or slide it, as the phone does.
  function pdfStyle(c) {
    var s = String(c.props.PageStyle || 'Scroll');
    return s === 'Book' || s === 'Slide' ? s : 'Scroll';
  }
  function pdfSource(c) {
    var u = String(c.props.Url || '').trim();
    if (u) return u;
    return c.props.Source ? assetUrl(c.props.Source) : '';
  }
  var pdfjsLib = null;
  function loadPdfjs() {
    if (!pdfjsLib) {
      var base = new URL('static/pdfjs/', location.href).href;
      pdfjsLib = import(base + 'pdf.min.mjs').then(function(m) {
        m.GlobalWorkerOptions.workerSrc = base + 'pdf.worker.min.mjs';
        return m;
      });
    }
    return pdfjsLib;
  }
  function pdfSheet(c, n) {
    c.sheets = c.sheets || {};
    if (c.sheets[n]) return c.sheets[n];
    c.sheets[n] = c.pdfDoc.getPage(n).then(function(page) {
      var w = Math.max(200, c.el.clientWidth || 300) * (window.devicePixelRatio || 1);
      var vp0 = page.getViewport({scale: 1});
      var vp = page.getViewport({scale: w / vp0.width});
      var cv = document.createElement('canvas');
      cv.width = Math.round(vp.width); cv.height = Math.round(vp.height);
      return page.render({canvasContext: cv.getContext('2d'), viewport: vp, canvas: cv}).promise.then(function() {
        if (pdfStyle(c) === 'Book') {
          var g = cv.getContext('2d');
          var fw = cv.width * 0.06, gr = g.createLinearGradient(0, 0, fw, 0);
          gr.addColorStop(0, 'rgba(0,0,0,.33)'); gr.addColorStop(1, 'rgba(0,0,0,0)');
          g.fillStyle = gr; g.fillRect(0, 0, fw, cv.height);
        }
        return cv.toDataURL('image/jpeg', 0.9);
      });
    });
    return c.sheets[n];
  }
  function pdfShow(c) {
    var n = num(c.props.CurrentPage);
    c.over.style.transition = 'none';
    c.over.style.transform = '';
    c.under.style.transform = '';
    c.shade.style.opacity = 0;
    c.under.removeAttribute('src');
    if (!c.pdfDoc || n < 1) { c.over.removeAttribute('src'); return; }
    pdfSheet(c, n).then(function(url) { if (num(c.props.CurrentPage) === n && !c.turning) c.over.src = url; });
  }
  function pdfTurn(c, dir) {
    var p = c.props, n = num(p.CurrentPage), target = n + dir;
    if (!c.pdfDoc || c.turning || target < 1 || target > num(p.PageCount)) return;
    c.turning = true;
    var book = pdfStyle(c) === 'Book';
    Promise.all([pdfSheet(c, n), pdfSheet(c, target)]).then(function(urls) {
      var ease = 'transform .5s cubic-bezier(.2,.7,.3,1), opacity .5s';
      c.over.style.transition = 'none';
      c.under.style.transition = 'none';
      if (book) {
        // Forward: the page on top folds away to the left. Back: the earlier page folds in.
        c.over.src = dir > 0 ? urls[0] : urls[1];
        c.under.src = dir > 0 ? urls[1] : urls[0];
        c.over.style.transform = dir > 0 ? 'rotateY(0deg)' : 'rotateY(-90deg)';
        c.shade.style.transition = 'none';
        c.shade.style.opacity = dir > 0 ? 0.25 : 0;
      } else {
        c.over.src = urls[0];
        c.under.src = urls[1];
        c.over.style.transform = 'translateX(0)';
        c.under.style.transform = 'translateX(' + (dir * 100) + '%)';
      }
      void c.over.offsetWidth;
      c.over.style.transition = ease;
      c.under.style.transition = ease;
      c.shade.style.transition = 'opacity .5s';
      if (book) {
        c.over.style.transform = dir > 0 ? 'rotateY(-90deg)' : 'rotateY(0deg)';
        c.shade.style.opacity = dir > 0 ? 0 : 0.25;
      } else {
        c.over.style.transform = 'translateX(' + (-dir * 100) + '%)';
        c.under.style.transform = 'translateX(0)';
      }
      setTimeout(function() {
        c.turning = false;
        p.CurrentPage = target;
        pdfShow(c);
        fire(c, 'PageChanged', [target]);
      }, 520);
    }, function() { c.turning = false; });
  }
  function pdfGestures(c) {
    var x0 = null;
    c.book.addEventListener('pointerdown', function(e) { x0 = e.clientX; });
    c.book.addEventListener('pointerup', function(e) {
      if (x0 === null) return;
      var dx = e.clientX - x0, r = c.book.getBoundingClientRect();
      x0 = null;
      if (Math.abs(dx) > 30) pdfTurn(c, dx < 0 ? 1 : -1);
      else if (e.clientX > r.left + r.width * 0.7) pdfTurn(c, 1);
      else if (e.clientX < r.left + r.width * 0.3) pdfTurn(c, -1);
    });
  }
  function renderPdf(c) {
    var src = pdfSource(c), style = pdfStyle(c);
    var bg = parseColor(c.props.BackgroundColor);
    c.el.style.background = bg === null ? '#e5e7eb' : css(bg);
    c.frame.style.display = style === 'Scroll' ? 'block' : 'none';
    c.book.style.display = style === 'Scroll' ? 'none' : 'block';
    if (c.pdfSrc === src && c.pdfStyleShown === style) return;
    var sameDoc = c.pdfSrc === src;
    c.pdfSrc = src;
    c.pdfStyleShown = style;
    c.sheets = {};
    if (style === 'Scroll') {
      c.frame.src = src ? src + (num(c.props.CurrentPage) > 1 ? '#page=' + num(c.props.CurrentPage) : '') : 'about:blank';
    }
    if (sameDoc) { pdfShow(c); return; }
    c.pdfDoc = null;
    c.props.CurrentPage = src ? 1 : 0;
    c.props.PageCount = 0;
    pdfShow(c);
    if (!src) return;
    fetch(src).then(function(r) { return r.arrayBuffer(); }).then(function(buf) {
      var head = new TextDecoder('latin1').decode(new Uint8Array(buf.slice(0, 1024)));
      if (head.indexOf('%PDF-') < 0) throw new Error('the file is not a PDF.');
      return loadPdfjs().then(function(lib) {
        return lib.getDocument({data: new Uint8Array(buf)}).promise;
      }).then(function(doc) {
        c.pdfDoc = doc;
        c.props.PageCount = doc.numPages;
      }, function() {
        // Without pdf.js, count the pages in the file itself.
        var text = new TextDecoder('latin1').decode(new Uint8Array(buf));
        var m = text.match(/\/Type\s*\/Page[^s]/g);
        c.props.PageCount = m ? m.length : 1;
      });
    }).then(function() {
      pdfShow(c);
      fire(c, 'DocumentLoaded', [c.props.PageCount]);
    }).catch(function(e) { fire(c, 'ErrorOccurred', ['Could not open the PDF: ' + e.message]); });
  }

  // LatexViewer: KaTeX from the site draws the math, as the app's own copy does.
  function renderLatex(c) {
    var p = c.props;
    var esc = function(t) { return String(t).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'); };
    var body = latexBody(p.Latex, esc);
    var tc = parseColor(p.TextColor), bc = parseColor(p.BackgroundColor);
    var page = c.latexHtml || ('<!DOCTYPE html><html><head><meta charset="UTF-8">'
        + '<script src="' + new URL('static/js/capforge-katex.js', location.href).href + '"><\/script>'
        + '<style>html,body{margin:0;background:' + (bc === null ? '#fff' : css(bc)) + '}'
        + 'body{font-family:sans-serif;font-size:' + (p.FontSize ? num(p.FontSize) : 16) + 'px;line-height:1.6;'
        + 'color:' + (tc === null ? '#000' : css(tc)) + ';padding:8px 12px;text-align:'
        + String(p.TextAlignment || 'Left').toLowerCase() + ';overflow-y:' + (p.Scrollable === undefined || bool(p.Scrollable) ? 'auto' : 'hidden')
        + (p.CopyEnabled === undefined || bool(p.CopyEnabled) ? '' : ';user-select:none') + '}'
        + 'p{margin:6px 0}.katex-display{overflow-x:auto;overflow-y:hidden}</style></head><body>' + body
        + '</body></html>');
    var script = '<script>(function(){var bad=0;function go(){if(!window.renderMathInElement){setTimeout(go,50);return;}'
        + 'renderMathInElement(document.body,{throwOnError:false,delimiters:[{left:"$$",right:"$$",display:true},'
        + '{left:"\\\\[",right:"\\\\]",display:true},{left:"$",right:"$",display:false},'
        + '{left:"\\\\(",right:"\\\\)",display:false}],errorCallback:function(m){bad++;parent.postMessage({cfLatex:"error",message:String(m)},"*");}});'
        + 'parent.postMessage({cfLatex:"done",errors:bad},"*");}go();})();<\/script>';
    // Not String.replace: its "$$" means "$" there, which broke the $$ delimiters.
    var at = page.lastIndexOf('</body>');
    page = at >= 0 ? page.slice(0, at) + script + page.slice(at) : page + script;
    if (c.latexShown === page) return;
    c.latexShown = page;
    if (!p.Height) c.el.style.height = '160px';
    c.el.srcdoc = page;
    if (!latexWatching) {
      latexWatching = true;
      window.addEventListener('message', function(e) {
        var o = e.data;
        if (!o || !o.cfLatex) return;
        var frames = document.querySelectorAll('iframe');
        for (var i = 0; i < frames.length; i++) {
          if (frames[i].contentWindow === e.source && frames[i].latexComp) {
            if (o.cfLatex === 'done') fire(frames[i].latexComp, 'Rendered', [o.errors]);
            else fire(frames[i].latexComp, 'OnError', [o.message]);
          }
        }
      });
    }
    c.el.latexComp = c;
  }
  var latexWatching = false;

  /* A text block in the app reads \n, \t and \r as a line break, a tab and a return, and
     any other backslash as itself, so the simulator does the same. */
  function textEscapes(t) {
    if (t.indexOf('\\') < 0) return t;
    var out = '';
    for (var i = 0; i < t.length; i++) {
      var c = t.charAt(i), d = t.charAt(i + 1);
      if (c === '\\' && (d === 'n' || d === 't' || d === 'r')) {
        out += d === 'n' ? '\n' : d === 't' ? '\t' : '\r';
        i++;
      } else {
        out += c;
      }
    }
    return out;
  }

  /* Puts back the backslashes a text block took from LaTeX, as the app does: \times and \rho
     arrive as a tab or a return before a letter, \nabla as a line break before "abla". */
  var N_COMMANDS = ('nabla natural ne nearrow neg negmedspace negthickspace negthinspace neq newline '
      + 'nexists ngeq ngeqq ngeqslant ngtr ni nleftarrow nLeftarrow nleftrightarrow nLeftrightarrow '
      + 'nleq nleqq nleqslant nless nmid nobreakspace nolimits nonumber normalsize not notag notin '
      + 'notni nparallel nprec npreceq nrightarrow nRightarrow nshortmid nshortparallel nsim '
      + 'nsubseteq nsubseteqq nsucc nsucceq nsupseteq nsupseteqq ntriangleleft ntrianglelefteq '
      + 'ntriangleright ntrianglerighteq nu nvdash nvDash nVdash nVDash nwarrow').split(' ');
  function restoreEscapes(s) {
    s = String(s == null ? '' : s);
    return s.replace(/[\t\r](?=[A-Za-z])/g, function(c) { return c === '\t' ? '\\t' : '\\r'; })
        .replace(/\n([A-Za-z]+)/g, function(m, w) {
          return N_COMMANDS.indexOf('n' + w) >= 0 ? '\\n' + w : m;
        });
  }

  /* Same rules as the app: a $$...$$ block may run over several lines, and LaTeX with no
     $, \( or \[ around it (a formula pasted alone) is shown as one math block. */
  function latexBody(text, esc) {
    var all = restoreEscapes(text).trim();
    if (!all) return '';
    var bare = all.indexOf('$') < 0 && all.indexOf('\\(') < 0 && !/(^|[^\\])\\\[/.test(all)
        && /[\\^_]/.test(all);
    if (bare) return '<div>$$' + esc(all) + '$$</div>';
    var out = '', open = '';
    all.split(/\r?\n/).forEach(function(line) {
      var t = line.trim();
      if (open) open += '\n' + t;
      else if (!t) return;
      else open = t;
      if ((open.split('$$').length - 1) % 2 === 0) { out += '<p>' + esc(open) + '</p>'; open = ''; }
    });
    if (open) out += '<p>' + esc(open) + '</p>';
    return out;
  }
  function latexMethod(c, method, a) {
    var p = c.props;
    if (method === 'ShowHtml') { c.latexHtml = str(a[0]); renderLatex(c); return undefined; }
    if (method === 'SetLoggingEnabled' || method === 'ClearContainer') return undefined;
    var esc = function(t) { return String(t).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;'); };
    var disp = function(e) {
      e = String(e).trim();
      ['$$$', '$$', '$'].some(function(d) {
        if (e.length >= 2 * d.length && e.slice(0, d.length) === d && e.slice(-d.length) === d) { e = e.slice(d.length, -d.length).trim(); return true; }
        return false;
      });
      return e ? '$$' + esc(restoreEscapes(e)) + '$$' : '';
    };
    var head = function(size) {
      return '<!DOCTYPE html><html><head><meta charset="UTF-8"><script src="'
          + new URL('static/js/capforge-katex.js', location.href).href + '"><\/script><style>body{font-family:sans-serif;'
          + 'font-size:' + (num(size) > 0 ? num(size) : 16) + 'px;line-height:1.6;padding:8px 12px}'
          + '.resume{background:rgba(127,127,127,.12);padding:12px;border-radius:8px}</style></head><body>';
    };
    var end = '<script>renderMathInElement(document.body,{throwOnError:false});<\/script></body></html>';
    if (method === 'GenerateHtmlFromLatex') {
      fire(c, 'Progress', [0]);
      var b = head(a[1]);
      if (latexBody(str(a[0]), esc).indexOf('<div>$$') === 0) b += latexBody(str(a[0]), esc);
      else restoreEscapes(str(a[0])).split(/\r?\n/).forEach(function(l) {
        l = l.trim();
        if (l) b += l.charAt(0) === '$' ? '<div>' + disp(l) + '</div>' : '<p>' + esc(l) + '</p>';
      });
      fire(c, 'Progress', [100]);
      fire(c, 'HtmlGenerated', [b + end]);
      return undefined;
    }
    if (method === 'GenerateLatexHtml') {
      fire(c, 'Progress', [0]);
      var j;
      try { j = JSON.parse(str(a[0])); } catch (e) { fire(c, 'Progress', [100]); fire(c, 'OnError', ['Error generating HTML: ' + e.message]); return undefined; }
      var h = head(a[1]);
      if (j.parameters) { h += '<h3>Parameters</h3>'; Object.keys(j.parameters).forEach(function(k) { h += '<div>' + disp(k + ' = ' + j.parameters[k]) + '</div>'; }); }
      if (j.question !== undefined) h += '<h3>Question</h3><div>' + esc(j.question) + '</div>';
      if (j.resume !== undefined) h += '<div class="resume">' + esc(j.resume) + '</div>';
      if (j.solution) {
        h += '<h3>Solution</h3>';
        Object.keys(j.solution).forEach(function(k) {
          var st = j.solution[k];
          h += '<h4>' + esc(k.replace(/_/g, ' ')) + '</h4>';
          if (st && typeof st === 'object') {
            if (st.description !== undefined) h += '<div>' + esc(st.description) + '</div>';
            ['equation', 'substitution', 'calculation'].forEach(function(x) { if (st[x] !== undefined) h += '<div>' + disp(st[x]) + '</div>'; });
          } else h += '<div>' + esc(st) + '</div>';
        });
      }
      fire(c, 'Progress', [100]);
      fire(c, 'HtmlGenerated', [h + end]);
      return undefined;
    }
    if (method === 'RenderHtmlContent') {
      var w = a[1];
      if (w && w.el) { w.el.removeAttribute('src'); w.el.srcdoc = str(a[0]); }
      return undefined;
    }
    if (method === 'RenderHtmlInContainer') {
      var box = a[1];
      if (box && (box.inner || box.el)) {
        var target = box.inner || box.el;
        target.innerHTML = '';
        var fr = document.createElement('iframe');
        fr.style.cssText = 'border:0;width:100%;height:100%;min-height:200px';
        fr.srcdoc = str(a[0]);
        target.appendChild(fr);
      }
      return undefined;
    }
    return null;
  }

  function pdfMethod(c, method, a) {
    var p = c.props;
    if (method === 'GoToPage' || method === 'NextPage' || method === 'PreviousPage') {
      if (!p.PageCount) return undefined;
      var page = method === 'GoToPage' ? num(a[0]) : num(p.CurrentPage) + (method === 'NextPage' ? 1 : -1);
      page = Math.max(1, Math.min(p.PageCount, Math.round(page)));
      if (pdfStyle(c) !== 'Scroll') {
        if (Math.abs(page - num(p.CurrentPage)) === 1) { pdfTurn(c, page - num(p.CurrentPage)); return undefined; }
        if (page !== p.CurrentPage) { p.CurrentPage = page; pdfShow(c); fire(c, 'PageChanged', [page]); }
        return undefined;
      }
      if (c.pdfSrc) c.frame.src = c.pdfSrc + '#page=' + page;
      if (page !== p.CurrentPage) { p.CurrentPage = page; fire(c, 'PageChanged', [page]); }
      return undefined;
    }
    return null;
  }

  // DashboardChart: the same page the apps use, drawn in an iframe.
  var dashWatching = false;
  function dashWatch() {
    if (dashWatching) return;
    dashWatching = true;
    window.addEventListener('message', function(e) {
      var o = e.data && e.data.capforgeDash;
      if (!o || o.event !== 'click') return;
      var frames = document.querySelectorAll('iframe');
      for (var i = 0; i < frames.length; i++) {
        if (frames[i].contentWindow === e.source && frames[i].dashComp) {
          fire(frames[i].dashComp, 'ItemClick', [o.series, o.label, o.value, o.index]);
        }
      }
    });
  }
  function dashNum(v) { var n = parseFloat(String(v).replace(',', '.')); return isNaN(n) ? 0 : n; }
  function dashList(v) { return Array.isArray(v) ? v : (v === undefined || v === null || v === '' ? [] : [v]); }
  function dashSpec(c) {
    var p = c.props, d = c.dash, o = {
      type: p.ChartType || 'Column', title: str(p.Title || ''), subtitle: str(p.Subtitle || ''),
      theme: String(p.Theme || 'Light').toLowerCase(), palette: String(p.Palette || 'Modern').toLowerCase(),
      legend: p.ShowLegend === undefined || bool(p.ShowLegend),
      animate: p.Animated === undefined || bool(p.Animated),
      prefix: str(p.Prefix || ''), suffix: str(p.Suffix || ''),
      centerLabel: p.CenterLabel === undefined ? 'Total' : str(p.CenterLabel),
      labels: d.labels.slice(), series: d.names.map(function(n, i) { return {name: n, values: d.values[i].slice()}; })
    };
    var dec = p.Decimals === undefined ? -1 : num(p.Decimals);
    if (dec >= 0) o.decimals = dec;
    if (p.Minimum !== undefined && String(p.Minimum).trim() !== '') o.min = dashNum(p.Minimum);
    if (p.Maximum !== undefined && String(p.Maximum).trim() !== '') o.max = dashNum(p.Maximum);
    if (p.EmptyText) o.emptyText = str(p.EmptyText);
    if (d.colors.length) o.colors = d.colors;
    if (d.kpi) o.kpi = d.kpi;
    return o;
  }
  function renderDashboard(c) {
    if (!c.props.Height) c.el.style.height = '260px';
    c.el.dashComp = c;
    if (!c.dashLoaded) return;
    try { c.el.contentWindow.postMessage({capforgeDashRender: dashSpec(c)}, '*'); } catch (e) {}
  }
  function dashboardMethod(c, method, a) {
    var d = c.dash, title = c.props.Title ? str(c.props.Title) : 'Series 1', i;
    switch (method) {
      case 'SetData':
        d.labels = dashList(a[0]).map(str); d.names = [title]; d.values = [dashList(a[1]).map(dashNum)]; break;
      case 'SetLabels': d.labels = dashList(a[0]).map(str); break;
      case 'AddSeries':
        i = d.names.indexOf(str(a[0]));
        if (i >= 0) d.values[i] = dashList(a[1]).map(dashNum);
        else { d.names.push(str(a[0])); d.values.push(dashList(a[1]).map(dashNum)); }
        break;
      case 'RemoveSeries':
        i = d.names.indexOf(str(a[0]));
        if (i >= 0) { d.names.splice(i, 1); d.values.splice(i, 1); }
        break;
      case 'AddPoint':
        var v = dashList(a[1]).map(dashNum);
        d.labels.push(str(a[0]));
        while (d.names.length < v.length) {
          d.names.push('Series ' + (d.names.length + 1));
          d.values.push(d.labels.slice(1).map(function() { return 0; }));
        }
        d.values.forEach(function(vals, s) { vals.push(s < v.length ? v[s] : 0); });
        break;
      case 'KeepLast':
        var keep = Math.max(0, num(a[0]));
        while (d.labels.length > keep) { d.labels.shift(); d.values.forEach(function(vals) { vals.shift(); }); }
        break;
      case 'SetDataFromDictionary':
        var m = isDict(a[0]) ? a[0].map : {};
        d.labels = Object.keys(m); d.names = [title];
        d.values = [d.labels.map(function(k) { return dashNum(m[k]); })];
        break;
      case 'LoadCSV':
        var rows = String(a[0] || '').split(/\r?\n/).filter(function(r) { return r.trim(); })
          .map(function(r) { return r.split(',').map(function(x) { return x.trim().replace(/^"|"$/g, ''); }); });
        if (!rows.length) break;
        d.names = rows[0].slice(1); d.labels = []; d.values = d.names.map(function() { return []; });
        rows.slice(1).forEach(function(r) {
          d.labels.push(r[0]);
          d.names.forEach(function(n, k) { d.values[k].push(dashNum(r[k + 1])); });
        });
        break;
      case 'SetKPI':
        d.kpi = {value: dashNum(a[0]), label: str(a[1])};
        if (dashNum(a[2]) !== 0) d.kpi.change = dashNum(a[2]);
        break;
      case 'SetColors':
        d.colors = dashList(a[0]).map(function(x) { var n = typeof x === 'number' ? x : parseColor(x); return css(n | 0); });
        break;
      case 'ClearData': d.labels = []; d.names = []; d.values = []; d.kpi = null; break;
      default: return null;
    }
    renderDashboard(c);
    return undefined;
  }

  function youTubeId(text) {
    var t = String(text || '').trim();
    var m = t.match(/(?:v=|youtu\.be\/|embed\/|shorts\/|live\/)([A-Za-z0-9_-]{11})/);
    return m ? m[1] : t;
  }

  function renderYouTube(c) {
    var p = c.props, id = youTubeId(p.VideoId);
    if (!p.Height) c.el.style.height = '220px';
    var q = 'enablejsapi=1&playsinline=1&rel=0' +
      '&autoplay=' + (bool(p.AutoPlay) ? 1 : 0) +
      '&controls=' + (p.ShowControls === undefined || bool(p.ShowControls) ? 1 : 0) +
      '&mute=' + (bool(p.Muted) ? 1 : 0) +
      (bool(p.Loop) && id ? '&loop=1&playlist=' + id : '');
    var src = id ? 'https://www.youtube-nocookie.com/embed/' + encodeURIComponent(id) + '?' + q : 'about:blank';
    if (c.el.getAttribute('data-src') !== src) { c.el.setAttribute('data-src', src); c.el.src = src; }
  }

  function youTubeMethod(c, method, a) {
    var cmds = {Play: 'playVideo', Pause: 'pauseVideo', Stop: 'stopVideo', SeekTo: 'seekTo', SetVolume: 'setVolume'};
    var states = {Play: 'playing', Pause: 'paused', Stop: 'unstarted'};
    if (cmds[method]) {
      var args = method === 'SeekTo' ? [num(a[0]), true] : method === 'SetVolume' ? [num(a[0])] : [];
      try { c.el.contentWindow.postMessage(JSON.stringify({event: 'command', func: cmds[method], args: args}), '*'); } catch (e) {}
      if (states[method] && c.props.State !== states[method]) { c.props.State = states[method]; fire(c, 'StateChanged', [states[method]]); }
      return undefined;
    }
    if (method === 'LoadVideo' || method === 'CueVideo') {
      c.props.VideoId = youTubeId(a[0]);
      c.props.AutoPlay = method === 'LoadVideo';
      renderYouTube(c);
      return undefined;
    }
    return null;
  }

  // ChatBot: the simulator calls the provider straight from the browser with the key.
  var CHAT_MODELS = {
    chatgpt: ['gpt-6.3-astra', 'gpt-6-luna', 'gpt-5.6-luna'],
    claude: ['claude-opus-5-5', 'claude-sonnet-5-5', 'claude-haiku-5-5', 'claude-fable-5-2'],
    gemini: ['gemini-3.8-flash', 'gemini-3.6-flash', 'gemini-3.1-pro-preview', 'gemini-3.5-flash-lite'],
    deepseek: ['deepseek-flash', 'deepseek-v4-pro']
  };
  function chatProvider(c) {
    var p = String(c.props.Provider || 'chatgpt').toLowerCase().trim();
    if (p === 'openai' || p === 'gpt' || !p) return 'chatgpt';
    if (p === 'anthropic') return 'claude';
    if (p === 'google') return 'gemini';
    return p;
  }
  function chatColor(v, d) { var x = parseColor(v); return css(x === null ? (d | 0) : x); }
  function chatOn(v) { return v === undefined || bool(v); }
  function chatPress(el, fn) {
    // A long press (or a right click) acts, like on the phone.
    var t = null;
    el.addEventListener('contextmenu', function(e) { e.preventDefault(); fn(); });
    el.addEventListener('pointerdown', function(e) {
      if (e.pointerType === 'mouse') return;
      t = setTimeout(function() { t = null; fn(); }, 550);
    });
    ['pointerup', 'pointerleave', 'pointercancel'].forEach(function(n) {
      el.addEventListener(n, function() { if (t) { clearTimeout(t); t = null; } });
    });
  }
  function chatCopy(c, text) {
    var done = function() {
      toast(c.props.CopiedMessage === undefined ? 'Copied' : str(c.props.CopiedMessage));
      fire(c, 'TextCopied', [text]);
    };
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(done, done);
    } else {
      done();
    }
  }
  function chatSave(c, src) {
    var name = 'ChatBot_' + Date.now() + '.png';
    var a = document.createElement('a');
    a.href = src;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    a.remove();
    toast(c.props.SavedMessage === undefined ? 'Saved in the gallery' : str(c.props.SavedMessage));
    fire(c, 'ImageSaved', ['Pictures/ChatBot/' + name]);
  }
  function chatSetPicked(c, dataUrl) {
    c.picked = dataUrl || null;
    c.preview.innerHTML = '';
    c.preview.style.display = c.picked ? 'flex' : 'none';
    if (!c.picked) return;
    var im = document.createElement('img');
    im.src = c.picked;
    im.alt = '';
    im.title = 'Tap to remove';
    im.style.cssText = 'width:56px;height:56px;object-fit:cover;border-radius:10px;cursor:pointer';
    im.addEventListener('click', function() { chatSetPicked(c, null); });
    c.preview.appendChild(im);
  }
  function chatDay(at) {
    return new Date(at).toLocaleDateString(undefined, {weekday: 'short', day: 'numeric', month: 'short', year: 'numeric'});
  }
  function chatBubble(c, text, fromUser, turn) {
    var p = c.props, row = document.createElement('div');
    turn = turn || {};
    if (turn.at && chatOn(p.ShowTimestamps)) {
      var day = chatDay(turn.at);
      if (day !== c.lastDay) {
        c.lastDay = day;
        var sep = document.createElement('div');
        sep.style.cssText = 'align-self:center;font-size:11px;opacity:.65;padding:2px 10px;border-radius:10px;background:rgba(100,116,139,.15)';
        sep.textContent = day;
        c.log.appendChild(sep);
      }
    }
    row.style.cssText = 'display:flex;justify-content:' + (fromUser ? 'flex-end' : 'flex-start');
    var b = document.createElement('div');
    b.style.cssText = 'max-width:78%;padding:8px 12px;border-radius:16px;white-space:pre-wrap;word-wrap:break-word;' +
        (fromUser ? 'border-bottom-right-radius:4px' : 'border-bottom-left-radius:4px') +
        ';font-size:' + (p.FontSize ? num(p.FontSize) : 15) + 'px;background:' +
        (fromUser ? chatColor(p.UserBubbleColor, 0xFF4F46E5) : chatColor(p.BotBubbleColor, 0xFFF1F5F9)) +
        ';color:' + (fromUser ? chatColor(p.UserTextColor, 0xFFFFFFFF) : chatColor(p.BotTextColor, 0xFF0F172A));
    if (turn.img) {
      var im = document.createElement('img');
      im.src = turn.img;
      im.alt = '';
      im.style.cssText = 'display:block;max-width:100%;max-height:220px;border-radius:10px;margin-bottom:' + (text ? '6px' : '0');
      if (chatOn(p.SaveImagesEnabled)) chatPress(im, function() { chatSave(c, turn.img); });
      b.appendChild(im);
    }
    if (text) b.appendChild(document.createTextNode(str(text)));
    if (turn.at && chatOn(p.ShowTimestamps)) {
      var tm = document.createElement('div');
      tm.style.cssText = 'font-size:11px;opacity:.7;text-align:right;margin-top:2px';
      tm.textContent = new Date(turn.at).toLocaleTimeString(undefined, {hour: '2-digit', minute: '2-digit'});
      b.appendChild(tm);
    }
    if (text && chatOn(p.CopyEnabled)) chatPress(b, function() { chatCopy(c, str(text)); });
    row.appendChild(b);
    c.log.appendChild(row);
    c.log.scrollTop = c.log.scrollHeight;
    return row;
  }
  function renderChat(c) {
    var p = c.props;
    c.el.style.background = chatColor(p.BackgroundColor, 0xFFFFFFFF);
    c.input.placeholder = p.Hint === undefined ? 'Type a message' : str(p.Hint);
    c.sendBtn.textContent = p.SendButtonText === undefined ? 'Send' : str(p.SendButtonText);
    c.sendBtn.style.background = chatColor(p.UserBubbleColor, 0xFF4F46E5);
    c.sendBtn.style.color = chatColor(p.UserTextColor, 0xFFFFFFFF);
    c.row.style.display = p.ShowInput === undefined || bool(p.ShowInput) ? 'flex' : 'none';
    c.attach.style.display = chatOn(p.ShowAttachButton) ? '' : 'none';
    c.attach.style.background = chatColor(p.BotBubbleColor, 0xFFF1F5F9);
    c.attach.style.color = chatColor(p.BotTextColor, 0xFF0F172A);
    c.log.innerHTML = '';
    c.lastDay = null;
    if (!c.turns.length && p.WelcomeMessage) chatBubble(c, p.WelcomeMessage, false);
    c.turns.forEach(function(t) { chatBubble(c, t.text, t.fromUser, t); });
  }
  function chatSend(c) {
    var text = c.input.value.trim();
    if ((!text && !c.picked) || c.props.Busy) return;
    c.input.value = '';
    var img = c.picked;
    chatSetPicked(c, null);
    fire(c, 'MessageSent', [text]);
    chatAsk(c, text, img);
  }
  // Turns a picture (asset name, link or data URL) into a data URL for the request.
  function chatLoadImage(src) {
    src = str(src);
    if (/^data:/.test(src)) return Promise.resolve(src);
    var url = /^(https?:|blob:)/.test(src) ? src : assetUrl(src.replace(/^.*\//, ''));
    return fetch(url).then(function(r) {
      if (!r.ok) throw new Error('Could not read the picture ' + src);
      return r.blob();
    }).then(function(blob) {
      return new Promise(function(ok, bad) {
        var rd = new FileReader();
        rd.onload = function() { ok(rd.result); };
        rd.onerror = function() { bad(new Error('Could not read the picture ' + src)); };
        rd.readAsDataURL(blob);
      });
    });
  }
  function chatRequest(c, provider, model, key, system, history, q, img) {
    var mime = 'image/png', b64 = '';
    if (img) {
      var m = /^data:([^;]+);base64,(.*)$/.exec(img);
      if (m) { mime = m[1]; b64 = m[2]; } else { img = null; }
    }
    var base = String(c.props.ServiceURL || 'DEFAULT').trim();
    var custom = base && base !== 'DEFAULT' ? base.replace(/\/+$/, '') : '';
    var url, headers = {'Content-Type': 'application/json'}, body, read;
    if (provider === 'claude') {
      url = (custom || 'https://api.anthropic.com') + '/v1/messages';
      headers['x-api-key'] = key;
      headers['anthropic-version'] = '2026-10-21';
      headers['anthropic-dangerous-direct-browser-access'] = 'true';
      body = {model: model, max_tokens: 8192, messages: history.map(function(t) {
        return {role: t.fromUser ? 'user' : 'assistant', content: [{type: 'text', text: t.text}]};
      }).concat([{role: 'user', content: (img ? [{type: 'image', source: {type: 'base64', media_type: mime, data: b64}}] : [])
          .concat([{type: 'text', text: q || 'Describe this picture.'}])}])};
      if (system) body.system = system;
      if (/^claude-(opus-5-5|sonnet-5-5|fable-5)/.test(model)) {
        body.fallbacks = 'default';
        headers['anthropic-beta'] = 'server-side-fallback-2026-07-01';
      }
      read = function(r) {
        var out = (r.content || []).filter(function(x) { return x.type === 'text'; })
            .map(function(x) { return x.text; }).join('');
        if (!out && r.stop_reason === 'refusal') throw new Error((r.stop_details && r.stop_details.explanation) || 'Claude declined this request.');
        return out;
      };
    } else if (provider === 'gemini') {
      url = (custom || 'https://generativelanguage.googleapis.com') + '/v1beta/models/' + encodeURIComponent(model) + ':generateContent';
      headers['x-goog-api-key'] = key;
      body = {contents: history.map(function(t) {
        return {role: t.fromUser ? 'user' : 'model', parts: [{text: t.text}]};
      }).concat([{role: 'user', parts: (img ? [{inline_data: {mime_type: mime, data: b64}}] : [])
          .concat([{text: q || 'Describe this picture.'}])}])};
      if (system) body.systemInstruction = {parts: [{text: system}]};
      read = function(r) {
        var cand = (r.candidates || [])[0];
        if (!cand) throw new Error(r.promptFeedback ? 'Gemini blocked the request: ' + r.promptFeedback.blockReason : 'Gemini sent no answer.');
        return ((cand.content && cand.content.parts) || []).filter(function(x) { return !x.thought; })
            .map(function(x) { return x.text || ''; }).join('');
      };
    } else if (provider === 'deepseek') {
      url = (custom || 'https://api.deepseek.com') + '/chat/completions';
      headers.Authorization = 'Bearer ' + key;
      var msgs = system ? [{role: 'system', content: system}] : [];
      body = {model: model, messages: msgs.concat(history.map(function(t) {
        return {role: t.fromUser ? 'user' : 'assistant', content: t.text};
      })).concat([{role: 'user', content: q}])};
      read = function(r) { return ((r.choices || [])[0] || {message: {}}).message.content || ''; };
    } else {
      url = (custom || 'https://api.openai.com') + '/v1/responses';
      headers.Authorization = 'Bearer ' + key;
      body = {model: model, store: false, input: history.map(function(t) {
        return {role: t.fromUser ? 'user' : 'assistant', content: [{type: t.fromUser ? 'input_text' : 'output_text', text: t.text}]};
      }).concat([{role: 'user', content: [{type: 'input_text', text: q || 'Describe this picture.'}]
          .concat(img ? [{type: 'input_image', image_url: img}] : [])}])};
      if (system) body.instructions = system;
      read = function(r) {
        if (r.output_text) return r.output_text;
        var out = '';
        (r.output || []).forEach(function(item) {
          if (item.type !== 'message') return;
          (item.content || []).forEach(function(part) {
            if (part.type === 'output_text') out += part.text;
            else if (part.type === 'refusal') throw new Error(part.refusal || 'The request was refused.');
          });
        });
        return out;
      };
    }
    return fetch(url, {method: 'POST', headers: headers, body: JSON.stringify(body)}).then(function(res) {
      return res.text().then(function(text) {
        var data = {};
        try { data = JSON.parse(text); } catch (e) {}
        if (!res.ok) {
          var msg = (data.error && (data.error.message || data.error)) || text;
          var err = new Error(String(msg).substring(0, 500));
          err.code = res.status;
          throw err;
        }
        return read(data);
      });
    });
  }
  function chatAsk(c, q, img) {
    var p = c.props, provider = chatProvider(c);
    var key = String(p.ApiKey || '').trim();
    var models = CHAT_MODELS[provider] || CHAT_MODELS.chatgpt;
    var model = String(p.Model || '').trim() || models[0];
    var mine = {fromUser: true, text: q, at: Date.now(), img: img || null};
    c.turns.push(mine);
    if (!p.WelcomeMessage || c.turns.length > 1) renderChat(c); else chatBubble(c, q, true, mine);
    if (!key) {
      c.turns.pop(); renderChat(c);
      fire(c, 'ErrorOccurred', [401, 'Set the ApiKey property to your API key.']);
      return;
    }
    var gen = c.gen = (c.gen || 0) + 1;
    p.Busy = true;
    var typing = chatBubble(c, '...', false);
    chatRequest(c, provider, model, key, String(p.System || ''), c.turns.slice(0, -1).slice(-40), q, img).then(function(answer) {
      if (gen !== c.gen) return;
      p.Busy = false;
      typing.remove();
      var reply = {fromUser: false, text: answer, at: Date.now()};
      c.turns.push(reply);
      if (c.turns.length > 40) c.turns.splice(0, c.turns.length - 40);
      p.Conversation = c.turns.map(function(t) { return [t.fromUser ? 'user' : 'assistant', t.text]; });
      chatBubble(c, answer, false, reply);
      fire(c, 'GotResponse', [answer]);
    }, function(err) {
      if (gen !== c.gen) return;
      p.Busy = false;
      typing.remove();
      c.turns.pop();
      renderChat(c);
      fire(c, 'ErrorOccurred', [err.code || 0, err.message || String(err)]);
    });
  }
  // ImageBot: CreateImage runs in the browser; edits need the built app.
  var IMAGE_MODELS = ['gpt-image-2.6-sunburst', 'gpt-image-2.6-flare', 'gpt-image-2.5-sunburst',
    'gpt-image-2.5-flare', 'gemini-nano-banana-2.1', 'gemini-nano-banana-3', 'gemini-3.1-flash-image',
    'gemini-3-pro-image', 'gemini-3.1-flash-lite-image'];
  // FloatingWindow: a draggable bubble and floating components inside the phone screen.
  function floatDrag(st, c, el, onTap, onMoved) {
    var sx, sy, ox, oy, moved = false, down = false;
    el.addEventListener('pointerdown', function(e) {
      down = true; moved = false; sx = e.clientX; sy = e.clientY; ox = el.offsetLeft; oy = el.offsetTop;
    });
    window.addEventListener('pointermove', function(e) {
      if (!down) return;
      var dx = e.clientX - sx, dy = e.clientY - sy;
      if (!moved && Math.hypot(dx, dy) > 6) { moved = true; el.setPointerCapture && el.setPointerCapture(e.pointerId); }
      if (moved) { el.style.left = (ox + dx) + 'px'; el.style.top = (oy + dy) + 'px'; e.preventDefault(); }
    });
    window.addEventListener('pointerup', function() {
      if (!down) return;
      down = false;
      if (!moved) { if (onTap) onTap(); return; }
      floatClamp(st, c, el, c.props.SnapToEdge === undefined || bool(c.props.SnapToEdge));
      onMoved(Math.round(el.offsetLeft), Math.round(el.offsetTop));
    }, true);
    el.addEventListener('click', function(e) { if (moved) { e.stopPropagation(); e.preventDefault(); } }, true);
  }
  function floatClamp(st, c, el, snap) {
    var r = st.root, w = el.offsetWidth, h = el.offsetHeight;
    var x = Math.max(0, Math.min(el.offsetLeft, r.clientWidth - w));
    var y = Math.max(0, Math.min(el.offsetTop, r.clientHeight - h));
    if (snap) x = x + w / 2 < r.clientWidth / 2 ? 0 : r.clientWidth - w;
    el.style.left = x + 'px'; el.style.top = y + 'px';
  }
  function floatingMethod(st, c, method, a) {
    var p = c.props;
    c.floating = c.floating || [];
    function find(comp) { return c.floating.filter(function(f) { return f.comp === comp; })[0]; }
    switch (method) {
      case 'ShowBubble': {
        if (c.bubble) c.bubble.remove();
        var size = p.BubbleSize === undefined ? 56 : num(p.BubbleSize);
        var b = document.createElement('div');
        var col = parseColor(p.BubbleColor === undefined ? '&HFF2563EB' : p.BubbleColor);
        b.style.cssText = 'position:absolute;z-index:25;border-radius:50%;cursor:grab;touch-action:none;' +
          'box-shadow:0 4px 12px rgba(0,0,0,.3);background-size:cover;background-position:center;' +
          'width:' + size + 'px;height:' + size + 'px;background-color:' + css(col === null ? 0xFF2563EB | 0 : col);
        if (p.BubbleImage) b.style.backgroundImage = 'url("' + assetUrl(p.BubbleImage) + '")';
        st.root.appendChild(b);
        b.style.left = (st.root.clientWidth - size) + 'px'; b.style.top = Math.round(st.root.clientHeight / 3) + 'px';
        floatDrag(st, c, b, function() { fire(c, 'BubbleClick', []); },
          function(x, y) { fire(c, 'BubbleMoved', [x, y]); });
        c.bubble = b;
        return undefined;
      }
      case 'HideBubble': if (c.bubble) { c.bubble.remove(); c.bubble = null; } return undefined;
      case 'MoveBubble':
        if (c.bubble) { c.bubble.style.left = num(a[0]) + 'px'; c.bubble.style.top = num(a[1]) + 'px'; floatClamp(st, c, c.bubble, false); }
        return undefined;
      case 'FloatComponent': {
        var comp = a[0];
        if (!comp || !comp.el || find(comp)) return undefined;
        var holder = document.createComment('float');
        comp.el.parentNode.insertBefore(holder, comp.el);
        var f = document.createElement('div');
        f.style.cssText = 'position:absolute;z-index:24;background:#fff;border-radius:12px;overflow:hidden;' +
          'box-shadow:0 6px 18px rgba(0,0,0,.28);touch-action:none;cursor:grab;';
        f.style.width = num(a[3]) > 0 ? num(a[3]) + 'px' : 'max-content';
        f.style.maxWidth = '100%';
        if (num(a[4]) > 0) f.style.height = num(a[4]) + 'px';
        f.appendChild(comp.el);
        st.root.appendChild(f);
        f.style.left = num(a[1]) + 'px'; f.style.top = num(a[2]) + 'px';
        floatClamp(st, c, f, false);
        floatDrag(st, c, f, null, function(x, y) { fire(c, 'FloatingMoved', [comp, x, y]); });
        c.floating.push({comp: comp, frame: f, holder: holder});
        if (c.bubble) st.root.appendChild(c.bubble);
        return undefined;
      }
      case 'DockComponent': {
        var d = find(a[0]);
        if (!d) return undefined;
        d.holder.parentNode.insertBefore(d.comp.el, d.holder);
        d.holder.remove(); d.frame.remove();
        c.floating.splice(c.floating.indexOf(d), 1);
        return undefined;
      }
      case 'MoveFloating': {
        var m = find(a[0]);
        if (m) { m.frame.style.left = num(a[1]) + 'px'; m.frame.style.top = num(a[2]) + 'px'; floatClamp(st, c, m.frame, false); }
        return undefined;
      }
      case 'IsFloating': return !!find(a[0]);
      case 'RequestOverlayPermission': toast(T.floatOverlay || 'Display over other apps works in the built Android app.'); fire(c, 'OverlayPermissionChanged', [false]); return undefined;
      case 'BringAppToFront': return undefined;
    }
    return null;
  }
  // AppTranslator: swaps Text, Hint, Title, Message and list items for their translations.
  var TR_PROPS = ['Text', 'Hint', 'Title', 'Message', 'ElementsFromString'];
  function trNorm(l) { return str(l || '').trim().replace(/_/g, '-').toLowerCase(); }
  function trState(c) {
    if (!c.tr) {
      var def = trNorm(c.props.DefaultLanguage) || 'pt';
      c.tr = {tables: {}, originals: {}, def: def, lang: def};
    }
    return c.tr;
  }
  function trTable(c, lang) {
    var t = trState(c), l = trNorm(lang);
    return t.tables[l] || (l.indexOf('-') > 0 ? t.tables[l.split('-')[0]] : undefined);
  }
  function trAdd(c, lang, map) {
    var t = trState(c), l = trNorm(lang);
    t.tables[l] = t.tables[l] || {};
    Object.keys(map).forEach(function(k) { t.tables[l][k] = str(map[k]); });
  }
  function trLoad(c, text) {
    var root = JSON.parse(text);
    Object.keys(root).forEach(function(l) { if (root[l] && typeof root[l] === 'object') trAdd(c, l, root[l]); });
  }
  function trWord(table, s) {
    if (!table) return s;
    return table[s] !== undefined ? table[s] : (table[s.trim()] !== undefined ? table[s.trim()] : s);
  }
  function trApply(st, c, target) {
    var t = trState(c), table = t.lang === t.def ? null : trTable(c, t.lang);
    var list = target ? [target] : [st.form].concat(Object.keys(st.comps).map(function(k) { return st.comps[k]; }));
    list.forEach(function(comp) {
      if (!comp || comp === c || !comp.props) return;
      var saved = t.originals[comp.name] = t.originals[comp.name] || {};
      TR_PROPS.forEach(function(prop) {
        if (saved[prop] === undefined) {
          if (comp.props[prop] === undefined) return;
          saved[prop] = str(comp.props[prop]);
        }
        var orig = saved[prop];
        var value = prop === 'ElementsFromString' && orig
          ? orig.split(',').map(function(x) { return trWord(table, x.trim()); }).join(',')
          : trWord(table, orig);
        setProperty(st, comp, prop, value);
      });
    });
  }
  function trSet(st, c, lang) {
    var t = trState(c), l = trNorm(lang);
    if (l !== t.def && !trTable(c, l)) { fire(c, 'ErrorOccurred', ['There are no translations for ' + str(lang) + '.']); return; }
    t.lang = l;
    trApply(st, c);
    fire(c, 'LanguageChanged', [l]);
  }
  function deviceLanguage() { return trNorm(navigator.language || 'pt'); }
  function startTranslator(st, c) {
    trState(c);
    var file = str(c.props.TranslationsFile || '');
    var follow = c.props.FollowDeviceLanguage === undefined || bool(c.props.FollowDeviceLanguage);
    function go() {
      var d = deviceLanguage(), t = trState(c);
      if (follow && current === st && d !== t.lang && (trNorm(d) === t.def || trTable(c, d))) trSet(st, c, d);
    }
    if (!file) { go(); return; }
    fetch(assetUrl(file)).then(function(r) { return r.text(); })
      .then(function(text) { trLoad(c, text); go(); })
      .catch(function(e) { fire(c, 'ErrorOccurred', ['Could not read the translations file: ' + (e.message || e)]); });
  }
  function translatorMethod(st, c, method, a) {
    var t = trState(c);
    switch (method) {
      case 'SetLanguage': trSet(st, c, a[0]); return undefined;
      case 'TranslateComponent': if (a[0] && a[0].__component) trApply(st, c, a[0]); return undefined;
      case 'Translate': return t.lang === t.def ? str(a[0]) : trWord(trTable(c, t.lang), str(a[0]));
      case 'AddTranslation': var m = {}; m[str(a[1])] = str(a[2]); trAdd(c, a[0], m); return undefined;
      case 'AddTranslations': if (isDict(a[1])) trAdd(c, a[0], a[1].map); return undefined;
      case 'LoadTranslations':
        try { trLoad(c, str(a[0])); } catch (e) { fire(c, 'ErrorOccurred', ['The translations are not valid JSON: ' + e.message]); }
        return undefined;
    }
    return null;
  }
  function translatorGet(c, prop) {
    var t = trState(c);
    if (prop === 'Language') return t.lang;
    if (prop === 'DeviceLanguage') return deviceLanguage();
    if (prop === 'DefaultLanguage') return t.def;
    if (prop === 'Languages') return [t.def].concat(Object.keys(t.tables).filter(function(l) { return l !== t.def; }));
    return undefined;
  }
  // Imgur: real requests from the browser with the Client ID or access token.
  function imgurMethod(c, method, a) {
    var p = c.props, id = str(p.ClientId || '').trim(), token = str(p.AccessToken || '').trim();
    var api = 'https://api.imgur.com/3/';
    if (['UploadImage', 'UploadImageFromUrl', 'DeleteImage', 'GetImageInfo'].indexOf(method) < 0) return null;
    if (!id && !token) { fire(c, 'ErrorOccurred', [method, 'Set ClientId (or AccessToken) first.']); return undefined; }
    function call(verb, url, body) {
      c.busy = true;
      return fetch(url, {method: verb, body: body,
        headers: {Authorization: token ? 'Bearer ' + token : 'Client-ID ' + id}})
        .then(function(r) { return r.json().then(function(j) { if (!r.ok) throw new Error('Imgur answered ' + r.status + (j.data && j.data.error ? ': ' + j.data.error : '')); return j; }); })
        .finally(function() { c.busy = false; });
    }
    function uploaded(j) {
      var d = j.data || {};
      c.lastLink = d.link || '';
      fire(c, 'ImageUploaded', [d.link || '', d.id || '', d.deletehash || '', JSON.stringify(j)]);
    }
    function err(e) { fire(c, 'ErrorOccurred', [method, String(e && e.message || e)]); }
    if (method === 'UploadImage' || method === 'UploadImageFromUrl') {
      var form = new FormData();
      if (str(a[1])) form.append('title', str(a[1]));
      if (str(a[2])) form.append('description', str(a[2]));
      var src = method === 'UploadImage' ? assetUrl(str(a[0])) : str(a[0]);
      if (method === 'UploadImageFromUrl' || !/^(data:|blob:)/.test(src)) {
        form.append('type', 'url'); form.append('image', src);
        call('POST', api + 'image', form).then(uploaded, err);
      } else {
        fetch(src).then(function(r) { return r.blob(); }).then(function(b) {
          form.append('type', 'file'); form.append('image', b, str(a[0]).split('/').pop() || 'image.png');
          return call('POST', api + 'image', form);
        }).then(uploaded, err);
      }
    } else if (method === 'DeleteImage') {
      call('DELETE', api + 'image/' + encodeURIComponent(str(a[0])))
        .then(function(j) { fire(c, 'ImageDeleted', [str(a[0]), !!j.success]); }, err);
    } else {
      call('GET', api + 'image/' + encodeURIComponent(str(a[0]))).then(function(j) {
        var d = j.data || {};
        fire(c, 'ImageInfoReceived', [d.id || '', d.link || '', d.title || '', d.description || '',
          d.width || 0, d.height || 0, d.views || 0, JSON.stringify(j)]);
      }, err);
    }
    return undefined;
  }

  function imageMethod(c, method, a) {
    var p = c.props;
    switch (method) {
      case 'ImageModels': return IMAGE_MODELS.slice();
      case 'EditImage': case 'EditImageWithMask':
        toast(T.imageEdit);
        fire(c, 'ErrorOccurred', [0, T.imageEdit]);
        return undefined;
      case 'CreateImage': break;
      default: return null;
    }
    var key = String(p.ApiKey || '').trim();
    var model = String(p.Model || IMAGE_MODELS[0]).trim();
    var size = String(p.Size || 'auto').trim();
    if (!key) {
      fire(c, 'ErrorOccurred', [401, 'Set the ApiKey property to your API key.']);
      return undefined;
    }
    var gemini = /^gemini|banana|^imagen/i.test(model);
    var custom = String(p.ServiceURL || '').trim().replace(/\/+$/, '');
    var url, headers = {'Content-Type': 'application/json'}, body;
    if (gemini) {
      url = (custom || 'https://generativelanguage.googleapis.com') + '/v1beta/models/' + encodeURIComponent(model) + ':generateContent';
      headers['x-goog-api-key'] = key;
      body = {contents: [{role: 'user', parts: [{text: str(a[0])}]}],
        generationConfig: {responseModalities: ['TEXT', 'IMAGE']}};
      if (/^\d+\s*:\s*\d+$/.test(size)) body.generationConfig.imageConfig = {aspectRatio: size.replace(/\s/g, '')};
    } else {
      url = (custom || 'https://api.openai.com') + '/v1/images/generations';
      headers.Authorization = 'Bearer ' + key;
      body = {model: model, prompt: str(a[0]), n: 1};
      if (size && size.toLowerCase() !== 'auto' && /x/.test(size)) body.size = size;
    }
    p.Busy = true;
    fetch(url, {method: 'POST', headers: headers, body: JSON.stringify(body)}).then(function(res) {
      return res.text().then(function(text) {
        var data = {};
        try { data = JSON.parse(text); } catch (e) {}
        if (!res.ok) {
          var err = new Error(String((data.error && (data.error.message || data.error)) || text).substring(0, 500));
          err.code = res.status;
          throw err;
        }
        if (gemini) {
          var parts = (((data.candidates || [])[0] || {}).content || {}).parts || [], said = '';
          for (var i = 0; i < parts.length; i++) {
            var inline = parts[i].inlineData || parts[i].inline_data;
            if (inline && !parts[i].thought) return {src: 'data:' + (inline.mimeType || inline.mime_type || 'image/png') + ';base64,' + inline.data, text: said};
            said += parts[i].text || '';
          }
          throw new Error(said || 'Gemini sent no picture.');
        }
        var first = (data.data || [])[0] || {};
        if (first.b64_json) return {src: 'data:image/png;base64,' + first.b64_json, text: first.revised_prompt || ''};
        if (first.url) return {src: first.url, text: first.revised_prompt || ''};
        throw new Error('ChatGPT sent no picture.');
      });
    }).then(function(pic) {
      p.Busy = false;
      p.ResponseText = pic.text;
      fire(c, 'ImageCreated', [pic.src]);
    }, function(err) {
      p.Busy = false;
      fire(c, 'ErrorOccurred', [err.code || 0, err.message || String(err)]);
    });
    return undefined;
  }
  function chatMethod(c, method, a) {
    switch (method) {
      case 'Converse': chatAsk(c, str(a[0])); return undefined;
      case 'Send': chatSend(c); return undefined;
      case 'AddMessage':
        c.turns.push({fromUser: bool(a[1]), text: str(a[0]), at: Date.now()});
        renderChat(c);
        return undefined;
      case 'ResetConversation':
        c.gen = (c.gen || 0) + 1;
        c.turns = [];
        c.props.Busy = false;
        c.props.Conversation = [];
        renderChat(c);
        return undefined;
      case 'GetProviders': fire(c, 'GotProviders', [['chatgpt', 'claude', 'gemini', 'deepseek']]); return undefined;
      case 'GetModels': fire(c, 'GotModels', [(CHAT_MODELS[chatProvider(c)] || []).slice()]); return undefined;
      case 'SuggestedModels': {
        var pv = String(a[0] || '').toLowerCase();
        return (CHAT_MODELS[pv === 'openai' ? 'chatgpt' : pv === 'anthropic' ? 'claude' : pv === 'google' ? 'gemini' : pv] || CHAT_MODELS.chatgpt).slice();
      }
      case 'ConverseWithImage': {
        var question = str(a[0]);
        chatLoadImage(a[1]).then(function(img) { chatAsk(c, question, img); }, function(e) {
          fire(c, 'ErrorOccurred', [0, e.message]);
        });
        return undefined;
      }
      case 'PickImage': c.file.click(); return undefined;
      case 'CopyText': chatCopy(c, str(a[0])); return undefined;
      case 'SaveImage':
        chatLoadImage(a[0]).then(function(img) { chatSave(c, img); }, function(e) {
          fire(c, 'ErrorOccurred', [0, e.message]);
        });
        return undefined;
      case 'CreateImage':
        toast(T.chatImage);
        fire(c, 'ErrorOccurred', [0, T.chatImage]);
        return undefined;
    }
    return null;
  }

  function renderMenuBar(c) {
    var p = c.props, el = c.el;
    var style = p.Style || 'Tabs';
    var sel = p.SelectionIndex === undefined ? 1 : num(p.SelectionIndex);
    var bg = parseColor(p.BackgroundColor), tc = parseColor(p.TextColor), sc = parseColor(p.SelectedColor);
    var txt = css(tc === null ? (0xFF475569 | 0) : tc), on = css(sc === null ? (0xFF4F46E5 | 0) : sc);
    el.style.background = css(bg === null ? (0xFFFFFFFF | 0) : bg);
    el.style.padding = style === 'Chips' ? '8px' : '4px';
    el.innerHTML = '';
    var images = String(p.Images || '').split(',').map(function(x) { return x.trim(); });
    menuItems(c).forEach(function(item, i) {
      var b = document.createElement('div');
      var selected = i + 1 === sel;
      var color = selected ? on : txt;
      b.style.cssText = 'cursor:pointer;white-space:nowrap;text-align:center;color:' + color +
          ';font-weight:' + (selected ? 600 : 400) + ';font-size:' + (p.FontSize ? num(p.FontSize) : 14) + 'px';
      if (style === 'BottomNavigation') {
        b.style.flex = '1';
        b.style.padding = '6px 4px';
        b.style.flexDirection = 'column';
      } else if (style === 'Chips') {
        b.style.cssText += ';margin:0 4px;padding:6px 14px;border-radius:18px;border:1px solid ' +
            (selected ? on : 'rgba(100,116,139,.4)');
      } else {
        b.style.padding = '10px 14px';
        if (selected && style === 'Tabs') b.style.boxShadow = 'inset 0 -3px 0 ' + on;
      }
      if (images[i]) {
        var im = document.createElement('img');
        im.src = assetUrl(images[i]);
        im.alt = '';
        im.style.cssText = 'width:24px;height:24px;display:block;margin:' +
            (style === 'BottomNavigation' ? '0 auto 2px' : '0 6px 0 0') + (style === 'BottomNavigation' ? '' : ';display:inline-block;vertical-align:middle');
        b.appendChild(im);
      }
      b.appendChild(document.createTextNode(str(item)));
      b.addEventListener('click', function() {
        p.SelectionIndex = i + 1;
        renderMenuBar(c);
        fire(c, 'ItemSelected', [i + 1, item]);
      });
      el.appendChild(b);
    });
  }

  function elementsOf(c) {
    if (isList(c.elements)) return c.elements;
    var s = c.props.ElementsFromString;
    if (!s) return [];
    return String(s).split(',').map(function(x) { return x.trim(); });
  }

  function refresh(c) {
    var p = c.props, el = c.el, t = c.type;
    if (!el) return;
    var visible = p.Visible === undefined ? true : bool(p.Visible);
    el.classList.toggle('c-hidden', !visible);
    var enabled = p.Enabled === undefined ? true : bool(p.Enabled);
    switch (t) {
      case 'Button':
      case 'ListPicker':
        el.textContent = p.Text !== undefined ? p.Text : (t === 'Button' ? '' : '');
        el.disabled = !enabled;
        applyFont(c);
        var img = p.Image ? assetUrl(p.Image) : '';
        el.style.backgroundImage = img ? 'url("' + img + '")' : '';
        if (img) { el.style.boxShadow = 'none'; el.style.minHeight = '48px'; el.style.minWidth = '48px'; }
        applyBackground(c);
        if (img && !p.BackgroundColor) el.style.backgroundColor = 'transparent';
        var shape = String(p.Shape || '0');
        el.style.borderRadius = shape === '1' ? '24px' : shape === '2' ? '0' : shape === '3' ? '50%' : '';
        break;
      case 'Label':
        if (bool(p.HTMLFormat)) {
          el.innerHTML = '';
          var tmp = new DOMParser().parseFromString(String(p.Text || ''), 'text/html');
          el.textContent = tmp.body.textContent;
        } else el.textContent = p.Text !== undefined ? p.Text : '';
        applyFont(c);
        applyBackground(c);
        break;
      case 'TextBox':
      case 'PasswordTextBox':
      case 'EmailPicker':
        if (el.value !== String(p.Text === undefined ? '' : p.Text)) el.value = p.Text === undefined ? '' : p.Text;
        el.placeholder = p.Hint || '';
        el.disabled = !enabled;
        el.readOnly = bool(p.ReadOnly);
        if (bool(p.NumbersOnly) && el.tagName === 'INPUT') el.inputMode = 'decimal';
        applyFont(c);
        applyBackground(c);
        break;
      case 'CheckBox':
        c.box.checked = bool(p.Checked);
        c.box.disabled = !enabled;
        c.text.textContent = p.Text || '';
        applyFont(c);
        applyBackground(c);
        break;
      case 'Switch':
        el.classList.toggle('on', bool(p.On));
        c.text.textContent = p.Text || '';
        applyFont(c);
        applyBackground(c);
        var tc = parseColor(bool(p.On) ? p.TrackColorActive : p.TrackColorInactive);
        var track = el.querySelector('.track');
        track.style.background = tc !== null && (tc >>> 0) !== 0 ? css(tc) : '';
        break;
      case 'Slider':
        el.min = p.MinValue !== undefined ? p.MinValue : 10;
        el.max = p.MaxValue !== undefined ? p.MaxValue : 50;
        el.value = p.ThumbPosition !== undefined ? p.ThumbPosition : 30;
        el.disabled = !(p.ThumbEnabled === undefined ? true : bool(p.ThumbEnabled));
        var ca = parseColor(p.ColorLeft);
        if (ca !== null && (ca >>> 0) !== 0) el.style.accentColor = css(ca);
        if (!p.Width) el.style.width = 'calc(100% - 8px)';
        break;
      case 'Image':
        var src = p.Picture ? assetUrl(p.Picture) : '';
        if (src) { el.src = src; el.classList.remove('placeholder'); }
        else { el.removeAttribute('src'); el.classList.add('placeholder'); }
        el.style.transform = p.RotationAngle ? 'rotate(' + Number(p.RotationAngle) + 'deg)' : '';
        if (bool(p.ScalePictureToFit)) el.style.objectFit = 'fill';
        break;
      case 'ListView':
        c.filter.style.display = bool(p.ShowFilterBar) ? '' : 'none';
        c.list.innerHTML = '';
        var q = c.filter.value.toLowerCase();
        var tcol = parseColor(p.TextColor);
        var bg = parseColor(p.BackgroundColor);
        el.style.backgroundColor = bg !== null && (bg >>> 0) !== 0 ? css(bg) : '';
        elementsOf(c).forEach(function(item, i) {
          var s = str(item);
          if (q && s.toLowerCase().indexOf(q) < 0) return;
          var li = document.createElement('li');
          li.textContent = s;
          if (tcol !== null && (tcol >>> 0) !== 0) li.style.color = css(tcol);
          if (p.FontSize || p.FontSizeDetail) li.style.fontSize = (Number(p.FontSize || p.TextSize) || 16) + 'px';
          if (Number(p.SelectionIndex) === i + 1) li.className = 'sel';
          li.addEventListener('click', function() {
            p.SelectionIndex = i + 1;
            p.Selection = item;
            refresh(c);
            fire(c, 'AfterPicking', []);
          });
          c.list.appendChild(li);
        });
        break;
      case 'Spinner':
        el.innerHTML = '';
        elementsOf(c).forEach(function(item) {
          var o = document.createElement('option');
          o.value = o.textContent = str(item);
          el.appendChild(o);
        });
        if (p.Selection !== undefined) el.value = str(p.Selection);
        break;
      case 'MenuBar':
        renderMenuBar(c);
        break;
      case 'ChatBot':
        renderChat(c);
        break;
      case 'DropdownMenu':
        var dshow = p.ShowSelection === undefined || bool(p.ShowSelection);
        el.textContent = (dshow && p.Selection ? str(p.Selection) : (p.Text === undefined ? 'Menu' : str(p.Text))) + ' \u25BE';
        var dbg = parseColor(p.BackgroundColor), dtc = parseColor(p.TextColor);
        el.style.background = css(dbg === null ? (0xFFEEF2FF | 0) : dbg);
        el.style.color = css(dtc === null ? (0xFF4F46E5 | 0) : dtc);
        el.style.fontSize = (p.FontSize ? num(p.FontSize) : 14) + 'px';
        el.disabled = !(p.Enabled === undefined || bool(p.Enabled));
        break;
      case 'PdfViewer':
        renderPdf(c);
        break;
      case 'LatexViewer':
        renderLatex(c);
        break;
      case 'YouTubePlayer':
        renderYouTube(c);
        break;
      case 'DashboardChart':
        renderDashboard(c);
        break;
      case 'WebViewer':
        var url = p.HomeUrl || p.Url || '';
        if (url && el.getAttribute('data-url') !== url) {
          el.setAttribute('data-url', url);
          el.removeAttribute('srcdoc');
          el.src = /^https?:/.test(url) ? url : 'about:blank';
        }
        break;
      default:
        if (c.dir) {
          applyBackground(c);
          applyArrangementAlign(c);
          if (c.type === 'CardView') applyCard(c);
          if (p.Image) {
            el.style.backgroundImage = 'url("' + assetUrl(p.Image) + '")';
            el.style.backgroundSize = 'cover';
          }
        }
    }
    applySize(c);
    applyDecoration(c);
  }

  // ---------------------------------------------------------------- dialogs
  function toast(msg) {
    var t = document.createElement('div');
    t.className = 'toast';
    t.textContent = msg;
    current.root.appendChild(t);
    setTimeout(function() { t.remove(); }, 2600);
  }

  function dialog(opts) {
    var back = document.createElement('div');
    back.className = 'dialog-back';
    var box = document.createElement('div');
    box.className = 'dialog';
    if (opts.title) { var h = document.createElement('h3'); h.textContent = opts.title; box.appendChild(h); }
    var p = document.createElement('p');
    p.textContent = opts.message || '';
    box.appendChild(p);
    var input;
    if (opts.input) {
      input = document.createElement('input');
      input.className = 'tb';
      input.type = opts.password ? 'password' : 'text';
      box.appendChild(input);
    }
    var actions = document.createElement('div');
    actions.className = 'actions';
    opts.buttons.forEach(function(b) {
      var btn = document.createElement('button');
      btn.textContent = b.label;
      btn.onclick = function() { back.remove(); b.action(input ? input.value : b.label); };
      actions.appendChild(btn);
    });
    box.appendChild(actions);
    back.appendChild(box);
    current.root.appendChild(back);
    if (input) input.focus();
  }

  function openPicker(c) {
    var items = elementsOf(c);
    var back = document.createElement('div');
    back.className = 'dialog-back';
    var box = document.createElement('div');
    box.className = 'dialog';
    box.style.maxHeight = '80%';
    box.style.overflow = 'auto';
    if (c.props.Title) { var h = document.createElement('h3'); h.textContent = c.props.Title; box.appendChild(h); }
    var ul = document.createElement('ul');
    ul.className = 'lv';
    items.forEach(function(item, i) {
      var li = document.createElement('li');
      li.textContent = str(item);
      li.onclick = function() {
        back.remove();
        c.props.Selection = item;
        c.props.SelectionIndex = i + 1;
        fire(c, 'AfterPicking', []);
      };
      ul.appendChild(li);
    });
    box.appendChild(ul);
    back.appendChild(box);
    back.addEventListener('click', function(e) { if (e.target === back) back.remove(); });
    current.root.appendChild(back);
  }

  // ---------------------------------------------------------------- non-visible
  // Arduino: a virtual board in the screen. Connect stands in for the Bluetooth link,
  // outputs show what the blocks write and the inputs can be moved by hand.
  function setupArduino(st, c) {
    c.pins = {}; c.modes = {}; c.analog = {}; c.digital = {}; c.reading = {}; c.readingDigital = {};
    var el = document.createElement('div');
    el.className = 'c';
    el.style.cssText = 'width:100%;box-sizing:border-box;margin:6px 0;padding:10px;border-radius:12px;' +
        'background:#0b6e75;color:#fff;font:13px system-ui,sans-serif';
    c.el = el;
    var head = document.createElement('div');
    head.style.cssText = 'display:flex;align-items:center;gap:8px;margin-bottom:6px';
    var title = document.createElement('b');
    title.textContent = c.name + ' · Arduino (Firmata)';
    title.style.flex = '1';
    c.connectBtn = document.createElement('button');
    c.connectBtn.className = 'btn';
    c.connectBtn.style.cssText = 'padding:4px 10px;border-radius:14px;background:#fff;color:#0b6e75';
    c.connectBtn.addEventListener('click', function() {
      c.connected = !c.connected;
      c.props.FirmataVersion = c.connected ? '2.5' : '';
      arduinoDraw(c);
      if (c.connected) fire(c, 'Connected', ['2.5']);
    });
    head.appendChild(title);
    head.appendChild(c.connectBtn);
    el.appendChild(head);
    c.outBox = document.createElement('div');
    c.outBox.style.cssText = 'display:flex;flex-wrap:wrap;gap:6px';
    c.inBox = document.createElement('div');
    c.inBox.style.cssText = 'margin-top:6px';
    el.appendChild(c.outBox);
    el.appendChild(c.inBox);
    arduinoDraw(c);
  }
  function arduinoDraw(c) {
    if (!c.el) return;
    c.connectBtn.textContent = c.connected ? 'Disconnect' : 'Connect';
    c.outBox.innerHTML = '';
    Object.keys(c.pins).sort(function(x, y) { return x - y; }).forEach(function(pin) {
      var v = c.pins[pin], chip = document.createElement('span');
      chip.style.cssText = 'display:inline-flex;align-items:center;gap:5px;padding:3px 8px;border-radius:10px;background:rgba(255,255,255,.15)';
      var dot = document.createElement('span');
      var level = v.kind === 'digital' ? (v.value ? 1 : 0) : v.kind === 'pwm' ? v.value / 255 : 1;
      dot.style.cssText = 'width:10px;height:10px;border-radius:50%;background:rgba(255,210,60,' + (0.15 + 0.85 * level) + ')';
      chip.appendChild(dot);
      chip.appendChild(document.createTextNode('D' + pin + ': ' + (v.kind === 'digital' ? (v.value ? 'HIGH' : 'LOW')
          : v.kind === 'pwm' ? 'PWM ' + v.value : 'servo ' + v.value + '°')));
      c.outBox.appendChild(chip);
    });
    c.inBox.innerHTML = '';
    Object.keys(c.reading).forEach(function(pin) {
      if (!c.reading[pin]) return;
      var row = document.createElement('label');
      row.style.cssText = 'display:flex;align-items:center;gap:8px';
      var r = document.createElement('input');
      r.type = 'range'; r.min = 0; r.max = 1023; r.value = c.analog[pin] || 0; r.style.flex = '1';
      var out = document.createElement('span');
      out.textContent = 'A' + pin + ': ' + (c.analog[pin] || 0);
      out.style.minWidth = '70px';
      r.addEventListener('input', function() {
        c.analog[pin] = Number(r.value);
        out.textContent = 'A' + pin + ': ' + r.value;
        if (c.connected) fire(c, 'AnalogChanged', [Number(pin), Number(r.value)]);
      });
      row.appendChild(out);
      row.appendChild(r);
      c.inBox.appendChild(row);
    });
    Object.keys(c.readingDigital).forEach(function(pin) {
      if (!c.readingDigital[pin]) return;
      var row = document.createElement('label');
      row.style.cssText = 'display:inline-flex;align-items:center;gap:6px;margin-right:10px';
      var cb = document.createElement('input');
      cb.type = 'checkbox'; cb.checked = !!c.digital[pin];
      cb.addEventListener('change', function() {
        c.digital[pin] = cb.checked;
        if (c.connected) fire(c, 'DigitalChanged', [Number(pin), cb.checked]);
      });
      row.appendChild(cb);
      row.appendChild(document.createTextNode('D' + pin));
      c.inBox.appendChild(row);
    });
  }
  function arduinoMethod(c, method, a) {
    var pin = Math.round(num(a[0]));
    var need = function() {
      if (c.connected) return true;
      fire(c, 'ErrorOccurred', [method, 'The Arduino is not connected. Tap Connect on the board.']);
      return false;
    };
    switch (method) {
      case 'PinMode': c.modes[pin] = str(a[1]).toUpperCase(); return undefined;
      case 'DigitalWrite': if (need()) { c.pins[pin] = {kind: 'digital', value: bool(a[1])}; arduinoDraw(c); } return undefined;
      case 'AnalogWrite':
        if (need()) { c.pins[pin] = {kind: 'pwm', value: Math.max(0, Math.min(255, Math.round(num(a[1]))))}; arduinoDraw(c); }
        return undefined;
      case 'ServoWrite':
        if (need()) { c.pins[pin] = {kind: 'servo', value: Math.max(0, Math.min(180, Math.round(num(a[1]))))}; arduinoDraw(c); }
        return undefined;
      case 'ReadAnalog':
        c.reading[pin] = bool(a[1]);
        arduinoDraw(c);
        if (c.reading[pin] && c.connected) fire(c, 'AnalogChanged', [pin, c.analog[pin] || 0]);
        return undefined;
      case 'ReadDigital':
        c.readingDigital[pin] = bool(a[1]);
        if (c.digital[pin] === undefined) c.digital[pin] = bool(a[2]);
        arduinoDraw(c);
        if (c.readingDigital[pin] && c.connected) fire(c, 'DigitalChanged', [pin, !!c.digital[pin]]);
        return undefined;
      case 'AnalogValue': return c.analog[pin] || 0;
      case 'DigitalValue': return !!c.digital[pin];
      case 'Reset':
        c.pins = {}; c.reading = {}; c.readingDigital = {};
        arduinoDraw(c);
        return undefined;
    }
    return null;
  }

  // PlayGames: a pretend Play Games / Game Center account that lives while the app runs.
  function setupPlayGames(st, c) {
    c.props.SignedIn = false;
    c.props.PlayerName = '';
    c.props.PlayerId = '';
    c.achievements = {};
    c.scores = {};
    if (c.props.AutoSignIn === undefined || bool(c.props.AutoSignIn)) {
      setTimeout(function() { fire(c, 'SignInResult', [false]); }, 0);
    }
  }
  function playGamesMethod(c, method, a) {
    var p = c.props;
    var signed = function() {
      if (p.SignedIn) return true;
      fire(c, 'ErrorOccurred', [method, 'The player is not signed in.']);
      return false;
    };
    switch (method) {
      case 'SignIn':
        p.SignedIn = true; p.PlayerName = 'Player'; p.PlayerId = 'sim-player';
        toast('Play Games: Player');
        fire(c, 'SignInResult', [true]);
        return undefined;
      case 'CheckSignIn': fire(c, 'SignInResult', [!!p.SignedIn]); return undefined;
      case 'UnlockAchievement':
        if (signed()) { c.achievements[str(a[0])] = 100; toast('Achievement unlocked: ' + str(a[0])); }
        return undefined;
      case 'IncrementAchievement': case 'SetAchievementSteps':
        if (signed()) {
          var id = str(a[0]), now = c.achievements[id] || 0;
          c.achievements[id] = method === 'IncrementAchievement' ? now + num(a[1]) : Math.max(now, num(a[1]));
        }
        return undefined;
      case 'RevealAchievement': return undefined;
      case 'SubmitScore':
        if (signed()) {
          var lb = str(a[0]), sc = num(a[1]);
          if (c.scores[lb] === undefined || sc > c.scores[lb]) c.scores[lb] = sc;
        }
        return undefined;
      case 'ShowAchievements': {
        var ids = Object.keys(c.achievements);
        dialog({title: 'Achievements', message: ids.length ? ids.map(function(k) {
          return k + ': ' + (c.achievements[k] >= 100 ? 'unlocked' : c.achievements[k] + ' steps');
        }).join('\n') : 'No achievements yet.', buttons: [{label: T.ok, action: function() {}}]});
        return undefined;
      }
      case 'ShowLeaderboard': case 'ShowAllLeaderboards': {
        var boards = method === 'ShowLeaderboard' ? [str(a[0])] : Object.keys(c.scores);
        dialog({title: 'Leaderboard', message: boards.length ? boards.map(function(k) {
          return k + ': ' + (c.scores[k] === undefined ? '-' : '#1 ' + p.PlayerName + ' ' + c.scores[k]);
        }).join('\n') : 'No scores yet.', buttons: [{label: T.ok, action: function() {}}]});
        return undefined;
      }
      case 'GetMyScore': {
        var b = str(a[0]);
        fire(c, 'GotMyScore', [b, c.scores[b] === undefined ? -1 : c.scores[b], c.scores[b] === undefined ? '' : '1']);
        return undefined;
      }
    }
    return null;
  }

  function setupNonVisible(st, c) {
    var p = c.props;
    if (c.type === 'OptionsMenu') {
      setTimeout(function() { if (st.form) renderTitleMenus(st.form, st); }, 0);
      return;
    }
    if (c.type === 'Clock') {
      c.timer = null;
      c.syncTimer = function() {
        if (c.timer) { clearInterval(c.timer); c.timer = null; }
        var enabled = p.TimerEnabled === undefined ? true : bool(p.TimerEnabled);
        if (enabled && current === st) {
          var ms = Math.max(16, Number(p.TimerInterval === undefined ? 1000 : p.TimerInterval));
          c.timer = setInterval(function() { fire(c, 'Timer', []); }, ms);
        }
      };
      c.stop = function() { if (c.timer) clearInterval(c.timer); c.timer = null; };
    } else if (c.type === 'PhysicsWorld') {
      setupPhysics(st, c);
    } else if (c.type === 'TileMap') {
      setupTileMap(st, c);
    } else if (c.type === 'FirebaseDB') {
      setupFirebase(st, c);
    } else if (c.type === 'Arduino') {
      setupArduino(st, c);
    } else if (c.type === 'PlayGames') {
      setupPlayGames(st, c);
    } else if (c.type === 'Sound' || c.type === 'Player') {
      c.audio = new Audio();
      c.audio.loop = String(c.props.Loop) === 'True';
      if (c.props.Volume !== undefined) c.audio.volume = Math.max(0, Math.min(1, num(c.props.Volume) / 100));
      c.stop = function() { c.audio.pause(); };
    }
  }

  // FirebaseDB talks to the Realtime Database REST API, like the component on the phone:
  // each tag holds its value as JSON text, and a stream sends DataChanged.
  function fbBase(c) {
    var url = String(c.props.FirebaseURL || '').trim();
    if (!url || url === 'DEFAULT') { fire(c, 'FirebaseError', ['FirebaseURL is empty. Set FirebaseURL to your own Firebase Realtime Database in the Designer.']); return null; }
    if (url.indexOf('https://') !== 0) { fire(c, 'FirebaseError', ['FirebaseURL must start with https://']); return null; }
    url = url.replace(/\/+$/, '');
    String(c.props.ProjectBucket || '').split('/').forEach(function(part) {
      if (part) url += '/' + encodeURIComponent(part);
    });
    return url;
  }
  function fbAuth(c) {
    var key = String(c.props.ApiKey || '').trim();
    if (!key) return Promise.resolve('');
    if (c.fbToken) return Promise.resolve(c.fbToken);
    return fetch('https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=' + encodeURIComponent(key), {
      method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({returnSecureToken: true})
    }).then(function(r) { return r.json(); }).then(function(j) {
      if (!j.idToken) throw new Error(j.error && j.error.message || 'sign-in failed');
      c.fbToken = j.idToken;
      c.props.UserId = j.localId || '';
      return c.fbToken;
    });
  }
  function fbUrl(c, tag, query) {
    var base = fbBase(c);
    if (base === null) return Promise.reject(null);
    return fbAuth(c).then(function(tok) {
      var q = [];
      if (tok) q.push('auth=' + encodeURIComponent(tok));
      if (query) q.push(query);
      return base + (tag === null ? '' : '/' + encodeURIComponent(tag)) + '.json' + (q.length ? '?' + q.join('&') : '');
    });
  }
  function fbDecode(v) {
    if (typeof v !== 'string') return v === null || v === undefined ? v : JSON.parse(JSON.stringify(v));
    try { return JSON.parse(v); } catch (e) { return v; }
  }
  function fbRequest(c, method, tag, body, query) {
    return fbUrl(c, tag, query).then(function(url) {
      var o = {method: method};
      if (body !== undefined) { o.body = JSON.stringify(body); o.headers = {'Content-Type': 'application/json'}; }
      return fetch(url, o);
    }).then(function(r) {
      return r.json().catch(function() { return null; }).then(function(j) {
        if (!r.ok) throw new Error(j && j.error || ('HTTP ' + r.status));
        return j;
      });
    });
  }
  function fbFail(c, e) {
    if (e === null) return;          // fbBase already reported it
    fire(c, 'FirebaseError', [String(e && e.message || e)]);
  }
  function setupFirebase(st, c) {
    c.stop = function() { if (c.stream) c.stream.close(); c.stream = null; };
    if (typeof EventSource === 'undefined') return;
    setTimeout(function() {
      if (current !== st) return;
      fbUrl(c, null).then(function(url) {
        if (current !== st) return;
        var es = c.stream = new EventSource(url);
        var send = function(tag, v) {
          if (v === null || v === undefined) return;
          fire(c, 'DataChanged', [tag, fbDecode(v)]);
        };
        var onPut = function(ev) {
          var m; try { m = JSON.parse(ev.data); } catch (e) { return; }
          if (!m) return;
          var parts = String(m.path || '/').split('/').filter(Boolean);
          if (!parts.length) {
            if (m.data && typeof m.data === 'object') Object.keys(m.data).forEach(function(t) { send(t, m.data[t]); });
          } else if (parts.length === 1) send(parts[0], m.data);
          else fbRequest(c, 'GET', parts[0]).then(function(v) { send(parts[0], v); }, function() {});
        };
        es.addEventListener('put', onPut);
        es.addEventListener('patch', onPut);
        es.addEventListener('cancel', function() { fire(c, 'FirebaseError', ['Permission denied. Check the rules of your Realtime Database.']); });
        es.onerror = function() { if (es.readyState === 2) fire(c, 'FirebaseError', ['Could not reach ' + fbBase(c)]); };
      }, function(e) { fbFail(c, e); });
    }, 0);
  }

  // EnhancedDB keeps its tables in the browser, like TinyDB does here.
  function enhancedDb(c, method, a) {
    var p = c.props;
    var dbName = String(p.DatabaseName || 'EnhancedDB'), table = String(p.Table || 'data');
    var okName = function(n) { return /^[A-Za-z_][A-Za-z0-9_]{0,63}$/.test(n); };
    var key = function(t) { return 'capforge.sim.' + pid + '.edb.' + dbName + '.' + t; };
    var read = function(t) { try { return JSON.parse(localStorage.getItem(key(t)) || '{}'); } catch (e) { return {}; } };
    var write = function(t, o) { localStorage.setItem(key(t), JSON.stringify(o)); };
    var tablesKey = 'capforge.sim.' + pid + '.edb.' + dbName + '.#tables';
    var tables = function() { try { return JSON.parse(localStorage.getItem(tablesKey) || '[]'); } catch (e) { return []; } };
    var touch = function(t) { var l = tables(); if (l.indexOf(t) < 0) { l.push(t); l.sort(); localStorage.setItem(tablesKey, JSON.stringify(l)); } };
    var data;
    switch (method) {
      case 'InitializeDB': p.DatabaseName = str(a[0]).replace(/\.db$/, ''); touch(String(p.Table || 'data')); return undefined;
      case 'SetTable':
        if (!okName(str(a[0]))) { fire(c, 'ErrorOccurred', ['SetTable', 'The table name "' + str(a[0]) + '" can only have letters, digits and _ and cannot start with a digit.']); return undefined; }
        p.Table = str(a[0]); touch(p.Table); return undefined;
      case 'SetValue': data = read(table); data[str(a[0])] = a[1] === undefined ? '' : a[1]; write(table, data); touch(table); return undefined;
      case 'GetValue': data = read(table); return Object.prototype.hasOwnProperty.call(data, str(a[0])) ? data[str(a[0])] : a[1];
      case 'Exists': return Object.prototype.hasOwnProperty.call(read(table), str(a[0]));
      case 'GetAllKeys': return Object.keys(read(table)).sort();
      case 'Count': return Object.keys(read(table)).length;
      case 'Remove': data = read(table); delete data[str(a[0])]; write(table, data); return undefined;
      case 'ClearDB': write(table, {}); return undefined;
      case 'GetTables': touch(table); return tables();
      case 'DeleteTable':
        localStorage.removeItem(key(str(a[0])));
        localStorage.setItem(tablesKey, JSON.stringify(tables().filter(function(t) { return t !== str(a[0]); })));
        return undefined;
      case 'ExportDB': return JSON.stringify(read(table));
      case 'ImportDB':
        try {
          var j = JSON.parse(str(a[0])), n = 0;
          if (!j || typeof j !== 'object' || Array.isArray(j)) throw new Error('The text is not a JSON object.');
          data = read(table);
          Object.keys(j).forEach(function(k) { data[k] = j[k]; n++; });
          write(table, data); touch(table);
          return n;
        } catch (e) { fire(c, 'ErrorOccurred', ['ImportDB', e.message]); return 0; }
    }
    return undefined;
  }

  function tinyKey(c, tag) {
    return 'capforge.sim.' + pid + '.' + (c.props.Namespace || 'TinyDB1') + '.' + tag;
  }

  // ---------------------------------------------------------------- blocks
  function kids(el, tag) {
    var out = [];
    for (var n = el.firstElementChild; n; n = n.nextElementSibling) if (n.tagName.toLowerCase() === tag) out.push(n);
    return out;
  }
  function child(el, tag, name) {
    for (var n = el.firstElementChild; n; n = n.nextElementSibling) {
      if (n.tagName.toLowerCase() === tag && (name === undefined || n.getAttribute('name') === name)) return n;
    }
    return null;
  }
  function field(b, name) {
    var f = child(b, 'field', name);
    return f ? f.textContent : null;
  }
  function inputBlock(b, tag, name) {
    var v = child(b, tag, name);
    if (!v) return null;
    return child(v, 'block') || null;
  }
  function mutation(b) { return child(b, 'mutation') || {getAttribute: function() { return null; }}; }
  function nextBlock(b) {
    var n = child(b, 'next');
    return n ? child(n, 'block') : null;
  }

  function loadBlocks(st, xml) {
    var doc = new DOMParser().parseFromString(xml, 'text/xml');
    var root = doc.documentElement;
    kids(root, 'block').forEach(function(b) {
      if (b.getAttribute('disabled') === 'true') return;
      var type = b.getAttribute('type');
      var m = mutation(b);
      if (type === 'component_event') {
        if (m.getAttribute('is_generic') === 'true') {
          var key = 'any:' + m.getAttribute('component_type') + '.' + m.getAttribute('event_name');
          st.events[key] = b;
        } else {
          st.events[m.getAttribute('instance_name') + '.' + m.getAttribute('event_name')] = b;
        }
      } else if (type === 'procedures_defnoreturn' || type === 'procedures_defreturn') {
        st.procs[field(b, 'NAME')] = b;
      }
    });
    // Globals are set before any event runs, in the order they appear.
    kids(root, 'block').forEach(function(b) {
      if (b.getAttribute('type') === 'global_declaration' && b.getAttribute('disabled') !== 'true') {
        try { st.globals[field(b, 'NAME')] = evalValue(st, inputBlock(b, 'value', 'VALUE'), {}); }
        catch (e) { reportError(e); }
      }
    });
  }

  var EVENT_PARAMS = {
    PositionChanged: ['thumbPosition'], AfterSelecting: ['selection'], AfterChoosing: ['choice'],
    AfterTextInput: ['response'], OtherScreenClosed: ['otherScreenName', 'result'],
    ErrorOccurred: ['component', 'functionName', 'errorNumber', 'message'],
    AfterSpeaking: ['result'], Completed: [],
    EdgeReached: ['edge'], CollidedWith: ['other'], NoLongerCollidingWith: ['other'],
    TouchDown: ['x', 'y'], TouchUp: ['x', 'y'], Touched: ['x', 'y'],
    Dragged: ['startX', 'startY', 'prevX', 'prevY', 'currentX', 'currentY'],
    'Canvas.Touched': ['x', 'y', 'touchedAnySprite'],
    'Canvas.Dragged': ['startX', 'startY', 'prevX', 'prevY', 'currentX', 'currentY', 'draggedAnySprite'],
    'Button.TouchDown': [], 'Button.TouchUp': [], 'ListPicker.TouchDown': [], 'ListPicker.TouchUp': [],
    Collision: ['spriteA', 'spriteB'], HitEdge: ['sprite', 'edge'],
    TileTouched: ['sprite', 'tileMap', 'tile', 'column', 'row'],
    'TextRecognizer.ErrorOccurred': ['message'], 'FaceDetector.ErrorOccurred': ['message'],
    'BarcodeDetector.ErrorOccurred': ['message'], 'ImageLabeler.ErrorOccurred': ['message'],
    'ChatBot.GotResponse': ['responseText'], 'ChatBot.GotResponseWithImage': ['responseText', 'fileName'],
    'ChatBot.MessageSent': ['text'], 'ChatBot.GotModels': ['models'], 'ChatBot.GotProviders': ['providers'],
    'ChatBot.ErrorOccurred': ['responseCode', 'responseText'],
    'ChatBot.TextCopied': ['text'], 'ChatBot.ImageSaved': ['path'],
    'Arduino.Connected': ['firmataVersion'], 'Arduino.AnalogChanged': ['analogPin', 'value'],
    'Arduino.DigitalChanged': ['pin', 'value'], 'Arduino.ErrorOccurred': ['function', 'message'],
    'PlayGames.SignInResult': ['signedIn'], 'PlayGames.GotMyScore': ['leaderboardId', 'score', 'rank'],
    'PlayGames.ErrorOccurred': ['function', 'message'],
    'ImageBot.ImageCreated': ['fileName'], 'ImageBot.ImageEdited': ['fileName'],
    'ImageBot.ErrorOccurred': ['responseCode', 'responseText'],
    'Internet.ConnectionChanged': ['isConnected', 'connectionType'],
    'Internet.PingResult': ['url', 'reachable', 'milliseconds'],
    'Imgur.ImageUploaded': ['link', 'imageId', 'deleteHash', 'response'],
    'PdfViewer.DocumentLoaded': ['pageCount'],
    'PdfViewer.PageChanged': ['page'],
    'PdfViewer.ErrorOccurred': ['message'],
    'LatexViewer.Rendered': ['errors'], 'LatexViewer.OnError': ['message'],
    'LatexViewer.HtmlGenerated': ['html'], 'LatexViewer.Progress': ['progress'],
    'YouTubePlayer.StateChanged': ['state'],
    'DashboardChart.ItemClick': ['series', 'label', 'value', 'index'],
    'DashboardChart.ErrorOccurred': ['message'],
    'YouTubePlayer.ErrorOccurred': ['code', 'message'],
    'Imgur.ImageDeleted': ['deleteHash', 'success'],
    'Imgur.ImageInfoReceived': ['imageId', 'link', 'title', 'description', 'width', 'height', 'views', 'response'],
    'Imgur.ErrorOccurred': ['method', 'message'],
    'AppTranslator.LanguageChanged': ['language'],
    'Translator.GotTranslation': ['responseCode', 'translation'],
    'EnhancedDB.ErrorOccurred': ['function', 'message'],
    'FirebaseDB.GotValue': ['tag', 'value'], 'FirebaseDB.DataChanged': ['tag', 'value'],
    'FirebaseDB.FirebaseError': ['message'], 'FirebaseDB.TagList': ['value'],
    'FirebaseDB.FirstRemoved': ['value'],
    'AppTranslator.ErrorOccurred': ['message'],
    'FloatingWindow.BubbleMoved': ['x', 'y'],
    'FloatingWindow.FloatingMoved': ['component', 'x', 'y'],
    'FloatingWindow.OverlayPermissionChanged': ['granted'],
    'DeviceInfo.BatteryChanged': ['level', 'isCharging']
  };

  function fire(c, event, args) {
    var st = current;
    if (!st || !c) return;
    var b = st.events[c.name + '.' + event];
    var generic = st.events['any:' + c.type + '.' + event];
    if (!b && !generic) return;
    var names = EVENT_PARAMS[c.type + '.' + event] || EVENT_PARAMS[event] || [];
    if (b) runEvent(st, b, names, args, null);
    if (generic) runEvent(st, generic, ['component', 'notAlreadyHandled'].concat(names), [c, !b].concat(args), c);
  }

  function runEvent(st, b, names, args) {
    var env = {};
    names.forEach(function(n, i) { env[n] = args[i]; });
    try { execStatements(st, inputBlock(b, 'statement', 'DO'), env); }
    catch (e) { reportError(e); }
  }

  function reportError(e) {
    if (e instanceof ScreenSwitch) return;
    if (e instanceof SimError) log(fmt(T.runtimeError, e.message), true);
    else if (e instanceof LoopLimit) log(T.loopLimit, true);
    else { log(fmt(T.runtimeError, e && e.message || e), true); if (window.console) console.error(e);
      try { if (window.top !== window && window.top.CapForgeConsole) window.top.CapForgeConsole.add('Error', fmt(T.runtimeError, e && e.message || e)); } catch (e2) {} }
  }
  function ScreenSwitch() {}
  function LoopLimit() {}

  function lookup(st, env, name) {
    var n = String(name);
    if (n.indexOf('global ') === 0) return st.globals[n.substring(7)];
    var e = env;
    while (e) {
      if (Object.prototype.hasOwnProperty.call(e, n)) return e[n];
      e = e.__parent;
    }
    if (Object.prototype.hasOwnProperty.call(st.globals, n)) return st.globals[n];
    throw new SimError(n + '?');
  }
  function assign(st, env, name, value) {
    var n = String(name);
    if (n.indexOf('global ') === 0) { st.globals[n.substring(7)] = value; return; }
    var e = env;
    while (e) {
      if (Object.prototype.hasOwnProperty.call(e, n)) { e[n] = value; return; }
      e = e.__parent;
    }
    st.globals[n] = value;
  }
  function scope(parent) { return {__parent: parent}; }

  function execStatements(st, b, env) {
    while (b) {
      if (b.getAttribute('disabled') !== 'true') execBlock(st, b, env);
      b = nextBlock(b);
    }
  }

  var loopCount = 0;
  function tick() { if (++loopCount > 100000) { loopCount = 0; throw new LoopLimit(); } }

  function V(st, b, name, env) { return evalValue(st, inputBlock(b, 'value', name), env); }
  function S(st, b, name, env) { execStatements(st, inputBlock(b, 'statement', name), env); }

  function execBlock(st, b, env) {
    var type = b.getAttribute('type');
    var m = mutation(b);
    switch (type) {
      case 'controls_if': {
        var elseif = Number(m.getAttribute('elseif') || 0);
        for (var i = 0; i <= elseif; i++) {
          if (bool(V(st, b, 'IF' + i, env))) { S(st, b, 'DO' + i, scope(env)); return; }
        }
        if (m.getAttribute('else') === '1') S(st, b, 'ELSE', scope(env));
        return;
      }
      case 'controls_forRange': {
        var v = field(b, 'VAR');
        var from = num(V(st, b, 'START', env)), to = num(V(st, b, 'END', env)), step = num(V(st, b, 'STEP', env));
        if (step === 0) return;
        loopCount = 0;
        try {
          for (var x = from; step > 0 ? x <= to : x >= to; x += step) {
            tick();
            var e1 = scope(env); e1[v] = x;
            S(st, b, 'DO', e1);
          }
        } catch (s) { if (!(s instanceof StopLoop)) throw s; }
        return;
      }
      case 'controls_forEach': {
        var v2 = field(b, 'VAR');
        var list = V(st, b, 'LIST', env);
        if (!isList(list)) throw new SimError(show(list) + ' ≠ lista');
        try {
          list.slice().forEach(function(item) {
            var e2 = scope(env); e2[v2] = item;
            S(st, b, 'DO', e2);
          });
        } catch (s2) { if (!(s2 instanceof StopLoop)) throw s2; }
        return;
      }
      case 'controls_while': {
        loopCount = 0;
        try {
          while (bool(V(st, b, 'TEST', env))) { tick(); S(st, b, 'DO', scope(env)); }
        } catch (s3) { if (!(s3 instanceof StopLoop)) throw s3; }
        return;
      }
      case 'controls_break': throw new StopLoop();
      case 'controls_eval_but_ignore': V(st, b, 'VALUE', env); return;
      case 'controls_openAnotherScreen':
        openLater(str(V(st, b, 'SCREEN', env)), '');
        return;
      case 'controls_openAnotherScreenWithStartValue':
        openLater(str(V(st, b, 'SCREENNAME', env)), V(st, b, 'STARTVALUE', env));
        return;
      case 'controls_closeScreen':
      case 'controls_closeScreenWithValue':
      case 'controls_closeScreenWithPlainText': {
        var result = type === 'controls_closeScreen' ? '' : V(st, b, type === 'controls_closeScreenWithValue' ? 'SCREEN' : 'TEXT', env);
        closeLater(result);
        return;
      }
      case 'controls_closeApplication':
        closeLater('', true);
        return;
      case 'lexical_variable_set':
        assign(st, env, field(b, 'VAR'), V(st, b, 'VALUE', env));
        return;
      case 'local_declaration_statement': {
        var e3 = scope(env);
        for (var j = 0; field(b, 'VAR' + j) !== null; j++) e3[field(b, 'VAR' + j)] = V(st, b, 'DECL' + j, env);
        S(st, b, 'STACK', e3);
        return;
      }
      case 'component_set_get': {
        var comp = m.getAttribute('is_generic') === 'true' ? V(st, b, 'COMPONENT', env) : st.comps[m.getAttribute('instance_name')];
        setProperty(st, comp, m.getAttribute('property_name'), V(st, b, 'VALUE', env));
        return;
      }
      case 'component_method':
        callMethod(st, b, env);
        return;
      case 'procedures_callnoreturn':
        callProc(st, b, env);
        return;
      case 'text_add': // not a standard block; ignore gracefully
      default:
        // Value blocks used as statements are evaluated and the result ignored.
        if (/^(lists_add_items|lists_insert_item|lists_replace_item|lists_remove_item|lists_append_list|dictionaries_set_pair)$/.test(type)) {
          evalValue(st, b, env);
          return;
        }
        log(fmt(T.unsupportedBlock, type), true);
    }
  }

  function openLater(name, startValue) {
    var from = current;
    setTimeout(function() {
      if (current !== from) return;
      screenStack.push(from.name);
      openScreen(name, startValue);
    }, 0);
    throw new ScreenSwitch();
  }
  function closeLater(result, app) {
    var from = current;
    setTimeout(function() {
      if (current !== from) return;
      if (app || !screenStack.length) {
        stopScreen(from);
        screenStack = [];
        openScreen($('screenSel').options[0].value, '');
        return;
      }
      var back = screenStack.pop();
      openScreen(back, '');
      fire(current.form, 'OtherScreenClosed', [from.name, result]);
    }, 0);
    throw new ScreenSwitch();
  }

  function callProc(st, b, env) {
    var name = field(b, 'PROCNAME');
    var def = st.procs[name];
    if (!def) throw new SimError(name + '?');
    var argNames = kids(mutation(def), 'arg').map(function(a) { return a.getAttribute('name'); });
    var e = scope(null);
    argNames.forEach(function(n, i) { e[n] = V(st, b, 'ARG' + i, env); });
    if (def.getAttribute('type') === 'procedures_defreturn') return V(st, def, 'RETURN', e);
    S(st, def, 'STACK', e);
    return undefined;
  }

  function args(st, b, env) {
    var max = -1;
    for (var n = b.firstElementChild; n; n = n.nextElementSibling) {
      var mm = /^ARG(\d+)$/.exec(n.getAttribute('name') || '');
      if (n.tagName.toLowerCase() === 'value' && mm) max = Math.max(max, Number(mm[1]));
    }
    var out = [];
    for (var i = 0; i <= max; i++) out.push(V(st, b, 'ARG' + i, env));
    return out;
  }

  function repeated(st, b, prefix, env) {
    var out = [];
    for (var i = 0; ; i++) {
      var v = child(b, 'value', prefix + i);
      if (!v) {
        var count = Number(mutation(b).getAttribute('items') || 0);
        if (i < count) { out.push(undefined); continue; }
        break;
      }
      out.push(evalValue(st, child(v, 'block'), env));
    }
    return out;
  }

  function evalValue(st, b, env) {
    if (!b) return undefined;
    var type = b.getAttribute('type');
    var m = mutation(b);
    var A, B;
    switch (type) {
      // logic
      case 'logic_boolean': case 'logic_false': return field(b, 'BOOL') === 'TRUE';
      case 'logic_negate': return !bool(V(st, b, 'BOOL', env));
      case 'logic_compare':
        A = V(st, b, 'A', env); B = V(st, b, 'B', env);
        return field(b, 'OP') === 'NEQ' ? !equal(A, B) : equal(A, B);
      case 'logic_operation': {
        var and = field(b, 'OP') === 'AND';
        var items = [inputBlock(b, 'value', 'A'), inputBlock(b, 'value', 'B')];
        for (var k = 2; child(b, 'value', 'BOOL' + k); k++) items.push(inputBlock(b, 'value', 'BOOL' + k));
        for (var q = 0; q < items.length; q++) {
          var r = bool(evalValue(st, items[q], env));
          if (and && !r) return false;
          if (!and && r) return true;
        }
        return and;
      }
      // control
      case 'controls_choose': return bool(V(st, b, 'TEST', env)) ? V(st, b, 'THENRETURN', env) : V(st, b, 'ELSERETURN', env);
      case 'controls_do_then_return': S(st, b, 'STM', scope(env)); return V(st, b, 'VALUE', env);
      case 'controls_getStartValue': return st.startValue === undefined ? '' : st.startValue;
      case 'controls_getPlainStartText': return str(st.startValue || '');
      // math
      case 'math_number': return Number(field(b, 'NUM'));
      case 'math_number_radix': return parseInt(field(b, 'NUM'), {DEC: 10, BIN: 2, OCT: 8, HEX: 16}[field(b, 'OP')] || 10);
      case 'math_compare': {
        A = V(st, b, 'A', env); B = V(st, b, 'B', env);
        var op = field(b, 'OP');
        if (op === 'EQ') return equal(A, B);
        if (op === 'NEQ') return !equal(A, B);
        A = num(A); B = num(B);
        return op === 'LT' ? A < B : op === 'LTE' ? A <= B : op === 'GT' ? A > B : A >= B;
      }
      case 'math_add': return repeated(st, b, 'NUM', env).reduce(function(s, v) { return s + num(v === undefined ? 0 : v); }, 0);
      case 'math_multiply': return repeated(st, b, 'NUM', env).reduce(function(s, v) { return s * num(v === undefined ? 1 : v); }, 1);
      case 'math_subtract': return num(V(st, b, 'A', env)) - num(V(st, b, 'B', env));
      case 'math_division': return num(V(st, b, 'A', env)) / num(V(st, b, 'B', env));
      case 'math_power': return Math.pow(num(V(st, b, 'A', env)), num(V(st, b, 'B', env)));
      case 'math_random_int': {
        var lo = Math.ceil(num(V(st, b, 'FROM', env))), hi = Math.floor(num(V(st, b, 'TO', env)));
        if (lo > hi) { var tmp = lo; lo = hi; hi = tmp; }
        return lo + Math.floor(Math.random() * (hi - lo + 1));
      }
      case 'math_random_float': return Math.random();
      case 'math_random_set_seed': return undefined;
      case 'math_single': case 'math_abs': case 'math_neg': case 'math_round': case 'math_ceiling': case 'math_floor': {
        var n = num(V(st, b, 'NUM', env));
        switch (field(b, 'OP')) {
          case 'ROOT': return Math.sqrt(n);
          case 'ABS': return Math.abs(n);
          case 'NEG': return -n;
          case 'LN': return Math.log(n);
          case 'EXP': return Math.exp(n);
          case 'ROUND': return Math.round(n);
          case 'CEILING': return Math.ceil(n);
          case 'FLOOR': return Math.floor(n);
        }
        return n;
      }
      case 'math_divide': {
        var d1 = num(V(st, b, 'DIVIDEND', env)), d2 = num(V(st, b, 'DIVISOR', env));
        var dop = field(b, 'OP');
        if (dop === 'MODULO') return ((d1 % d2) + d2) % d2;
        if (dop === 'REMAINDER') return d1 % d2;
        return Math.trunc(d1 / d2);
      }
      case 'math_trig': case 'math_cos': case 'math_tan': {
        var tn = num(V(st, b, 'NUM', env)), rad = Math.PI / 180;
        switch (field(b, 'OP')) {
          case 'SIN': return Math.sin(tn * rad);
          case 'COS': return Math.cos(tn * rad);
          case 'TAN': return Math.tan(tn * rad);
          case 'ASIN': return Math.asin(tn) / rad;
          case 'ACOS': return Math.acos(tn) / rad;
          case 'ATAN': return Math.atan(tn) / rad;
        }
        return tn;
      }
      case 'math_atan2': return Math.atan2(num(V(st, b, 'Y', env)), num(V(st, b, 'X', env))) * 180 / Math.PI;
      case 'math_convert_angles': {
        var an = num(V(st, b, 'NUM', env));
        return field(b, 'OP') === 'RADIANS_TO_DEGREES' ? an * 180 / Math.PI : an * Math.PI / 180;
      }
      case 'math_format_as_decimal': return num(V(st, b, 'NUM', env)).toFixed(Math.max(0, num(V(st, b, 'PLACES', env))));
      case 'math_is_a_number': {
        var val = V(st, b, 'NUM', env);
        return !isList(val) && !isNaN(toNum(val));
      }
      case 'math_on_list': {
        var vals = repeated(st, b, 'NUM', env).map(num);
        return field(b, 'OP') === 'MIN' ? Math.min.apply(null, vals) : Math.max.apply(null, vals);
      }
      case 'math_on_list2': {
        var lst = V(st, b, 'LIST', env).map(num);
        switch (field(b, 'OP')) {
          case 'AVG': return lst.reduce(function(a, c) { return a + c; }, 0) / lst.length;
          case 'MIN': return Math.min.apply(null, lst);
          case 'MAX': return Math.max.apply(null, lst);
        }
        return 0;
      }
      // text
      case 'text': return textEscapes(field(b, 'TEXT') || '');
      case 'text_join': return repeated(st, b, 'ADD', env).map(str).join('');
      case 'text_length': return str(V(st, b, 'VALUE', env)).length;
      case 'text_isEmpty': return str(V(st, b, 'VALUE', env)).length === 0;
      case 'text_compare': {
        var t1 = str(V(st, b, 'TEXT1', env)), t2 = str(V(st, b, 'TEXT2', env));
        switch (field(b, 'OP')) {
          case 'LT': return t1 < t2;
          case 'GT': return t1 > t2;
          case 'NEQ': return t1 !== t2;
        }
        return t1 === t2;
      }
      case 'text_trim': return str(V(st, b, 'TEXT', env)).trim();
      case 'text_changeCase': {
        var tc = str(V(st, b, 'TEXT', env));
        return field(b, 'OP') === 'UPCASE' ? tc.toUpperCase() : tc.toLowerCase();
      }
      case 'text_starts_at': {
        var i1 = str(V(st, b, 'TEXT', env)).indexOf(str(V(st, b, 'PIECE', env)));
        return i1 + 1;
      }
      case 'text_contains': {
        var hay = str(V(st, b, 'TEXT', env));
        var piece = V(st, b, 'PIECE', env);
        var cop = field(b, 'OP') || 'CONTAINS';
        if (cop === 'CONTAINS') return hay.indexOf(str(piece)) >= 0;
        var pieces = isList(piece) ? piece.map(str) : [str(piece)];
        return cop === 'CONTAINS_ANY' ? pieces.some(function(x) { return hay.indexOf(x) >= 0; })
          : pieces.every(function(x) { return hay.indexOf(x) >= 0; });
      }
      case 'text_split': {
        var ts = str(V(st, b, 'TEXT', env)), at = V(st, b, 'AT', env);
        switch (field(b, 'OP')) {
          case 'SPLITATFIRST': {
            var pos = ts.indexOf(str(at));
            return pos < 0 ? [ts] : [ts.substring(0, pos), ts.substring(pos + str(at).length)];
          }
          case 'SPLITATANY': {
            var seps = (isList(at) ? at : [at]).map(str).filter(Boolean);
            if (!seps.length) return [ts];
            return ts.split(new RegExp(seps.map(function(s) { return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'); }).join('|')));
          }
          case 'SPLITATFIRSTOFANY': {
            var best = -1, len = 0;
            (isList(at) ? at : [at]).map(str).forEach(function(s) {
              var p2 = ts.indexOf(s);
              if (s && p2 >= 0 && (best < 0 || p2 < best)) { best = p2; len = s.length; }
            });
            return best < 0 ? [ts] : [ts.substring(0, best), ts.substring(best + len)];
          }
        }
        return str(at) === '' ? ts.split('') : ts.split(str(at));
      }
      case 'text_split_at_spaces': return str(V(st, b, 'TEXT', env)).trim().split(/\s+/).filter(Boolean);
      case 'text_segment': {
        var sg = str(V(st, b, 'TEXT', env));
        var start = num(V(st, b, 'START', env)) - 1;
        return sg.substr(start, num(V(st, b, 'LENGTH', env)));
      }
      case 'text_replace_all': return str(V(st, b, 'TEXT', env)).split(str(V(st, b, 'SEGMENT', env))).join(str(V(st, b, 'REPLACEMENT', env)));
      case 'text_reverse': return str(V(st, b, 'VALUE', env)).split('').reverse().join('');
      case 'obfuscated_text': return field(b, 'TEXT') || '';
      // dictionaries
      case 'pair': return {__pair: [str(V(st, b, 'KEY', env)), V(st, b, 'VALUE', env)]};
      case 'dictionaries_create_with': {
        var nd = newDict();
        repeated(st, b, 'ADD', env).forEach(function(pr) { if (pr && pr.__pair) nd.map[pr.__pair[0]] = pr.__pair[1]; });
        return nd;
      }
      case 'dictionaries_lookup': {
        var dl = V(st, b, 'DICT', env), dk = str(V(st, b, 'KEY', env));
        return isDict(dl) && Object.prototype.hasOwnProperty.call(dl.map, dk) ? dl.map[dk] : V(st, b, 'NOTFOUND', env);
      }
      case 'dictionaries_set_pair': {
        var ds = V(st, b, 'DICT', env);
        if (isDict(ds)) ds.map[str(V(st, b, 'KEY', env))] = V(st, b, 'VALUE', env);
        return undefined;
      }
      case 'dictionaries_getters': {
        var dg = V(st, b, 'DICT', env);
        if (!isDict(dg)) return [];
        return field(b, 'OP') === 'VALUES' ? Object.keys(dg.map).map(function(k) { return dg.map[k]; }) : Object.keys(dg.map);
      }
      case 'dictionaries_is_key_in': {
        var dh = V(st, b, 'DICT', env);
        return isDict(dh) && Object.prototype.hasOwnProperty.call(dh.map, str(V(st, b, 'KEY', env)));
      }
      case 'dictionaries_length': { var dn = V(st, b, 'DICT', env); return isDict(dn) ? Object.keys(dn.map).length : 0; }
      // lists
      case 'lists_create_with': return repeated(st, b, 'ADD', env).map(function(v) { return v === undefined ? '' : v; });
      case 'lists_add_items': {
        var la = V(st, b, 'LIST', env);
        repeated(st, b, 'ITEM', env).forEach(function(v) { la.push(v); });
        return undefined;
      }
      case 'lists_append_list': {
        var l0 = V(st, b, 'LIST0', env), l1 = V(st, b, 'LIST1', env);
        l1.forEach(function(v) { l0.push(v); });
        return undefined;
      }
      case 'lists_is_in': return V(st, b, 'LIST', env).some(function(v) { return equal(v, V(st, b, 'ITEM', env)); });
      case 'lists_length': return listArg(V(st, b, 'LIST', env)).length;
      case 'lists_is_empty': return listArg(V(st, b, 'LIST', env)).length === 0;
      case 'lists_is_list': return isList(V(st, b, 'ITEM', env));
      case 'lists_pick_random_item': {
        var lp = listArg(V(st, b, 'LIST', env));
        return lp[Math.floor(Math.random() * lp.length)];
      }
      case 'lists_position_in': {
        var item = V(st, b, 'ITEM', env), lpos = listArg(V(st, b, 'LIST', env));
        for (var z = 0; z < lpos.length; z++) if (equal(lpos[z], item)) return z + 1;
        return 0;
      }
      case 'lists_select_item': {
        var ls = listArg(V(st, b, 'LIST', env)), idx = num(V(st, b, 'NUM', env));
        if (idx < 1 || idx > ls.length) throw new SimError('índice ' + idx + ' (1..' + ls.length + ')');
        return ls[idx - 1];
      }
      case 'lists_insert_item': {
        var li = listArg(V(st, b, 'LIST', env));
        li.splice(num(V(st, b, 'INDEX', env)) - 1, 0, V(st, b, 'ITEM', env));
        return undefined;
      }
      case 'lists_replace_item': {
        var lr = listArg(V(st, b, 'LIST', env)), ir = num(V(st, b, 'NUM', env));
        if (ir < 1 || ir > lr.length) throw new SimError('índice ' + ir);
        lr[ir - 1] = V(st, b, 'ITEM', env);
        return undefined;
      }
      case 'lists_remove_item': {
        var lrm = listArg(V(st, b, 'LIST', env)), irm = num(V(st, b, 'INDEX', env));
        if (irm < 1 || irm > lrm.length) throw new SimError('índice ' + irm);
        lrm.splice(irm - 1, 1);
        return undefined;
      }
      case 'lists_copy': return JSON.parse(JSON.stringify(listArg(V(st, b, 'LIST', env))));
      case 'lists_reverse': return listArg(V(st, b, 'LIST', env)).slice().reverse();
      case 'lists_join_with_separator': return listArg(V(st, b, 'LIST', env)).map(str).join(str(V(st, b, 'SEPARATOR', env)));
      case 'lists_to_csv_row': return listArg(V(st, b, 'LIST', env)).map(function(v) { return '"' + str(v).replace(/"/g, '""') + '"'; }).join(',');
      case 'lists_from_csv_row': return str(V(st, b, 'TEXT', env)).split(',').map(function(s) { return s.replace(/^"|"$/g, ''); });
      case 'lists_slice': {
        var lsl = listArg(V(st, b, 'LIST', env));
        return lsl.slice(num(V(st, b, 'INDEX1', env)) - 1, num(V(st, b, 'INDEX2', env)) - 1);
      }
      case 'lists_sort': return listArg(V(st, b, 'LIST', env)).slice().sort(compareAny);
      // variables and procedures
      case 'lexical_variable_get': return lookup(st, env, field(b, 'VAR'));
      case 'local_declaration_expression': {
        var e4 = scope(env);
        for (var j = 0; field(b, 'VAR' + j) !== null; j++) e4[field(b, 'VAR' + j)] = V(st, b, 'DECL' + j, env);
        return V(st, b, 'RETURN', e4);
      }
      case 'procedures_callreturn': return callProc(st, b, env);
      // colors
      case 'color_make_color': {
        var parts = listArg(V(st, b, 'COLORLIST', env)).map(num);
        var a = parts.length > 3 ? parts[3] : 255;
        return ((a & 255) << 24) | ((parts[0] & 255) << 16) | ((parts[1] & 255) << 8) | (parts[2] & 255);
      }
      case 'color_split_color': {
        var cs = num(V(st, b, 'COLOR', env)) >>> 0;
        return [(cs >>> 16) & 255, (cs >>> 8) & 255, cs & 255, (cs >>> 24) & 255];
      }
      // components
      case 'component_set_get': {
        var comp = m.getAttribute('is_generic') === 'true' ? V(st, b, 'COMPONENT', env) : st.comps[m.getAttribute('instance_name')];
        return getProperty(st, comp, m.getAttribute('property_name'));
      }
      case 'component_component_block': return st.comps[field(b, 'COMPONENT_SELECTOR')];
      case 'component_method': return callMethod(st, b, env);
      case 'helpers_dropdown': return helperValue(field(b, 'OPTION'));
      case 'helpers_assets': return field(b, 'ASSET') || '';
      case 'helpers_screen_names': return field(b, 'SCREEN') || '';
    }
    if (type && type.indexOf('color_') === 0) return parseColor(field(b, 'COLOR'));
    log(fmt(T.unsupportedBlock, type), true);
    return undefined;
  }

  function helperValue(v) {
    if (v === null) return '';
    var n = toNum(v);
    return isNaN(n) ? v : n;
  }

  function compareAny(a, b) {
    var na = toNum(a), nb = toNum(b);
    if (!isNaN(na) && !isNaN(nb)) return na - nb;
    return str(a) < str(b) ? -1 : str(a) > str(b) ? 1 : 0;
  }

  function listArg(v) {
    if (isList(v)) return v;
    throw new SimError(show(v) + ' ≠ lista');
  }

  // ---------------------------------------------------------------- properties
  function setProperty(st, c, prop, value) {
    if (!c) return;
    var p = c.props;
    if (c.sprite) { spriteSet(c, prop, value); return; }
    if (c.type === 'TileMap') { tileSet(c, prop, value); return; }
    if (c.type === 'Canvas' && (prop === 'CameraX' || prop === 'CameraY')) {
      c[prop === 'CameraX' ? 'camX' : 'camY'] = num(value); clampCamera(c); return;
    }
    if (c.type === 'Canvas' && (prop === 'WorldWidth' || prop === 'WorldHeight')) {
      p[prop] = Math.max(0, num(value)); clampCamera(c); return;
    }
    if (c.type === 'Canvas' && prop === 'ActiveLayer') { addLayer(c, value); return; }
    if (c.type === 'Canvas' && (prop === 'PaintColor' || prop === 'BackgroundColor')) {
      p[prop] = typeof value === 'number' ? value : parseColor(value); return;
    }
    if (c.type === 'Canvas' && (prop === 'LineWidth' || prop === 'FontSize' || prop === 'BackgroundImage' || prop === 'TextAlignment')) {
      p[prop] = value; return;
    }
    if (c === st.form || c.type === 'Form') {
      p[prop] = value;
      refreshForm(st.form);
      return;
    }
    if (c.type === 'DeviceInfo' && prop === 'ScreenBrightness') {
      p[prop] = value;
      applyBrightness(st, value);
      return;
    }
    if (MENUS[c.type] && (prop === 'Items' || prop === 'ItemsFromString')) {
      if (prop === 'Items') c.menuItems = isList(value) ? value.slice() : [];
      else { c.menuItems = null; p.ItemsFromString = str(value); }
      if (c.type === 'OptionsMenu' && st.form) renderTitleMenus(st.form, st);
      return;
    }
    switch (prop) {
      case 'Elements':
        c.elements = isList(value) ? value.slice() : [];
        break;
      case 'ElementsFromString':
        c.elements = null;
        p.ElementsFromString = str(value);
        break;
      case 'Visible': case 'Enabled': case 'Checked': case 'On': case 'FontBold': case 'FontItalic':
      case 'TimerEnabled': case 'TimerAlwaysFires': case 'ShowFilterBar': case 'ReadOnly': case 'ThumbEnabled':
        p[prop] = bool(value) ? 'True' : 'False';
        break;
      case 'BackgroundColor': case 'TextColor': case 'BorderColor': case 'ColorLeft': case 'ColorRight':
        p[prop] = typeof value === 'number' ? value : parseColor(value);
        break;
      default:
        p[prop] = value;
    }
    if (c.type === 'Clock') { c.syncTimer(); return; }
    if (c.type === 'OptionsMenu') { if (st.form) renderTitleMenus(st.form, st); return; }
    if (c.type === 'Sound' || c.type === 'Player') {
      if (prop === 'Source') c.audio.src = assetUrl(value);
      if (prop === 'Loop') c.audio.loop = !!value && String(value) !== 'False';
      if (prop === 'Volume') c.audio.volume = Math.max(0, Math.min(1, num(value) / 100));
      return;
    }
    if (prop === 'Url' && c.type === 'WebViewer') p.HomeUrl = value;
    if (c.el) refresh(c);
  }

  // Internet and DeviceInfo read what the browser knows.
  function internetGet(prop) {
    var on = navigator.onLine !== false;
    var cn = navigator.connection || {};
    var type = !on ? 'none' : cn.type === 'wifi' ? 'wifi' : cn.type === 'cellular' ? 'mobile'
        : cn.type === 'ethernet' ? 'ethernet' : 'wifi';
    switch (prop) {
      case 'IsConnected': case 'IsValidated': return on;
      case 'ConnectionType': return type;
      case 'IsWifi': return type === 'wifi';
      case 'IsMobile': return type === 'mobile';
      case 'IsMetered': return !!cn.saveData || type === 'mobile';
      case 'IsRoaming': return false;
      case 'DownloadSpeedKbps': return cn.downlink ? Math.round(cn.downlink * 1000) : 0;
      case 'UploadSpeedKbps': return 0;
      case 'WifiSignalLevel': return type === 'wifi' ? 4 : 0;
      case 'WifiSignalStrength': return type === 'wifi' ? -50 : 0;
      case 'OperatorName': return '';
      case 'MonitorChanges': return true;
    }
    return '';
  }
  var DEVICE_PROPS = ['Manufacturer', 'Brand', 'Model', 'DeviceCode', 'Platform', 'SystemVersion', 'ApiLevel',
    'SecurityPatch', 'IsEmulator', 'ProcessorCores', 'ProcessorArchitecture', 'UptimeSeconds', 'Language',
    'TimeZone', 'BatteryLevel', 'IsCharging', 'ChargingSource', 'BatteryTemperature', 'BatteryVoltage',
    'BatteryHealth', 'BatteryTechnology', 'BatteryCycleCount', 'TotalMemoryMB', 'AvailableMemoryMB',
    'IsLowMemory', 'TotalStorageMB', 'FreeStorageMB', 'ScreenWidthPixels', 'ScreenHeightPixels', 'ScreenDpi',
    'ScreenInches', 'RefreshRate', 'ScreenBrightness'];
  var simStart = Date.now();
  function deviceGet(c, prop) {
    var w = Math.round(screen.width * (window.devicePixelRatio || 1));
    var h = Math.round(screen.height * (window.devicePixelRatio || 1));
    var dpi = Math.round(160 * (window.devicePixelRatio || 1));
    switch (prop) {
      case 'Manufacturer': case 'Brand': return 'CapForge';
      case 'Model': return 'Simulator';
      case 'DeviceCode': return 'web';
      case 'Platform': return 'android';
      case 'SystemVersion': return '16';
      case 'ApiLevel': return 36;
      case 'SecurityPatch': return '';
      case 'IsEmulator': return true;
      case 'ProcessorCores': return navigator.hardwareConcurrency || 4;
      case 'ProcessorArchitecture': return 'web';
      case 'UptimeSeconds': return Math.round((Date.now() - simStart) / 1000);
      case 'Language': return navigator.language || 'pt-BR';
      case 'TimeZone': try { return Intl.DateTimeFormat().resolvedOptions().timeZone; } catch (e) { return ''; }
      case 'BatteryLevel': return c.battery ? Math.round(c.battery.level * 100) : 100;
      case 'IsCharging': return c.battery ? !!c.battery.charging : true;
      case 'ChargingSource': return c.battery && !c.battery.charging ? 'none' : 'ac';
      case 'BatteryTemperature': return 30;
      case 'BatteryVoltage': return 4.2;
      case 'BatteryHealth': return 'good';
      case 'BatteryTechnology': return 'Li-ion';
      case 'BatteryCycleCount': return -1;
      case 'TotalMemoryMB': return (navigator.deviceMemory || 4) * 1024;
      case 'AvailableMemoryMB': return Math.round((navigator.deviceMemory || 4) * 512);
      case 'IsLowMemory': return false;
      case 'TotalStorageMB': return 128 * 1024;
      case 'FreeStorageMB': return 64 * 1024;
      case 'ScreenWidthPixels': return w;
      case 'ScreenHeightPixels': return h;
      case 'ScreenDpi': return dpi;
      case 'ScreenInches': return Math.round(Math.sqrt(w * w + h * h) / dpi * 10) / 10;
      case 'RefreshRate': return 60;
      case 'ScreenBrightness': return c.props.ScreenBrightness === undefined ? -1 : num(c.props.ScreenBrightness);
    }
    return '';
  }
  function deviceMethod(c, method, a) {
    switch (method) {
      case 'Sensors': return ['Accelerometer', 'Gyroscope', 'Magnetometer', 'Light', 'Proximity'];
      case 'HasSensor': return ['accelerometer', 'gyroscope', 'magnetometer', 'compass', 'light', 'proximity'].indexOf(String(a[0] || '').toLowerCase()) >= 0;
      case 'Report':
        return ['Manufacturer', 'Model', 'SystemVersion', 'ProcessorCores', 'TotalMemoryMB', 'BatteryLevel',
          'ScreenWidthPixels', 'ScreenHeightPixels', 'ScreenDpi', 'Language'].map(function(k) {
          return k + ': ' + deviceGet(c, k);
        }).join('\n');
    }
    return null;
  }
  function internetMethod(c, method, a) {
    switch (method) {
      case 'CheckNow':
        fire(c, 'ConnectionChanged', [internetGet('IsConnected'), internetGet('ConnectionType')]);
        return undefined;
      case 'Ping': {
        var url = String(a[0] || '').trim() || 'https://www.google.com';
        var t0 = performance.now();
        fetch(url, {method: 'HEAD', mode: 'no-cors', cache: 'no-store'}).then(function() {
          fire(c, 'PingResult', [url, true, Math.round(performance.now() - t0)]);
        }, function() {
          fire(c, 'PingResult', [url, false, -1]);
        });
        return undefined;
      }
    }
    return null;
  }
  function getProperty(st, c, prop) {
    if (c && c.type === 'DynamicComponents') {
      var ids = Object.keys(c.dyn || {});
      return prop === 'Count' ? ids.length : prop === 'Ids' ? ids : '';
    }
    if (!c) return undefined;
    var p = c.props;
    if (c.type === 'Internet') return internetGet(prop);
    if (c.type === 'DashboardChart' && prop === 'Labels') return c.dash.labels.slice();
    if (c.type === 'DashboardChart' && prop === 'SeriesNames') return c.dash.names.slice();
    if (c.type === 'FloatingWindow' && prop === 'CanDrawOverlays') return false;
    if (c.type === 'FloatingWindow' && prop === 'BubbleVisible') return !!c.bubble;
    if (c.type === 'AppTranslator') { var tv = translatorGet(c, prop); if (tv !== undefined) return tv; }
    if (c.type === 'Imgur' && prop === 'Busy') return !!c.busy;
    if (c.type === 'Imgur' && prop === 'LastLink') return c.lastLink || '';
    if (c.type === 'DeviceInfo' && DEVICE_PROPS.indexOf(prop) >= 0) return deviceGet(c, prop);
    if (c.sprite) return spriteGet(c, prop);
    if (c.type === 'TileMap') { var tmv = tileGet(c, prop); if (tmv !== undefined) return tmv; }
    if (c.type === 'Canvas') {
      var lg = canvasGet(c, prop);
      if (lg !== undefined) return lg;
      if (prop === 'PaintColor') { var pc = parseColor(p.PaintColor); return pc === null ? 0xFF000000 | 0 : pc; }
      if (prop === 'LineWidth') return p.LineWidth === undefined ? 2 : num(p.LineWidth);
    }
    switch (prop) {
      case 'Width': return c.el ? Math.round(c.el.getBoundingClientRect().width) : 0;
      case 'Height': return c.el ? Math.round(c.el.getBoundingClientRect().height) : 0;
      case 'Text':
        if (c.el && (c.el.tagName === 'INPUT' || c.el.tagName === 'TEXTAREA') && c.el.type !== 'range') return c.el.value;
        return p.Text === undefined ? '' : p.Text;
      case 'Elements': return isList(c.elements) ? c.elements : elementsOf(c);
      case 'Items': return MENUS[c.type] ? menuItems(c) : (p.Items === undefined ? '' : p.Items);
      case 'IsOpen': return !!c.open;
      case 'Visible': return p.Visible === undefined ? true : bool(p.Visible);
      case 'Enabled': return p.Enabled === undefined ? true : bool(p.Enabled);
      case 'Checked': case 'On': case 'FontBold': case 'FontItalic': case 'TimerAlwaysFires': return bool(p[prop]);
      case 'TimerEnabled': return p.TimerEnabled === undefined ? true : bool(p.TimerEnabled);
      case 'TimerInterval': return p.TimerInterval === undefined ? 1000 : num(p.TimerInterval);
      case 'ThumbPosition': return p.ThumbPosition === undefined ? 30 : num(p.ThumbPosition);
      case 'MinValue': return p.MinValue === undefined ? 10 : num(p.MinValue);
      case 'MaxValue': return p.MaxValue === undefined ? 50 : num(p.MaxValue);
      case 'SelectionIndex': return p.SelectionIndex === undefined ? 0 : num(p.SelectionIndex);
      case 'Selection': return p.Selection === undefined ? '' : p.Selection;
      case 'BackgroundColor': case 'TextColor': case 'BorderColor': {
        var col = parseColor(p[prop]);
        return col === null ? 0 : col;
      }
      case 'FontSize': return p.FontSize === undefined ? 14 : num(p.FontSize);
    }
    var v = p[prop];
    if (v === 'True') return true;
    if (v === 'False') return false;
    if (v === undefined) return '';
    return v;
  }

  // ---------------------------------------------------------------- methods
  function callMethod(st, b, env) {
    var m = mutation(b);
    var generic = m.getAttribute('is_generic') === 'true';
    var c, a;
    if (generic) {
      c = V(st, b, 'COMPONENT', env);
      a = args(st, b, env);
    } else {
      c = st.comps[m.getAttribute('instance_name')];
      a = args(st, b, env);
    }
    var method = m.getAttribute('method_name');
    var type = m.getAttribute('component_type');
    if (!c) return undefined;
    var special = null;
    if (c.sprite) special = spriteMethod(c, method, a);
    else if (c.type === 'Canvas') special = canvasMethod(c, method, a);
    else if (c.type === 'PhysicsWorld') special = physicsMethod(c, method, a);
    else if (c.type === 'TileMap') special = tileMethod(c, method, a);
    else if (c.type === 'ParallaxLayer' && method === 'ResetDrift') { c.drift = 0; c.lastDrift = 0; return undefined; }
    else if (MENUS[c.type]) special = menuMethod(st, c, method, a);
    else if (c.type === 'DynamicComponents') special = dynamicMethod(st, c, method, a);
    else if (c.type === 'ChatBot') special = chatMethod(c, method, a);
    else if (c.type === 'Arduino') special = arduinoMethod(c, method, a);
    else if (c.type === 'PlayGames') special = playGamesMethod(c, method, a);
    else if (c.type === 'PdfViewer') special = pdfMethod(c, method, a);
    else if (c.type === 'LatexViewer') special = latexMethod(c, method, a);
    else if (c.type === 'YouTubePlayer') special = youTubeMethod(c, method, a);
    else if (c.type === 'DashboardChart') special = dashboardMethod(c, method, a);
    else if (c.type === 'ImageBot') special = imageMethod(c, method, a);
    else if (c.type === 'Internet') special = internetMethod(c, method, a);
    else if (c.type === 'Imgur') special = imgurMethod(c, method, a);
    else if (c.type === 'AppTranslator') special = translatorMethod(st, c, method, a);
    else if (c.type === 'FloatingWindow') special = floatingMethod(st, c, method, a);
    else if (c.type === 'DeviceInfo') special = deviceMethod(c, method, a);
    else if (VISION[c.type]) {
      // ML Kit and Apple Vision run only in the built app.
      toast(T.vision);
      fire(c, 'ErrorOccurred', [T.vision]);
      return undefined;
    }
    if (special !== null) return special;
    switch (type + '.' + method) {
      case 'Notifier.ShowAlert': toast(str(a[0])); return undefined;
      case 'Notifier.ShowMessageDialog':
        dialog({message: str(a[0]), title: str(a[1]), buttons: [{label: str(a[2] || T.ok), action: function() {}}]});
        return undefined;
      case 'Notifier.ShowChooseDialog': {
        var btns = [{label: str(a[2]), action: function(v) { fire(c, 'AfterChoosing', [v]); }},
                    {label: str(a[3]), action: function(v) { fire(c, 'AfterChoosing', [v]); }}];
        if (bool(a[4])) btns.unshift({label: T.cancel, action: function() { fire(c, 'ChoosingCanceled', []); }});
        dialog({message: str(a[0]), title: str(a[1]), buttons: btns});
        return undefined;
      }
      case 'Notifier.ShowTextDialog':
      case 'Notifier.ShowPasswordDialog': {
        var tb = [{label: T.ok, action: function(v) { fire(c, 'AfterTextInput', [v]); }}];
        if (bool(a[2])) tb.unshift({label: T.cancel, action: function() { fire(c, 'TextInputCanceled', []); }});
        dialog({message: str(a[0]), title: str(a[1]), input: true, password: method === 'ShowPasswordDialog', buttons: tb});
        return undefined;
      }
      case 'Notifier.LogInfo': case 'Notifier.LogWarning': case 'Notifier.LogError':
        log(c.name + ': ' + str(a[0]), method !== 'LogInfo');
        try { var con = window.top && window.top.CapForgeConsole;
          if (con && window.top !== window) con.add(method === 'LogError' ? 'Error' : method === 'LogWarning' ? 'Warning' : 'Info', c.name + ': ' + str(a[0]));
        } catch (e) {}
        return undefined;
      case 'Notifier.DismissProgressDialog': case 'Notifier.ShowProgressDialog': return undefined;
      case 'TinyDB.StoreValue':
        localStorage.setItem(tinyKey(c, str(a[0])), JSON.stringify(a[1] === undefined ? '' : a[1]));
        return undefined;
      case 'TinyDB.GetValue': {
        var raw = localStorage.getItem(tinyKey(c, str(a[0])));
        return raw === null ? (a[1] === undefined ? '' : a[1]) : JSON.parse(raw);
      }
      case 'TinyDB.ClearTag': localStorage.removeItem(tinyKey(c, str(a[0]))); return undefined;
      case 'TinyDB.ClearAll': case 'TinyDB.GetTags': {
        var prefix = tinyKey(c, '');
        var keys = [];
        for (var i = 0; i < localStorage.length; i++) {
          var k = localStorage.key(i);
          if (k.indexOf(prefix) === 0) keys.push(k);
        }
        if (method === 'ClearAll') { keys.forEach(function(x) { localStorage.removeItem(x); }); return undefined; }
        return keys.map(function(x) { return x.substring(prefix.length); });
      }
      case 'Clock.Now': case 'Clock.SystemTime': return Date.now();
      case 'Clock.Hour': return new Date(num(a[0])).getHours();
      case 'Clock.Minute': return new Date(num(a[0])).getMinutes();
      case 'Clock.Second': return new Date(num(a[0])).getSeconds();
      case 'Clock.DayOfMonth': return new Date(num(a[0])).getDate();
      case 'Clock.Month': return new Date(num(a[0])).getMonth() + 1;
      case 'Clock.Year': return new Date(num(a[0])).getFullYear();
      case 'Clock.Weekday': return new Date(num(a[0])).getDay() + 1;
      case 'Clock.GetMillis': return num(a[0]);
      case 'Clock.FormatTime': return new Date(num(a[0])).toLocaleTimeString();
      case 'Clock.FormatDate': return new Date(num(a[0])).toLocaleDateString();
      case 'Clock.FormatDateTime': return new Date(num(a[0])).toLocaleString();
      case 'Clock.AddSeconds': return num(a[0]) + num(a[1]) * 1000;
      case 'Clock.AddMinutes': return num(a[0]) + num(a[1]) * 60000;
      case 'Clock.AddHours': return num(a[0]) + num(a[1]) * 3600000;
      case 'Clock.AddDays': return num(a[0]) + num(a[1]) * 86400000;
      case 'Clock.Duration': return num(a[1]) - num(a[0]);
      case 'TextToSpeech.Speak':
        if (window.speechSynthesis) {
          var u = new SpeechSynthesisUtterance(str(a[0]));
          u.onend = function() { fire(c, 'AfterSpeaking', [true]); };
          window.speechSynthesis.speak(u);
        }
        return undefined;
      case 'Sound.Play': case 'Player.Start':
        if (!c.audio.src && c.props.Source) c.audio.src = assetUrl(c.props.Source);
        // A Player that was paused carries on where it stopped, like on the phone.
        if (c.type === 'Sound' || c.audio.ended || !c.audio.currentTime) c.audio.currentTime = 0;
        c.audio.play().catch(function() {});
        return undefined;
      case 'Sound.Stop': case 'Player.Stop': c.audio.pause(); c.audio.currentTime = 0; return undefined;
      case 'Sound.Pause': case 'Player.Pause': c.audio.pause(); return undefined;
      case 'Sound.Resume': c.audio.play().catch(function() {}); return undefined;
      case 'Sound.Vibrate': case 'Player.Vibrate':
        if (navigator.vibrate) navigator.vibrate(num(a[0]));
        return undefined;
      case 'TextBox.HideKeyboard': case 'PasswordTextBox.HideKeyboard': if (c.el) c.el.blur(); return undefined;
      case 'TextBox.RequestFocus': case 'PasswordTextBox.RequestFocus': if (c.el) c.el.focus(); return undefined;
      case 'ListPicker.Open': openPicker(c); return undefined;
      case 'WebViewer.GoToUrl': setProperty(st, c, 'HomeUrl', str(a[0])); return undefined;
      case 'WebViewer.GoHome': return undefined;
      case 'WebViewer.LoadHtml':
        if (c.el) { c.el.removeAttribute('src'); c.el.setAttribute('data-url', ''); c.el.srcdoc = str(a[0]); }
        fire(c, 'PageLoaded', ['']);
        return undefined;
      case 'WebViewer.OpenExternally':
        if (/^(https?|mailto|tel):/i.test(str(a[0]))) window.open(str(a[0]), '_blank', 'noopener');
        return undefined;
      case 'WebViewer.EvaluateJavaScript':
        // The page runs in a sandboxed frame, so its result can't be read here.
        fire(c, 'JavaScriptResult', ['']);
        return undefined;
      case 'Translator.RequestTranslation': {
        // MyMemory, free and with no key, as the app uses by default.
        var langs = str(a[0]).split('-'), from = langs.length === 2 ? langs[0] : 'Autodetect';
        var to = langs.length === 2 ? langs[1] : langs[0];
        var url = 'https://api.mymemory.translated.net/get?q=' + encodeURIComponent(str(a[1]))
            + '&langpair=' + encodeURIComponent(from + '|' + to)
            + (c.props.Email ? '&de=' + encodeURIComponent(c.props.Email) : '');
        fetch(url).then(function(r) { return r.json(); }).then(function(j) {
          var code = Number(j.responseStatus) || 400;
          var text = j.responseData && j.responseData.translatedText || '';
          if (code === 200) {
            var tmp = document.createElement('textarea');
            tmp.innerHTML = text;
            text = tmp.value;
          }
          fire(c, 'GotTranslation', [String(code), code === 200 ? text : (j.responseDetails || text)]);
        }).catch(function(e) { fire(c, 'GotTranslation', ['400', 'Error Fetching Translation: ' + e.message]); });
        return undefined;
      }
      case 'Regression.CalculateLineOfBestFitValue': {
        var xs = (a[0] || []).map(toNum), ys = (a[1] || []).map(toNum), n = Math.min(xs.length, ys.length);
        if (n < 2) return 0;
        var sx = 0, sy = 0, sxy = 0, sxx = 0, syy = 0;
        for (var ri = 0; ri < n; ri++) {
          sx += xs[ri]; sy += ys[ri]; sxy += xs[ri] * ys[ri]; sxx += xs[ri] * xs[ri]; syy += ys[ri] * ys[ri];
        }
        var slope = (n * sxy - sx * sy) / (n * sxx - sx * sx), icpt = (sy - slope * sx) / n;
        var corr = (n * sxy - sx * sy) / Math.sqrt((n * sxx - sx * sx) * (n * syy - sy * sy));
        var preds = xs.slice(0, n).map(function(x) { return slope * x + icpt; });
        var what = String(a[2]);
        if (what === 'Slope') return slope;
        if (what === 'Yintercept') return icpt;
        if (what === 'CorCoef') return corr;
        if (what === 'Predictions') return preds;
        return {slope: slope, Yintercept: icpt, 'correlation coefficient': corr, predictions: preds};
      }
      case 'AnomalyDetection.DetectAnomalies': {
        var vals = (a[0] || []).map(toNum), thr = toNum(a[1]);
        var mean = vals.reduce(function(t, v) { return t + v; }, 0) / (vals.length || 1);
        var sd = Math.sqrt(vals.reduce(function(t, v) { return t + (v - mean) * (v - mean); }, 0) / (vals.length || 1));
        var out = [];
        vals.forEach(function(v, i) { if (sd > 0 && Math.abs((v - mean) / sd) > thr) out.push([i + 1, v]); });
        return out;
      }
      case 'EnhancedDB.InitializeDB': case 'EnhancedDB.SetTable': case 'EnhancedDB.SetValue':
      case 'EnhancedDB.GetValue': case 'EnhancedDB.Exists': case 'EnhancedDB.GetAllKeys':
      case 'EnhancedDB.Count': case 'EnhancedDB.Remove': case 'EnhancedDB.ClearDB':
      case 'EnhancedDB.GetTables': case 'EnhancedDB.DeleteTable': case 'EnhancedDB.ExportDB':
      case 'EnhancedDB.ImportDB':
        return enhancedDb(c, method, a);
      case 'FirebaseDB.StoreValue':
        fbRequest(c, 'PUT', str(a[0]), JSON.stringify(a[1] === undefined ? '' : a[1]))
            .catch(function(e) { fbFail(c, e); });
        return undefined;
      case 'FirebaseDB.GetValue': {
        var tagG = str(a[0]), dflt = a[1];
        fbRequest(c, 'GET', tagG).then(function(v) {
          fire(c, 'GotValue', [tagG, v === null ? dflt : fbDecode(v)]);
        }, function(e) { fbFail(c, e); });
        return undefined;
      }
      case 'FirebaseDB.ClearTag':
        fbRequest(c, 'DELETE', str(a[0])).catch(function(e) { fbFail(c, e); });
        return undefined;
      case 'FirebaseDB.GetTagList':
        fbRequest(c, 'GET', null, undefined, 'shallow=true').then(function(v) {
          fire(c, 'TagList', [v && typeof v === 'object' ? Object.keys(v) : []]);
        }, function(e) { fbFail(c, e); });
        return undefined;
      case 'FirebaseDB.AppendValue': case 'FirebaseDB.RemoveFirst': {
        var tagA = str(a[0]), item = a[1];
        fbRequest(c, 'GET', tagA).then(function(v) {
          var list = v === null ? [] : fbDecode(v);
          if (!Array.isArray(list)) throw new Error('The value of ' + tagA + ' is not a list.');
          var first;
          if (method === 'AppendValue') list.push(item); else first = list.shift();
          return fbRequest(c, 'PUT', tagA, JSON.stringify(list)).then(function() {
            if (method === 'RemoveFirst') fire(c, 'FirstRemoved', [first === undefined ? '' : first]);
          });
        }).catch(function(e) { fbFail(c, e); });
        return undefined;
      }
      case 'FirebaseDB.Unauthenticate': c.fbToken = null; c.props.UserId = ''; return undefined;
      case 'Form.HideKeyboard': if (document.activeElement) document.activeElement.blur(); return undefined;
    }
    log(fmt(T.unsupportedMethod, type, method), true);
    return undefined;
  }

  // ---------------------------------------------------------------- canvas, sprites, physics
  var SPRITES = {Ball: 1, ImageSprite: 1};

  function buildCanvas(st, c) {
    var el = document.createElement('div');
    el.className = 'c cf-canvas';
    el.style.position = 'relative';
    el.style.touchAction = 'none';
    el.style.overflow = 'hidden';
    if (!c.props.Height) el.style.height = '200px';
    if (!c.props.Width) el.style.alignSelf = 'stretch';
    var cv = document.createElement('canvas');
    cv.style.display = 'block';
    cv.style.width = '100%';
    cv.style.height = '100%';
    el.appendChild(cv);
    c.el = el;
    c.cv = cv;
    c.ctx = cv.getContext('2d');
    c.paint = document.createElement('canvas');
    c.layers = [{name: 'base', cv: c.paint, visible: true, alpha: 1}];
    c.active = 0;
    c.undo = []; c.redo = [];
    c.sprites = [];
    c.w = 0; c.h = 0;
    c.camX = 0; c.camY = 0; c.follow = null;
    c.ensureSize = function() {
      var r = el.getBoundingClientRect();
      var w = Math.max(1, Math.round(r.width)), h = Math.max(1, Math.round(r.height));
      if (w === c.w && h === c.h) return;
      c.layers.forEach(function(L) {
        var nu = document.createElement('canvas');
        nu.width = w; nu.height = h;
        if (c.w && c.h) nu.getContext('2d').drawImage(L.cv, 0, 0);
        L.cv = nu;
      });
      c.paint = c.layers[c.active].cv;
      cv.width = w; cv.height = h;
      c.w = w; c.h = h;
    };
    function pos(e) {
      var r = cv.getBoundingClientRect();
      return [e.clientX - r.left + c.camX, e.clientY - r.top + c.camY];
    }
    var drag = null;
    cv.addEventListener('pointerdown', function(e) {
      cv.setPointerCapture && cv.setPointerCapture(e.pointerId);
      var p = pos(e);
      drag = {sx: p[0], sy: p[1], px: p[0], py: p[1], moved: false, hit: spritesAt(c, p[0], p[1])};
      c.inStroke = true; c.strokeSnap = false;
      drag.hit.forEach(function(s) { fire(s, 'TouchDown', [p[0], p[1]]); });
      fire(c, 'TouchDown', [p[0], p[1]]);
    });
    cv.addEventListener('pointermove', function(e) {
      if (!drag) return;
      var p = pos(e);
      if (Math.abs(p[0] - drag.sx) + Math.abs(p[1] - drag.sy) > 2) drag.moved = true;
      if (!drag.moved) return;
      var any = drag.hit.length > 0;
      drag.hit.forEach(function(s) { fire(s, 'Dragged', [drag.sx, drag.sy, drag.px, drag.py, p[0], p[1]]); });
      fire(c, 'Dragged', [drag.sx, drag.sy, drag.px, drag.py, p[0], p[1], any]);
      drag.px = p[0]; drag.py = p[1];
    });
    function up(e) {
      if (!drag) return;
      var p = pos(e);
      spritesAt(c, p[0], p[1]).forEach(function(s) { fire(s, 'TouchUp', [p[0], p[1]]); });
      fire(c, 'TouchUp', [p[0], p[1]]);
      if (!drag.moved) {
        var hit = spritesAt(c, p[0], p[1]);
        hit.forEach(function(s) { fire(s, 'Touched', [p[0], p[1]]); });
        fire(c, 'Touched', [p[0], p[1], hit.length > 0]);
      }
      drag = null;
      c.inStroke = false;
    }
    cv.addEventListener('pointerup', up);
    cv.addEventListener('pointercancel', function() { drag = null; c.inStroke = false; });
    c.loop = function() {
      if (current !== st) return;
      c.ensureSize();
      stepSprites(c);
      drawCanvas(c);
      c.raf = requestAnimationFrame(c.loop);
    };
    c.stop = function() { if (c.raf) cancelAnimationFrame(c.raf); c.raf = null; };
    setTimeout(function() { if (!c.raf && current === st) c.raf = requestAnimationFrame(c.loop); }, 0);
  }

  function canvasColor(v, dflt) {
    var col = parseColor(v);
    return col === null ? dflt : css(col);
  }

  function drawCanvas(c) {
    var ctx = c.ctx, p = c.props;
    ctx.clearRect(0, 0, c.w, c.h);
    var bg = parseColor(p.BackgroundColor);
    ctx.fillStyle = bg === null ? '#ffffff' : css(bg);
    if (bg === null || (bg >>> 0) !== 0) ctx.fillRect(0, 0, c.w, c.h);
    if (p.BackgroundImage) {
      if (!c.bgImg || c.bgSrc !== p.BackgroundImage) {
        c.bgImg = new Image(); c.bgSrc = p.BackgroundImage; c.bgImg.src = assetUrl(p.BackgroundImage);
      }
      if (c.bgImg.complete && c.bgImg.naturalWidth) ctx.drawImage(c.bgImg, 0, 0, c.w, c.h);
    }
    updateFollow(c);
    parallaxOf(c).forEach(function(l) { drawParallax(l, c, ctx); });
    drawLayers(c, ctx);
    ctx.save();
    ctx.translate(-Math.round(c.camX), -Math.round(c.camY));
    mapsOf(c).forEach(function(m) { drawTileMap(m, c, ctx); });
    c.sprites.slice().sort(function(a, b) { return num(a.props.Z || 1) - num(b.props.Z || 1); })
      .forEach(function(s) {
        if (!spriteVisible(s)) return;
        if (s.type === 'Ball') {
          var r = spriteR(s);
          ctx.beginPath();
          ctx.arc(s.sx + r, s.sy + r, r, 0, Math.PI * 2);
          ctx.fillStyle = canvasColor(s.props.PaintColor, '#000000');
          ctx.fill();
        } else {
          var w = spriteW(s), h = spriteH(s), im = spriteImg(s);
          if (im && im.complete && im.naturalWidth) {
            ctx.save();
            ctx.translate(s.sx + w / 2, s.sy + h / 2);
            if (bool(s.props.Rotates === undefined ? true : s.props.Rotates) && s.heading) {
              ctx.rotate(-s.heading * Math.PI / 180);
            }
            if (bool(s.props.FlipHorizontal)) ctx.scale(-1, 1);
            ctx.drawImage(im, -w / 2, -h / 2, w, h);
            ctx.restore();
          } else {
            ctx.strokeStyle = '#94a3b8';
            ctx.strokeRect(s.sx + 0.5, s.sy + 0.5, w - 1, h - 1);
          }
        }
      });
    var world = physicsOf(c);
    if (world && bool(world.props.ShowCollisionBoxes)) {
      ctx.save();
      ctx.strokeStyle = 'rgba(239,68,68,0.9)';
      ctx.setLineDash([4, 3]);
      world.bodies.forEach(function(b) {
        if (b.s.canvas !== c) return;
        ctx.beginPath();
        if (b.circle) ctx.arc(bcx(b), bcy(b), br(b), 0, Math.PI * 2);
        else ctx.rect(bcx(b) - bw(b) / 2, bcy(b) - bh(b) / 2, bw(b), bh(b));
        ctx.stroke();
      });
      ctx.restore();
    }
    ctx.restore();
  }

  // ---------------------------------------------------------------- big worlds and camera
  function worldW(c) { return Math.max(c.w, num(c.props.WorldWidth || 0)); }
  function worldH(c) { return Math.max(c.h, num(c.props.WorldHeight || 0)); }
  function clampCamera(c) {
    c.camX = Math.max(0, Math.min(worldW(c) - c.w, c.camX || 0));
    c.camY = Math.max(0, Math.min(worldH(c) - c.h, c.camY || 0));
  }
  function updateFollow(c) {
    var s = c.follow;
    if (s && c.sprites.indexOf(s) >= 0) {
      c.camX = s.sx + spriteW(s) / 2 - c.w / 2;
      c.camY = s.sy + spriteH(s) / 2 - c.h / 2;
    }
    clampCamera(c);
  }

  // ---------------------------------------------------------------- TileMap
  function setupTileMap(st, c) {
    c.tileImgs = {};
    c.version = 0;
    parseTiles(c); parseSolid(c); parseMap(c, c.props.Map || '');
    c.tileSize = function() { var t = num(c.props.TileSize === undefined || c.props.TileSize === '' ? 32 : c.props.TileSize); return t > 0 ? t : 32; };
  }
  function parseTiles(c) {
    c.tileSrc = {}; c.tileCol = {}; c.tileImgs = {};
    str(c.props.Tiles || '').split(/[;\n]/).forEach(function(part) {
      var eq = part.indexOf('=');
      if (eq < 1) return;
      var k = part.substring(0, eq).trim(), v = part.substring(eq + 1).trim();
      if (k.length !== 1 || !v) return;
      if (/^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$/.test(v)) {
        var hx = v.substring(1);
        c.tileCol[k] = hx.length === 8
          ? 'rgba(' + parseInt(hx.substr(2, 2), 16) + ',' + parseInt(hx.substr(4, 2), 16) + ',' + parseInt(hx.substr(6, 2), 16) + ',' + (parseInt(hx.substr(0, 2), 16) / 255) + ')'
          : '#' + hx;
      } else c.tileSrc[k] = v;
    });
    c.version++;
  }
  function parseSolid(c) {
    c.solid = {};
    str(c.props.SolidTiles || '').split('').forEach(function(ch) { if (!/[\s,;]/.test(ch)) c.solid[ch] = true; });
    c.version++;
  }
  function parseMap(c, text) {
    var rows = str(text).replace(/\r/g, '').split(/[\n\/|]/);
    while (rows.length && !rows[rows.length - 1].trim()) rows.pop();
    var cols = 0;
    rows.forEach(function(r) { cols = Math.max(cols, r.length); });
    c.cols = cols;
    c.grid = rows.map(function(r) {
      var a = [];
      for (var x = 0; x < cols; x++) { var ch = x < r.length ? r.charAt(x) : '.'; a.push(ch === ' ' ? '.' : ch); }
      return a;
    });
    c.version++;
  }
  // ---------------------------------------------------------------- ParallaxLayer
  function parallaxOf(canvas) {
    var st = current, out = [];
    if (!st) return out;
    for (var k in st.comps) {
      var l = st.comps[k];
      if (l.type === 'ParallaxLayer' && mapCanvas(l) === canvas) out.push(l);
    }
    return out.sort(function(a, b) {
      return num(a.props.ScrollFactor === undefined ? 0.5 : a.props.ScrollFactor) -
        num(b.props.ScrollFactor === undefined ? 0.5 : b.props.ScrollFactor);
    });
  }
  function drawParallax(l, c, ctx) {
    var p = l.props;
    if (!(p.Visible === undefined || bool(p.Visible)) || !p.Picture) return;
    if (!l.img || l.imgSrc !== p.Picture) {
      l.img = new Image(); l.imgSrc = p.Picture; l.img.src = assetUrl(p.Picture);
    }
    var im = l.img;
    if (!im.complete || !im.naturalWidth) return;
    var now = Date.now(), speed = num(p.DriftSpeed || 0);
    if (speed) { if (l.lastDrift) l.drift = (l.drift || 0) + speed * (now - l.lastDrift) / 1000; l.lastDrift = now; }
    else l.lastDrift = 0;
    var opacity = p.Opacity === undefined ? 1 : Math.max(0, Math.min(1, num(p.Opacity)));
    if (opacity <= 0) return;
    var h = num(p.Height || 0) > 0 ? num(p.Height) : c.h;
    var w = im.naturalWidth * h / im.naturalHeight;
    var sf = p.ScrollFactor === undefined ? 0.5 : num(p.ScrollFactor);
    var x = -c.camX * sf + (l.drift || 0);
    var y = num(p.Top || 0) - c.camY * num(p.ScrollFactorY || 0);
    var repX = p.RepeatX === undefined || bool(p.RepeatX), repY = p.RepeatY !== undefined && bool(p.RepeatY);
    var x0 = repX ? (x % w > 0 ? x % w - w : x % w) : x;
    var y0 = repY ? (y % h > 0 ? y % h - h : y % h) : y;
    ctx.save();
    ctx.globalAlpha = opacity;
    for (var yy = y0; yy < c.h; yy += h) {
      for (var xx = x0; xx < c.w; xx += w) {
        ctx.drawImage(im, xx, yy, Math.ceil(w) + 1, Math.ceil(h));
        if (!repX) break;
      }
      if (!repY) break;
    }
    ctx.restore();
  }

  function mapCanvas(m) {
    var st = current, n = m.props.Canvas;
    if (!st || !n) return null;
    var cv = n.__component ? n : st.comps[str(n)];
    return cv && cv.type === 'Canvas' ? cv : null;
  }
  function mapsOf(canvas) {
    var st = current, out = [];
    if (!st) return out;
    for (var k in st.comps) {
      var m = st.comps[k];
      if (m.type === 'TileMap' && mapCanvas(m) === canvas) out.push(m);
    }
    return out;
  }
  function tileChar(m, x, y) {
    if (y < 0 || y >= m.grid.length || x < 0 || x >= m.cols) return '.';
    return m.grid[y][x];
  }
  function drawTileMap(m, c, ctx) {
    if (!(m.props.Visible === undefined || bool(m.props.Visible))) return;
    var ts = m.tileSize();
    var x0 = Math.max(0, Math.floor(c.camX / ts)), y0 = Math.max(0, Math.floor(c.camY / ts));
    var x1 = Math.min(m.cols - 1, Math.floor((c.camX + c.w) / ts)), y1 = Math.min(m.grid.length - 1, Math.floor((c.camY + c.h) / ts));
    for (var y = y0; y <= y1; y++) {
      for (var x = x0; x <= x1; x++) {
        var ch = m.grid[y][x];
        if (ch === '.') continue;
        if (m.tileCol[ch]) { ctx.fillStyle = m.tileCol[ch]; ctx.fillRect(x * ts, y * ts, ts, ts); continue; }
        var src = m.tileSrc[ch];
        if (!src) continue;
        var im = m.tileImgs[ch];
        if (!im) { im = m.tileImgs[ch] = new Image(); im.src = assetUrl(src); }
        if (im.complete && im.naturalWidth) ctx.drawImage(im, x * ts, y * ts, ts, ts);
      }
    }
  }
  function tileSet(m, prop, value) {
    m.props[prop] = value;
    if (prop === 'Tiles') parseTiles(m);
    else if (prop === 'SolidTiles') parseSolid(m);
    else if (prop === 'Map') parseMap(m, value);
    else if (prop === 'TileSize') m.version++;
  }
  function tileGet(m, prop) {
    var ts = m.tileSize();
    switch (prop) {
      case 'Columns': return m.cols;
      case 'Rows': return m.grid.length;
      case 'MapWidth': return m.cols * ts;
      case 'MapHeight': return m.grid.length * ts;
      case 'TileSize': return ts;
      case 'Map': return m.grid.map(function(r) { return r.join(''); }).join('\n');
      case 'Visible': return m.props.Visible === undefined ? true : bool(m.props.Visible);
      case 'Canvas': return mapCanvas(m) || '';
    }
    return undefined;
  }
  function tileMethod(m, method, a) {
    var ts = m.tileSize();
    function get(col, row) { var ch = tileChar(m, col - 1, row - 1); return ch === '.' ? '' : ch; }
    function first(v) { v = str(v); return !v || v.charAt(0) === ' ' ? '.' : v.charAt(0); }
    switch (method) {
      case 'GetTile': return get(num(a[0]), num(a[1]));
      case 'SetTile': {
        var x = num(a[0]) - 1, y = num(a[1]) - 1;
        if (y >= 0 && y < m.grid.length && x >= 0 && x < m.cols) { m.grid[y][x] = first(a[2]); m.version++; }
        return undefined;
      }
      case 'TileAt': return get(Math.floor(num(a[0]) / ts) + 1, Math.floor(num(a[1]) / ts) + 1);
      case 'IsSolidAt': { var t = tileChar(m, Math.floor(num(a[0]) / ts), Math.floor(num(a[1]) / ts)); return !!m.solid[t]; }
      case 'ColumnAt': return Math.floor(num(a[0]) / ts) + 1;
      case 'RowAt': return Math.floor(num(a[0]) / ts) + 1;
      case 'TileX': return (num(a[0]) - 1) * ts;
      case 'TileY': return (num(a[0]) - 1) * ts;
      case 'FindTiles': case 'CountTiles': {
        var want = first(a[0]), out = [];
        if (want === '.') return method === 'CountTiles' ? 0 : [];
        m.grid.forEach(function(r, yy) { r.forEach(function(ch, xx) { if (ch === want) out.push([xx + 1, yy + 1]); }); });
        return method === 'CountTiles' ? out.length : out;
      }
      case 'ReplaceTiles': {
        var from = str(a[0]);
        if (!from) return undefined;
        from = from.charAt(0);
        var to = first(a[1]);
        m.grid.forEach(function(r) { for (var i = 0; i < r.length; i++) if (r[i] === from) r[i] = to; });
        m.version++;
        return undefined;
      }
      case 'LoadMapFile': {
        fetch(assetUrl(str(a[0]))).then(function(r) { if (!r.ok) throw new Error(r.status); return r.text(); })
          .then(function(t) { m.props.Map = t; parseMap(m, t); })
          .catch(function() { fire(m.canvasForm || current.form, 'ErrorOccurred', [m, 'LoadMapFile', 2101, 'Cannot load ' + str(a[0])]); });
        return undefined;
      }
      case 'FitWorldToMap': {
        var cv = mapCanvas(m);
        if (cv) { cv.props.WorldWidth = m.cols * ts; cv.props.WorldHeight = m.grid.length * ts; clampCamera(cv); }
        return undefined;
      }
    }
    return null;
  }

  function drawLayers(c, ctx) {
    c.layers.forEach(function(L) {
      if (!L.visible || L.alpha <= 0) return;
      ctx.globalAlpha = L.alpha;
      ctx.drawImage(L.cv, 0, 0);
    });
    ctx.globalAlpha = 1;
  }

  // Saves the active layer for Undo. A whole finger stroke is one step.
  function beginEdit(c) {
    c.ensureSize();
    if (c.inStroke && c.strokeSnap) return;
    if (c.inStroke) c.strokeSnap = true;
    var L = c.layers[c.active];
    c.undo.push({L: L, img: L.cv.getContext('2d').getImageData(0, 0, c.w, c.h)});
    if (c.undo.length > 10) c.undo.shift();
    c.redo = [];
  }

  function swapSnap(c, from, to) {
    var snap = from.pop();
    if (!snap || c.layers.indexOf(snap.L) < 0) return;
    var g = snap.L.cv.getContext('2d');
    to.push({L: snap.L, img: g.getImageData(0, 0, snap.L.cv.width, snap.L.cv.height)});
    g.putImageData(snap.img, 0, 0);
  }

  function findLayer(c, name) {
    for (var i = 0; i < c.layers.length; i++) if (c.layers[i].name === name) return i;
    return -1;
  }

  function addLayer(c, name) {
    name = str(name).trim();
    if (!name) return;
    var i = findLayer(c, name);
    if (i < 0) {
      c.ensureSize();
      var cv = document.createElement('canvas');
      cv.width = Math.max(1, c.w); cv.height = Math.max(1, c.h);
      c.layers.push({name: name, cv: cv, visible: true, alpha: 1});
      i = c.layers.length - 1;
    }
    c.active = i;
    c.paint = c.layers[i].cv;
  }

  function canvasGet(c, prop) {
    switch (prop) {
      case 'ActiveLayer': return c.layers[c.active].name;
      case 'WorldWidth': return worldW(c);
      case 'WorldHeight': return worldH(c);
      case 'CameraX': return c.camX;
      case 'CameraY': return c.camY;
      case 'Layers': return c.layers.map(function(L) { return L.name; });
      case 'CanUndo': return c.undo.length > 0;
      case 'CanRedo': return c.redo.length > 0;
      case 'FillGap': return c.props.FillGap === undefined ? 1 : num(c.props.FillGap);
    }
    return undefined;
  }

  function floodFill(c, x, y, color, tolerance) {
    c.ensureSize();
    var w = c.w, h = c.h;
    x = Math.floor(x); y = Math.floor(y);
    if (x < 0 || y < 0 || x >= w || y >= h) return;
    var tmp = document.createElement('canvas');
    tmp.width = w; tmp.height = h;
    var tg = tmp.getContext('2d');
    var bg = parseColor(c.props.BackgroundColor);
    tg.fillStyle = bg === null ? '#ffffff' : css(bg);
    if (bg === null || (bg >>> 0) !== 0) tg.fillRect(0, 0, w, h);
    if (c.bgImg && c.bgImg.complete && c.bgImg.naturalWidth) tg.drawImage(c.bgImg, 0, 0, w, h);
    drawLayers(c, tg);
    var src = tg.getImageData(0, 0, w, h).data;
    var t = (y * w + x) * 4;
    var tr = src[t], tgc = src[t + 1], tb = src[t + 2], ta = src[t + 3];
    var tol = Math.max(0, Math.min(100, num(tolerance))) * 255 / 100;
    function dist(i) {
      var o = i * 4;
      return Math.max(Math.abs(src[o] - tr), Math.abs(src[o + 1] - tgc), Math.abs(src[o + 2] - tb), Math.abs(src[o + 3] - ta));
    }
    var mask = new Uint8Array(w * h), stack = [y * w + x];
    while (stack.length) {
      var p = stack.pop();
      if (mask[p] || dist(p) > tol) continue;
      var py = Math.floor(p / w), row = py * w, lx = p - row, rx = lx;
      while (lx > 0 && !mask[row + lx - 1] && dist(row + lx - 1) <= tol) lx--;
      while (rx < w - 1 && !mask[row + rx + 1] && dist(row + rx + 1) <= tol) rx++;
      for (var i = lx; i <= rx; i++) mask[row + i] = 1;
      [py - 1, py + 1].forEach(function(ny) {
        if (ny < 0 || ny >= h) return;
        var run = false;
        for (var j = lx; j <= rx; j++) {
          var q = ny * w + j, inside = !mask[q] && dist(q) <= tol;
          if (inside && !run) stack.push(q);
          run = inside;
        }
      });
    }
    var gap = canvasGet(c, 'FillGap');
    for (var pass = 0; pass < gap; pass++) {
      var mark = pass + 2;
      for (var yy = 0; yy < h; yy++) for (var xx = 0; xx < w; xx++) {
        var k = yy * w + xx;
        if (mask[k]) continue;
        var touch = false;
        for (var dy = -1; dy <= 1 && !touch; dy++) for (var dx = -1; dx <= 1; dx++) {
          var nx = xx + dx, ny2 = yy + dy;
          if ((dx || dy) && nx >= 0 && ny2 >= 0 && nx < w && ny2 < h) {
            var m = mask[ny2 * w + nx];
            if (m && m !== mark) { touch = true; break; }
          }
        }
        if (touch) mask[k] = mark;
      }
    }
    beginEdit(c);
    var g = c.paint.getContext('2d');
    var out = g.getImageData(0, 0, w, h), d = out.data;
    var col = typeof color === 'number' ? color : parseColor(color);
    if (col === null) col = 0xFF000000 | 0;
    var fa = ((col >>> 24) & 255) / 255, fr = (col >> 16) & 255, fg = (col >> 8) & 255, fb = col & 255;
    for (var n = 0; n < w * h; n++) {
      if (!mask[n]) continue;
      var o = n * 4, la = d[o + 3] / 255;
      if (mask[n] > 1) {
        if (la >= 1) continue;
        if (la > 0) {
          // soft edge on this layer: paint goes under it
          d[o] = d[o] * la + fr * (1 - la); d[o + 1] = d[o + 1] * la + fg * (1 - la); d[o + 2] = d[o + 2] * la + fb * (1 - la);
          d[o + 3] = 255 * (la + fa * (1 - la));
          continue;
        }
        var a = fa * Math.max(0, 1 - dist(n) / 255);
        if (a < 0.02) continue;
        d[o] = fr; d[o + 1] = fg; d[o + 2] = fb; d[o + 3] = a * 255;
      } else {
        d[o] = fr; d[o + 1] = fg; d[o + 2] = fb; d[o + 3] = fa * 255;
      }
    }
    g.putImageData(out, 0, 0);
  }

  function paintCtx(c) {
    beginEdit(c);
    c.ensureSize();
    var g = c.paint.getContext('2d');
    var col = canvasColor(c.props.PaintColor, '#000000');
    g.strokeStyle = col; g.fillStyle = col;
    g.lineWidth = num(c.props.LineWidth === undefined ? 2 : c.props.LineWidth);
    g.lineCap = 'round';
    g.font = num(c.props.FontSize || 14) + 'px sans-serif';
    return g;
  }

  function canvasMethod(c, method, a) {
    var g;
    switch (method) {
      case 'FollowSprite': c.follow = a[0] && a[0].sprite ? a[0] : null; updateFollow(c); return undefined;
      case 'StopFollowing': c.follow = null; return undefined;
      case 'CenterCameraOn': c.follow = null; c.camX = num(a[0]) - c.w / 2; c.camY = num(a[1]) - c.h / 2; clampCamera(c); return undefined;
      case 'ScreenToWorldX': return num(a[0]) + c.camX;
      case 'ScreenToWorldY': return num(a[0]) + c.camY;
      case 'Clear':
        c.ensureSize(); c.undo = []; c.redo = [];
        c.layers.forEach(function(L) { L.cv.getContext('2d').clearRect(0, 0, c.w, c.h); });
        return undefined;
      case 'FloodFill': floodFill(c, num(a[0]), num(a[1]), a[2], a[3]); return undefined;
      case 'Undo': swapSnap(c, c.undo, c.redo); return undefined;
      case 'Redo': swapSnap(c, c.redo, c.undo); return undefined;
      case 'AddLayer': addLayer(c, a[0]); return undefined;
      case 'RemoveLayer': {
        var ri = findLayer(c, str(a[0]));
        if (ri < 0 || c.layers.length < 2) return undefined;
        var gone = c.layers.splice(ri, 1)[0];
        c.undo = c.undo.filter(function(u) { return u.L !== gone; });
        c.redo = c.redo.filter(function(u) { return u.L !== gone; });
        if (c.active >= ri) c.active = Math.max(0, c.active - 1);
        c.paint = c.layers[c.active].cv;
        return undefined;
      }
      case 'RenameLayer': {
        var rn = findLayer(c, str(a[0]));
        if (rn >= 0 && str(a[1]) && findLayer(c, str(a[1])) < 0) c.layers[rn].name = str(a[1]);
        return undefined;
      }
      case 'ClearLayer': {
        var cl = findLayer(c, str(a[0]));
        if (cl >= 0) { c.ensureSize(); c.layers[cl].cv.getContext('2d').clearRect(0, 0, c.w, c.h); }
        return undefined;
      }
      case 'SetLayerVisible': {
        var lv = findLayer(c, str(a[0]));
        if (lv >= 0) c.layers[lv].visible = bool(a[1]);
        return undefined;
      }
      case 'SetLayerOpacity': {
        var lo = findLayer(c, str(a[0]));
        if (lo >= 0) c.layers[lo].alpha = Math.max(0, Math.min(100, num(a[1]))) / 100;
        return undefined;
      }
      case 'MoveLayer': {
        var ml = findLayer(c, str(a[0]));
        if (ml < 0) return undefined;
        var act = c.layers[c.active], item = c.layers.splice(ml, 1)[0];
        c.layers.splice(Math.max(0, Math.min(c.layers.length, num(a[1]) - 1)), 0, item);
        c.active = c.layers.indexOf(act);
        return undefined;
      }
      case 'MergeLayerDown': {
        var md = findLayer(c, str(a[0]));
        if (md <= 0) return undefined;
        var top = c.layers[md], below = c.layers[md - 1].cv.getContext('2d');
        if (top.visible) { below.globalAlpha = top.alpha; below.drawImage(top.cv, 0, 0); below.globalAlpha = 1; }
        return canvasMethod(c, 'RemoveLayer', [top.name]);
      }
      case 'DrawLine':
        g = paintCtx(c); g.beginPath(); g.moveTo(num(a[0]), num(a[1])); g.lineTo(num(a[2]), num(a[3])); g.stroke();
        return undefined;
      case 'DrawPoint': g = paintCtx(c); g.fillRect(num(a[0]), num(a[1]), 1, 1); return undefined;
      case 'DrawCircle':
        g = paintCtx(c); g.beginPath(); g.arc(num(a[0]), num(a[1]), num(a[2]), 0, Math.PI * 2);
        if (a[3] === undefined || bool(a[3])) g.fill(); else g.stroke();
        return undefined;
      case 'DrawText': g = paintCtx(c); g.fillText(str(a[0]), num(a[1]), num(a[2])); return undefined;
      case 'DrawTextAtAngle':
        g = paintCtx(c); g.save(); g.translate(num(a[1]), num(a[2])); g.rotate(-num(a[3]) * Math.PI / 180);
        g.fillText(str(a[0]), 0, 0); g.restore(); return undefined;
      case 'DrawArc':
        g = paintCtx(c); g.beginPath();
        var l = num(a[0]), t = num(a[1]), r = num(a[2]), b = num(a[3]);
        g.ellipse((l + r) / 2, (t + b) / 2, Math.abs(r - l) / 2, Math.abs(b - t) / 2, 0,
          num(a[4]) * Math.PI / 180, (num(a[4]) + num(a[5])) * Math.PI / 180, num(a[5]) < 0);
        if (bool(a[6])) g.lineTo((l + r) / 2, (t + b) / 2);
        if (bool(a[7])) g.fill(); else g.stroke();
        return undefined;
      case 'GetBackgroundPixelColor': case 'GetPixelColor': {
        c.ensureSize();
        var d = c.ctx.getImageData(num(a[0]), num(a[1]), 1, 1).data;
        return ((d[3] << 24) | (d[0] << 16) | (d[1] << 8) | d[2]) | 0;
      }
      case 'Save': case 'SaveAs': return '';
    }
    return null;
  }

  function setupSprite(st, c, canvas) {
    c.canvas = canvas;
    c.sprite = true;
    var p = c.props;
    c.sx = num(p.X || 0); c.sy = num(p.Y || 0);
    c.heading = num(p.Heading || 0);
    c.speed = num(p.Speed || 0);
    c.last = performance.now();
    c.colliding = {};
    if (c.type === 'Ball' && bool(p.OriginAtCenter)) { c.sx -= spriteR(c); c.sy -= spriteR(c); }
    if (c.type === 'ImageSprite') {
      loadSpriteImg(c);
      if (!p.Picture && costumes(c).length) showCostume(c, 0);
    }
    canvas.sprites.push(c);
  }

  function loadSpriteImg(c) {
    c.img = null;
    if (c.props.Picture) { c.img = imgFor(c, c.props.Picture); }
  }
  function imgFor(c, name) {
    c.imgCache = c.imgCache || {};
    var im = c.imgCache[name];
    if (!im) { im = c.imgCache[name] = new Image(); im.src = assetUrl(name); }
    return im;
  }
  function costumes(s) {
    if (s.costumeList === undefined || s.costumeSrc !== s.props.Costumes) {
      s.costumeSrc = s.props.Costumes;
      s.costumeList = str(s.props.Costumes || '').split(/[,\n]/).map(function(x) { return x.trim(); }).filter(Boolean);
      if (s.costumeIdx === undefined || s.costumeIdx >= s.costumeList.length) s.costumeIdx = 0;
    }
    return s.costumeList;
  }
  function showCostume(s, i) {
    var list = costumes(s);
    if (!list.length) return;
    s.costumeIdx = ((i % list.length) + list.length) % list.length;
    s.props.Picture = list[s.costumeIdx];
    s.img = imgFor(s, s.props.Picture);
  }
  function spriteImg(s) { return s.img; }
  function stepCostumes(s, now) {
    if (s.type !== 'ImageSprite' || !bool(s.props.CostumesPlaying)) { s.costumeLast = now; return; }
    var list = costumes(s);
    if (list.length < 2) return;
    var iv = Math.max(16, num(s.props.CostumeInterval === undefined || s.props.CostumeInterval === '' ? 150 : s.props.CostumeInterval));
    if (s.costumeLast === undefined) s.costumeLast = now;
    if (now - s.costumeLast >= iv) { s.costumeLast = now; showCostume(s, (s.costumeIdx || 0) + 1); }
  }

  function spriteVisible(s) { return s.props.Visible === undefined ? true : bool(s.props.Visible); }
  function spriteR(s) { return num(s.props.Radius === undefined ? 5 : s.props.Radius); }
  function spriteW(s) {
    if (s.type === 'Ball') return 2 * spriteR(s);
    var w = num(s.props.Width || 0);
    if (w > 0) return w;
    return s.img && s.img.naturalWidth ? s.img.naturalWidth : 40;
  }
  function spriteH(s) {
    if (s.type === 'Ball') return 2 * spriteR(s);
    var h = num(s.props.Height || 0);
    if (h > 0) return h;
    return s.img && s.img.naturalHeight ? s.img.naturalHeight : 40;
  }
  function originOffset(s) { return s.type === 'Ball' && bool(s.props.OriginAtCenter) ? spriteR(s) : 0; }

  function spritesAt(c, x, y) {
    return c.sprites.filter(function(s) {
      return spriteVisible(s) && x >= s.sx && x <= s.sx + spriteW(s) && y >= s.sy && y <= s.sy + spriteH(s);
    });
  }

  function hitEdge(s) {
    var c = s.canvas, w = spriteW(s), h = spriteH(s), cw = worldW(c), chh = worldH(c);
    var n = s.sy < 0, so = s.sy + h > chh, we = s.sx < 0, e = s.sx + w > cw;
    if (n && e) return 2; if (n && we) return -4; if (so && e) return 4; if (so && we) return -2;
    if (n) return 1; if (so) return -1; if (e) return 3; if (we) return -3;
    return 0;
  }

  function overlap(a, b) {
    if (a.type === 'Ball' && b.type === 'Ball') {
      var ra = spriteR(a), rb = spriteR(b);
      var dx = (a.sx + ra) - (b.sx + rb), dy = (a.sy + ra) - (b.sy + rb);
      return dx * dx + dy * dy <= (ra + rb) * (ra + rb);
    }
    return a.sx < b.sx + spriteW(b) && b.sx < a.sx + spriteW(a) && a.sy < b.sy + spriteH(b) && b.sy < a.sy + spriteH(a);
  }

  function stepSprites(c) {
    var now = performance.now();
    var world = physicsOf(c);
    if (world) world.step(now);
    c.sprites.forEach(function(s) { stepCostumes(s, now); });
    c.sprites.forEach(function(s) {
      var enabled = s.props.Enabled === undefined ? true : bool(s.props.Enabled);
      var iv = Math.max(10, num(s.props.Interval === undefined ? 100 : s.props.Interval));
      if (!enabled || !s.speed || now - s.last < iv) { if (!s.speed || !enabled) s.last = now; return; }
      s.last = now;
      var rad = s.heading * Math.PI / 180;
      s.sx += s.speed * Math.cos(rad);
      s.sy -= s.speed * Math.sin(rad);
      var edge = hitEdge(s);
      if (edge) fire(s, 'EdgeReached', [edge]);
    });
    var list = c.sprites.filter(spriteVisible);
    for (var i = 0; i < list.length; i++) {
      for (var j = i + 1; j < list.length; j++) {
        var a = list[i], b = list[j], hit = overlap(a, b);
        if (hit && !a.colliding[b.name]) {
          a.colliding[b.name] = b.colliding[a.name] = true;
          fire(a, 'CollidedWith', [b]); fire(b, 'CollidedWith', [a]);
        } else if (!hit && a.colliding[b.name]) {
          delete a.colliding[b.name]; delete b.colliding[a.name];
          fire(a, 'NoLongerCollidingWith', [b]); fire(b, 'NoLongerCollidingWith', [a]);
        }
      }
    }
  }

  function spriteSet(s, prop, value) {
    var p = s.props;
    switch (prop) {
      case 'X': s.sx = num(value) - originOffset(s); return;
      case 'Y': s.sy = num(value) - originOffset(s); return;
      case 'Heading': s.heading = num(value); p.Heading = value; return;
      case 'Speed': s.speed = num(value); p.Speed = value; return;
      case 'Visible': case 'Enabled': case 'Rotates': case 'OriginAtCenter':
        p[prop] = bool(value) ? 'True' : 'False'; return;
      case 'PaintColor': p.PaintColor = typeof value === 'number' ? value : parseColor(value); return;
      case 'Picture': p.Picture = value; loadSpriteImg(s); return;
      case 'Costumes': p.Costumes = str(value); s.costumeIdx = 0; if (costumes(s).length) showCostume(s, 0); return;
      case 'Costume': showCostume(s, num(value) - 1); return;
      case 'CostumesPlaying': case 'FlipHorizontal': p[prop] = bool(value) ? 'True' : 'False'; return;
      default: p[prop] = value;
    }
  }

  function spriteGet(s, prop) {
    switch (prop) {
      case 'X': return s.sx + originOffset(s);
      case 'Y': return s.sy + originOffset(s);
      case 'Heading': return s.heading;
      case 'Speed': return s.speed;
      case 'Width': return spriteW(s);
      case 'Height': return spriteH(s);
      case 'Radius': return spriteR(s);
      case 'Interval': return num(s.props.Interval === undefined ? 100 : s.props.Interval);
      case 'Visible': return spriteVisible(s);
      case 'Enabled': return s.props.Enabled === undefined ? true : bool(s.props.Enabled);
      case 'Z': return num(s.props.Z || 1);
      case 'Costume': return costumes(s).length ? (s.costumeIdx || 0) + 1 : 0;
      case 'CostumeCount': return costumes(s).length;
      case 'CostumeInterval': return num(s.props.CostumeInterval === undefined || s.props.CostumeInterval === '' ? 150 : s.props.CostumeInterval);
      case 'CostumesPlaying': case 'FlipHorizontal': return bool(s.props[prop]);
      case 'PaintColor': { var col = parseColor(s.props.PaintColor); return col === null ? 0xFF000000 | 0 : col; }
    }
    var v = s.props[prop];
    return v === undefined ? '' : v === 'True' ? true : v === 'False' ? false : v;
  }

  function spriteMethod(s, method, a) {
    var c = s.canvas;
    switch (method) {
      case 'MoveTo': s.sx = num(a[0]) - originOffset(s); s.sy = num(a[1]) - originOffset(s); return undefined;
      case 'MoveToPoint': s.sx = num(a[0]) - spriteW(s) / 2; s.sy = num(a[1]) - spriteH(s) / 2; return undefined;
      case 'MoveIntoBounds':
        s.sx = Math.max(0, Math.min(worldW(c) - spriteW(s), s.sx));
        s.sy = Math.max(0, Math.min(worldH(c) - spriteH(s), s.sy));
        return undefined;
      case 'Bounce': {
        var e = num(a[0]);
        s.sx = Math.max(0, Math.min(worldW(c) - spriteW(s), s.sx));
        s.sy = Math.max(0, Math.min(worldH(c) - spriteH(s), s.sy));
        if (e === 1 || e === -1) s.heading = -s.heading;
        else if (e === 3 || e === -3) s.heading = 180 - s.heading;
        else if (e) s.heading = s.heading + 180;
        s.heading = ((s.heading % 360) + 360) % 360;
        return undefined;
      }
      case 'PointTowards': {
        var o = a[0];
        if (o && o.sprite) {
          s.heading = -Math.atan2((o.sy + spriteH(o) / 2) - (s.sy + spriteH(s) / 2),
            (o.sx + spriteW(o) / 2) - (s.sx + spriteW(s) / 2)) * 180 / Math.PI;
        }
        return undefined;
      }
      case 'PointInDirection':
        s.heading = -Math.atan2(num(a[1]) - (s.sy + spriteH(s) / 2), num(a[0]) - (s.sx + spriteW(s) / 2)) * 180 / Math.PI;
        return undefined;
      case 'CollidingWith': return !!(a[0] && a[0].sprite && overlap(s, a[0]));
      case 'NextCostume': showCostume(s, (s.costumeIdx || 0) + 1); return undefined;
      case 'PlayCostumes': {
        var names = isList(a[0]) ? a[0].map(str).join(',') : str(a[0]);
        var changed = names !== s.props.Costumes;
        if (num(a[1]) > 0) s.props.CostumeInterval = num(a[1]);
        if (changed) { s.props.Costumes = names; s.costumeIdx = 0; showCostume(s, 0); }
        if (changed || !bool(s.props.CostumesPlaying)) s.costumeLast = performance.now();
        s.props.CostumesPlaying = 'True';
        return undefined;
      }
      case 'StopCostumes': s.props.CostumesPlaying = 'False'; return undefined;
    }
    return null;
  }

  // PhysicsWorld: same rules as the Android component.
  function physicsOf(canvas) {
    var st = current;
    if (!st) return null;
    for (var k in st.comps) {
      var w = st.comps[k];
      if (w.type === 'PhysicsWorld' && w.bodies.some(function(b) { return b.s.canvas === canvas; })) return w;
    }
    return null;
  }
  function bw(b) { return b.tile ? b.tw : b.boxW > 0 ? b.boxW : spriteW(b.s); }
  function bh(b) { return b.tile ? b.th : b.boxH > 0 ? b.boxH : spriteH(b.s); }
  function bcx(b) { return b.tile ? b.x + b.tw / 2 : b.s.sx + spriteW(b.s) / 2 + b.offX; }
  function bcy(b) { return b.tile ? b.y + b.th / 2 : b.s.sy + spriteH(b.s) / 2 + b.offY; }
  // Solid tiles merged into as few rectangles as possible, so bodies slide along floors.
  function solidRects(m) {
    if (m.rectsVersion === m.version && m.rectsTs === m.tileSize()) return m.rects;
    var ts = m.tileSize(), rows = m.grid.length, cols = m.cols, used = [], out = [];
    for (var y = 0; y < rows; y++) used.push(new Uint8Array(cols));
    for (y = 0; y < rows; y++) {
      for (var x = 0; x < cols; x++) {
        if (used[y][x] || !m.solid[m.grid[y][x]]) continue;
        var x2 = x;
        while (x2 + 1 < cols && !used[y][x2 + 1] && m.solid[m.grid[y][x2 + 1]]) x2++;
        var y2 = y, ok = true;
        while (ok && y2 + 1 < rows) {
          for (var k = x; k <= x2; k++) if (used[y2 + 1][k] || !m.solid[m.grid[y2 + 1][k]]) { ok = false; break; }
          if (ok) y2++;
        }
        for (var yy = y; yy <= y2; yy++) for (k = x; k <= x2; k++) used[yy][k] = 1;
        out.push({tile: true, x: x * ts, y: y * ts, tw: (x2 - x + 1) * ts, th: (y2 - y + 1) * ts,
                  inv: 0, vx: 0, vy: 0, bounce: 0, friction: 0.6, circle: false});
      }
    }
    m.rects = out; m.rectsVersion = m.version; m.rectsTs = ts;
    return out;
  }
  function br(b) { return Math.min(bw(b), bh(b)) / 2; }

  function setupPhysics(st, c) {
    c.bodies = [];
    c.contacts = {};
    c.lastStep = 0;
    var p = c.props;
    function P(name, d) { return p[name] === undefined || p[name] === '' ? d : num(p[name]); }
    function find(s) { for (var i = 0; i < c.bodies.length; i++) if (c.bodies[i].s === s) return c.bodies[i]; return null; }
    c.find = find;
    function clamp(v, lo, hi) { return v < lo ? lo : v > hi ? hi : v; }
    function setMass(b, m) { b.mass = m > 0 ? m : 1; b.inv = b.type === 0 ? 1 / b.mass : 0; }
    c.setMass = setMass;
    function moveBy(b, dx, dy) { if (b.tile) return; b.s.sx += dx; b.s.sy += dy; }
    c.maps = [];
    c.tileContacts = {};
    function resolve(a, b) {
      var ax = bcx(a), ay = bcy(a), bx = bcx(b), by = bcy(b), nx, ny, pen;
      if (a.circle && b.circle) {
        var dx = bx - ax, dy = by - ay, rs = br(a) + br(b), d2 = dx * dx + dy * dy;
        if (d2 >= rs * rs) return false;
        var d = Math.sqrt(d2);
        if (d < 1e-6) { nx = 0; ny = 1; pen = rs; } else { nx = dx / d; ny = dy / d; pen = rs - d; }
      } else if (!a.circle && !b.circle) {
        var ox = (bw(a) + bw(b)) / 2 - Math.abs(bx - ax), oy = (bh(a) + bh(b)) / 2 - Math.abs(by - ay);
        if (ox <= 0 || oy <= 0) return false;
        if (ox < oy) { nx = bx >= ax ? 1 : -1; ny = 0; pen = ox; } else { nx = 0; ny = by >= ay ? 1 : -1; pen = oy; }
      } else {
        var flip = !a.circle, ci = flip ? b : a, q = flip ? a : b;
        var cx = bcx(ci), cy = bcy(ci), qx = bcx(q), qy = bcy(q), hw = bw(q) / 2, hh = bh(q) / 2;
        var px = clamp(cx, qx - hw, qx + hw), py = clamp(cy, qy - hh, qy + hh);
        var ddx = cx - px, ddy = cy - py, dd2 = ddx * ddx + ddy * ddy, r = br(ci), nqx, nqy;
        if (dd2 > r * r) return false;
        if (dd2 > 1e-9) { var dd = Math.sqrt(dd2); nqx = ddx / dd; nqy = ddy / dd; pen = r - dd; }
        else {
          var L = cx - (qx - hw), R = qx + hw - cx, T2 = cy - (qy - hh), B = qy + hh - cy, m = Math.min(L, R, T2, B);
          if (m === L) { nqx = -1; nqy = 0; } else if (m === R) { nqx = 1; nqy = 0; }
          else if (m === T2) { nqx = 0; nqy = -1; } else { nqx = 0; nqy = 1; }
          pen = r + m;
        }
        if (flip) { nx = nqx; ny = nqy; } else { nx = -nqx; ny = -nqy; }
      }
      var inv = a.inv + b.inv;
      if (ny > 0.5) a.onGround = true; else if (ny < -0.5) b.onGround = true;
      if (inv === 0) return true;
      var corr = Math.max(pen - 0.5, 0) / inv * 0.8;
      moveBy(a, -nx * corr * a.inv, -ny * corr * a.inv);
      moveBy(b, nx * corr * b.inv, ny * corr * b.inv);
      var rvx = b.vx - a.vx, rvy = b.vy - a.vy, vn = rvx * nx + rvy * ny;
      if (vn > 0) return true;
      var e = Math.min(a.bounce, b.bounce);
      if (-vn < 30) e = 0;
      var j = -(1 + e) * vn / inv;
      a.vx -= j * nx * a.inv; a.vy -= j * ny * a.inv; b.vx += j * nx * b.inv; b.vy += j * ny * b.inv;
      rvx = b.vx - a.vx; rvy = b.vy - a.vy;
      var dot = rvx * nx + rvy * ny, tx = rvx - dot * nx, ty = rvy - dot * ny, tl = Math.sqrt(tx * tx + ty * ty);
      if (tl > 1e-6) {
        tx /= tl; ty /= tl;
        var mu = Math.sqrt(a.friction * b.friction);
        var jt = clamp(-(rvx * tx + rvy * ty) / inv, -j * mu, j * mu);
        a.vx -= jt * tx * a.inv; a.vy -= jt * ty * a.inv; b.vx += jt * tx * b.inv; b.vy += jt * ty * b.inv;
      }
      return true;
    }
    function edges(b) {
      var cw = worldW(b.s.canvas), ch = worldH(b.s.canvas);
      if (!b.s.canvas.w || !b.s.canvas.h) return 0;
      var hw = b.circle ? br(b) : bw(b) / 2, hh = b.circle ? br(b) : bh(b) / 2, cx = bcx(b), cy = bcy(b), hit = 0, e = b.bounce;
      if (cx - hw < 0) { moveBy(b, hw - cx, 0); if (b.vx < 0) { if (b.vx < -20) hit = -3; b.vx = -b.vx * e; b.vy *= 1 - b.friction * 0.1; } }
      else if (cx + hw > cw) { moveBy(b, cw - (cx + hw), 0); if (b.vx > 0) { if (b.vx > 20) hit = 3; b.vx = -b.vx * e; b.vy *= 1 - b.friction * 0.1; } }
      if (cy - hh < 0) { moveBy(b, 0, hh - cy); if (b.vy < 0) { if (b.vy < -20) hit = 1; b.vy = -b.vy * e; b.vx *= 1 - b.friction * 0.1; } }
      else if (cy + hh > ch) {
        moveBy(b, 0, ch - (cy + hh)); b.onGround = true;
        if (b.vy > 0) { if (b.vy > 20) hit = -1; b.vy = b.vy * e > 15 ? -b.vy * e : 0; b.vx *= 1 - b.friction * 0.1; }
      }
      return hit;
    }
    function sub(dt) {
      var gx = P('GravityX', 0) * P('PixelsPerMeter', 50), gy = P('GravityY', 9.8) * P('PixelsPerMeter', 50);
      c.bodies.forEach(function(b) {
        b.onGround = false;
        if (b.type === 1) return;
        if (b.type === 0) { b.vx += gx * dt; b.vy += gy * dt; }
        moveBy(b, b.vx * dt, b.vy * dt);
      });
      var now = {}, started = [], list = c.bodies;
      for (var i = 0; i < list.length; i++) {
        for (var k = i + 1; k < list.length; k++) {
          var a = list[i], b = list[k];
          if (a.inv === 0 && b.inv === 0) continue;
          if (!spriteVisible(a.s) || !spriteVisible(b.s) || a.s.canvas !== b.s.canvas) continue;
          if (resolve(a, b)) {
            var key = a.s.name < b.s.name ? a.s.name + '|' + b.s.name : b.s.name + '|' + a.s.name;
            now[key] = true;
            if (!c.contacts[key]) started.push([a.s, b.s]);
          }
        }
      }
      c.contacts = now;
      var touched = [], tnow = {};
      c.maps.forEach(function(m) {
        var mc = mapCanvas(m);
        if (!mc) return;
        var rects = solidRects(m), ts = m.tileSize();
        list.forEach(function(b) {
          if (b.type === 1 || b.s.canvas !== mc || !spriteVisible(b.s)) return;
          var hw0 = bw(b) / 2, hh0 = bh(b) / 2;
          rects.forEach(function(r) {
            if (Math.abs(bcx(b) - bcx(r)) < hw0 + r.tw / 2 && Math.abs(bcy(b) - bcy(r)) < hh0 + r.th / 2) resolve(b, r);
          });
          var x0 = Math.floor((bcx(b) - bw(b) / 2 - 1) / ts), x1 = Math.floor((bcx(b) + bw(b) / 2 + 1) / ts);
          var y0 = Math.floor((bcy(b) - bh(b) / 2 - 1) / ts), y1 = Math.floor((bcy(b) + bh(b) / 2 + 1) / ts);
          for (var ty = y0; ty <= y1; ty++) for (var tx = x0; tx <= x1; tx++) {
            var ch = tileChar(m, tx, ty);
            if (ch === '.') continue;
            var key = b.s.name + '|' + m.name + '|' + tx + '|' + ty;
            tnow[key] = true;
            if (!c.tileContacts[key]) touched.push([b.s, m, ch, tx + 1, ty + 1]);
          }
        });
      });
      c.tileContacts = tnow;
      var hits = [];
      if (p.SolidEdges === undefined || bool(p.SolidEdges)) {
        list.forEach(function(b) { if (b.type !== 1) { var h = edges(b); if (h) hits.push([b.s, h]); } });
      }
      started.forEach(function(x) { fire(c, 'Collision', x); });
      hits.forEach(function(x) { fire(c, 'HitEdge', x); });
      touched.forEach(function(x) { fire(c, 'TileTouched', x); });
    }
    c.step = function(t) {
      if (c.lastStep === t) return;
      var dt = c.lastStep ? Math.min(0.05, Math.max(0.001, (t - c.lastStep) / 1000)) : 0.016;
      c.lastStep = t;
      if (!(p.Enabled === undefined || bool(p.Enabled)) || !c.bodies.length) return;
      sub(dt / 2); sub(dt / 2);
    };
  }

  function physicsMethod(w, method, a) {
    var s = a[0], b = s && s.sprite ? w.find(s) : null;
    switch (method) {
      case 'AddBody': {
        if (!s || !s.sprite) return undefined;
        if (!b) { b = {s: s, vx: 0, vy: 0, mass: 1, inv: 1, bounce: 0.3, friction: 0.2, circle: s.type === 'Ball',
                       boxW: -1, boxH: -1, offX: 0, offY: 0, onGround: false}; w.bodies.push(b); }
        var t = str(a[1]).trim().toLowerCase();
        b.type = t.charAt(0) === 's' ? 1 : t.charAt(0) === 'k' ? 2 : 0;
        w.setMass(b, b.mass);
        if (b.type !== 2) { b.vx = 0; b.vy = 0; }
        s.speed = 0;
        return undefined;
      }
      case 'RemoveBody': if (b) w.bodies.splice(w.bodies.indexOf(b), 1); return undefined;
      case 'Clear': w.bodies = []; w.contacts = {}; w.tileContacts = {}; return undefined;
      case 'AddTileMap': if (s && s.type === 'TileMap' && w.maps.indexOf(s) < 0) w.maps.push(s); return undefined;
      case 'RemoveTileMap': if (s) { var mi = w.maps.indexOf(s); if (mi >= 0) w.maps.splice(mi, 1); } return undefined;
      case 'SetMass': if (b) w.setMass(b, num(a[1])); return undefined;
      case 'SetBounciness': if (b) b.bounce = Math.max(0, Math.min(1, num(a[1]))); return undefined;
      case 'SetFriction': if (b) b.friction = Math.max(0, Math.min(1, num(a[1]))); return undefined;
      case 'SetCollisionBox':
        if (b) {
          b.circle = str(a[1]).trim().toLowerCase().charAt(0) === 'c';
          b.boxW = num(a[2]) > 0 ? num(a[2]) : -1; b.boxH = num(a[3]) > 0 ? num(a[3]) : -1;
          b.offX = num(a[4]); b.offY = num(a[5]);
        }
        return undefined;
      case 'SetVelocity': if (b) { b.vx = num(a[1]); b.vy = num(a[2]); } return undefined;
      case 'ApplyImpulse': if (b && b.type === 0) { b.vx += num(a[1]) * b.inv; b.vy += num(a[2]) * b.inv; } return undefined;
      case 'VelocityX': return b ? b.vx : 0;
      case 'VelocityY': return b ? b.vy : 0;
      case 'IsOnGround': return !!(b && b.onGround);
      case 'HasBody': return !!b;
    }
    return null;
  }

  window.addEventListener('keydown', function(e) {
    if (e.key === 'Escape' && current) fire(current.form, 'BackPressed', []);
  });

  load();
})();
