// -*- mode: javascript; js-indent-level: 2; -*-
// Copyright 2026 the CapForge Studio contributors
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

/**
 * AI app builder (Projects > Create app with AI).
 *
 * Step 1: the user describes an app. "Copy prompt" puts on the clipboard the
 * description plus a full spec of the CapForge app JSON format and the
 * component catalog (static/appbuilder/catalog.json), for any chat AI.
 * Step 2: the user pastes the AI's JSON back. It is checked against the
 * catalog, turned into Screen.scm and Screen.bky files (designer and blocks),
 * zipped as an .aia in the browser and imported as a new project.
 */
(function(global) {
  'use strict';

  var catalog = null;
  var loading = null;
  var forced = '';
  // Extensions (.aix) the user added in the dialog. Each one is
  // {file, files: {path in the .aix: Uint8Array}, comps: {name: catalog entry}}.
  var exts = [];
  // The app being improved ("Improve an app I already have"), or null for a new app.
  // {id, name, props, files: {path: Uint8Array}, screens: [{name, scm, bky}], assets: [name],
  //  comps: {name: catalog entry}, theme}
  var base = null;

  // ---------------------------------------------------------------- i18n
  var S = {
    en: {
      title: 'Create app with AI', menu: 'Create app with AI',
      step1: '1. Describe the app you want',
      step1hint: 'Write what the app does, its screens, colors and style. The more detail, the better.',
      placeholder: 'Example: a to-do list app with a purple theme. One screen with a text box, an Add button and a list. Tapping an item asks whether to delete it. Save the list on the phone.',
      copy: 'Copy prompt', copied: 'Prompt copied. Paste it in ChatGPT, Gemini, Claude or another AI.',
      copyFail: 'Could not copy. Select the text below and copy it.',
      showPrompt: 'Show the full prompt',
      step2: '2. Paste the JSON the AI gave you',
      step2hint: 'Paste the whole answer. The JSON is found even with text around it.',
      jsonPh: 'Paste the JSON here',
      build: 'Create app', building: 'Creating the app...',
      empty: 'Describe the app first.', noJson: 'Paste the JSON first.',
      badJson: 'This is not valid JSON:', done: 'App created.', warnings: 'Notes:',
      error: 'Could not create the app:', close: 'Close', loadFail: 'Could not load the component list:',
      extTitle: 'Extensions (optional)', extHint: 'Add .aix files so the AI can use them. They are put in the new project.', extAdd: 'Add .aix', extRemove: 'Remove', extBad: 'Not a valid extension:', extMissing: 'not a built-in component. Add its .aix file under Extensions and create the app again.',
      modeNew: 'Create a new app', modeImprove: 'Improve an app I already have', pick: 'App to improve', noProjects: 'You have no projects yet. Create a new app first.', step1i: '1. Say what to improve', step1ih: 'Say what to change or add: looks, new screens, new features, fixes. The AI gets your whole app and gives back an improved copy. Your app stays as it is.', phI: 'Example: make the look more modern with rounded cards, add a score that is saved on the phone and a sound when the player wins.', buildI: 'Create improved copy', doneI: 'Improved copy created as', copyNote: 'The improved copy is created as a new project; the original is not changed.'
    },
    pt_BR: {
      title: 'Criar app com IA', menu: 'Criar app com IA',
      step1: '1. Descreva o app que você quer',
      step1hint: 'Diga o que o app faz, as telas, as cores e o estilo. Quanto mais detalhes, melhor.',
      placeholder: 'Exemplo: um app de lista de tarefas com tema roxo. Uma tela com caixa de texto, botão Adicionar e uma lista. Ao tocar num item, pergunta se quer apagar. Salva a lista no celular.',
      copy: 'Copiar prompt', copied: 'Prompt copiado. Cole no ChatGPT, Gemini, Claude ou outra IA.',
      copyFail: 'Não deu para copiar. Selecione o texto abaixo e copie.',
      showPrompt: 'Ver o prompt completo',
      step2: '2. Cole o JSON que a IA devolveu',
      step2hint: 'Pode colar a resposta inteira. O JSON é encontrado mesmo com texto em volta.',
      jsonPh: 'Cole o JSON aqui',
      build: 'Criar app', building: 'Criando o app...',
      empty: 'Descreva o app primeiro.', noJson: 'Cole o JSON primeiro.',
      badJson: 'Este JSON não é válido:', done: 'App criado.', warnings: 'Observações:',
      error: 'Não foi possível criar o app:', close: 'Fechar', loadFail: 'Não foi possível carregar a lista de componentes:',
      extTitle: 'Extensões (opcional)', extHint: 'Adicione arquivos .aix para a IA poder usá-los. Eles vão junto no novo projeto.', extAdd: 'Adicionar .aix', extRemove: 'Remover', extBad: 'Extensão inválida:', extMissing: 'não é um componente nativo. Adicione o arquivo .aix dele em Extensões e crie o app de novo.',
      modeNew: 'Criar um app novo', modeImprove: 'Melhorar um app que já tenho', pick: 'App para melhorar', noProjects: 'Você ainda não tem projetos. Crie um app novo primeiro.', step1i: '1. Diga o que melhorar', step1ih: 'Diga o que mudar ou acrescentar: visual, telas novas, funções novas, correções. A IA recebe o app inteiro e devolve uma cópia melhorada. O seu app continua como está.', phI: 'Exemplo: deixe o visual mais moderno com cartões arredondados, coloque um placar salvo no celular e um som quando o jogador vencer.', buildI: 'Criar cópia melhorada', doneI: 'Cópia melhorada criada como', copyNote: 'A cópia melhorada é criada como um projeto novo; o original não muda.'
    },
    pt: {
      title: 'Criar app com IA', menu: 'Criar app com IA',
      step1: '1. Descreva a app que pretende',
      step1hint: 'Diga o que a app faz, os ecrãs, as cores e o estilo. Quanto mais detalhes, melhor.',
      placeholder: 'Exemplo: uma app de lista de tarefas com tema roxo. Um ecrã com caixa de texto, botão Adicionar e uma lista. Ao tocar num item, pergunta se quer apagar. Guarda a lista no telemóvel.',
      copy: 'Copiar prompt', copied: 'Prompt copiado. Cole no ChatGPT, Gemini, Claude ou outra IA.',
      copyFail: 'Não foi possível copiar. Selecione o texto abaixo e copie.',
      showPrompt: 'Ver o prompt completo',
      step2: '2. Cole o JSON que a IA devolveu',
      step2hint: 'Pode colar a resposta inteira. O JSON é encontrado mesmo com texto à volta.',
      jsonPh: 'Cole o JSON aqui',
      build: 'Criar app', building: 'A criar a app...',
      empty: 'Descreva a app primeiro.', noJson: 'Cole o JSON primeiro.',
      badJson: 'Este JSON não é válido:', done: 'App criada.', warnings: 'Observações:',
      error: 'Não foi possível criar a app:', close: 'Fechar', loadFail: 'Não foi possível carregar a lista de componentes:',
      extTitle: 'Extensões (opcional)', extHint: 'Adicione ficheiros .aix para a IA os poder usar. Vão no novo projeto.', extAdd: 'Adicionar .aix', extRemove: 'Remover', extBad: 'Extensão inválida:', extMissing: 'não é um componente nativo. Adicione o ficheiro .aix em Extensões e crie a app de novo.',
      modeNew: 'Criar uma app nova', modeImprove: 'Melhorar uma app que já tenho', pick: 'App a melhorar', noProjects: 'Ainda não tem projetos. Crie primeiro uma app nova.', step1i: '1. Diga o que melhorar', step1ih: 'Diga o que mudar ou acrescentar: aspeto, ecrãs novos, funções novas, correções. A IA recebe a app inteira e devolve uma cópia melhorada. A sua app fica como está.', phI: 'Exemplo: deixe o aspeto mais moderno com cartões arredondados, junte uma pontuação guardada no telemóvel e um som quando o jogador ganha.', buildI: 'Criar cópia melhorada', doneI: 'Cópia melhorada criada como', copyNote: 'A cópia melhorada é criada como um projeto novo; o original não muda.'
    },
    es: {
      title: 'Crear app con IA', menu: 'Crear app con IA',
      step1: '1. Describe la app que quieres',
      step1hint: 'Explica qué hace la app, sus pantallas, colores y estilo. Cuanto más detalle, mejor.',
      placeholder: 'Ejemplo: una app de lista de tareas con tema morado. Una pantalla con un cuadro de texto, un botón Agregar y una lista. Al tocar un elemento pregunta si quieres borrarlo. Guarda la lista en el teléfono.',
      copy: 'Copiar prompt', copied: 'Prompt copiado. Pégalo en ChatGPT, Gemini, Claude u otra IA.',
      copyFail: 'No se pudo copiar. Selecciona el texto de abajo y cópialo.',
      showPrompt: 'Ver el prompt completo',
      step2: '2. Pega el JSON que te dio la IA',
      step2hint: 'Puedes pegar la respuesta entera. El JSON se encuentra aunque tenga texto alrededor.',
      jsonPh: 'Pega el JSON aquí',
      build: 'Crear app', building: 'Creando la app...',
      empty: 'Primero describe la app.', noJson: 'Primero pega el JSON.',
      badJson: 'Este JSON no es válido:', done: 'App creada.', warnings: 'Notas:',
      error: 'No se pudo crear la app:', close: 'Cerrar', loadFail: 'No se pudo cargar la lista de componentes:',
      extTitle: 'Extensiones (opcional)', extHint: 'Añade archivos .aix para que la IA pueda usarlos. Se incluyen en el nuevo proyecto.', extAdd: 'Añadir .aix', extRemove: 'Quitar', extBad: 'Extensión no válida:', extMissing: 'no es un componente integrado. Añade su archivo .aix en Extensiones y vuelve a crear la app.',
      modeNew: 'Crear una app nueva', modeImprove: 'Mejorar una app que ya tengo', pick: 'App para mejorar', noProjects: 'Aún no tienes proyectos. Crea primero una app nueva.', step1i: '1. Di qué mejorar', step1ih: 'Di qué cambiar o añadir: aspecto, pantallas nuevas, funciones nuevas, correcciones. La IA recibe toda la app y devuelve una copia mejorada. Tu app queda como está.', phI: 'Ejemplo: haz el aspecto más moderno con tarjetas redondeadas, añade una puntuación guardada en el teléfono y un sonido cuando el jugador gana.', buildI: 'Crear copia mejorada', doneI: 'Copia mejorada creada como', copyNote: 'La copia mejorada se crea como un proyecto nuevo; el original no cambia.'
    },
    ca: {
      title: 'Crea una app amb IA', menu: 'Crea una app amb IA',
      step1: '1. Descriu l\'app que vols',
      step1hint: 'Explica què fa l\'app, les pantalles, els colors i l\'estil. Com més detall, millor.',
      placeholder: 'Exemple: una app de llista de tasques amb tema lila. Una pantalla amb un quadre de text, un botó Afegeix i una llista. En tocar un element pregunta si el vols esborrar. Desa la llista al telèfon.',
      copy: 'Copia el prompt', copied: 'Prompt copiat. Enganxa\'l a ChatGPT, Gemini, Claude o una altra IA.',
      copyFail: 'No s\'ha pogut copiar. Selecciona el text de sota i copia\'l.',
      showPrompt: 'Mostra el prompt sencer',
      step2: '2. Enganxa el JSON que t\'ha donat la IA',
      step2hint: 'Pots enganxar tota la resposta. El JSON es troba encara que tingui text al voltant.',
      jsonPh: 'Enganxa el JSON aquí',
      build: 'Crea l\'app', building: 'S\'està creant l\'app...',
      empty: 'Primer descriu l\'app.', noJson: 'Primer enganxa el JSON.',
      badJson: 'Aquest JSON no és vàlid:', done: 'App creada.', warnings: 'Notes:',
      error: 'No s\'ha pogut crear l\'app:', close: 'Tanca', loadFail: 'No s\'ha pogut carregar la llista de components:',
      extTitle: 'Extensions (opcional)', extHint: 'Afegeix fitxers .aix perquè la IA els pugui fer servir. S\'inclouen al projecte nou.', extAdd: 'Afegeix .aix', extRemove: 'Treu', extBad: 'Extensió no vàlida:', extMissing: 'no és un component integrat. Afegeix el seu fitxer .aix a Extensions i torna a crear l\'app.',
      modeNew: 'Crear una app nova', modeImprove: 'Millorar una app que ja tinc', pick: 'App per millorar', noProjects: 'Encara no tens projectes. Crea primer una app nova.', step1i: '1. Digues què millorar', step1ih: 'Digues què canviar o afegir: aspecte, pantalles noves, funcions noves, correccions. La IA rep tota l\'app i torna una còpia millorada. La teva app queda com està.', phI: 'Exemple: fes l\'aspecte més modern amb targetes arrodonides, afegeix una puntuació desada al telèfon i un so quan el jugador guanya.', buildI: 'Crear còpia millorada', doneI: 'Còpia millorada creada com', copyNote: 'La còpia millorada es crea com un projecte nou; l\'original no canvia.'
    },
    de: {
      title: 'App mit KI erstellen', menu: 'App mit KI erstellen',
      step1: '1. Beschreibe die gewünschte App',
      step1hint: 'Schreibe, was die App macht, ihre Bildschirme, Farben und ihren Stil. Je genauer, desto besser.',
      placeholder: 'Beispiel: eine Aufgabenlisten-App mit lila Design. Ein Bildschirm mit Textfeld, Hinzufügen-Knopf und Liste. Beim Antippen eines Eintrags wird gefragt, ob er gelöscht werden soll. Die Liste wird auf dem Telefon gespeichert.',
      copy: 'Prompt kopieren', copied: 'Prompt kopiert. Füge ihn in ChatGPT, Gemini, Claude oder eine andere KI ein.',
      copyFail: 'Kopieren nicht möglich. Markiere den Text unten und kopiere ihn.',
      showPrompt: 'Ganzen Prompt anzeigen',
      step2: '2. Füge das JSON der KI ein',
      step2hint: 'Du kannst die ganze Antwort einfügen. Das JSON wird auch mit Text drumherum gefunden.',
      jsonPh: 'JSON hier einfügen',
      build: 'App erstellen', building: 'App wird erstellt...',
      empty: 'Beschreibe zuerst die App.', noJson: 'Füge zuerst das JSON ein.',
      badJson: 'Dieses JSON ist ungültig:', done: 'App erstellt.', warnings: 'Hinweise:',
      error: 'Die App konnte nicht erstellt werden:', close: 'Schließen', loadFail: 'Die Komponentenliste konnte nicht geladen werden:',
      extTitle: 'Erweiterungen (optional)', extHint: 'Füge .aix-Dateien hinzu, damit die KI sie nutzen kann. Sie kommen ins neue Projekt.', extAdd: '.aix hinzufügen', extRemove: 'Entfernen', extBad: 'Keine gültige Erweiterung:', extMissing: 'ist keine eingebaute Komponente. Füge ihre .aix-Datei unter Erweiterungen hinzu und erstelle die App erneut.',
      modeNew: 'Neue App erstellen', modeImprove: 'Eine vorhandene App verbessern', pick: 'Zu verbessernde App', noProjects: 'Du hast noch keine Projekte. Erstelle zuerst eine neue App.', step1i: '1. Sag, was verbessert werden soll', step1ih: 'Sag, was geändert oder ergänzt werden soll: Aussehen, neue Bildschirme, neue Funktionen, Korrekturen. Die KI bekommt die ganze App und gibt eine verbesserte Kopie zurück. Deine App bleibt unverändert.', phI: 'Beispiel: moderneres Aussehen mit abgerundeten Karten, ein Punktestand, der auf dem Handy gespeichert wird, und ein Ton, wenn der Spieler gewinnt.', buildI: 'Verbesserte Kopie erstellen', doneI: 'Verbesserte Kopie erstellt als', copyNote: 'Die verbesserte Kopie wird als neues Projekt erstellt; das Original bleibt unverändert.'
    },
    fr: {
      title: 'Créer une app avec l\'IA', menu: 'Créer une app avec l\'IA',
      step1: '1. Décrivez l\'app souhaitée',
      step1hint: 'Dites ce que fait l\'app, ses écrans, ses couleurs et son style. Plus c\'est précis, mieux c\'est.',
      placeholder: 'Exemple : une app de liste de tâches au thème violet. Un écran avec une zone de texte, un bouton Ajouter et une liste. Toucher un élément demande s\'il faut le supprimer. La liste est enregistrée sur le téléphone.',
      copy: 'Copier le prompt', copied: 'Prompt copié. Collez-le dans ChatGPT, Gemini, Claude ou une autre IA.',
      copyFail: 'Copie impossible. Sélectionnez le texte ci-dessous et copiez-le.',
      showPrompt: 'Voir le prompt complet',
      step2: '2. Collez le JSON donné par l\'IA',
      step2hint: 'Vous pouvez coller toute la réponse. Le JSON est trouvé même entouré de texte.',
      jsonPh: 'Collez le JSON ici',
      build: 'Créer l\'app', building: 'Création de l\'app...',
      empty: 'Décrivez d\'abord l\'app.', noJson: 'Collez d\'abord le JSON.',
      badJson: 'Ce JSON n\'est pas valide :', done: 'App créée.', warnings: 'Remarques :',
      error: 'Impossible de créer l\'app :', close: 'Fermer', loadFail: 'Impossible de charger la liste des composants :',
      extTitle: 'Extensions (facultatif)', extHint: 'Ajoutez des fichiers .aix pour que l\'IA puisse les utiliser. Ils sont ajoutés au nouveau projet.', extAdd: 'Ajouter un .aix', extRemove: 'Retirer', extBad: 'Extension non valide :', extMissing: 'n\'est pas un composant intégré. Ajoutez son fichier .aix dans Extensions et recréez l\'app.',
      modeNew: 'Créer une nouvelle app', modeImprove: 'Améliorer une app que j\'ai déjà', pick: 'App à améliorer', noProjects: 'Vous n\'avez pas encore de projet. Créez d\'abord une nouvelle app.', step1i: '1. Dites quoi améliorer', step1ih: 'Dites quoi changer ou ajouter : apparence, nouveaux écrans, nouvelles fonctions, corrections. L\'IA reçoit toute l\'app et rend une copie améliorée. Votre app reste telle quelle.', phI: 'Exemple : rendez l\'apparence plus moderne avec des cartes arrondies, ajoutez un score enregistré sur le téléphone et un son quand le joueur gagne.', buildI: 'Créer la copie améliorée', doneI: 'Copie améliorée créée sous le nom', copyNote: 'La copie améliorée est créée comme un nouveau projet ; l\'original ne change pas.'
    },
    hu: {
      title: 'Alkalmazás készítése MI-vel', menu: 'Alkalmazás készítése MI-vel',
      step1: '1. Írd le, milyen alkalmazást szeretnél',
      step1hint: 'Írd le, mit csinál, milyen képernyői, színei és stílusa van. Minél részletesebb, annál jobb.',
      placeholder: 'Példa: teendőlista alkalmazás lila témával. Egy képernyő szövegmezővel, Hozzáadás gombbal és listával. Egy elemre koppintva megkérdezi, törölje-e. A listát a telefonon menti.',
      copy: 'Prompt másolása', copied: 'Prompt kimásolva. Illeszd be a ChatGPT-be, Geminibe, Claude-ba vagy más MI-be.',
      copyFail: 'Nem sikerült másolni. Jelöld ki és másold ki az alábbi szöveget.',
      showPrompt: 'Teljes prompt megjelenítése',
      step2: '2. Illeszd be az MI által adott JSON-t',
      step2hint: 'Beillesztheted a teljes választ. A JSON-t akkor is megtalálja, ha szöveg veszi körül.',
      jsonPh: 'Illeszd be ide a JSON-t',
      build: 'Alkalmazás létrehozása', building: 'Az alkalmazás készül...',
      empty: 'Előbb írd le az alkalmazást.', noJson: 'Előbb illeszd be a JSON-t.',
      badJson: 'Ez a JSON nem érvényes:', done: 'Az alkalmazás elkészült.', warnings: 'Megjegyzések:',
      error: 'Nem sikerült létrehozni az alkalmazást:', close: 'Bezárás', loadFail: 'Nem sikerült betölteni a komponenslistát:',
      extTitle: 'Bővítmények (nem kötelező)', extHint: 'Adj hozzá .aix fájlokat, hogy az MI használhassa őket. Az új projektbe kerülnek.', extAdd: '.aix hozzáadása', extRemove: 'Eltávolítás', extBad: 'Érvénytelen bővítmény:', extMissing: 'nem beépített komponens. Add hozzá a .aix fájlját a Bővítményeknél, és hozd létre újra az alkalmazást.'
    },
    hy: {
      title: 'Ստեղծել հավելված ԱԲ-ով', menu: 'Ստեղծել հավելված ԱԲ-ով',
      step1: '1. Նկարագրեք ձեր ուզած հավելվածը',
      step1hint: 'Գրեք, թե ինչ է անում հավելվածը, նրա էկրանները, գույները և ոճը։ Որքան մանրամասն, այնքան լավ։',
      placeholder: 'Օրինակ՝ առաջադրանքների ցուցակի հավելված մանուշակագույն թեմայով։ Մեկ էկրան՝ տեքստային դաշտով, Ավելացնել կոճակով և ցուցակով։',
      copy: 'Պատճենել հուշումը', copied: 'Հուշումը պատճենված է։ Տեղադրեք այն ChatGPT-ում, Gemini-ում, Claude-ում կամ այլ ԱԲ-ում։',
      copyFail: 'Չհաջողվեց պատճենել։ Ընտրեք ներքևի տեքստը և պատճենեք։',
      showPrompt: 'Ցույց տալ ամբողջ հուշումը',
      step2: '2. Տեղադրեք ԱԲ-ի տված JSON-ը',
      step2hint: 'Կարող եք տեղադրել ամբողջ պատասխանը։',
      jsonPh: 'Տեղադրեք JSON-ը այստեղ',
      build: 'Ստեղծել հավելվածը', building: 'Հավելվածը ստեղծվում է...',
      empty: 'Նախ նկարագրեք հավելվածը։', noJson: 'Նախ տեղադրեք JSON-ը։',
      badJson: 'Այս JSON-ը վավեր չէ՝', done: 'Հավելվածը ստեղծված է։', warnings: 'Նշումներ՝',
      error: 'Չհաջողվեց ստեղծել հավելվածը՝', close: 'Փակել', loadFail: 'Չհաջողվեց բեռնել բաղադրիչների ցուցակը՝',
      extTitle: 'Ընդլայնումներ (ըստ ցանկության)', extHint: 'Ավելացրեք .aix ֆայլեր, որպեսզի ԱԲ-ն կարողանա օգտագործել դրանք։ Դրանք կավելացվեն նոր նախագծին։', extAdd: 'Ավելացնել .aix', extRemove: 'Հեռացնել', extBad: 'Անվավեր ընդլայնում՝', extMissing: 'ներկառուցված բաղադրիչ չէ։ Ավելացրեք դրա .aix ֆայլը Ընդլայնումներում և նորից ստեղծեք հավելվածը։'
    },
    it: {
      title: 'Crea un\'app con l\'IA', menu: 'Crea un\'app con l\'IA',
      step1: '1. Descrivi l\'app che vuoi',
      step1hint: 'Scrivi cosa fa l\'app, le schermate, i colori e lo stile. Più dettagli, meglio è.',
      placeholder: 'Esempio: un\'app per la lista delle cose da fare con tema viola. Una schermata con casella di testo, pulsante Aggiungi e una lista. Toccando un elemento chiede se eliminarlo. Salva la lista sul telefono.',
      copy: 'Copia il prompt', copied: 'Prompt copiato. Incollalo in ChatGPT, Gemini, Claude o un\'altra IA.',
      copyFail: 'Impossibile copiare. Seleziona il testo qui sotto e copialo.',
      showPrompt: 'Mostra il prompt completo',
      step2: '2. Incolla il JSON fornito dall\'IA',
      step2hint: 'Puoi incollare tutta la risposta. Il JSON viene trovato anche con testo intorno.',
      jsonPh: 'Incolla qui il JSON',
      build: 'Crea l\'app', building: 'Creazione dell\'app...',
      empty: 'Prima descrivi l\'app.', noJson: 'Prima incolla il JSON.',
      badJson: 'Questo JSON non è valido:', done: 'App creata.', warnings: 'Note:',
      error: 'Impossibile creare l\'app:', close: 'Chiudi', loadFail: 'Impossibile caricare l\'elenco dei componenti:',
      extTitle: 'Estensioni (facoltative)', extHint: 'Aggiungi file .aix perché l\'IA possa usarli. Vengono inclusi nel nuovo progetto.', extAdd: 'Aggiungi .aix', extRemove: 'Rimuovi', extBad: 'Estensione non valida:', extMissing: 'non è un componente integrato. Aggiungi il suo file .aix in Estensioni e crea di nuovo l\'app.',
      modeNew: 'Crea una nuova app', modeImprove: 'Migliora un\'app che ho già', pick: 'App da migliorare', noProjects: 'Non hai ancora progetti. Crea prima una nuova app.', step1i: '1. Di\' cosa migliorare', step1ih: 'Di\' cosa cambiare o aggiungere: aspetto, nuove schermate, nuove funzioni, correzioni. L\'IA riceve tutta l\'app e restituisce una copia migliorata. La tua app resta com\'è.', phI: 'Esempio: rendi l\'aspetto più moderno con schede arrotondate, aggiungi un punteggio salvato sul telefono e un suono quando il giocatore vince.', buildI: 'Crea copia migliorata', doneI: 'Copia migliorata creata come', copyNote: 'La copia migliorata viene creata come nuovo progetto; l\'originale non cambia.'
    },
    ja: {
      title: 'AIでアプリを作成', menu: 'AIでアプリを作成',
      step1: '1. 作りたいアプリを説明する',
      step1hint: 'アプリの機能、画面、色、スタイルを書いてください。詳しいほど良い結果になります。',
      placeholder: '例: 紫のテーマのやることリストアプリ。テキストボックス、追加ボタン、リストのある画面が1つ。項目をタップすると削除するか確認する。リストは端末に保存する。',
      copy: 'プロンプトをコピー', copied: 'プロンプトをコピーしました。ChatGPT、Gemini、Claude などのAIに貼り付けてください。',
      copyFail: 'コピーできませんでした。下のテキストを選択してコピーしてください。',
      showPrompt: 'プロンプト全体を表示',
      step2: '2. AIが返したJSONを貼り付ける',
      step2hint: '回答全体を貼り付けても大丈夫です。周りに文章があってもJSONを見つけます。',
      jsonPh: 'ここにJSONを貼り付け',
      build: 'アプリを作成', building: 'アプリを作成中...',
      empty: '先にアプリを説明してください。', noJson: '先にJSONを貼り付けてください。',
      badJson: 'このJSONは正しくありません:', done: 'アプリを作成しました。', warnings: '注意:',
      error: 'アプリを作成できませんでした:', close: '閉じる', loadFail: 'コンポーネント一覧を読み込めませんでした:',
      extTitle: '拡張機能 (任意)', extHint: 'AI が使えるように .aix ファイルを追加します。新しいプロジェクトに含まれます。', extAdd: '.aix を追加', extRemove: '削除', extBad: '無効な拡張機能です:', extMissing: 'は組み込みコンポーネントではありません。拡張機能に .aix ファイルを追加して、もう一度アプリを作成してください。'
    },
    ko: {
      title: 'AI로 앱 만들기', menu: 'AI로 앱 만들기',
      step1: '1. 원하는 앱을 설명하세요',
      step1hint: '앱이 하는 일, 화면, 색상과 스타일을 적어 주세요. 자세할수록 좋습니다.',
      placeholder: '예: 보라색 테마의 할 일 목록 앱. 텍스트 상자, 추가 버튼, 목록이 있는 화면 하나. 항목을 누르면 삭제할지 묻습니다. 목록은 휴대폰에 저장합니다.',
      copy: '프롬프트 복사', copied: '프롬프트를 복사했습니다. ChatGPT, Gemini, Claude 등 AI에 붙여 넣으세요.',
      copyFail: '복사하지 못했습니다. 아래 텍스트를 선택해 복사하세요.',
      showPrompt: '전체 프롬프트 보기',
      step2: '2. AI가 준 JSON을 붙여 넣으세요',
      step2hint: '답변 전체를 붙여 넣어도 됩니다. 주변에 글이 있어도 JSON을 찾습니다.',
      jsonPh: '여기에 JSON 붙여 넣기',
      build: '앱 만들기', building: '앱을 만드는 중...',
      empty: '먼저 앱을 설명하세요.', noJson: '먼저 JSON을 붙여 넣으세요.',
      badJson: '올바른 JSON이 아닙니다:', done: '앱을 만들었습니다.', warnings: '참고:',
      error: '앱을 만들지 못했습니다:', close: '닫기', loadFail: '구성 요소 목록을 불러오지 못했습니다:',
      extTitle: '확장 기능 (선택)', extHint: 'AI가 사용할 수 있도록 .aix 파일을 추가하세요. 새 프로젝트에 포함됩니다.', extAdd: '.aix 추가', extRemove: '제거', extBad: '올바른 확장 기능이 아닙니다:', extMissing: '은(는) 기본 구성 요소가 아닙니다. 확장 기능에 .aix 파일을 추가하고 앱을 다시 만드세요.'
    },
    lt: {
      title: 'Kurti programėlę su DI', menu: 'Kurti programėlę su DI',
      step1: '1. Aprašykite norimą programėlę',
      step1hint: 'Parašykite, ką programėlė daro, jos ekranus, spalvas ir stilių. Kuo daugiau detalių, tuo geriau.',
      placeholder: 'Pavyzdys: užduočių sąrašo programėlė su violetine tema. Vienas ekranas su teksto laukeliu, mygtuku Pridėti ir sąrašu. Palietus įrašą klausia, ar jį ištrinti. Sąrašas saugomas telefone.',
      copy: 'Kopijuoti užklausą', copied: 'Užklausa nukopijuota. Įklijuokite ją į ChatGPT, Gemini, Claude ar kitą DI.',
      copyFail: 'Nepavyko nukopijuoti. Pažymėkite tekstą žemiau ir nukopijuokite.',
      showPrompt: 'Rodyti visą užklausą',
      step2: '2. Įklijuokite DI pateiktą JSON',
      step2hint: 'Galite įklijuoti visą atsakymą. JSON randamas net ir su tekstu aplink.',
      jsonPh: 'Įklijuokite JSON čia',
      build: 'Kurti programėlę', building: 'Kuriama programėlė...',
      empty: 'Pirmiausia aprašykite programėlę.', noJson: 'Pirmiausia įklijuokite JSON.',
      badJson: 'Šis JSON netinkamas:', done: 'Programėlė sukurta.', warnings: 'Pastabos:',
      error: 'Nepavyko sukurti programėlės:', close: 'Uždaryti', loadFail: 'Nepavyko įkelti komponentų sąrašo:',
      extTitle: 'Plėtiniai (nebūtina)', extHint: 'Pridėkite .aix failus, kad DI galėtų juos naudoti. Jie įtraukiami į naują projektą.', extAdd: 'Pridėti .aix', extRemove: 'Pašalinti', extBad: 'Netinkamas plėtinys:', extMissing: 'nėra integruotas komponentas. Pridėkite jo .aix failą skiltyje Plėtiniai ir sukurkite programėlę iš naujo.'
    },
    nl: {
      title: 'App maken met AI', menu: 'App maken met AI',
      step1: '1. Beschrijf de app die je wilt',
      step1hint: 'Schrijf wat de app doet, de schermen, kleuren en stijl. Hoe meer details, hoe beter.',
      placeholder: 'Voorbeeld: een takenlijst-app met een paars thema. Eén scherm met een tekstvak, een knop Toevoegen en een lijst. Als je op een item tikt, vraagt de app of het verwijderd moet worden. De lijst wordt op de telefoon bewaard.',
      copy: 'Prompt kopiëren', copied: 'Prompt gekopieerd. Plak hem in ChatGPT, Gemini, Claude of een andere AI.',
      copyFail: 'Kopiëren lukte niet. Selecteer de tekst hieronder en kopieer hem.',
      showPrompt: 'Volledige prompt tonen',
      step2: '2. Plak de JSON van de AI',
      step2hint: 'Je mag het hele antwoord plakken. De JSON wordt ook gevonden als er tekst omheen staat.',
      jsonPh: 'Plak de JSON hier',
      build: 'App maken', building: 'App wordt gemaakt...',
      empty: 'Beschrijf eerst de app.', noJson: 'Plak eerst de JSON.',
      badJson: 'Deze JSON is ongeldig:', done: 'App gemaakt.', warnings: 'Opmerkingen:',
      error: 'De app kon niet worden gemaakt:', close: 'Sluiten', loadFail: 'De componentenlijst kon niet worden geladen:',
      extTitle: 'Extensies (optioneel)', extHint: 'Voeg .aix-bestanden toe zodat de AI ze kan gebruiken. Ze gaan mee in het nieuwe project.', extAdd: '.aix toevoegen', extRemove: 'Verwijderen', extBad: 'Geen geldige extensie:', extMissing: 'is geen ingebouwde component. Voeg het .aix-bestand toe bij Extensies en maak de app opnieuw.'
    },
    pl: {
      title: 'Utwórz aplikację z AI', menu: 'Utwórz aplikację z AI',
      step1: '1. Opisz aplikację, której potrzebujesz',
      step1hint: 'Napisz, co robi aplikacja, jakie ma ekrany, kolory i styl. Im więcej szczegółów, tym lepiej.',
      placeholder: 'Przykład: aplikacja z listą zadań w fioletowym motywie. Jeden ekran z polem tekstowym, przyciskiem Dodaj i listą. Dotknięcie elementu pyta, czy go usunąć. Lista jest zapisywana w telefonie.',
      copy: 'Kopiuj prompt', copied: 'Prompt skopiowany. Wklej go do ChatGPT, Gemini, Claude lub innej AI.',
      copyFail: 'Nie udało się skopiować. Zaznacz tekst poniżej i skopiuj go.',
      showPrompt: 'Pokaż cały prompt',
      step2: '2. Wklej JSON otrzymany od AI',
      step2hint: 'Możesz wkleić całą odpowiedź. JSON zostanie znaleziony nawet z tekstem dookoła.',
      jsonPh: 'Wklej tutaj JSON',
      build: 'Utwórz aplikację', building: 'Tworzenie aplikacji...',
      empty: 'Najpierw opisz aplikację.', noJson: 'Najpierw wklej JSON.',
      badJson: 'Ten JSON jest nieprawidłowy:', done: 'Aplikacja utworzona.', warnings: 'Uwagi:',
      error: 'Nie udało się utworzyć aplikacji:', close: 'Zamknij', loadFail: 'Nie udało się wczytać listy komponentów:',
      extTitle: 'Rozszerzenia (opcjonalnie)', extHint: 'Dodaj pliki .aix, aby AI mogła ich używać. Trafią do nowego projektu.', extAdd: 'Dodaj .aix', extRemove: 'Usuń', extBad: 'Nieprawidłowe rozszerzenie:', extMissing: 'nie jest wbudowanym komponentem. Dodaj jego plik .aix w sekcji Rozszerzenia i utwórz aplikację ponownie.'
    },
    ru: {
      title: 'Создать приложение с ИИ', menu: 'Создать приложение с ИИ',
      step1: '1. Опишите нужное приложение',
      step1hint: 'Напишите, что делает приложение, какие у него экраны, цвета и стиль. Чем подробнее, тем лучше.',
      placeholder: 'Пример: приложение со списком дел в фиолетовой теме. Один экран с текстовым полем, кнопкой «Добавить» и списком. При нажатии на пункт спрашивает, удалить ли его. Список сохраняется на телефоне.',
      copy: 'Скопировать промпт', copied: 'Промпт скопирован. Вставьте его в ChatGPT, Gemini, Claude или другой ИИ.',
      copyFail: 'Не удалось скопировать. Выделите текст ниже и скопируйте его.',
      showPrompt: 'Показать весь промпт',
      step2: '2. Вставьте JSON, который дал ИИ',
      step2hint: 'Можно вставить весь ответ. JSON будет найден, даже если вокруг есть текст.',
      jsonPh: 'Вставьте JSON сюда',
      build: 'Создать приложение', building: 'Создание приложения...',
      empty: 'Сначала опишите приложение.', noJson: 'Сначала вставьте JSON.',
      badJson: 'Этот JSON неверный:', done: 'Приложение создано.', warnings: 'Замечания:',
      error: 'Не удалось создать приложение:', close: 'Закрыть', loadFail: 'Не удалось загрузить список компонентов:',
      extTitle: 'Расширения (необязательно)', extHint: 'Добавьте файлы .aix, чтобы ИИ мог их использовать. Они попадут в новый проект.', extAdd: 'Добавить .aix', extRemove: 'Убрать', extBad: 'Недопустимое расширение:', extMissing: 'не встроенный компонент. Добавьте его файл .aix в разделе «Расширения» и создайте приложение снова.'
    },
    sv: {
      title: 'Skapa app med AI', menu: 'Skapa app med AI',
      step1: '1. Beskriv appen du vill ha',
      step1hint: 'Skriv vad appen gör, dess skärmar, färger och stil. Ju mer detaljer, desto bättre.',
      placeholder: 'Exempel: en att göra-lista med lila tema. En skärm med en textruta, en Lägg till-knapp och en lista. När man trycker på en rad frågar appen om den ska tas bort. Listan sparas i telefonen.',
      copy: 'Kopiera prompt', copied: 'Prompten är kopierad. Klistra in den i ChatGPT, Gemini, Claude eller en annan AI.',
      copyFail: 'Det gick inte att kopiera. Markera texten nedan och kopiera den.',
      showPrompt: 'Visa hela prompten',
      step2: '2. Klistra in JSON som AI:n gav dig',
      step2hint: 'Du kan klistra in hela svaret. JSON hittas även med text runt omkring.',
      jsonPh: 'Klistra in JSON här',
      build: 'Skapa appen', building: 'Skapar appen...',
      empty: 'Beskriv appen först.', noJson: 'Klistra in JSON först.',
      badJson: 'Denna JSON är ogiltig:', done: 'Appen är skapad.', warnings: 'Anmärkningar:',
      error: 'Det gick inte att skapa appen:', close: 'Stäng', loadFail: 'Det gick inte att läsa in komponentlistan:',
      extTitle: 'Tillägg (valfritt)', extHint: 'Lägg till .aix-filer så att AI:n kan använda dem. De följer med i det nya projektet.', extAdd: 'Lägg till .aix', extRemove: 'Ta bort', extBad: 'Inte ett giltigt tillägg:', extMissing: 'är ingen inbyggd komponent. Lägg till dess .aix-fil under Tillägg och skapa appen igen.'
    },
    tr: {
      title: 'Yapay zekâ ile uygulama oluştur', menu: 'Yapay zekâ ile uygulama oluştur',
      step1: '1. İstediğiniz uygulamayı anlatın',
      step1hint: 'Uygulamanın ne yaptığını, ekranlarını, renklerini ve stilini yazın. Ne kadar ayrıntı, o kadar iyi.',
      placeholder: 'Örnek: mor temalı bir yapılacaklar listesi uygulaması. Metin kutusu, Ekle düğmesi ve liste olan tek ekran. Bir öğeye dokununca silinsin mi diye sorar. Liste telefonda saklanır.',
      copy: 'İstemi kopyala', copied: 'İstem kopyalandı. ChatGPT, Gemini, Claude veya başka bir yapay zekâya yapıştırın.',
      copyFail: 'Kopyalanamadı. Aşağıdaki metni seçip kopyalayın.',
      showPrompt: 'İstemin tamamını göster',
      step2: '2. Yapay zekânın verdiği JSON\'u yapıştırın',
      step2hint: 'Yanıtın tamamını yapıştırabilirsiniz. Etrafında metin olsa da JSON bulunur.',
      jsonPh: 'JSON\'u buraya yapıştırın',
      build: 'Uygulamayı oluştur', building: 'Uygulama oluşturuluyor...',
      empty: 'Önce uygulamayı anlatın.', noJson: 'Önce JSON\'u yapıştırın.',
      badJson: 'Bu JSON geçerli değil:', done: 'Uygulama oluşturuldu.', warnings: 'Notlar:',
      error: 'Uygulama oluşturulamadı:', close: 'Kapat', loadFail: 'Bileşen listesi yüklenemedi:',
      extTitle: 'Uzantılar (isteğe bağlı)', extHint: 'Yapay zekânın kullanabilmesi için .aix dosyaları ekleyin. Yeni projeye eklenirler.', extAdd: '.aix ekle', extRemove: 'Kaldır', extBad: 'Geçerli bir uzantı değil:', extMissing: 'yerleşik bir bileşen değil. .aix dosyasını Uzantılar bölümüne ekleyip uygulamayı yeniden oluşturun.'
    },
    uk: {
      title: 'Створити застосунок з ШІ', menu: 'Створити застосунок з ШІ',
      step1: '1. Опишіть потрібний застосунок',
      step1hint: 'Напишіть, що робить застосунок, які в нього екрани, кольори й стиль. Чим докладніше, тим краще.',
      placeholder: 'Приклад: застосунок зі списком справ у фіолетовій темі. Один екран із текстовим полем, кнопкою «Додати» і списком. Після натискання на пункт питає, чи видалити його. Список зберігається на телефоні.',
      copy: 'Скопіювати промпт', copied: 'Промпт скопійовано. Вставте його в ChatGPT, Gemini, Claude або інший ШІ.',
      copyFail: 'Не вдалося скопіювати. Виділіть текст нижче й скопіюйте його.',
      showPrompt: 'Показати весь промпт',
      step2: '2. Вставте JSON, який дав ШІ',
      step2hint: 'Можна вставити всю відповідь. JSON буде знайдено, навіть якщо довкола є текст.',
      jsonPh: 'Вставте JSON сюди',
      build: 'Створити застосунок', building: 'Створення застосунку...',
      empty: 'Спершу опишіть застосунок.', noJson: 'Спершу вставте JSON.',
      badJson: 'Цей JSON недійсний:', done: 'Застосунок створено.', warnings: 'Зауваги:',
      error: 'Не вдалося створити застосунок:', close: 'Закрити', loadFail: 'Не вдалося завантажити список компонентів:',
      extTitle: 'Розширення (необов\'язково)', extHint: 'Додайте файли .aix, щоб ШІ міг їх використовувати. Вони потраплять у новий проєкт.', extAdd: 'Додати .aix', extRemove: 'Прибрати', extBad: 'Недійсне розширення:', extMissing: 'не вбудований компонент. Додайте його файл .aix у розділі «Розширення» і створіть застосунок знову.'
    },
    zh_CN: {
      title: '用 AI 创建应用', menu: '用 AI 创建应用',
      step1: '1. 描述你想要的应用',
      step1hint: '写下应用的功能、屏幕、颜色和风格。越详细越好。',
      placeholder: '示例：一个紫色主题的待办清单应用。一个屏幕，有文本框、添加按钮和列表。点按某项时询问是否删除。清单保存在手机上。',
      copy: '复制提示词', copied: '提示词已复制。粘贴到 ChatGPT、Gemini、Claude 或其他 AI。',
      copyFail: '无法复制。请选中下面的文字并复制。',
      showPrompt: '显示完整提示词',
      step2: '2. 粘贴 AI 给出的 JSON',
      step2hint: '可以粘贴完整回答。即使周围有文字也能找到 JSON。',
      jsonPh: '在此粘贴 JSON',
      build: '创建应用', building: '正在创建应用...',
      empty: '请先描述应用。', noJson: '请先粘贴 JSON。',
      badJson: '这个 JSON 无效：', done: '应用已创建。', warnings: '说明：',
      error: '无法创建应用：', close: '关闭', loadFail: '无法加载组件列表：',
      extTitle: '扩展（可选）', extHint: '添加 .aix 文件，让 AI 可以使用它们。它们会放入新项目。', extAdd: '添加 .aix', extRemove: '移除', extBad: '不是有效的扩展：', extMissing: '不是内置组件。请在“扩展”中添加它的 .aix 文件，然后重新创建应用。'
    },
    zh_TW: {
      title: '用 AI 建立應用程式', menu: '用 AI 建立應用程式',
      step1: '1. 描述你想要的應用程式',
      step1hint: '寫下應用程式的功能、畫面、顏色和風格。越詳細越好。',
      placeholder: '範例：一個紫色主題的待辦清單應用程式。一個畫面，有文字方塊、新增按鈕和清單。點一下項目時詢問是否刪除。清單儲存在手機上。',
      copy: '複製提示詞', copied: '提示詞已複製。貼到 ChatGPT、Gemini、Claude 或其他 AI。',
      copyFail: '無法複製。請選取下方文字並複製。',
      showPrompt: '顯示完整提示詞',
      step2: '2. 貼上 AI 提供的 JSON',
      step2hint: '可以貼上完整回答。即使周圍有文字也能找到 JSON。',
      jsonPh: '在此貼上 JSON',
      build: '建立應用程式', building: '正在建立應用程式...',
      empty: '請先描述應用程式。', noJson: '請先貼上 JSON。',
      badJson: '這個 JSON 無效：', done: '應用程式已建立。', warnings: '說明：',
      error: '無法建立應用程式：', close: '關閉', loadFail: '無法載入元件清單：',
      extTitle: '擴充功能（選用）', extHint: '新增 .aix 檔案，讓 AI 可以使用。它們會放入新專案。', extAdd: '新增 .aix', extRemove: '移除', extBad: '不是有效的擴充功能：', extMissing: '不是內建元件。請在「擴充功能」中新增它的 .aix 檔案，然後重新建立應用程式。'
    }
  };

  function lang() {
    var l = forced;
    var m = !l && /[?&]locale=([a-zA-Z_]+)/.exec(location.search);
    if (m) l = m[1];
    if (!l) l = document.documentElement.lang || navigator.language || 'en';
    l = l.replace('-', '_');
    if (/^zh/i.test(l)) return /tw|hk|hant/i.test(l) ? 'zh_TW' : 'zh_CN';
    if (/^pt_?br$/i.test(l)) return 'pt_BR';
    if (/^pt/i.test(l)) return 'pt';
    var base = l.slice(0, 2).toLowerCase();
    return S[base] ? base : 'en';
  }

  function t(k) { var l = S[lang()] || S.en; return l[k] || S.en[k] || k; }

  function load() {
    if (catalog) return Promise.resolve(catalog);
    if (!loading) {
      loading = fetch('static/appbuilder/catalog.json', {cache: 'no-cache'})
        .then(function(r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
        .then(function(d) { catalog = d; return d; }, function(e) { loading = null; throw e; });
    }
    return loading;
  }

  // ---------------------------------------------------------------- extensions
  // Same shape as misc/appbuilder/catalog.py makes for the built-in components.
  function entryFromDescriptor(c) {
    var rw = {'read-write': 'rw', 'read-only': 'r', 'write-only': 'w', 'invisible': 'i'};
    var e = {v: parseInt(c.version, 10) || 1, nv: String(c.nonVisible) === 'true', cat: 'EXTENSION', ext: true,
      p: {}, b: {}, e: {}, m: {}, fq: c.type};
    (c.properties || []).forEach(function(p) {
      e.p[p.name] = [p.editorType || 'string', p.defaultValue || ''].concat(p.editorArgs && p.editorArgs.length ? [p.editorArgs] : []);
    });
    (c.blockProperties || []).forEach(function(p) {
      if (String(p.deprecated) === 'true') return;
      e.b[p.name] = [p.type || 'any', rw[p.rw] || p.rw || 'rw'];
    });
    (c.events || []).forEach(function(v) {
      if (String(v.deprecated) === 'true') return;
      e.e[v.name] = (v.params || []).map(function(q) { return q.name; });
    });
    (c.methods || []).forEach(function(m) {
      if (String(m.deprecated) === 'true') return;
      e.m[m.name] = [(m.params || []).map(function(q) { return q.name; }), m.returnType || ''];
    });
    return e;
  }

  // Reads an .aix (a zip) the way the editor imports one: the files go under
  // assets/external_comps/, with the old component.json names upgraded.
  function readAix(file) {
    return file.arrayBuffer().then(function(buf) {
      return global.JSZip.loadAsync(buf);
    }).then(function(zip) {
      var names = [];
      zip.forEach(function(n, entry) { if (!entry.dir) names.push(n); });
      return Promise.all(names.map(function(n) { return zip.file(n).async('uint8array'); })).then(function(datas) {
        var files = {}, comps = {}, found = false;
        names.forEach(function(n, i) {
          var base = n.substring(n.lastIndexOf('/') + 1);
          var path = n;
          if (base === 'component.json') path = n.slice(0, -base.length) + 'components.json';
          if (base === 'component_build_info.json') path = n.slice(0, -base.length) + 'component_build_infos.json';
          if (files[path] && path !== n) return;   // the new name wins over the old one
          files[path] = datas[i];
          if (base === 'components.json' || base === 'component.json') {
            var text = new TextDecoder().decode(datas[i]).trim();
            var list = JSON.parse(text);
            if (!Array.isArray(list)) list = [list];
            if (base === 'component.json') files[path] = new TextEncoder().encode(JSON.stringify(list));
            list.forEach(function(c) {
              if (!c || !c.name || !c.type) return;
              comps[c.name] = entryFromDescriptor(c);
              found = true;
            });
          }
        });
        if (!found) throw new Error(file.name);
        return {file: file.name, files: files, comps: comps};
      });
    });
  }

  function activeCatalog() {
    if (!exts.length && !(base && Object.keys(base.comps).length)) return catalog;
    var all = {};
    Object.keys(catalog).forEach(function(k) { all[k] = catalog[k]; });
    exts.forEach(function(x) {
      Object.keys(x.comps).forEach(function(k) { if (!catalog[k]) all[k] = x.comps[k]; });
    });
    if (base) Object.keys(base.comps).forEach(function(k) { if (!all[k]) all[k] = base.comps[k]; });
    return all;
  }

  // ---------------------------------------------------------------- improving an app
  // Projects the user can improve, newest first.
  function userProjects() {
    var L = global.AILocal;
    if (!L || !L.listProjects) return [];
    return L.listProjects().filter(function(p) { return !p.trash; })
      .sort(function(a, b) { return (b.modified || 0) - (a.modified || 0); });
  }

  // The project open in the editor (its id is in the address after #), if any.
  function openProjectId() {
    var m = /#(\d+)/.exec(String(location.hash || ''));
    return m ? Number(m[1]) : 0;
  }

  // Reads a project from browser storage.
  function loadBase(id) {
    var L = global.AILocal;
    var proj = L.getProject(id);
    if (!proj) return null;
    var b = {id: id, name: proj.name, props: L.getText(id, 'youngandroidproject/project.properties') || '',
      files: {}, screens: [], assets: [], comps: {}, theme: {}};
    L.listFiles(id).forEach(function(path) {
      var m = /^src\/.+\/([^\/]+)\.scm$/.exec(path);
      if (m) {
        var bkyPath = path.replace(/\.scm$/, '.bky');
        b.screens.push({name: m[1], scm: L.getText(id, path) || '', bky: L.getText(id, bkyPath) || ''});
        return;
      }
      if (path.indexOf('assets/') !== 0) return;
      b.files[path] = L.getBytes(id, path);
      if (path.indexOf('assets/external_comps/') === 0) {
        if (/\/components\.json$/.test(path)) {
          try {
            var list = JSON.parse(L.getText(id, path));
            (Array.isArray(list) ? list : [list]).forEach(function(c) {
              if (c && c.name && c.type) b.comps[c.name] = entryFromDescriptor(c);
            });
          } catch (e) {}
        }
      } else {
        b.assets.push(path.slice('assets/'.length));
      }
    });
    b.screens.sort(function(x, y) { return x.name === 'Screen1' ? -1 : y.name === 'Screen1' ? 1 : x.name < y.name ? -1 : 1; });
    var s1 = b.screens[0] && parseScm(b.screens[0].scm);
    if (s1 && s1.Properties) {
      var f = s1.Properties;
      b.theme = {primary: toHex(f.PrimaryColor), primaryDark: toHex(f.PrimaryColorDark), accent: toHex(f.AccentColor)};
      var th = {'AppTheme.Light': 'light', 'AppTheme': 'dark', 'AppTheme.Light.DarkActionBar': 'light-actionbar', 'Classic': 'classic'};
      if (f.Theme && th[f.Theme]) b.theme.style = th[f.Theme];
      if (f.BackgroundColor) b.theme.background = toHex(f.BackgroundColor);
      Object.keys(b.theme).forEach(function(k) { if (!b.theme[k]) delete b.theme[k]; });
    }
    return b;
  }

  function parseScm(text) {
    var a = String(text || '').indexOf('{'), z = String(text || '').lastIndexOf('}');
    if (a < 0 || z < a) return null;
    try { return JSON.parse(text.slice(a, z + 1)); } catch (e) { return null; }
  }

  // A designer tree in the same shape the AI writes ("type", "name", "properties", "children").
  function designTree(c) {
    var props = {};
    Object.keys(c).forEach(function(k) {
      if (k.charAt(0) === '$' || k === 'Uuid') return;
      var v = c[k];
      if (/^&H[0-9A-F]{8}$/i.test(v)) v = '#' + (v.slice(2, 4).toUpperCase() === 'FF' ? v.slice(4) : v.slice(4) + v.slice(2, 4));
      else if ((k === 'Width' || k === 'Height') && v === '-2') v = 'fill';
      else if ((k === 'Width' || k === 'Height') && v === '-1') v = 'automatic';
      else if ((k === 'Width' || k === 'Height') && /^-1\d{3}$/.test(v)) v = (-Number(v) - 1000) + '%';
      props[k] = v;
    });
    var o = {type: c.$Type, name: c.$Name};
    if (Object.keys(props).length) o.properties = props;
    if (c.$Components && c.$Components.length) o.children = c.$Components.map(designTree);
    return o;
  }

  // Blockly XML without positions and ids, so the AI reads less.
  function slimBlocks(xml) {
    return String(xml || '')
      .replace(/\s(?:id|x|y)="[^"]*"/g, '')
      .replace(/\sxmlns(?::\w+)?="[^"]*"/g, '')
      .replace(/<yacodeblocks[^>]*><\/yacodeblocks>/g, '')
      .replace(/>\s+</g, '><').trim();
  }

  function describeBase(b) {
    var out = ['CURRENT APP',
      'Project: ' + b.name,
      'Theme: ' + JSON.stringify(b.theme),
      'Asset files already in the project (use their exact names in Image, Picture, BackgroundImage, Source, Icon and other file properties): ' +
        (b.assets.length ? b.assets.join(', ') : 'none')];
    b.screens.forEach(function(sc) {
      var j = parseScm(sc.scm);
      var form = j && j.Properties ? j.Properties : {};
      var tree = designTree(form);
      out.push('');
      out.push('--- Screen ' + sc.name);
      out.push('Screen properties: ' + JSON.stringify(tree.properties || {}));
      out.push('Components: ' + JSON.stringify(tree.children || []));
      out.push('Blocks today (App Inventor Blockly XML; rewrite them in the JSON blocks format): ' + (slimBlocks(sc.bky) || 'none'));
    });
    return out.join('\n');
  }

  function uniqueName(want) {
    var taken = {};
    userProjects().forEach(function(p) { taken[String(p.name).toLowerCase()] = true; });
    (global.AILocal && global.AILocal.listProjects ? global.AILocal.listProjects() : []).forEach(function(p) {
      taken[String(p.name).toLowerCase()] = true;
    });
    var root = safeName(want, 'App').replace(/_v\d+$/, '');
    for (var n = 2; n < 1000; n++) {
      var name = root + '_v' + n;
      if (!taken[name.toLowerCase()]) return name;
    }
    return root + '_v' + Date.now();
  }

  // ---------------------------------------------------------------- prompt
  var FRIENDLY = {
    horizontal_alignment: 'left|center|right',
    vertical_alignment: 'top|center|bottom',
    textalignment: 'left|center|right',
    button_shape: 'default|rounded|rectangular|oval',
    typeface: 'default|sans serif|serif|monospace',
    color: '#RRGGBB',
    boolean: 'true|false',
    visibility: 'true|false',
    theme: 'light|dark|light-actionbar|classic',
    screen_orientation: 'unspecified|portrait|landscape|sensor|user',
    asset: 'file name (not available, leave out)'
  };

  function catalogText(cat) {
    var lines = [];
    Object.keys(cat).sort().forEach(function(name) {
      var c = cat[name];
      var props = Object.keys(c.p).filter(function(p) { return c.p[p][0] !== 'asset' && p !== 'Uuid'; }).map(function(p) {
        var a = c.p[p], type = FRIENDLY[a[0]] || a[0];
        if (a[2] && a[2].length) type = a[2].join('|');
        return p + ':' + type;
      });
      var blockOnly = Object.keys(c.b).filter(function(p) { return !c.p[p] && c.b[p][1] !== 'i'; }).map(function(p) {
        return p + ' (' + c.b[p][1] + ')';
      });
      var ev = Object.keys(c.e).map(function(e) { return e + '(' + c.e[e].join(', ') + ')'; });
      var me = Object.keys(c.m).map(function(m) {
        var r = c.m[m][1];
        return m + '(' + c.m[m][0].join(', ') + ')' + (r ? ' -> ' + r : '');
      });
      var parts = [name + (name === 'Form' ? ' (the screen itself)' : '') + (c.ext ? ' [extension]' : '') + (c.nv ? ' [non-visible]' : '')];
      if (props.length) parts.push('  designer: ' + props.join(', '));
      if (blockOnly.length) parts.push('  block-only properties: ' + blockOnly.join(', '));
      if (ev.length) parts.push('  events: ' + ev.join('; '));
      if (me.length) parts.push('  methods: ' + me.join('; '));
      lines.push(parts.join('\n'));
    });
    return lines.join('\n');
  }

  var SPEC = [
    'You are an expert MIT App Inventor / CapForge Studio developer. Design the app described above and answer with ONE JSON object only, in a ```json code block, with no comments and no trailing commas.',
    '',
    'RULES',
    '- Write every text the user sees (titles, labels, buttons, messages) in the same language as the description.',
    '- Never use emojis anywhere. Use clear words instead.',
    '- Use only components, properties, events and methods from the CATALOG below, with their exact names.',
    '- Components marked [extension] come from extensions the user added; use them like any other component when they help.',
    '- For games use a Canvas (camera: WorldWidth, WorldHeight, FollowSprite, CenterCameraOn), ImageSprite (Costumes, CostumeInterval, FlipHorizontal), TileMap (tile levels drawn on the Canvas), and a Clock for the game loop.',
    '- Component names must be unique in each screen and start with a letter (letters, digits and _ only).',
    '- Make it look modern: arrangements with padding-like spacing (use empty Labels or arrangement sizes), consistent colors from the theme, rounded buttons, readable font sizes (14 to 22).',
    '- No image files or sounds can be added; build the look with colors, arrangements and text.',
    '- Write complete working logic in "blocks" so the app works right after it is created.',
    '',
    'JSON FORMAT',
    '{',
    '  "name": "TodoApp",                      // project name, letters/digits/_ only',
    '  "theme": {"primary": "#6750A4", "primaryDark": "#4F378B", "accent": "#FF8A65", "style": "light"},  // style: light | dark | light-actionbar | classic',
    '  "screens": [',
    '    {',
    '      "name": "Screen1",                   // the first screen must be Screen1',
    '      "properties": {"Title": "My tasks", "BackgroundColor": "#F7F2FA", "AlignHorizontal": "center", "Scrollable": true},',
    '      "components": [',
    '        {"type": "VerticalArrangement", "name": "Main", "properties": {"Width": "fill", "Height": "fill", "AlignHorizontal": "center"},',
    '         "children": [',
    '           {"type": "TextBox", "name": "TaskBox", "properties": {"Width": "90%", "Hint": "New task"}},',
    '           {"type": "Button", "name": "AddButton", "properties": {"Text": "Add", "Shape": "rounded", "BackgroundColor": "#6750A4", "TextColor": "#FFFFFF", "Width": "90%"}},',
    '           {"type": "ListView", "name": "TaskList", "properties": {"Width": "fill", "Height": "fill"}}',
    '         ]},',
    '        {"type": "TinyDB", "name": "Store"},',
    '        {"type": "Notifier", "name": "Notifier1"}',
    '      ],',
    '      "blocks": [',
    '        {"global": "tasks", "value": {"list": []}},',
    '        {"event": "Screen1.Initialize", "do": [',
    '          {"set_var": "tasks", "to": {"call": "Store.GetValue", "args": ["tasks", {"list": []}]}},',
    '          {"set": "TaskList.Elements", "to": {"var": "tasks"}}',
    '        ]},',
    '        {"event": "AddButton.Click", "do": [',
    '          {"if": {"not": {"is_empty": {"get": "TaskBox.Text"}}}, "then": [',
    '            {"add_to_list": {"var": "tasks"}, "item": {"get": "TaskBox.Text"}},',
    '            {"call": "Store.StoreValue", "args": ["tasks", {"var": "tasks"}]},',
    '            {"set": "TaskList.Elements", "to": {"var": "tasks"}},',
    '            {"set": "TaskBox.Text", "to": ""}',
    '          ], "else": [{"call": "Notifier1.ShowAlert", "args": ["Type a task first"]}]}',
    '        ]}',
    '      ]',
    '    }',
    '  ]',
    '}',
    '',
    'PROPERTY VALUES (designer "properties")',
    '- Width / Height (any visible component): "fill" (fill parent), "auto", "50%" (percent of the screen) or a number of pixels.',
    '- Colors: "#RRGGBB" or "#AARRGGBB" ("#00000000" is transparent). Booleans: true / false. Numbers: plain numbers.',
    '- Alignment: AlignHorizontal "left|center|right", AlignVertical "top|center|bottom", TextAlignment "left|center|right".',
    '- Button Shape: "default|rounded|rectangular|oval". FontTypeface: "default|sans serif|serif|monospace".',
    '- Lists of items in the designer (ElementsFromString): comma separated text, e.g. "Red, Green, Blue".',
    '- Screen properties go in the screen "properties" (component type Form in the catalog).',
    '- Layout containers: VerticalArrangement, HorizontalArrangement, VerticalScrollArrangement, HorizontalScrollArrangement, TableArrangement (children need "Column" and "Row" properties), AbsoluteArrangement (children use Left/Top). Only arrangements, Canvas (Ball, ImageSprite) and Map (Marker, Circle, ...) take children. Non-visible components go at the top level of "components".',
    '',
    'BLOCKS (list of top-level items in "blocks")',
    '- {"global": NAME, "value": EXPR}                 global variable',
    '- {"event": "Component.Event", "do": [STATEMENTS]}  event parameters are read with {"var": "paramName"}',
    '- {"procedure": NAME, "params": ["a","b"], "do": [STATEMENTS]}',
    '- {"function": NAME, "params": ["a"], "do": [STATEMENTS], "return": EXPR}   procedure that returns a value ("do" optional)',
    'STATEMENTS',
    '- {"set": "Component.Property", "to": EXPR}',
    '- {"call": "Component.Method", "args": [EXPR, ...]}      arguments in the catalog order',
    '- {"set_var": NAME, "to": EXPR}                          global or local variable',
    '- {"if": EXPR, "then": [...], "elseif": [{"if": EXPR, "then": [...]}], "else": [...]}',
    '- {"for_each": "item", "in": EXPR, "do": [...]}          {"for_range": "i", "from": 1, "to": 10, "by": 1, "do": [...]}',
    '- {"while": EXPR, "do": [...]}',
    '- {"local": {"x": EXPR, "y": EXPR}, "do": [...]}         local variables',
    '- {"run": NAME, "args": [...]}                           call a procedure',
    '- {"add_to_list": LIST, "item": EXPR}   {"remove_from_list": LIST, "index": EXPR}   {"replace_in_list": LIST, "index": EXPR, "item": EXPR}',
    '- {"open_screen": "Screen2"} or {"open_screen": "Screen2", "value": EXPR}   {"close_screen": true}   {"close_screen": EXPR}  (closes with a result)',
    'EXPRESSIONS',
    '- "text", 12, 3.5, true, false',
    '- {"get": "Component.Property"}   {"var": NAME}   {"call": "Component.Method", "args": [...]}   {"run": FUNCTION, "args": [...]}',
    '- {"join": [EXPR, ...]}   {"op": "+|-|*|/|^|mod|min|max", "args": [EXPR, EXPR]}   {"compare": "=|!=|<|<=|>|>=", "a": EXPR, "b": EXPR}',
    '- {"and": [EXPR, EXPR]}   {"or": [EXPR, EXPR]}   {"not": EXPR}   {"choose": EXPR, "then": EXPR, "else": EXPR}',
    '- {"text": "upcase|downcase|trim|length", "of": EXPR}   {"is_empty": EXPR} (text)   {"contains": EXPR, "piece": EXPR}   {"split": EXPR, "at": EXPR}   {"replace_all": EXPR, "segment": EXPR, "with": EXPR}',
    '- {"list": [EXPR, ...]}   {"select": LIST, "index": EXPR}   {"length": LIST}   {"list_empty": LIST}   {"in_list": EXPR, "list": LIST}   {"index_of": EXPR, "list": LIST}',
    '- {"dict": {"key": EXPR}}   {"lookup": KEY, "in": DICT, "default": EXPR}',
    '- {"random": [FROM, TO]}   {"random_fraction": true}   {"round": EXPR}   {"format": EXPR, "places": 2}   {"number": EXPR} (text to number check: is number?)',
    '- {"color": "#RRGGBB"}   {"component": "Button1"}   {"start_value": true} (value passed by open_screen)',
    '',
    'CATALOG (component: designer properties with value types; block-only properties (r = read, w = write, rw); events(params); methods(params) -> return type)'
  ].join('\n');

  function buildImprovePrompt(desc, cat, b) {
    return 'IMPROVEMENT REQUEST\n' + desc.trim() + '\n\n' + describeBase(b) + '\n\n' + SPEC + '\n' + catalogText(cat || activeCatalog()) +
      '\n\nIMPROVING AN APP' +
      '\n- The APP DESCRIPTION is the CURRENT APP above with the changes in the IMPROVEMENT REQUEST.' +
      '\n- Keep everything that works: screens, component names, texts, data saved on the phone and logic, unless the request changes them. Fix bugs you find.' +
      '\n- The asset files listed above can be used; no other files can be added.' +
      '\n- Keep the texts in the language the app already uses, unless the request asks otherwise.' +
      '\n\nAnswer only with the JSON for the WHOLE improved app (every screen, every component and every block, not only the changes), with "name": "' + b.name + '".';
  }

  function buildPrompt(desc, cat) {
    return 'APP DESCRIPTION\n' + desc.trim() + '\n\n' + SPEC + '\n' + catalogText(cat || activeCatalog()) +
      '\n\nAnswer only with the JSON for the app in the APP DESCRIPTION.';
  }

  // ---------------------------------------------------------------- JSON -> project
  function extractJson(text) {
    text = String(text || '').trim();
    var fence = /```(?:json)?\s*([\s\S]*?)```/i.exec(text);
    if (fence && fence[1].indexOf('{') >= 0) text = fence[1];
    var start = text.indexOf('{'), end = text.lastIndexOf('}');
    if (start < 0 || end < start) throw new Error('{ }');
    var body = text.slice(start, end + 1);
    try {
      return JSON.parse(body);
    } catch (e) {
      // Common AI slips: // comments and trailing commas.
      var cleaned = body.replace(/("(?:[^"\\]|\\.)*")|\/\/[^\n]*|\/\*[\s\S]*?\*\//g, function(m, s) { return s || ''; })
        .replace(/,(\s*[}\]])/g, '$1');
      return JSON.parse(cleaned);
    }
  }

  function xmlEsc(s) {
    return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  var NAMED = {black: '#000000', white: '#FFFFFF', red: '#F44336', green: '#4CAF50', blue: '#2196F3',
    yellow: '#FFEB3B', orange: '#FF9800', gray: '#9E9E9E', grey: '#9E9E9E', pink: '#E91E63', purple: '#9C27B0',
    cyan: '#00BCD4', magenta: '#FF00FF', transparent: '#00000000', none: '#00000000'};

  function toColor(v) {
    if (v == null) return null;
    var s = String(v).trim();
    if (/^&H[0-9A-F]{8}$/i.test(s)) return s.toUpperCase().replace('&H', '&H');
    if (NAMED[s.toLowerCase()]) s = NAMED[s.toLowerCase()];
    var m = /^#?([0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})$/i.exec(s);
    if (!m) {
      m = /^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)/i.exec(s);
      if (!m) return null;
      return '&HFF' + [m[1], m[2], m[3]].map(function(n) { return ('0' + (+n).toString(16)).slice(-2); }).join('').toUpperCase();
    }
    var h = m[1];
    if (h.length === 3) h = h.split('').map(function(c) { return c + c; }).join('');
    if (h.length === 6) h = 'FF' + h;
    return '&H' + h.toUpperCase();
  }

  function toHex(v) {
    var c = toColor(v);
    return c ? '#' + c.slice(4) : null;
  }

  function toLength(v) {
    if (typeof v === 'number') return String(Math.round(v));
    var s = String(v).trim().toLowerCase();
    if (s === 'fill' || s === 'fill parent' || s === 'fill_parent' || s === 'match_parent' || s === '100%') return '-2';
    if (s === 'auto' || s === 'automatic' || s === 'wrap' || s === 'wrap_content') return '-1';
    var p = /^(\d+(?:\.\d+)?)\s*%$/.exec(s);
    if (p) return String(-1000 - Math.max(0, Math.min(100, Math.round(+p[1]))));
    var px = /^(-?\d+(?:\.\d+)?)\s*(px|dp)?$/.exec(s);
    if (px) return String(Math.round(+px[1]));
    return null;
  }

  function bool(v) {
    if (typeof v === 'boolean') return v ? 'True' : 'False';
    var s = String(v).toLowerCase();
    if (s === 'true' || s === 'yes' || s === '1') return 'True';
    if (s === 'false' || s === 'no' || s === '0') return 'False';
    return null;
  }

  var ENUMS = {
    horizontal_alignment: {left: '1', start: '1', center: '3', centre: '3', right: '2', end: '2'},
    vertical_alignment: {top: '1', center: '2', centre: '2', middle: '2', bottom: '3'},
    textalignment: {left: '0', start: '0', center: '1', centre: '1', right: '2', end: '2'},
    button_shape: {'default': '0', rounded: '1', round: '1', rectangular: '2', rectangle: '2', oval: '3'},
    typeface: {'default': '0', 'sans serif': '1', 'sans-serif': '1', sans: '1', serif: '2', monospace: '3', mono: '3'},
    theme: {light: 'AppTheme.Light', dark: 'AppTheme', 'light-actionbar': 'AppTheme.Light.DarkActionBar',
      classic: 'Classic', 'apptheme.light': 'AppTheme.Light', apptheme: 'AppTheme',
      'apptheme.light.darkactionbar': 'AppTheme.Light.DarkActionBar'}
  };

  function propValue(type, value, warn, where) {
    if (value === null || value === undefined) return null;
    switch (type) {
      case 'color': {
        var c = toColor(value);
        if (!c) warn(where + ': color ' + value);
        return c;
      }
      case 'boolean': case 'visibility': return bool(value);
      case 'horizontal_alignment': case 'vertical_alignment': case 'textalignment':
      case 'button_shape': case 'typeface': case 'theme': {
        var s = String(value).trim();
        var e = ENUMS[type][s.toLowerCase()];
        if (e) return e;
        if (/^\d+$/.test(s) || type === 'theme') return s;
        if (type === 'typeface') return s;
        warn(where + ': ' + value);
        return null;
      }
      case 'integer': case 'non_negative_integer':
        return isNaN(+value) ? null : String(Math.round(+value));
      case 'float': case 'non_negative_float':
        return isNaN(+value) ? null : String(+value);
      case 'asset': {
        var file = String(value).trim().replace(/^assets\//, '');
        if (!file) return null;
        if (base && base.assets.indexOf(file) >= 0) return file;
        warn(where + ': ' + (base ? file + ' ?' : 'files can\'t be added'));
        return null;
      }
      default:
        if (Array.isArray(value)) return value.join(', ');
        if (typeof value === 'object') return JSON.stringify(value);
        return String(value);
    }
  }

  function safeName(s, fallback) {
    s = String(s || '').replace(/[^A-Za-z0-9_]/g, '');
    if (!/^[A-Za-z]/.test(s)) s = fallback + s;
    return s.slice(0, 60) || fallback;
  }

  // Convert one screen. Returns {scm, bky}.
  function convertScreen(app, scr, idx, warn, screenNames) {
    var cat = activeCatalog();
    var sname = idx === 0 ? 'Screen1' : safeName(scr.name, 'Screen' + (idx + 1));
    var types = {};   // component name -> type
    types[sname] = 'Form';
    var used = {};
    used[sname] = true;
    var uuid = 1000 + idx * 100000;

    function comp(c, parentType) {
      if (!c || typeof c !== 'object') return null;
      var type = c.type || c.$Type;
      if (type === 'Screen' || type === 'Form') return null;
      if (!cat[type]) {
        // Maybe the AI used an extension's full class name.
        var short = String(type || '').split('.').pop();
        if (cat[short]) type = short;
        else { warn(sname + ': ' + type + ' ' + t('extMissing')); return null; }
      }
      var base = safeName(c.name, type);
      var name = base, n = 1;
      while (used[name]) name = base + (++n);
      used[name] = true;
      types[name] = type;
      var d = {$Name: name, $Type: type, $Version: String(cat[type].v)};
      var props = c.properties || {};
      Object.keys(props).forEach(function(p) {
        var v = props[p];
        if (p === 'Width' || p === 'Height') {
          var l = toLength(v);
          if (l === null) warn(name + '.' + p + ': ' + v); else d[p] = l;
          return;
        }
        if (p === 'Column' || p === 'Row') { d[p] = String(v); return; }
        var info = cat[type].p[p];
        if (!info) {
          if (cat[type].b[p]) warn(name + '.' + p + ': block-only');
          else warn(name + '.' + p + ' ?');
          return;
        }
        var val = propValue(info[0], v, warn, name + '.' + p);
        if (val !== null) d[p] = val;
      });
      d.Uuid = String(uuid++);
      var kids = (c.children || c.components || []).map(function(k) { return comp(k, type); }).filter(Boolean);
      if (kids.length) d.$Components = kids;
      return d;
    }

    var form = {$Name: sname, $Type: 'Form', $Version: String(cat.Form.v), Uuid: '0',
      Title: scr.title || (scr.properties && scr.properties.Title) || app.title || sname};
    var theme = app.theme || {};
    if (idx === 0) {
      form.AppName = app._name;
      form.Sizing = 'Responsive';
      form.ShowListsAsJson = 'True';
      form.Theme = ENUMS.theme[String(theme.style || 'light-actionbar').toLowerCase()] || 'AppTheme.Light.DarkActionBar';
      form.PrimaryColor = toColor(theme.primary) || '&HFF4F46E5';
      form.PrimaryColorDark = toColor(theme.primaryDark) || '&HFF3730A3';
      form.AccentColor = toColor(theme.accent) || '&HFFF97316';
      if (theme.background) form.BackgroundColor = toColor(theme.background);
    } else if (theme.background) {
      form.BackgroundColor = toColor(theme.background);
    }
    var sprops = scr.properties || {};
    Object.keys(sprops).forEach(function(p) {
      var info = cat.Form.p[p];
      if (!info) { warn(sname + '.' + p + ' ?'); return; }
      if (idx > 0 && /^(AppName|Theme|PrimaryColor|PrimaryColorDark|AccentColor|Sizing|ShowListsAsJson|VersionCode|VersionName|Icon)$/.test(p)) return;
      var val = propValue(info[0], sprops[p], warn, sname + '.' + p);
      if (val !== null) form[p] = val;
    });
    var kids = (scr.components || []).map(function(c) { return comp(c, 'Form'); }).filter(Boolean);
    if (kids.length) form.$Components = kids;

    var scm = '#|\n$JSON\n' + JSON.stringify({authURL: ['localhost'], YaVersion: '240', Source: 'Form', Properties: form}) + '\n|#';
    var bky = blocksXml(scr.blocks || [], sname, types, warn, screenNames);
    return {name: sname, scm: scm, bky: bky};
  }

  // ---------------------------------------------------------------- blocks
  function blocksXml(items, sname, types, warn, screenNames) {
    var cat = activeCatalog();
    var seq = 0;
    var globals = {};
    var procs = {};
    items.forEach(function(it) {
      if (it && it.global) globals[it.global] = true;
      if (it && it.procedure) procs[it.procedure] = {ret: false, params: it.params || []};
      if (it && it['function']) procs[it['function']] = {ret: true, params: it.params || []};
    });

    function id() { seq++; return 'ai' + sname + '_' + seq; }
    function vals(names, values) {
      var o = '';
      for (var i = 0; i < names.length; i++) if (values[i] != null) o += '<value name="' + names[i] + '">' + values[i] + '</value>';
      return o;
    }
    function chain(list) {
      list = list.filter(Boolean);
      if (!list.length) return '';
      var out = list[list.length - 1];
      for (var i = list.length - 2; i >= 0; i--) {
        out = list[i].slice(0, -'</block>'.length) + '<next>' + out + '</next></block>';
      }
      return out;
    }
    function block(type, inner, mutation) {
      return '<block type="' + type + '" id="' + id() + '">' + (mutation || '') + (inner || '') + '</block>';
    }
    function field(n, v) { return '<field name="' + n + '">' + xmlEsc(v) + '</field>'; }

    function split(ref) {
      var s = String(ref || '');
      var dot = s.lastIndexOf('.');
      if (dot < 0) return null;
      var inst = s.slice(0, dot), member = s.slice(dot + 1);
      if (inst === 'Screen' || inst === 'Form') inst = sname;
      var type = types[inst];
      if (!type) { warn(sname + ': ' + s + ' ?'); return null; }
      return {inst: inst, type: type, member: member, c: cat[type]};
    }

    function text(s) { return block('text', field('TEXT', s)); }
    function num(n) { return block('math_number', field('NUM', String(n))); }

    function varName(name, scope) {
      if (scope.indexOf(name) >= 0) return name;
      if (globals[name]) return 'global ' + name;
      return name;
    }

    function nary(type, prefix, list, scope) {
      var parts = list.map(function(e) { return expr(e, scope); });
      return block(type, vals(parts.map(function(_, i) { return prefix + i; }), parts), '<mutation items="' + parts.length + '"></mutation>');
    }

    function compMethod(ref, args, scope) {
      var r = split(ref);
      if (!r) return null;
      var m = r.c.m[r.member];
      if (!m) { warn(ref + ' ?'); return null; }
      var a = args || [];
      if (!Array.isArray(a)) a = m[0].map(function(p) { return a[p]; });
      var parts = m[0].map(function(_, i) { return a[i] === undefined ? text('') : expr(a[i], scope); });
      return {xml: block('component_method', field('COMPONENT_SELECTOR', r.inst) + vals(parts.map(function(_, i) { return 'ARG' + i; }), parts),
        '<mutation component_type="' + r.type + '" method_name="' + r.member + '" is_generic="false" instance_name="' + r.inst + '"></mutation>'),
        returns: !!m[1]};
    }

    function procCall(name, args, scope, asValue) {
      var p = procs[name];
      if (!p) { warn(sname + ': ' + name + ' ?'); return null; }
      var a = args || [];
      var parts = p.params.map(function(_, i) { return a[i] === undefined ? text('') : expr(a[i], scope); });
      var mut = '<mutation name="' + xmlEsc(name) + '">' + p.params.map(function(x) { return '<arg name="' + xmlEsc(x) + '"></arg>'; }).join('') + '</mutation>';
      return {xml: block(p.ret ? 'procedures_callreturn' : 'procedures_callnoreturn',
        field('PROCNAME', name) + vals(parts.map(function(_, i) { return 'ARG' + i; }), parts), mut), returns: p.ret};
    }

    var OPS = {'+': 'add', '-': 'sub', '*': 'mul', 'x': 'mul', '/': 'div', '^': 'pow', 'mod': 'mod', '%': 'mod', 'min': 'min', 'max': 'max'};
    var CMP = {'=': 'EQ', '==': 'EQ', '!=': 'NEQ', '<>': 'NEQ', '<': 'LT', '<=': 'LTE', '>': 'GT', '>=': 'GTE'};

    function expr(e, scope) {
      if (e === null || e === undefined) return text('');
      if (typeof e === 'string') return text(e);
      if (typeof e === 'number') return num(e);
      if (typeof e === 'boolean') return block('logic_boolean', field('BOOL', e ? 'TRUE' : 'FALSE'));
      if (Array.isArray(e)) return nary('lists_create_with', 'ADD', e, scope);
      if (typeof e !== 'object') return text(String(e));
      if ('get' in e) {
        var r = split(e.get);
        if (!r) return text('');
        if (!r.c.b[r.member]) { warn(e.get + ' ?'); return text(''); }
        return block('component_set_get', field('COMPONENT_SELECTOR', r.inst) + field('PROP', r.member),
          '<mutation component_type="' + r.type + '" set_or_get="get" property_name="' + r.member + '" is_generic="false" instance_name="' + r.inst + '"></mutation>');
      }
      if ('var' in e) return block('lexical_variable_get', field('VAR', varName(e['var'], scope)));
      if ('call' in e) {
        var m = compMethod(e.call, e.args, scope);
        if (!m) return text('');
        if (!m.returns) warn(e.call + ': no value');
        return m.xml;
      }
      if ('run' in e) { var pc = procCall(e.run, e.args, scope, true); return pc ? pc.xml : text(''); }
      if ('join' in e) return nary('text_join', 'ADD', [].concat(e.join), scope);
      if ('op' in e) {
        var op = OPS[String(e.op).toLowerCase()];
        var a = [].concat(e.args || [e.a, e.b]);
        var ea = a.map(function(x) { return expr(x, scope); });
        switch (op) {
          case 'add': return block('math_add', vals(ea.map(function(_, i) { return 'NUM' + i; }), ea), '<mutation items="' + ea.length + '"></mutation>');
          case 'mul': return block('math_multiply', vals(ea.map(function(_, i) { return 'NUM' + i; }), ea), '<mutation items="' + ea.length + '"></mutation>');
          case 'sub': return block('math_subtract', vals(['A', 'B'], ea));
          case 'div': return block('math_division', vals(['A', 'B'], ea));
          case 'pow': return block('math_power', vals(['A', 'B'], ea));
          case 'mod': return block('math_divide', field('OP', 'MODULO') + vals(['DIVIDEND', 'DIVISOR'], ea));
          case 'min': case 'max':
            return block('math_on_list', field('OP', op.toUpperCase()) + vals(ea.map(function(_, i) { return 'NUM' + i; }), ea), '<mutation items="' + ea.length + '"></mutation>');
        }
        warn('op ' + e.op + ' ?');
        return num(0);
      }
      if ('compare' in e) {
        var c = CMP[e.compare] || 'EQ';
        var pair = [expr(e.a, scope), expr(e.b, scope)];
        if (c === 'EQ' || c === 'NEQ') return block('logic_compare', field('OP', c) + vals(['A', 'B'], pair));
        return block('math_compare', field('OP', c) + vals(['A', 'B'], pair));
      }
      if ('and' in e || 'or' in e) {
        var isAnd = 'and' in e, list = [].concat(isAnd ? e.and : e.or);
        var ex = list.map(function(x) { return expr(x, scope); });
        var names = ex.map(function(_, i) { return i === 0 ? 'A' : i === 1 ? 'B' : 'BOOL' + i; });
        return block('logic_operation', field('OP', isAnd ? 'AND' : 'OR') + vals(names, ex), '<mutation items="' + ex.length + '"></mutation>');
      }
      if ('not' in e) return block('logic_negate', vals(['BOOL'], [expr(e.not, scope)]));
      if ('choose' in e) return block('controls_choose', vals(['TEST', 'THENRETURN', 'ELSERETURN'], [expr(e.choose, scope), expr(e.then, scope), expr(e['else'], scope)]));
      if ('text' in e && 'of' in e) {
        var v = expr(e.of, scope);
        switch (String(e.text).toLowerCase()) {
          case 'upcase': case 'upper': return block('text_changeCase', field('OP', 'UPCASE') + vals(['TEXT'], [v]));
          case 'downcase': case 'lower': return block('text_changeCase', field('OP', 'DOWNCASE') + vals(['TEXT'], [v]));
          case 'trim': return block('text_trim', vals(['TEXT'], [v]));
          case 'length': return block('text_length', vals(['VALUE'], [v]));
        }
        return v;
      }
      if ('is_empty' in e) return block('text_isEmpty', vals(['VALUE'], [expr(e.is_empty, scope)]));
      if ('contains' in e) return block('text_contains', field('OP', 'CONTAINS') + vals(['TEXT', 'PIECE'], [expr(e.contains, scope), expr(e.piece, scope)]), '<mutation mode="CONTAINS"></mutation>');
      if ('split' in e) return block('text_split', field('OP', 'SPLIT') + vals(['TEXT', 'AT'], [expr(e.split, scope), expr(e.at, scope)]));
      if ('replace_all' in e) return block('text_replace_all', vals(['TEXT', 'SEGMENT', 'REPLACEMENT'], [expr(e.replace_all, scope), expr(e.segment, scope), expr(e['with'], scope)]));
      if ('list' in e) return nary('lists_create_with', 'ADD', [].concat(e.list), scope);
      if ('select' in e) return block('lists_select_item', vals(['LIST', 'NUM'], [expr(e.select, scope), expr(e.index, scope)]));
      if ('length' in e) return block('lists_length', vals(['LIST'], [expr(e.length, scope)]));
      if ('list_empty' in e) return block('lists_is_empty', vals(['LIST'], [expr(e.list_empty, scope)]));
      if ('in_list' in e) return block('lists_is_in', vals(['ITEM', 'LIST'], [expr(e.in_list, scope), expr(e.list, scope)]));
      if ('index_of' in e) return block('lists_position_in', vals(['ITEM', 'LIST'], [expr(e.index_of, scope), expr(e.list, scope)]));
      if ('dict' in e) {
        var keys = Object.keys(e.dict || {});
        var pairs = keys.map(function(k) { return block('pair', vals(['KEY', 'VALUE'], [text(k), expr(e.dict[k], scope)])); });
        return block('dictionaries_create_with', vals(pairs.map(function(_, i) { return 'ADD' + i; }), pairs), '<mutation items="' + pairs.length + '"></mutation>');
      }
      if ('lookup' in e) return block('dictionaries_lookup', vals(['KEY', 'DICT', 'NOTFOUND'], [expr(e.lookup, scope), expr(e['in'], scope), expr(e['default'] === undefined ? '' : e['default'], scope)]));
      if ('random' in e) { var rr = [].concat(e.random); return block('math_random_int', vals(['FROM', 'TO'], [expr(rr[0], scope), expr(rr[1], scope)])); }
      if ('random_fraction' in e) return block('math_random_float', '');
      if ('round' in e) return block('math_round', field('OP', 'ROUND') + vals(['NUM'], [expr(e.round, scope)]));
      if ('format' in e) return block('math_format_as_decimal', vals(['NUM', 'PLACES'], [expr(e.format, scope), expr(e.places == null ? 2 : e.places, scope)]));
      if ('number' in e) return block('math_is_a_number', field('OP', 'NUMBER') + vals(['NUM'], [expr(e.number, scope)]));
      if ('color' in e) return block('color_black', field('COLOR', toHex(e.color) || '#000000'));
      if ('component' in e) {
        var inst = e.component === 'Screen' ? sname : e.component;
        if (!types[inst]) { warn(sname + ': ' + inst + ' ?'); return text(''); }
        return block('component_component_block', field('COMPONENT_SELECTOR', inst),
          '<mutation component_type="' + types[inst] + '" instance_name="' + inst + '"></mutation>');
      }
      if ('start_value' in e) return block('controls_getStartValue', '');
      if ('plain_start_text' in e) return block('controls_getPlainStartText', '');
      warn(sname + ': ' + JSON.stringify(e).slice(0, 80));
      return text('');
    }

    function stmts(list, scope) {
      return chain([].concat(list || []).map(function(s) { return stmt(s, scope); }));
    }

    function stmt(s, scope) {
      if (!s || typeof s !== 'object') return null;
      if ('set' in s) {
        var r = split(s.set);
        if (!r) return null;
        var bp = r.c.b[r.member];
        if (!bp || bp[1] === 'r') { warn(s.set + (bp ? ': read-only' : ' ?')); return null; }
        var value = expr(s.to, scope);
        return block('component_set_get', field('COMPONENT_SELECTOR', r.inst) + field('PROP', r.member) + vals(['VALUE'], [value]),
          '<mutation component_type="' + r.type + '" set_or_get="set" property_name="' + r.member + '" is_generic="false" instance_name="' + r.inst + '"></mutation>');
      }
      if ('call' in s) {
        var m = compMethod(s.call, s.args, scope);
        if (!m) return null;
        return m.returns ? block('controls_eval_but_ignore', vals(['VALUE'], [m.xml])) : m.xml;
      }
      if ('run' in s) {
        var pc = procCall(s.run, s.args, scope, false);
        if (!pc) return null;
        return pc.returns ? block('controls_eval_but_ignore', vals(['VALUE'], [pc.xml])) : pc.xml;
      }
      if ('set_var' in s) return block('lexical_variable_set', field('VAR', varName(s.set_var, scope)) + vals(['VALUE'], [expr(s.to, scope)]));
      if ('if' in s) {
        var arms = [{cond: s['if'], then: s.then}].concat(s.elseif || s.else_if || []);
        var hasElse = s['else'] && [].concat(s['else']).length > 0;
        var inner = '';
        arms.forEach(function(a, i) {
          inner += '<value name="IF' + i + '">' + expr(a.cond !== undefined ? a.cond : a['if'], scope) + '</value>';
          inner += '<statement name="DO' + i + '">' + stmts(a.then, scope) + '</statement>';
        });
        if (hasElse) inner += '<statement name="ELSE">' + stmts(s['else'], scope) + '</statement>';
        var mut = (arms.length > 1 || hasElse) ? '<mutation' + (arms.length > 1 ? ' elseif="' + (arms.length - 1) + '"' : '') + (hasElse ? ' else="1"' : '') + '></mutation>' : '';
        return block('controls_if', inner, mut);
      }
      if ('for_each' in s) {
        var sc = scope.concat([s.for_each]);
        return block('controls_forEach', field('VAR', s.for_each) + vals(['LIST'], [expr(s['in'], scope)]) +
          '<statement name="DO">' + stmts(s['do'], sc) + '</statement>');
      }
      if ('for_range' in s) {
        var sc2 = scope.concat([s.for_range]);
        return block('controls_forRange', field('VAR', s.for_range) +
          vals(['START', 'END', 'STEP'], [expr(s.from == null ? 1 : s.from, scope), expr(s.to == null ? 5 : s.to, scope), expr(s.by == null ? 1 : s.by, scope)]) +
          '<statement name="DO">' + stmts(s['do'], sc2) + '</statement>');
      }
      if ('while' in s) return block('controls_while', vals(['TEST'], [expr(s['while'], scope)]) + '<statement name="DO">' + stmts(s['do'], scope) + '</statement>');
      if ('local' in s) {
        var names = Object.keys(s.local || {});
        var sc3 = scope.concat(names);
        var inner2 = names.map(function(n, i) { return field('VAR' + i, n); }).join('') +
          vals(names.map(function(_, i) { return 'DECL' + i; }), names.map(function(n) { return expr(s.local[n], scope); })) +
          '<statement name="STACK">' + stmts(s['do'], sc3) + '</statement>';
        return block('local_declaration_statement', inner2, '<mutation>' + names.map(function(n) { return '<localname name="' + xmlEsc(n) + '"></localname>'; }).join('') + '</mutation>');
      }
      if ('add_to_list' in s) return block('lists_add_items', vals(['LIST', 'ITEM0'], [expr(s.add_to_list, scope), expr(s.item, scope)]), '<mutation items="1"></mutation>');
      if ('remove_from_list' in s) return block('lists_remove_item', vals(['LIST', 'INDEX'], [expr(s.remove_from_list, scope), expr(s.index, scope)]));
      if ('replace_in_list' in s) return block('lists_replace_item', vals(['LIST', 'NUM', 'ITEM'], [expr(s.replace_in_list, scope), expr(s.index, scope), expr(s.item, scope)]));
      if ('open_screen' in s) {
        var target = String(s.open_screen);
        if (screenNames.indexOf(target) < 0) warn(sname + ': ' + target + ' ?');
        if ('value' in s) return block('controls_openAnotherScreenWithStartValue', vals(['SCREENNAME', 'STARTVALUE'], [text(target), expr(s.value, scope)]));
        return block('controls_openAnotherScreen', vals(['SCREEN'], [text(target)]));
      }
      if ('close_screen' in s) {
        if (s.close_screen === true) return block('controls_closeScreen', '');
        return block('controls_closeScreenWithValue', vals(['SCREEN'], [expr(s.close_screen, scope)]));
      }
      if ('dict_set' in s) return block('dictionaries_set_pair', vals(['KEY', 'DICT', 'VALUE'], [expr(s.key, scope), expr(s.dict_set, scope), expr(s.value, scope)]));
      // An expression used as a statement.
      var v = expr(s, scope);
      return v ? block('controls_eval_but_ignore', vals(['VALUE'], [v])) : null;
    }

    var top = [];
    items.forEach(function(it) {
      if (!it || typeof it !== 'object') return;
      if (it.global) {
        top.push('<block type="global_declaration" id="' + id() + '">' + field('NAME', it.global) + vals(['VALUE'], [expr(it.value, [])]) + '</block>');
      } else if (it.event) {
        var r = split(it.event);
        if (!r) return;
        var ev = r.c.e[r.member];
        if (!ev) { warn(it.event + ' ?'); return; }
        top.push(block('component_event', field('COMPONENT_SELECTOR', r.inst) + '<statement name="DO">' + stmts(it['do'], ev.slice()) + '</statement>',
          '<mutation component_type="' + r.type + '" is_generic="false" instance_name="' + r.inst + '" event_name="' + r.member + '"></mutation>'));
      } else if (it.procedure || it['function']) {
        var ret = !!it['function'];
        var name = ret ? it['function'] : it.procedure;
        var params = it.params || [];
        var mut = '<mutation>' + params.map(function(p) { return '<arg name="' + xmlEsc(p) + '"></arg>'; }).join('') + '</mutation>';
        var body = field('NAME', name) + params.map(function(p, i) { return field('VAR' + i, p); }).join('');
        if (ret) {
          var retExpr = expr(it['return'], params.slice());
          if (it['do'] && [].concat(it['do']).length) {
            retExpr = block('controls_do_then_return', '<statement name="STM">' + stmts(it['do'], params.slice()) + '</statement>' + vals(['VALUE'], [retExpr]));
          }
          body += vals(['RETURN'], [retExpr]);
          top.push(block('procedures_defreturn', body, mut));
        } else {
          body += '<statement name="STACK">' + stmts(it['do'], params.slice()) + '</statement>';
          top.push(block('procedures_defnoreturn', body, mut));
        }
      } else {
        warn(sname + ': ' + JSON.stringify(it).slice(0, 80));
      }
    });

    // One column, each block below the previous one. The height is a
    // generous estimate from the number of rows the block will draw.
    var y = 20;
    var placed = top.map(function(b) {
      var count = function(re) { return (b.match(re) || []).length; };
      var rows = 1 + count(/<next>/g) + count(/<statement /g) * 2 + count(/<block /g) * 0.45;
      var out = b.replace('">', '" x="20" y="' + Math.round(y) + '">');
      y += 60 + rows * 34;
      return out;
    });
    return '<xml xmlns="https://developers.google.com/blockly/xml">' + placed.join('') +
      '<yacodeblocks xmlns="http://www.w3.org/1999/xhtml" ya-version="240" language-version="41"></yacodeblocks></xml>';
  }

  function convert(app) {
    if (!app || typeof app !== 'object') throw new Error('JSON');
    var warnings = [];
    function warn(w) { if (warnings.indexOf(w) < 0) warnings.push(w); }
    var screens = app.screens;
    if (!Array.isArray(screens) || !screens.length) {
      if (app.components) screens = [{name: 'Screen1', properties: app.properties, components: app.components, blocks: app.blocks}];
      else throw new Error('"screens" []');
    }
    app._name = safeName(app.name || app.appName || 'MyApp', 'App');
    var names = screens.map(function(s, i) { return i === 0 ? 'Screen1' : safeName(s.name, 'Screen' + (i + 1)); });
    var files = screens.map(function(s, i) { return convertScreen(app, s, i, warn, names); });
    return {name: app._name, screens: files, warnings: warnings, theme: app.theme || {}};
  }

  function properties(p) {
    var th = p.theme;
    var theme = ENUMS.theme[String(th.style || 'light-actionbar').toLowerCase()] || 'AppTheme.Light.DarkActionBar';
    return [
      '#', '#' + new Date().toUTCString(),
      'main=appinventor.ai_local.' + p.name + '.Screen1',
      'name=' + p.name,
      'assets=../assets', 'source=../src', 'build=../build',
      'versioncode=1', 'versionname=1.0', 'useslocation=False',
      'aname=' + p.name, 'sizing=Responsive', 'showlistsasjson=True',
      'theme=' + theme, 'actionbar=True',
      'color.primary=' + (toColor(th.primary) || '&HFF4F46E5'),
      'color.primary.dark=' + (toColor(th.primaryDark) || '&HFF3730A3'),
      'color.accent=' + (toColor(th.accent) || '&HFFF97316'), ''
    ].join('\n');
  }

  // The new project's settings, keeping the improved app's own ones (icon, version, ...).
  function mergedProperties(p, old) {
    var fresh = {}, order = [];
    properties(p).split('\n').forEach(function(l) {
      var i = l.indexOf('=');
      if (i > 0) { fresh[l.slice(0, i)] = l.slice(i + 1); order.push(l.slice(0, i)); }
    });
    var own = /^(main|name|source|assets|build|theme|color\.primary|color\.primary\.dark|color\.accent)$/;
    String(old || '').split('\n').forEach(function(l) {
      var i = l.indexOf('=');
      if (i <= 0 || l.charAt(0) === '#') return;
      var k = l.slice(0, i);
      if (own.test(k)) return;
      if (!(k in fresh)) order.push(k);
      fresh[k] = l.slice(i + 1);
    });
    return ['#', '#' + new Date().toUTCString()].concat(order.map(function(k) { return k + '=' + fresh[k]; })).join('\n') + '\n';
  }

  function buildAia(p) {
    var zip = new global.JSZip();
    var dir = 'src/appinventor/ai_local/' + p.name + '/';
    zip.file('youngandroidproject/project.properties', base ? mergedProperties(p, base.props) : properties(p));
    if (base) {
      Object.keys(base.files).forEach(function(n) { if (base.files[n]) zip.file(n, base.files[n]); });
    }
    p.screens.forEach(function(s) {
      zip.file(dir + s.name + '.scm', s.scm);
      zip.file(dir + s.name + '.bky', s.bky);
    });
    zip.folder('assets');
    exts.forEach(function(x) {
      Object.keys(x.files).forEach(function(n) { zip.file('assets/external_comps/' + n, x.files[n]); });
    });
    return zip.generateAsync({type: 'blob'}).then(function(blob) {
      return new File([blob], p.name + '.aia', {type: 'application/zip'});
    });
  }

  // ---------------------------------------------------------------- UI
  var overlay = null, lastFocus = null;

  function isDark() {
    var c = getComputedStyle(document.body).backgroundColor || '';
    var m = /rgba?\((\d+),\s*(\d+),\s*(\d+)/.exec(c);
    return !!m && (0.299 * m[1] + 0.587 * m[2] + 0.114 * m[3]) < 110;
  }

  function css() {
    if (document.getElementById('cf-ab-css')) return;
    var st = document.createElement('style');
    st.id = 'cf-ab-css';
    st.textContent = [
      '.cf-ab [hidden]{display:none!important}',
      '.cf-ab-ov{position:fixed;inset:0;z-index:100000;background:rgba(10,12,20,.55);display:flex;align-items:center;justify-content:center;padding:16px}',
      '.cf-ab{--bg:#fff;--fg:#1d2130;--mut:#5b6275;--card:#f6f7fb;--bd:#e3e6ef;background:var(--bg);color:var(--fg);border-radius:14px;width:min(760px,100%);max-height:min(92vh,960px);display:flex;flex-direction:column;box-shadow:0 20px 60px rgba(0,0,0,.35);font-family:inherit;overflow:hidden}',
      '.cf-ab.dark{--bg:#1b1e27;--fg:#eef0f6;--mut:#a9afc2;--card:#252935;--bd:#343949}',
      '.cf-ab-hd{display:flex;align-items:center;gap:10px;padding:16px 18px 6px}',
      '.cf-ab-hd h2{margin:0;font-size:20px;flex:1}',
      '.cf-ab-ms{font-family:\'Material Symbols Rounded\';font-weight:normal;font-style:normal;font-size:22px;line-height:1;letter-spacing:normal;text-transform:none;white-space:nowrap;font-feature-settings:\'liga\';-webkit-font-smoothing:antialiased}',
      '.cf-ab-hd .cf-ab-ms{color:#4f46e5;font-size:26px}',
      '.cf-ab-x{border:0;background:transparent;color:var(--fg);cursor:pointer;padding:4px 6px;border-radius:8px}',
      '.cf-ab-x:hover{background:var(--card)}',
      '.cf-ab-body{overflow:auto;padding:4px 18px 16px;display:flex;flex-direction:column;gap:10px}',
      '.cf-ab h3{margin:8px 0 0;font-size:15px}',
      '.cf-ab p.h{margin:0;color:var(--mut);font-size:13px}',
      '.cf-ab textarea{width:100%;box-sizing:border-box;border:1px solid var(--bd);background:var(--card);color:var(--fg);border-radius:10px;padding:10px 12px;font-family:inherit;font-size:14px;line-height:1.45;resize:vertical}',
      '.cf-ab textarea.code{font-family:ui-monospace,Menlo,Consolas,monospace;font-size:12px}',
      '.cf-ab textarea{min-height:110px;height:auto}',
      '.cf-ab textarea.code{min-height:150px}',
      '.cf-ab-row{display:flex;gap:10px;align-items:center;flex-wrap:wrap}',
      '.cf-ab-btn{display:inline-flex;align-items:center;gap:6px;border:0;border-radius:9px;padding:9px 14px;background:#4f46e5;color:#fff;font-weight:600;cursor:pointer;font-size:14px}',
      '.cf-ab-btn:hover{background:#4338ca}',
      '.cf-ab-btn[disabled]{opacity:.6;cursor:default}',
      '.cf-ab-link{border:0;background:transparent;color:#4f46e5;cursor:pointer;font-size:13px;padding:0;text-decoration:underline}',
      '.cf-ab.dark .cf-ab-link{color:#a5b4fc}',
      '.cf-ab-st{font-size:13px;color:var(--mut);white-space:pre-wrap}',
      '.cf-ab-st.err{color:#dc2626}',
      '.cf-ab-st.ok{color:#15803d}',
      '.cf-ab.dark .cf-ab-st.ok{color:#4ade80}',
      '.cf-ab.dark .cf-ab-st.err{color:#f87171}',
      '.cf-ab-btn.sec{background:var(--card);color:var(--fg);border:1px solid var(--bd)}',
      '.cf-ab-btn.sec:hover{background:var(--bd)}',
      '.cf-ab-chips{display:flex;flex-wrap:wrap;gap:8px}',
      '.cf-ab-chip{display:inline-flex;align-items:center;gap:6px;background:var(--card);border:1px solid var(--bd);border-radius:999px;padding:4px 6px 4px 10px;font-size:13px}',
      '.cf-ab-chip .cf-ab-ms{font-size:18px;color:#4f46e5}',
      '.cf-ab-chip-x{border:0;background:transparent;color:var(--mut);cursor:pointer;padding:2px;border-radius:50%;display:inline-flex}',
      '.cf-ab-chip-x:hover{background:var(--bd)}',
      '.cf-ab-chip-x .cf-ab-ms{font-size:16px;color:inherit}',
      '.cf-ab-mode{display:flex;gap:6px;background:var(--card);border:1px solid var(--bd);border-radius:12px;padding:4px}',
      '.cf-ab-mode button{flex:1;display:inline-flex;align-items:center;justify-content:center;gap:6px;border:0;border-radius:9px;padding:9px 10px;background:transparent;color:var(--fg);font-weight:600;font-size:14px;cursor:pointer}',
      '.cf-ab-mode button .cf-ab-ms{font-size:20px}',
      '.cf-ab-mode button[aria-pressed="true"]{background:#4f46e5;color:#fff}',
      '.cf-ab-pick{display:flex;flex-direction:column;gap:6px}',
      '.cf-ab-pick label{font-size:13px;font-weight:600}',
      '.cf-ab select{border:1px solid var(--bd);background:var(--card);color:var(--fg);border-radius:10px;padding:9px 10px;font-family:inherit;font-size:14px}'
    ].join('\n');
    document.head.appendChild(st);
  }

  function close() {
    if (!overlay) return;
    overlay.remove();
    overlay = null;
    base = null;
    document.removeEventListener('keydown', onKey, true);
    if (lastFocus && lastFocus.focus) try { lastFocus.focus(); } catch (e) {}
  }

  function onKey(e) { if (e.key === 'Escape') { e.stopPropagation(); close(); } }

  function el(tag, cls, txt) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (txt != null) e.textContent = txt;
    return e;
  }

  function icon(name) { var s = el('span', 'cf-ab-ms', name); s.setAttribute('aria-hidden', 'true'); return s; }

  function copyText(s) {
    if (navigator.clipboard && navigator.clipboard.writeText) return navigator.clipboard.writeText(s);
    return new Promise(function(res, rej) {
      var ta = document.createElement('textarea');
      ta.value = s; ta.style.position = 'fixed'; ta.style.opacity = '0';
      document.body.appendChild(ta); ta.select();
      var ok = false;
      try { ok = document.execCommand('copy'); } catch (e) {}
      ta.remove();
      if (ok) res(); else rej(new Error('copy'));
    });
  }

  function render() {
    css();
    lastFocus = document.activeElement;
    overlay = el('div', 'cf-ab-ov');
    overlay.addEventListener('mousedown', function(e) { if (e.target === overlay) close(); });
    var box = el('div', 'cf-ab' + (isDark() ? ' dark' : ''));
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-modal', 'true');
    box.setAttribute('aria-labelledby', 'cf-ab-title');
    box.dir = 'auto';

    var hd = el('div', 'cf-ab-hd');
    var h = el('h2', null, t('title')); h.id = 'cf-ab-title';
    var x = el('button', 'cf-ab-x'); x.type = 'button'; x.setAttribute('aria-label', t('close'));
    x.appendChild(icon('close')); x.onclick = close;
    hd.appendChild(icon('auto_awesome')); hd.appendChild(h); hd.appendChild(x);

    var body = el('div', 'cf-ab-body');
    // New app (default) or improve an app the user already has.
    var mode = 'new';
    var modeRow = el('div', 'cf-ab-mode'); modeRow.setAttribute('role', 'group');
    function modeBtn(key, ic) {
      var b = el('button'); b.type = 'button';
      b.appendChild(icon(ic)); b.appendChild(document.createTextNode(t(key)));
      modeRow.appendChild(b);
      return b;
    }
    var newBtn = modeBtn('modeNew', 'add_circle');
    var impBtn = modeBtn('modeImprove', 'auto_fix_high');
    body.appendChild(modeRow);
    var pickBox = el('div', 'cf-ab-pick');
    var pickLabel = el('label', null, t('pick')); pickLabel.htmlFor = 'cf-ab-pick';
    var pick = el('select'); pick.id = 'cf-ab-pick';
    var pickSt = el('div', 'cf-ab-st'); pickSt.setAttribute('role', 'status');
    pickBox.appendChild(pickLabel); pickBox.appendChild(pick); pickBox.appendChild(el('p', 'h', t('copyNote'))); pickBox.appendChild(pickSt);
    body.appendChild(pickBox);
    var h1 = el('h3', null, t('step1'));
    var h1hint = el('p', 'h', t('step1hint'));
    body.appendChild(h1);
    body.appendChild(h1hint);
    var desc = el('textarea'); desc.rows = 5; desc.placeholder = t('placeholder');
    desc.setAttribute('aria-label', t('step1'));
    function descKey() { return mode === 'new' ? 'capforge.appbuilder.desc' : 'capforge.appbuilder.improve'; }
    function loadDesc() { try { desc.value = localStorage.getItem(descKey()) || ''; } catch (e) { desc.value = ''; } }
    loadDesc();
    desc.oninput = function() { try { localStorage.setItem(descKey(), desc.value); } catch (e) {} };
    body.appendChild(desc);
    body.appendChild(el('h3', null, t('extTitle')));
    body.appendChild(el('p', 'h', t('extHint')));
    var extRow = el('div', 'cf-ab-row cf-ab-exts');
    var extInput = el('input'); extInput.type = 'file'; extInput.accept = '.aix'; extInput.multiple = true; extInput.hidden = true;
    var extBtn = el('button', 'cf-ab-btn sec'); extBtn.type = 'button';
    extBtn.appendChild(icon('extension')); extBtn.appendChild(document.createTextNode(t('extAdd')));
    extBtn.onclick = function() { extInput.click(); };
    var extList = el('div', 'cf-ab-chips');
    var extSt = el('div', 'cf-ab-st'); extSt.setAttribute('role', 'status');
    function drawExts() {
      extList.textContent = '';
      exts.forEach(function(x, i) {
        var chip = el('span', 'cf-ab-chip');
        chip.appendChild(icon('extension'));
        chip.appendChild(document.createTextNode(x.file + ' (' + Object.keys(x.comps).join(', ') + ')'));
        var rm = el('button', 'cf-ab-chip-x'); rm.type = 'button'; rm.setAttribute('aria-label', t('extRemove') + ' ' + x.file);
        rm.appendChild(icon('close'));
        rm.onclick = function() { exts.splice(i, 1); drawExts(); };
        chip.appendChild(rm);
        extList.appendChild(chip);
      });
    }
    extInput.onchange = function() {
      var list = Array.prototype.slice.call(extInput.files || []);
      extInput.value = '';
      extSt.className = 'cf-ab-st'; extSt.textContent = '';
      Promise.all(list.map(function(f) {
        return readAix(f).then(function(x) {
          exts = exts.filter(function(o) { return o.file !== x.file; });
          exts.push(x);
        }, function() {
          extSt.textContent = t('extBad') + ' ' + f.name; extSt.className = 'cf-ab-st err';
        });
      })).then(drawExts);
    };
    drawExts();
    extRow.appendChild(extBtn); extRow.appendChild(extInput);
    body.appendChild(extRow);
    body.appendChild(extList);
    body.appendChild(extSt);

    var row1 = el('div', 'cf-ab-row');
    var copyBtn = el('button', 'cf-ab-btn'); copyBtn.type = 'button';
    copyBtn.appendChild(icon('content_copy')); copyBtn.appendChild(document.createTextNode(t('copy')));
    var show = el('button', 'cf-ab-link', t('showPrompt')); show.type = 'button';
    row1.appendChild(copyBtn); row1.appendChild(show);
    body.appendChild(row1);
    var st1 = el('div', 'cf-ab-st'); st1.setAttribute('role', 'status');
    body.appendChild(st1);
    var promptBox = el('textarea', 'code'); promptBox.rows = 10; promptBox.readOnly = true; promptBox.hidden = true;
    body.appendChild(promptBox);

    body.appendChild(el('h3', null, t('step2')));
    body.appendChild(el('p', 'h', t('step2hint')));
    var json = el('textarea', 'code'); json.rows = 9; json.placeholder = t('jsonPh');
    json.setAttribute('aria-label', t('step2'));
    json.spellcheck = false;
    body.appendChild(json);
    var row2 = el('div', 'cf-ab-row');
    var buildBtn = el('button', 'cf-ab-btn'); buildBtn.type = 'button';
    buildBtn.appendChild(icon('construction')); buildBtn.appendChild(document.createTextNode(t('build')));
    row2.appendChild(buildBtn);
    body.appendChild(row2);
    var st2 = el('div', 'cf-ab-st'); st2.setAttribute('role', 'status');
    body.appendChild(st2);

    function pickBase() {
      base = null;
      pickSt.textContent = ''; pickSt.className = 'cf-ab-st';
      var id = Number(pick.value);
      if (!id) return;
      try { base = loadBase(id); } catch (e) { base = null; }
      if (!base || !base.screens.length) {
        base = null;
        pickSt.textContent = t('error') + ' ' + (pick.options[pick.selectedIndex] || {}).text;
        pickSt.className = 'cf-ab-st err';
      }
    }
    function setMode(m) {
      mode = m;
      newBtn.setAttribute('aria-pressed', String(m === 'new'));
      impBtn.setAttribute('aria-pressed', String(m === 'improve'));
      pickBox.hidden = m !== 'improve';
      h1.textContent = t(m === 'new' ? 'step1' : 'step1i');
      h1hint.textContent = t(m === 'new' ? 'step1hint' : 'step1ih');
      desc.placeholder = t(m === 'new' ? 'placeholder' : 'phI');
      desc.setAttribute('aria-label', h1.textContent);
      buildBtn.lastChild.textContent = t(m === 'new' ? 'build' : 'buildI');
      promptBox.hidden = true; st1.textContent = ''; st2.textContent = '';
      loadDesc();
      if (m === 'new') { base = null; return; }
      var list = userProjects();
      pick.textContent = '';
      if (!list.length) {
        pick.disabled = true;
        pickSt.textContent = t('noProjects'); pickSt.className = 'cf-ab-st err';
        base = null;
        return;
      }
      pick.disabled = false;
      var open = openProjectId();
      list.forEach(function(p) {
        var o = el('option', null, p.name); o.value = String(p.id);
        if (Number(p.id) === open) o.selected = true;
        pick.appendChild(o);
      });
      pickBase();
    }
    pick.onchange = pickBase;
    newBtn.onclick = function() { setMode('new'); };
    impBtn.onclick = function() { setMode('improve'); };

    function prompt() {
      if (!desc.value.trim()) return null;
      if (mode === 'improve') {
        if (!base) return null;
        return buildImprovePrompt(desc.value, activeCatalog(), base);
      }
      return buildPrompt(desc.value, activeCatalog());
    }
    copyBtn.onclick = function() {
      var p = prompt();
      st1.className = 'cf-ab-st';
      if (!p) { st1.textContent = mode === 'improve' && !base ? t('noProjects') : t('empty'); st1.className = 'cf-ab-st err'; desc.focus(); return; }
      promptBox.value = p;
      copyText(p).then(function() {
        st1.textContent = t('copied'); st1.className = 'cf-ab-st ok';
      }, function() {
        st1.textContent = t('copyFail'); st1.className = 'cf-ab-st err';
        promptBox.hidden = false; promptBox.focus(); promptBox.select();
      });
    };
    show.onclick = function() {
      var p = prompt();
      if (!p) { st1.textContent = t('empty'); st1.className = 'cf-ab-st err'; desc.focus(); return; }
      promptBox.value = p;
      promptBox.hidden = !promptBox.hidden;
    };
    buildBtn.onclick = function() {
      st2.className = 'cf-ab-st';
      if (!json.value.trim()) { st2.textContent = t('noJson'); st2.className = 'cf-ab-st err'; json.focus(); return; }
      var app;
      try { app = extractJson(json.value); } catch (e) {
        st2.textContent = t('badJson') + ' ' + (e && e.message || e); st2.className = 'cf-ab-st err'; return;
      }
      var proj;
      if (mode === 'improve') {
        if (!base) { st2.textContent = t('noProjects'); st2.className = 'cf-ab-st err'; return; }
        // Same app name on the phone, theme kept unless the AI changed it; saved as a new project.
        app.name = base.name;
        if (!app.theme) app.theme = base.theme;
      }
      try {
        proj = convert(app);
        if (mode === 'improve') proj.name = uniqueName(base.name);
      } catch (e) {
        st2.textContent = t('error') + ' ' + (e && e.message || e); st2.className = 'cf-ab-st err'; return;
      }
      buildBtn.disabled = true;
      st2.textContent = t('building');
      buildAia(proj).then(function(file) {
        if (!top.HTML5DragDrop_importProject) throw new Error('import not ready');
        var note = proj.warnings.length ? '\n' + t('warnings') + '\n- ' + proj.warnings.slice(0, 20).join('\n- ') : '';
        if (note) {
          st2.textContent = (mode === 'improve' ? t('doneI') + ' ' + proj.name + '.' : t('done')) + note; st2.className = 'cf-ab-st ok';
          top.HTML5DragDrop_importProject(file);
          buildBtn.disabled = false;
        } else {
          close();
          top.HTML5DragDrop_importProject(file);
        }
      }).catch(function(e) {
        buildBtn.disabled = false;
        st2.textContent = t('error') + ' ' + (e && e.message || e); st2.className = 'cf-ab-st err';
      });
    };

    box.appendChild(hd); box.appendChild(body);
    overlay.appendChild(box);
    document.body.appendChild(overlay);
    document.addEventListener('keydown', onKey, true);
    setMode('new');
    desc.focus();
  }

  global.CapForgeAppBuilder = {
    open: function(locale) {
      if (locale) forced = String(locale);
      if (overlay) return;
      load().then(render, function(e) { alert(t('loadFail') + ' ' + (e && e.message || e)); });
    },
    // For tests and tools.
    prompt: function(desc) { return load().then(function() { return buildPrompt(desc, activeCatalog()); }); },
    convert: function(app) { return load().then(function() { return convert(typeof app === 'string' ? extractJson(app) : app); }); },
    build: function(app) {
      return load().then(function() { return buildAia(convert(typeof app === 'string' ? extractJson(app) : app)); });
    },
    _setCatalog: function(c) { catalog = c; },
    // Adds an extension from an .aix File or Blob (for tests and tools).
    addExtension: function(file) {
      return load().then(function() { return readAix(file); }).then(function(x) {
        exts = exts.filter(function(o) { return o.file !== x.file; });
        exts.push(x);
        return Object.keys(x.comps);
      });
    },
    clearExtensions: function() { exts = []; },
    // Improving an app (for tests and tools): picks the project, then prompt or build.
    improve: function(id) { return load().then(function() { base = loadBase(Number(id)); return !!base; }); },
    improvePrompt: function(desc) { return load().then(function() { return buildImprovePrompt(desc, activeCatalog(), base); }); },
    buildImproved: function(app) {
      return load().then(function() {
        app = typeof app === 'string' ? extractJson(app) : app;
        app.name = base.name;
        if (!app.theme) app.theme = base.theme;
        var proj = convert(app);
        proj.name = uniqueName(base.name);
        return buildAia(proj);
      });
    },
    newApp: function() { base = null; }
  };
})(window);
