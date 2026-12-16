// Copyright 2026 the CapForge Studio contributors. Apache License 2.0.
// Console panel beside the Designer and Blocks editors. It shows messages
// that the app sends with Notifier.LogInfo, LogWarning and LogError, from the
// AI Companion and from the web simulator, and runtime errors.
(function () {
  'use strict';
  var T = {
    en: ['Console', 'Clear', 'Close', 'Messages from your running app show up here.', 'Connect the AI Companion or open the web simulator, then use the Notifier blocks LogInfo, LogWarning or LogError.'],
    pt: ['Console', 'Limpar', 'Fechar', 'As mensagens do seu app em execução aparecem aqui.', 'Conecte o AI Companion ou abra o simulador web e use os blocos do Notificador LogInfo, LogWarning ou LogError.'],
    es: ['Consola', 'Limpiar', 'Cerrar', 'Aquí aparecen los mensajes de tu app en ejecución.', 'Conecta el AI Companion o abre el simulador web y usa los bloques del Notificador LogInfo, LogWarning o LogError.'],
    fr: ['Console', 'Effacer', 'Fermer', 'Les messages de votre application en cours d\'exécution apparaissent ici.', 'Connectez l\'AI Companion ou ouvrez le simulateur web, puis utilisez les blocs du Notificateur LogInfo, LogWarning ou LogError.'],
    de: ['Konsole', 'Leeren', 'Schließen', 'Hier erscheinen die Meldungen deiner laufenden App.', 'Verbinde den AI Companion oder öffne den Web-Simulator und nutze die Notifier-Blöcke LogInfo, LogWarning oder LogError.'],
    it: ['Console', 'Pulisci', 'Chiudi', 'Qui compaiono i messaggi della tua app in esecuzione.', 'Collega l\'AI Companion o apri il simulatore web e usa i blocchi del Notificatore LogInfo, LogWarning o LogError.'],
    ca: ['Consola', 'Neteja', 'Tanca', 'Aquí apareixen els missatges de la teva app en execució.', 'Connecta l\'AI Companion o obre el simulador web i fes servir els blocs del Notificador LogInfo, LogWarning o LogError.'],
    nl: ['Console', 'Wissen', 'Sluiten', 'Berichten van je draaiende app verschijnen hier.', 'Verbind de AI Companion of open de websimulator en gebruik de Notifier-blokken LogInfo, LogWarning of LogError.'],
    sv: ['Konsol', 'Rensa', 'Stäng', 'Meddelanden från din körande app visas här.', 'Anslut AI Companion eller öppna webbsimulatorn och använd Notifier-blocken LogInfo, LogWarning eller LogError.'],
    pl: ['Konsola', 'Wyczyść', 'Zamknij', 'Tutaj pojawiają się komunikaty z działającej aplikacji.', 'Połącz AI Companion lub otwórz symulator w przeglądarce i użyj bloków Notifier LogInfo, LogWarning lub LogError.'],
    hu: ['Konzol', 'Törlés', 'Bezárás', 'A futó alkalmazás üzenetei itt jelennek meg.', 'Csatlakoztasd az AI Companiont vagy nyisd meg a webes szimulátort, és használd a Notifier LogInfo, LogWarning vagy LogError blokkjait.'],
    lt: ['Konsolė', 'Išvalyti', 'Uždaryti', 'Čia rodomi veikiančios programėlės pranešimai.', 'Prijunkite AI Companion arba atidarykite žiniatinklio simuliatorių ir naudokite Notifier blokus LogInfo, LogWarning ar LogError.'],
    tr: ['Konsol', 'Temizle', 'Kapat', 'Çalışan uygulamanızın mesajları burada görünür.', 'AI Companion\'ı bağlayın veya web simülatörünü açın, ardından Notifier LogInfo, LogWarning ya da LogError bloklarını kullanın.'],
    ru: ['Консоль', 'Очистить', 'Закрыть', 'Здесь появляются сообщения запущенного приложения.', 'Подключите AI Companion или откройте веб-симулятор и используйте блоки Notifier LogInfo, LogWarning или LogError.'],
    uk: ['Консоль', 'Очистити', 'Закрити', 'Тут з’являються повідомлення запущеного застосунку.', 'Підключіть AI Companion або відкрийте вебсимулятор і використовуйте блоки Notifier LogInfo, LogWarning чи LogError.'],
    hy: ['Վահանակ', 'Մաքրել', 'Փակել', 'Այստեղ երևում են գործող հավելվածի հաղորդագրությունները։', 'Միացրեք AI Companion-ը կամ բացեք վեբ սիմուլյատորը և օգտագործեք Notifier-ի LogInfo, LogWarning կամ LogError բլոկները։'],
    ja: ['コンソール', 'クリア', '閉じる', '実行中のアプリのメッセージがここに表示されます。', 'AI Companion に接続するか Web シミュレーターを開き、Notifier の LogInfo・LogWarning・LogError ブロックを使ってください。'],
    ko: ['콘솔', '지우기', '닫기', '실행 중인 앱의 메시지가 여기에 표시됩니다.', 'AI Companion을 연결하거나 웹 시뮬레이터를 열고 Notifier의 LogInfo, LogWarning, LogError 블록을 사용하세요.'],
    zh_CN: ['控制台', '清空', '关闭', '运行中的应用消息会显示在这里。', '连接 AI Companion 或打开网页模拟器，然后使用对话框组件的 LogInfo、LogWarning 或 LogError 积木。'],
    zh_TW: ['主控台', '清除', '關閉', '執行中的應用程式訊息會顯示在這裡。', '連線 AI Companion 或開啟網頁模擬器，然後使用對話框元件的 LogInfo、LogWarning 或 LogError 積木。']
  };
  function tr() {
    var l = '';
    var m = /[?&]locale=([a-zA-Z_]+)/.exec(location.search);
    if (m) l = m[1];
    if (!l) { try { l = localStorage.getItem('capforge.help.lang') || ''; } catch (e) {} }
    if (!l) l = document.documentElement.lang || navigator.language || 'en';
    l = l.replace('-', '_');
    if (/^zh/i.test(l)) return /tw|hk|hant/i.test(l) ? T.zh_TW : T.zh_CN;
    return T[l.slice(0, 2).toLowerCase()] || T.en;
  }

  function css() {
    if (document.getElementById('cf-console-css')) return;
    var st = document.createElement('style');
    st.id = 'cf-console-css';
    st.textContent =
      '#aiConsolePanel{display:flex;flex-direction:column;overflow:hidden!important;background:var(--cf-con-bg,#fff)!important;' +
      'color:var(--cf-con-fg,#1d2330);border-left:1px solid rgba(127,127,127,.25);border-radius:14px;' +
      'font:13px/1.4 Poppins,system-ui,sans-serif;box-sizing:border-box;' +
      'position:fixed!important;right:16px;bottom:16px;width:min(380px,calc(100vw - 32px))!important;height:min(45vh,420px)!important;' +
      'z-index:900;box-shadow:0 12px 32px rgba(0,0,0,.22);}' +
      '#aiConsolePanel .cf-con-hd{display:flex;align-items:center;gap:6px;padding:8px 10px;' +
      'border-bottom:1px solid rgba(127,127,127,.25);}' +
      '#aiConsolePanel .cf-con-hd b{flex:1;font-weight:600;}' +
      '#aiConsolePanel .cf-con-hd button{border:0;background:rgba(127,127,127,.14);color:inherit;border-radius:8px;' +
      'padding:5px 10px;cursor:pointer;font:inherit;}' +
      '#aiConsolePanel .cf-con-hd button:hover{background:rgba(127,127,127,.28);}' +
      '#aiConsolePanel .cf-con-list{flex:1;overflow-y:auto;padding:6px 10px;font-family:ui-monospace,Menlo,Consolas,monospace;font-size:12px;}' +
      '#aiConsolePanel .cf-con-list>div{padding:4px 0;border-bottom:1px dashed rgba(127,127,127,.2);white-space:pre-wrap;word-break:break-word;}' +
      '#aiConsolePanel .cf-con-list time{opacity:.6;margin-right:6px;}' +
      '#aiConsolePanel .cf-con-list span.Info{color:#2f6fed;font-weight:600;}' +
      '#aiConsolePanel .cf-con-list span.Warning{color:#d98500;font-weight:700;}' +
      '#aiConsolePanel .cf-con-list span.Error{color:#e0433a;font-weight:700;}' +
      '#aiConsolePanel .cf-con-empty{padding:18px 14px;opacity:.75;line-height:1.5;}' +
      '#aiConsolePanel .cf-con-empty b{display:block;margin-bottom:6px;opacity:1;}';
    document.head.appendChild(st);
  }

  var pending = [];

  function panel() {
    var p = document.getElementById('aiConsolePanel');
    if (!p) return null;
    if (!p.querySelector('.cf-con-hd')) build(p);
    return p;
  }

  function isDark() {
    var c = getComputedStyle(document.body).backgroundColor || '';
    var m = /rgba?\((\d+),\s*(\d+),\s*(\d+)/.exec(c);
    if (!m) return false;
    return (0.299 * m[1] + 0.587 * m[2] + 0.114 * m[3]) < 110;
  }

  function build(p) {
    css();
    if (isDark()) { p.style.setProperty('--cf-con-bg', '#1b1e27'); p.style.setProperty('--cf-con-fg', '#e8eaf2'); }
    var t = tr();
    p.innerHTML = '';
    var hd = document.createElement('div');
    hd.className = 'cf-con-hd';
    var b = document.createElement('b');
    b.textContent = t[0];
    hd.appendChild(b);
    var clr = document.createElement('button');
    clr.type = 'button'; clr.textContent = t[1];
    clr.addEventListener('click', clear);
    hd.appendChild(clr);
    var x = document.createElement('button');
    x.type = 'button'; x.innerHTML = '<span style="font-family:\'Material Symbols Rounded\';font-size:18px;line-height:1;font-feature-settings:\'liga\';vertical-align:-3px" aria-hidden="true">close</span>'; x.title = t[2]; x.setAttribute('aria-label', t[2]);
    x.addEventListener('click', function () {
      if (window.ConsolePanel_hide) window.ConsolePanel_hide(); else p.style.display = 'none';
    });
    hd.appendChild(x);
    p.appendChild(hd);
    var list = document.createElement('div');
    list.className = 'cf-con-list';
    list.setAttribute('role', 'log');
    list.setAttribute('aria-live', 'polite');
    p.appendChild(list);
    empty(list);
  }

  function empty(list) {
    var t = tr();
    var e = document.createElement('div');
    e.className = 'cf-con-empty';
    var b = document.createElement('b');
    b.textContent = t[3];
    e.appendChild(b);
    e.appendChild(document.createTextNode(t[4]));
    list.appendChild(e);
  }

  function clear() {
    var p = panel();
    if (!p) return;
    var list = p.querySelector('.cf-con-list');
    list.innerHTML = '';
    empty(list);
  }

  function add(type, msg) {
    var p = panel();
    if (!p) { pending.push([type, msg]); return; }
    var list = p.querySelector('.cf-con-list');
    var e = list.querySelector('.cf-con-empty');
    if (e) e.remove();
    type = String(type || 'Info');
    var k = /err/i.test(type) ? 'Error' : (/warn/i.test(type) ? 'Warning' : 'Info');
    var row = document.createElement('div');
    var tm = document.createElement('time');
    var d = new Date();
    tm.textContent = ('0' + d.getHours()).slice(-2) + ':' + ('0' + d.getMinutes()).slice(-2) + ':' + ('0' + d.getSeconds()).slice(-2);
    row.appendChild(tm);
    var s = document.createElement('span');
    s.className = k;
    s.textContent = k;
    row.appendChild(s);
    row.appendChild(document.createTextNode(': ' + String(msg)));
    list.appendChild(row);
    while (list.children.length > 500) list.removeChild(list.firstChild);
    list.scrollTop = list.scrollHeight;
  }

  // Build the panel as soon as the editor creates it.
  var mo = new MutationObserver(function () {
    if (panel()) {
      mo.disconnect();
      var q = pending; pending = [];
      q.forEach(function (x) { add(x[0], x[1]); });
    }
  });
  function start() {
    if (panel()) return;
    mo.observe(document.body, { childList: true, subtree: true });
  }
  if (document.body) start(); else document.addEventListener('DOMContentLoaded', start);

  window.CapForgeConsole = { add: add, clear: clear };
})();
