/**
 * CapForge Studio game editor.
 *
 * Opens from the button on a Canvas in the designer. It edits, in one window, the
 * stage (world size and background), the actors (ImageSprites on the Canvas), their
 * costume animations, the levels (TileMaps that draw on the Canvas) and simple pixel
 * art. Nothing changes in the project until Apply; then the designer receives the
 * new property values and the components to add or remove.
 *
 * The designer calls:
 *   CapForgeGameEditor.label()                         title of the Canvas button
 *   CapForgeGameEditor.open(state, apply, assets)      opens the editor
 *   CapForgeGameEditor.drawTiles(layer, w, h, maps)    draws TileMaps in the designer
 */
(function() {
  'use strict';

  var I18N = {"en":["Game editor","Stage","Actors","Animations","Levels","Paint","Apply","Cancel","World width","World height","Background color","Background image","None","Upload image","New actor","Pick an image","Delete","Name","Picture","X","Y","Width","Height","Layer (Z)","Visible","Mirror","Select an actor on the stage or in the list.","Costumes","Add costume","Time per costume (ms)","Play when the app starts","Preview","New level","Tiles","New tile:","Solid","Brush","Eraser","Fill","Columns","Rows","Tile size","Fit world to level","Create a level to paint its tiles.","Color","Image","Save image","Clear","File name","Saved in the project media","Zoom","Drag actors to move them. In Levels, click to paint tiles. The red frame is what the screen shows first.","Automatic","This name is already in use.","Shown when the app starts","Delete this item?","Uploading...","Size","Grid","Open an image","Character","Move up","Move down","Pen","Scenery layers (parallax)","New layer","Moves with the camera","0 stays still, 0.2 looks far away, 1 moves with the world.","Moves by itself (px/s)","Top","Repeat sideways","Opacity","Sounds","Effects","Music","Interface","Nature","Drums","Instruments","Pitch","Length","Volume","New variation","Play","Stop","Add to the game","Every sound is made with math. Change it, listen, then add it: effects become a Sound and music becomes a Player that repeats.","Sounds in this screen","Repeat","Jump","Coin","Power-up","Laser","Explosion","Hit","Shot","Bounce","Pick up","Lose","Win","Blip","Alarm","Teleport","Splash","Adventure","Calm","Chiptune","Race","Mystery","Happy","Click","Select","Back","Error","Success","Notification","Wind","Rain","Ocean","Birds","Thunder","Fire","Kick drum","Snare","Hi-hat","Clap","Tom","Cymbal","Piano","Bell","Plucked string","Bass","Organ","Flute"],"pt_BR":["Editor de jogos","Palco","Atores","Animações","Fases","Pintar","Aplicar","Cancelar","Largura do mundo","Altura do mundo","Cor de fundo","Imagem de fundo","Nenhuma","Enviar imagem","Novo ator","Escolher uma imagem","Excluir","Nome","Imagem","X","Y","Largura","Altura","Camada (Z)","Visível","Espelhar","Selecione um ator no palco ou na lista.","Figurinos","Adicionar figurino","Tempo por figurino (ms)","Tocar quando o app abrir","Prévia","Nova fase","Blocos","Novo bloco:","Sólido","Pincel","Borracha","Preencher","Colunas","Linhas","Tamanho do bloco","Ajustar o mundo à fase","Crie uma fase para pintar os blocos.","Cor","Imagem","Salvar imagem","Limpar","Nome do arquivo","Salvo nas mídias do projeto","Zoom","Arraste os atores para movê-los. Em Fases, clique para pintar blocos. A moldura vermelha é o que a tela mostra primeiro.","Automático","Este nome já está em uso.","Aparece quando o app abre","Excluir este item?","Enviando...","Tamanho","Grade","Abrir uma imagem","Caractere","Subir","Descer","Lápis","Camadas de cenário (parallax)","Nova camada","Move com a câmera","0 fica parado, 0,2 parece longe, 1 move junto com o mundo.","Move sozinha (px/s)","Topo","Repetir na horizontal","Opacidade","Sons","Efeitos","Música","Interface","Natureza","Bateria","Instrumentos","Tom","Duração","Volume","Nova variação","Tocar","Parar","Adicionar ao jogo","Cada som é feito com matemática. Ajuste, ouça e adicione: efeitos viram um Som e músicas viram um Player que repete.","Sons nesta tela","Repetir","Pulo","Moeda","Poder","Laser","Explosão","Batida","Tiro","Quique","Pegar item","Derrota","Vitória","Bipe","Alarme","Teletransporte","Respingo","Aventura","Calma","Chiptune","Corrida","Mistério","Alegre","Clique","Selecionar","Voltar","Erro","Sucesso","Notificação","Vento","Chuva","Mar","Pássaros","Trovão","Fogo","Bumbo","Caixa","Chimbal","Palmas","Tom-tom","Prato","Piano","Sino","Corda dedilhada","Baixo","Órgão","Flauta"],"pt":["Editor de jogos","Palco","Atores","Animações","Níveis","Pintar","Aplicar","Cancelar","Largura do mundo","Altura do mundo","Cor de fundo","Imagem de fundo","Nenhuma","Carregar imagem","Novo ator","Escolher uma imagem","Eliminar","Nome","Imagem","X","Y","Largura","Altura","Camada (Z)","Visível","Espelhar","Selecione um ator no palco ou na lista.","Trajes","Adicionar traje","Tempo por traje (ms)","Reproduzir quando a app abrir","Pré-visualização","Novo nível","Blocos","Novo bloco:","Sólido","Pincel","Borracha","Preencher","Colunas","Linhas","Tamanho do bloco","Ajustar o mundo ao nível","Crie um nível para pintar os blocos.","Cor","Imagem","Guardar imagem","Limpar","Nome do ficheiro","Guardado nos multimédia do projeto","Zoom","Arraste os atores para os mover. Em Níveis, clique para pintar blocos. A moldura vermelha é o que o ecrã mostra primeiro.","Automático","Este nome já está em uso.","Visível quando a app abre","Eliminar este item?","A carregar...","Tamanho","Grelha","Abrir uma imagem","Carácter","Subir","Descer","Lápis","Camadas de cenário (parallax)","Nova camada","Move com a câmara","0 fica parado, 0,2 parece longe, 1 move com o mundo.","Move sozinha (px/s)","Topo","Repetir na horizontal","Opacidade","Sons","Efeitos","Música","Interface","Natureza","Bateria","Instrumentos","Tom","Duração","Volume","Nova variação","Tocar","Parar","Adicionar ao jogo","Cada som é feito com matemática. Ajuste, ouça e adicione: os efeitos tornam-se um Som e a música um Player que repete.","Sons neste ecrã","Repetir","Salto","Moeda","Poder","Laser","Explosão","Pancada","Tiro","Ressalto","Apanhar","Derrota","Vitória","Bipe","Alarme","Teletransporte","Salpico","Aventura","Calma","Chiptune","Corrida","Mistério","Alegre","Clique","Selecionar","Voltar","Erro","Sucesso","Notificação","Vento","Chuva","Mar","Pássaros","Trovão","Fogo","Bombo","Tarola","Prato de choque","Palmas","Timbalão","Prato","Piano","Sino","Corda dedilhada","Baixo","Órgão","Flauta"],"es":["Editor de juegos","Escenario","Actores","Animaciones","Niveles","Pintar","Aplicar","Cancelar","Ancho del mundo","Alto del mundo","Color de fondo","Imagen de fondo","Ninguna","Subir imagen","Nuevo actor","Elegir una imagen","Eliminar","Nombre","Imagen","X","Y","Ancho","Alto","Capa (Z)","Visible","Reflejar","Selecciona un actor en el escenario o en la lista.","Disfraces","Añadir disfraz","Tiempo por disfraz (ms)","Reproducir al abrir la app","Vista previa","Nuevo nivel","Bloques","Nuevo bloque:","Sólido","Pincel","Borrador","Rellenar","Columnas","Filas","Tamaño del bloque","Ajustar el mundo al nivel","Crea un nivel para pintar sus bloques.","Color","Imagen","Guardar imagen","Borrar todo","Nombre del archivo","Guardado en los medios del proyecto","Zoom","Arrastra los actores para moverlos. En Niveles, haz clic para pintar bloques. El marco rojo es lo que la pantalla muestra primero.","Automático","Este nombre ya está en uso.","Visible al abrir la app","¿Eliminar este elemento?","Subiendo...","Tamaño","Cuadrícula","Abrir una imagen","Carácter","Subir","Bajar","Lápiz","Capas de escenario (parallax)","Nueva capa","Se mueve con la cámara","0 queda quieta, 0,2 parece lejana, 1 se mueve con el mundo.","Se mueve sola (px/s)","Arriba","Repetir en horizontal","Opacidad","Sonidos","Efectos","Música","Interfaz","Naturaleza","Batería","Instrumentos","Tono","Duración","Volumen","Nueva variación","Reproducir","Detener","Añadir al juego","Cada sonido se hace con matemáticas. Ajústalo, escúchalo y añádelo: los efectos se convierten en un Sound y la música en un Player que se repite.","Sonidos de esta pantalla","Repetir","Salto","Moneda","Potenciador","Láser","Explosión","Golpe","Disparo","Rebote","Recoger","Derrota","Victoria","Pitido","Alarma","Teletransporte","Salpicadura","Aventura","Calma","Chiptune","Carrera","Misterio","Alegre","Clic","Seleccionar","Atrás","Error","Éxito","Notificación","Viento","Lluvia","Mar","Pájaros","Trueno","Fuego","Bombo","Caja","Charles","Palmada","Tom","Platillo","Piano","Campana","Cuerda pulsada","Bajo","Órgano","Flauta"],"ca":["Editor de jocs","Escenari","Actors","Animacions","Nivells","Pintar","Aplica","Cancel·la","Amplada del món","Alçada del món","Color de fons","Imatge de fons","Cap","Puja una imatge","Actor nou","Tria una imatge","Suprimeix","Nom","Imatge","X","Y","Amplada","Alçada","Capa (Z)","Visible","Reflecteix","Selecciona un actor a l'escenari o a la llista.","Vestits","Afegeix un vestit","Temps per vestit (ms)","Reprodueix en obrir l'app","Previsualització","Nivell nou","Blocs","Bloc nou:","Sòlid","Pinzell","Goma","Omple","Columnes","Files","Mida del bloc","Ajusta el món al nivell","Crea un nivell per pintar-ne els blocs.","Color","Imatge","Desa la imatge","Esborra-ho tot","Nom del fitxer","Desat als mitjans del projecte","Zoom","Arrossega els actors per moure'ls. A Nivells, fes clic per pintar blocs. El marc vermell és el que la pantalla mostra primer.","Automàtic","Aquest nom ja és en ús.","Visible en obrir l'app","Vols suprimir aquest element?","S'està pujant...","Mida","Quadrícula","Obre una imatge","Caràcter","Puja","Baixa","Llapis","Capes d'escenari (parallax)","Capa nova","Es mou amb la càmera","0 queda quieta, 0,2 sembla lluny, 1 es mou amb el món.","Es mou sola (px/s)","Dalt","Repeteix en horitzontal","Opacitat","Sons","Efectes","Música","Interfície","Natura","Bateria","Instruments","To","Durada","Volum","Variació nova","Reprodueix","Atura","Afegeix al joc","Cada so es fa amb matemàtiques. Ajusta'l, escolta'l i afegeix-lo: els efectes esdevenen un Sound i la música un Player que es repeteix.","Sons d'aquesta pantalla","Repeteix","Salt","Moneda","Potenciador","Làser","Explosió","Cop","Tret","Rebot","Recollir","Derrota","Victòria","Pip","Alarma","Teletransport","Esquitx","Aventura","Calma","Chiptune","Cursa","Misteri","Alegre","Clic","Selecciona","Enrere","Error","Èxit","Notificació","Vent","Pluja","Mar","Ocells","Tro","Foc","Bombo","Caixa","Charles","Picada de mans","Tom","Plat","Piano","Campana","Corda pinçada","Baix","Orgue","Flauta"],"de":["Spiele-Editor","Bühne","Figuren","Animationen","Level","Malen","Übernehmen","Abbrechen","Weltbreite","Welthöhe","Hintergrundfarbe","Hintergrundbild","Keines","Bild hochladen","Neue Figur","Bild auswählen","Löschen","Name","Bild","X","Y","Breite","Höhe","Ebene (Z)","Sichtbar","Spiegeln","Wähle eine Figur auf der Bühne oder in der Liste.","Kostüme","Kostüm hinzufügen","Zeit pro Kostüm (ms)","Beim Start der App abspielen","Vorschau","Neues Level","Kacheln","Neue Kachel:","Fest","Pinsel","Radierer","Füllen","Spalten","Zeilen","Kachelgröße","Welt an Level anpassen","Lege ein Level an, um Kacheln zu malen.","Farbe","Bild","Bild speichern","Leeren","Dateiname","In den Projektmedien gespeichert","Zoom","Ziehe Figuren, um sie zu bewegen. Unter Level klickst du, um Kacheln zu malen. Der rote Rahmen ist das, was der Bildschirm zuerst zeigt.","Automatisch","Dieser Name wird schon verwendet.","Beim Start sichtbar","Dieses Element löschen?","Wird hochgeladen...","Größe","Raster","Bild öffnen","Zeichen","Nach oben","Nach unten","Stift","Hintergrundebenen (Parallax)","Neue Ebene","Bewegt sich mit der Kamera","0 bleibt stehen, 0,2 wirkt weit weg, 1 bewegt sich mit der Welt.","Bewegt sich selbst (px/s)","Oben","Seitlich wiederholen","Deckkraft","Klänge","Effekte","Musik","Oberfläche","Natur","Schlagzeug","Instrumente","Tonhöhe","Länge","Lautstärke","Neue Variante","Abspielen","Stopp","Zum Spiel hinzufügen","Jeder Klang entsteht aus Mathematik. Ändere ihn, hör ihn an und füge ihn hinzu: Effekte werden ein Sound, Musik ein Player, der sich wiederholt.","Klänge auf diesem Bildschirm","Wiederholen","Sprung","Münze","Power-up","Laser","Explosion","Treffer","Schuss","Abprall","Aufsammeln","Verloren","Gewonnen","Piep","Alarm","Teleport","Platschen","Abenteuer","Ruhig","Chiptune","Rennen","Geheimnis","Fröhlich","Klick","Auswählen","Zurück","Fehler","Erfolg","Benachrichtigung","Wind","Regen","Meer","Vögel","Donner","Feuer","Bassdrum","Snare","Hi-Hat","Klatschen","Tom","Becken","Klavier","Glocke","Gezupfte Saite","Bass","Orgel","Flöte"],"fr":["Éditeur de jeux","Scène","Acteurs","Animations","Niveaux","Dessiner","Appliquer","Annuler","Largeur du monde","Hauteur du monde","Couleur de fond","Image de fond","Aucune","Importer une image","Nouvel acteur","Choisir une image","Supprimer","Nom","Image","X","Y","Largeur","Hauteur","Calque (Z)","Visible","Miroir","Sélectionnez un acteur sur la scène ou dans la liste.","Costumes","Ajouter un costume","Durée par costume (ms)","Jouer au lancement de l'app","Aperçu","Nouveau niveau","Tuiles","Nouvelle tuile :","Solide","Pinceau","Gomme","Remplir","Colonnes","Lignes","Taille des tuiles","Ajuster le monde au niveau","Créez un niveau pour peindre ses tuiles.","Couleur","Image","Enregistrer l'image","Effacer","Nom du fichier","Enregistré dans les médias du projet","Zoom","Faites glisser les acteurs pour les déplacer. Dans Niveaux, cliquez pour peindre des tuiles. Le cadre rouge est ce que l'écran montre d'abord.","Automatique","Ce nom est déjà utilisé.","Visible au lancement de l'app","Supprimer cet élément ?","Importation...","Taille","Grille","Ouvrir une image","Caractère","Monter","Descendre","Crayon","Couches de décor (parallaxe)","Nouvelle couche","Bouge avec la caméra","0 reste immobile, 0,2 semble loin, 1 bouge avec le monde.","Bouge seule (px/s)","Haut","Répéter à l'horizontale","Opacité","Sons","Effets","Musique","Interface","Nature","Batterie","Instruments","Hauteur","Durée","Volume","Nouvelle variante","Écouter","Arrêter","Ajouter au jeu","Chaque son est fait avec des maths. Réglez-le, écoutez-le, puis ajoutez-le : les effets deviennent un Sound et la musique un Player qui se répète.","Sons de cet écran","Répéter","Saut","Pièce","Bonus","Laser","Explosion","Coup","Tir","Rebond","Ramasser","Défaite","Victoire","Bip","Alarme","Téléportation","Éclaboussure","Aventure","Calme","Chiptune","Course","Mystère","Joyeuse","Clic","Sélection","Retour","Erreur","Succès","Notification","Vent","Pluie","Océan","Oiseaux","Tonnerre","Feu","Grosse caisse","Caisse claire","Charleston","Clap","Tom","Cymbale","Piano","Cloche","Corde pincée","Basse","Orgue","Flûte"],"it":["Editor di giochi","Palco","Attori","Animazioni","Livelli","Disegna","Applica","Annulla","Larghezza del mondo","Altezza del mondo","Colore di sfondo","Immagine di sfondo","Nessuna","Carica immagine","Nuovo attore","Scegli un'immagine","Elimina","Nome","Immagine","X","Y","Larghezza","Altezza","Livello (Z)","Visibile","Specchia","Seleziona un attore sul palco o nell'elenco.","Costumi","Aggiungi costume","Tempo per costume (ms)","Riproduci all'avvio dell'app","Anteprima","Nuovo livello","Tessere","Nuova tessera:","Solida","Pennello","Gomma","Riempi","Colonne","Righe","Dimensione tessera","Adatta il mondo al livello","Crea un livello per dipingerne le tessere.","Colore","Immagine","Salva immagine","Cancella","Nome del file","Salvato nei media del progetto","Zoom","Trascina gli attori per spostarli. In Livelli, fai clic per dipingere le tessere. La cornice rossa è ciò che lo schermo mostra per primo.","Automatico","Questo nome è già in uso.","Visibile all'avvio dell'app","Eliminare questo elemento?","Caricamento...","Dimensione","Griglia","Apri un'immagine","Carattere","Su","Giù","Matita","Livelli di scenario (parallasse)","Nuovo livello","Si muove con la telecamera","0 resta fermo, 0,2 sembra lontano, 1 si muove con il mondo.","Si muove da solo (px/s)","Alto","Ripeti in orizzontale","Opacità","Suoni","Effetti","Musica","Interfaccia","Natura","Batteria","Strumenti","Intonazione","Durata","Volume","Nuova variante","Riproduci","Ferma","Aggiungi al gioco","Ogni suono è fatto con la matematica. Regolalo, ascoltalo e aggiungilo: gli effetti diventano un Sound e la musica un Player che si ripete.","Suoni di questa schermata","Ripeti","Salto","Moneta","Potenziamento","Laser","Esplosione","Colpo","Sparo","Rimbalzo","Raccogli","Sconfitta","Vittoria","Bip","Allarme","Teletrasporto","Spruzzo","Avventura","Calma","Chiptune","Corsa","Mistero","Allegra","Clic","Seleziona","Indietro","Errore","Successo","Notifica","Vento","Pioggia","Oceano","Uccelli","Tuono","Fuoco","Grancassa","Rullante","Charleston","Battito di mani","Tom","Piatto","Pianoforte","Campana","Corda pizzicata","Basso","Organo","Flauto"],"nl":["Game-editor","Speelveld","Acteurs","Animaties","Levels","Tekenen","Toepassen","Annuleren","Wereldbreedte","Wereldhoogte","Achtergrondkleur","Achtergrondafbeelding","Geen","Afbeelding uploaden","Nieuwe acteur","Kies een afbeelding","Verwijderen","Naam","Afbeelding","X","Y","Breedte","Hoogte","Laag (Z)","Zichtbaar","Spiegelen","Kies een acteur op het speelveld of in de lijst.","Uiterlijken","Uiterlijk toevoegen","Tijd per uiterlijk (ms)","Afspelen als de app start","Voorbeeld","Nieuw level","Tegels","Nieuwe tegel:","Vast","Penseel","Gum","Vullen","Kolommen","Rijen","Tegelgrootte","Wereld aan level aanpassen","Maak een level om tegels te tekenen.","Kleur","Afbeelding","Afbeelding opslaan","Wissen","Bestandsnaam","Opgeslagen in de projectmedia","Zoom","Sleep acteurs om ze te verplaatsen. Klik bij Levels om tegels te tekenen. Het rode kader is wat het scherm eerst toont.","Automatisch","Deze naam wordt al gebruikt.","Zichtbaar als de app start","Dit item verwijderen?","Uploaden...","Grootte","Raster","Afbeelding openen","Teken","Omhoog","Omlaag","Potlood","Decorlagen (parallax)","Nieuwe laag","Beweegt mee met de camera","0 blijft stil, 0,2 lijkt ver weg, 1 beweegt mee met de wereld.","Beweegt vanzelf (px/s)","Boven","Horizontaal herhalen","Dekking","Geluiden","Effecten","Muziek","Interface","Natuur","Drums","Instrumenten","Toonhoogte","Lengte","Volume","Nieuwe variant","Afspelen","Stoppen","Aan het spel toevoegen","Elk geluid is met wiskunde gemaakt. Pas het aan, luister en voeg het toe: effecten worden een Sound en muziek een Player die herhaalt.","Geluiden in dit scherm","Herhalen","Sprong","Munt","Power-up","Laser","Explosie","Klap","Schot","Stuit","Oppakken","Verloren","Gewonnen","Piep","Alarm","Teleport","Plons","Avontuur","Rustig","Chiptune","Race","Mysterie","Vrolijk","Klik","Selecteren","Terug","Fout","Gelukt","Melding","Wind","Regen","Oceaan","Vogels","Donder","Vuur","Basdrum","Snaredrum","Hi-hat","Handklap","Tom","Bekken","Piano","Bel","Getokkelde snaar","Bas","Orgel","Fluit"],"sv":["Spelredigerare","Scen","Figurer","Animationer","Nivåer","Måla","Verkställ","Avbryt","Världens bredd","Världens höjd","Bakgrundsfärg","Bakgrundsbild","Ingen","Ladda upp bild","Ny figur","Välj en bild","Ta bort","Namn","Bild","X","Y","Bredd","Höjd","Lager (Z)","Synlig","Spegla","Välj en figur på scenen eller i listan.","Klädslar","Lägg till klädsel","Tid per klädsel (ms)","Spela när appen startar","Förhandsvisning","Ny nivå","Rutor","Ny ruta:","Fast","Pensel","Suddgummi","Fyll","Kolumner","Rader","Rutstorlek","Anpassa världen till nivån","Skapa en nivå för att måla dess rutor.","Färg","Bild","Spara bild","Rensa","Filnamn","Sparad i projektets media","Zoom","Dra figurerna för att flytta dem. Under Nivåer klickar du för att måla rutor. Den röda ramen är det skärmen visar först.","Automatisk","Namnet används redan.","Synlig när appen startar","Ta bort det här?","Laddar upp...","Storlek","Rutnät","Öppna en bild","Tecken","Upp","Ned","Penna","Kulisslager (parallax)","Nytt lager","Rör sig med kameran","0 står still, 0,2 ser långt bort ut, 1 rör sig med världen.","Rör sig av sig självt (px/s)","Överkant","Upprepa i sidled","Opacitet","Ljud","Effekter","Musik","Gränssnitt","Natur","Trummor","Instrument","Tonhöjd","Längd","Volym","Ny variant","Spela","Stoppa","Lägg till i spelet","Varje ljud skapas med matematik. Ändra det, lyssna och lägg till det: effekter blir ett Sound och musik en Player som upprepas.","Ljud på den här skärmen","Upprepa","Hopp","Mynt","Power-up","Laser","Explosion","Träff","Skott","Studs","Plocka upp","Förlust","Vinst","Pip","Larm","Teleport","Plask","Äventyr","Lugn","Chiptune","Race","Mysterium","Glad","Klick","Välj","Tillbaka","Fel","Klart","Avisering","Vind","Regn","Hav","Fåglar","Åska","Eld","Bastrumma","Virvel","Hi-hat","Handklapp","Tom","Cymbal","Piano","Klocka","Knäppt sträng","Bas","Orgel","Flöjt"],"pl":["Edytor gier","Scena","Aktorzy","Animacje","Poziomy","Rysuj","Zastosuj","Anuluj","Szerokość świata","Wysokość świata","Kolor tła","Obraz tła","Brak","Prześlij obraz","Nowy aktor","Wybierz obraz","Usuń","Nazwa","Obraz","X","Y","Szerokość","Wysokość","Warstwa (Z)","Widoczny","Odbij","Wybierz aktora na scenie lub na liście.","Kostiumy","Dodaj kostium","Czas na kostium (ms)","Odtwarzaj po uruchomieniu aplikacji","Podgląd","Nowy poziom","Kafelki","Nowy kafelek:","Stały","Pędzel","Gumka","Wypełnij","Kolumny","Wiersze","Rozmiar kafelka","Dopasuj świat do poziomu","Utwórz poziom, aby malować jego kafelki.","Kolor","Obraz","Zapisz obraz","Wyczyść","Nazwa pliku","Zapisano w multimediach projektu","Powiększenie","Przeciągaj aktorów, aby ich przesuwać. W Poziomach klikaj, aby malować kafelki. Czerwona ramka to, co ekran pokazuje najpierw.","Automatycznie","Ta nazwa jest już używana.","Widoczny po uruchomieniu","Usunąć ten element?","Przesyłanie...","Rozmiar","Siatka","Otwórz obraz","Znak","W górę","W dół","Ołówek","Warstwy scenerii (paralaksa)","Nowa warstwa","Ruch z kamerą","0 stoi w miejscu, 0,2 wydaje się daleko, 1 porusza się ze światem.","Ruch samoczynny (px/s)","Góra","Powtarzaj w poziomie","Krycie","Dźwięki","Efekty","Muzyka","Interfejs","Natura","Perkusja","Instrumenty","Wysokość","Długość","Głośność","Nowy wariant","Odtwórz","Zatrzymaj","Dodaj do gry","Każdy dźwięk jest tworzony matematycznie. Dostosuj go, posłuchaj i dodaj: efekty stają się komponentem Sound, a muzyka powtarzanym Player.","Dźwięki na tym ekranie","Powtarzaj","Skok","Moneta","Wzmocnienie","Laser","Wybuch","Uderzenie","Strzał","Odbicie","Podniesienie","Przegrana","Wygrana","Pik","Alarm","Teleport","Plusk","Przygoda","Spokój","Chiptune","Wyścig","Tajemnica","Wesoła","Kliknięcie","Wybór","Wstecz","Błąd","Sukces","Powiadomienie","Wiatr","Deszcz","Ocean","Ptaki","Grzmot","Ogień","Stopa","Werbel","Hi-hat","Klaśnięcie","Tom","Talerz","Pianino","Dzwon","Szarpana struna","Bas","Organy","Flet"],"hu":["Játékszerkesztő","Színpad","Szereplők","Animációk","Pályák","Rajzolás","Alkalmaz","Mégse","Világ szélessége","Világ magassága","Háttérszín","Háttérkép","Nincs","Kép feltöltése","Új szereplő","Válassz képet","Törlés","Név","Kép","X","Y","Szélesség","Magasság","Réteg (Z)","Látható","Tükrözés","Válassz szereplőt a színpadon vagy a listában.","Jelmezek","Jelmez hozzáadása","Idő jelmezenként (ms)","Lejátszás az alkalmazás indulásakor","Előnézet","Új pálya","Csempék","Új csempe:","Szilárd","Ecset","Radír","Kitöltés","Oszlopok","Sorok","Csempeméret","Világ igazítása a pályához","Hozz létre egy pályát a csempék festéséhez.","Szín","Kép","Kép mentése","Összes törlése","Fájlnév","Elmentve a projekt médiafájljai közé","Nagyítás","Húzd a szereplőket a mozgatáshoz. A Pályák fülön kattints a csempék festéséhez. A piros keret az, amit a képernyő először mutat.","Automatikus","Ez a név már foglalt.","Induláskor látható","Törlöd ezt az elemet?","Feltöltés...","Méret","Rács","Kép megnyitása","Karakter","Fel","Le","Ceruza","Háttérrétegek (parallaxis)","Új réteg","Mozog a kamerával","0 áll, 0,2 távolinak tűnik, 1 együtt mozog a világgal.","Magától mozog (px/s)","Teteje","Ismétlés vízszintesen","Átlátszatlanság","Hangok","Effektek","Zene","Felület","Természet","Dobok","Hangszerek","Hangmagasság","Hossz","Hangerő","Új változat","Lejátszás","Leállítás","Hozzáadás a játékhoz","Minden hang matematikából készül. Állítsd be, hallgasd meg, majd add hozzá: az effektből Sound, a zenéből ismétlődő Player lesz.","Hangok ezen a képernyőn","Ismétlés","Ugrás","Érme","Erősítés","Lézer","Robbanás","Ütés","Lövés","Pattanás","Felvétel","Vereség","Győzelem","Csipogás","Riasztás","Teleport","Csobbanás","Kaland","Nyugodt","Chiptune","Verseny","Rejtély","Vidám","Kattintás","Kiválasztás","Vissza","Hiba","Siker","Értesítés","Szél","Eső","Óceán","Madarak","Mennydörgés","Tűz","Lábdob","Pergődob","Lábcin","Taps","Tamtam","Cintányér","Zongora","Harang","Pengetett húr","Basszus","Orgona","Fuvola"],"lt":["Žaidimų rengyklė","Scena","Veikėjai","Animacijos","Lygiai","Piešti","Taikyti","Atšaukti","Pasaulio plotis","Pasaulio aukštis","Fono spalva","Fono paveikslas","Nėra","Įkelti paveikslą","Naujas veikėjas","Pasirinkti paveikslą","Ištrinti","Pavadinimas","Paveikslas","X","Y","Plotis","Aukštis","Sluoksnis (Z)","Matomas","Atspindėti","Pasirinkite veikėją scenoje arba sąraše.","Kostiumai","Pridėti kostiumą","Laikas kostiumui (ms)","Groti paleidus programėlę","Peržiūra","Naujas lygis","Plytelės","Nauja plytelė:","Kieta","Teptukas","Trintukas","Užpildyti","Stulpeliai","Eilutės","Plytelės dydis","Pritaikyti pasaulį lygiui","Sukurkite lygį, kad galėtumėte piešti plyteles.","Spalva","Paveikslas","Išsaugoti paveikslą","Išvalyti","Failo pavadinimas","Išsaugota projekto medijoje","Mastelis","Tempkite veikėjus, kad juos perkeltumėte. Skiltyje Lygiai spustelėkite, kad pieštumėte plyteles. Raudonas rėmelis yra tai, ką ekranas rodo pirmiausia.","Automatinis","Šis pavadinimas jau naudojamas.","Matomas paleidus programėlę","Ištrinti šį elementą?","Įkeliama...","Dydis","Tinklelis","Atidaryti paveikslą","Simbolis","Aukštyn","Žemyn","Pieštukas","Dekoracijų sluoksniai (paralaksas)","Naujas sluoksnis","Juda su kamera","0 stovi vietoje, 0,2 atrodo toli, 1 juda kartu su pasauliu.","Juda pats (px/s)","Viršus","Kartoti horizontaliai","Nepermatomumas","Garsai","Efektai","Muzika","Sąsaja","Gamta","Būgnai","Instrumentai","Aukštis","Trukmė","Garsumas","Naujas variantas","Groti","Stabdyti","Pridėti į žaidimą","Kiekvienas garsas sukurtas matematika. Pakoreguokite, paklausykite ir pridėkite: efektai tampa Sound, o muzika tampa kartojamu Player.","Šio ekrano garsai","Kartoti","Šuolis","Moneta","Sustiprinimas","Lazeris","Sprogimas","Smūgis","Šūvis","Atšokimas","Paimti","Pralaimėjimas","Pergalė","Pyptelėjimas","Signalas","Teleportas","Teškėjimas","Nuotykis","Ramu","Chiptune","Lenktynės","Paslaptis","Linksma","Spustelėjimas","Pasirinkti","Atgal","Klaida","Sėkmė","Pranešimas","Vėjas","Lietus","Vandenynas","Paukščiai","Griaustinis","Ugnis","Bosinis būgnas","Mažasis būgnas","Lėkštelės","Plojimas","Tomas","Lėkštė","Fortepijonas","Varpas","Gnaiboma styga","Bosas","Vargonai","Fleita"],"tr":["Oyun düzenleyici","Sahne","Karakterler","Animasyonlar","Bölümler","Çiz","Uygula","İptal","Dünya genişliği","Dünya yüksekliği","Arka plan rengi","Arka plan resmi","Yok","Resim yükle","Yeni karakter","Bir resim seç","Sil","Ad","Resim","X","Y","Genişlik","Yükseklik","Katman (Z)","Görünür","Yansıt","Sahnede veya listede bir karakter seçin.","Kostümler","Kostüm ekle","Kostüm başına süre (ms)","Uygulama açılınca oynat","Önizleme","Yeni bölüm","Karolar","Yeni karo:","Katı","Fırça","Silgi","Doldur","Sütunlar","Satırlar","Karo boyutu","Dünyayı bölüme uydur","Karolarını boyamak için bir bölüm oluşturun.","Renk","Resim","Resmi kaydet","Temizle","Dosya adı","Proje medyasına kaydedildi","Yakınlaştırma","Karakterleri taşımak için sürükleyin. Bölümler'de karo boyamak için tıklayın. Kırmızı çerçeve, ekranın ilk gösterdiği alandır.","Otomatik","Bu ad zaten kullanılıyor.","Uygulama açılınca görünür","Bu öğe silinsin mi?","Yükleniyor...","Boyut","Izgara","Bir resim aç","Karakter","Yukarı","Aşağı","Kalem","Dekor katmanları (paralaks)","Yeni katman","Kamerayla hareket","0 yerinde kalır, 0,2 uzak görünür, 1 dünyayla birlikte hareket eder.","Kendi kendine hareket (px/sn)","Üst","Yatayda tekrarla","Opaklık","Sesler","Efektler","Müzik","Arayüz","Doğa","Davul","Enstrümanlar","Perde","Süre","Ses düzeyi","Yeni varyasyon","Çal","Durdur","Oyuna ekle","Her ses matematikle yapılır. Ayarlayın, dinleyin ve ekleyin: efektler Sound, müzik ise tekrarlanan bir Player olur.","Bu ekrandaki sesler","Tekrarla","Zıplama","Altın","Güçlendirme","Lazer","Patlama","Darbe","Atış","Sekme","Toplama","Kaybetme","Kazanma","Bip","Alarm","Işınlanma","Sıçrama","Macera","Sakin","Chiptune","Yarış","Gizem","Neşeli","Tıklama","Seçme","Geri","Hata","Başarı","Bildirim","Rüzgâr","Yağmur","Okyanus","Kuşlar","Gök gürültüsü","Ateş","Bas davul","Trampet","Hi-hat","Alkış","Tom","Zil","Piyano","Çan","Çekilen tel","Bas","Org","Flüt"],"ru":["Редактор игр","Сцена","Персонажи","Анимации","Уровни","Рисование","Применить","Отмена","Ширина мира","Высота мира","Цвет фона","Фоновое изображение","Нет","Загрузить изображение","Новый персонаж","Выбрать изображение","Удалить","Имя","Изображение","X","Y","Ширина","Высота","Слой (Z)","Видимый","Отразить","Выберите персонажа на сцене или в списке.","Костюмы","Добавить костюм","Время на костюм (мс)","Играть при запуске приложения","Предпросмотр","Новый уровень","Плитки","Новая плитка:","Твёрдая","Кисть","Ластик","Заливка","Столбцы","Строки","Размер плитки","Подогнать мир под уровень","Создайте уровень, чтобы рисовать плитки.","Цвет","Изображение","Сохранить изображение","Очистить","Имя файла","Сохранено в медиафайлах проекта","Масштаб","Перетаскивайте персонажей, чтобы двигать их. В разделе «Уровни» щёлкайте, чтобы рисовать плитки. Красная рамка показывает, что экран видит сначала.","Авто","Это имя уже занято.","Виден при запуске","Удалить этот элемент?","Загрузка...","Размер","Сетка","Открыть изображение","Символ","Вверх","Вниз","Карандаш","Слои декораций (параллакс)","Новый слой","Движение с камерой","0 стоит на месте, 0,2 кажется далёким, 1 движется вместе с миром.","Движется сам (px/с)","Сверху","Повторять по горизонтали","Непрозрачность","Звуки","Эффекты","Музыка","Интерфейс","Природа","Ударные","Инструменты","Высота","Длительность","Громкость","Новый вариант","Играть","Стоп","Добавить в игру","Каждый звук создан математикой. Настройте его, послушайте и добавьте: эффекты становятся компонентом Sound, а музыка становится повторяющимся Player.","Звуки этого экрана","Повторять","Прыжок","Монета","Усиление","Лазер","Взрыв","Удар","Выстрел","Отскок","Подбор","Поражение","Победа","Писк","Тревога","Телепорт","Всплеск","Приключение","Спокойная","Чиптюн","Гонка","Тайна","Весёлая","Щелчок","Выбор","Назад","Ошибка","Успех","Уведомление","Ветер","Дождь","Океан","Птицы","Гром","Огонь","Бочка","Малый барабан","Хай-хэт","Хлопок","Том","Тарелка","Фортепиано","Колокол","Щипковая струна","Бас","Орган","Флейта"],"uk":["Редактор ігор","Сцена","Персонажі","Анімації","Рівні","Малювання","Застосувати","Скасувати","Ширина світу","Висота світу","Колір тла","Фонове зображення","Немає","Завантажити зображення","Новий персонаж","Вибрати зображення","Видалити","Ім'я","Зображення","X","Y","Ширина","Висота","Шар (Z)","Видимий","Віддзеркалити","Виберіть персонажа на сцені або в списку.","Костюми","Додати костюм","Час на костюм (мс)","Грати під час запуску застосунку","Попередній перегляд","Новий рівень","Плитки","Нова плитка:","Тверда","Пензель","Гумка","Заливка","Стовпці","Рядки","Розмір плитки","Підігнати світ під рівень","Створіть рівень, щоб малювати плитки.","Колір","Зображення","Зберегти зображення","Очистити","Назва файлу","Збережено в медіафайлах проєкту","Масштаб","Перетягуйте персонажів, щоб рухати їх. У розділі «Рівні» клацайте, щоб малювати плитки. Червона рамка показує, що екран бачить спочатку.","Авто","Це ім'я вже використовується.","Видимий під час запуску","Видалити цей елемент?","Завантаження...","Розмір","Сітка","Відкрити зображення","Символ","Вгору","Вниз","Олівець","Шари декорацій (паралакс)","Новий шар","Рух із камерою","0 стоїть на місці, 0,2 здається далеким, 1 рухається разом зі світом.","Рухається сам (px/с)","Зверху","Повторювати по горизонталі","Непрозорість","Звуки","Ефекти","Музика","Інтерфейс","Природа","Ударні","Інструменти","Висота","Тривалість","Гучність","Новий варіант","Відтворити","Стоп","Додати в гру","Кожен звук створено математикою. Налаштуйте його, послухайте й додайте: ефекти стають компонентом Sound, а музика стає повторюваним Player.","Звуки цього екрана","Повторювати","Стрибок","Монета","Посилення","Лазер","Вибух","Удар","Постріл","Відскок","Підбір","Поразка","Перемога","Писк","Тривога","Телепорт","Сплеск","Пригода","Спокійна","Чиптюн","Перегони","Таємниця","Весела","Клацання","Вибір","Назад","Помилка","Успіх","Сповіщення","Вітер","Дощ","Океан","Птахи","Грім","Вогонь","Бочка","Малий барабан","Хай-хет","Оплеск","Том","Тарілка","Фортепіано","Дзвін","Щипкова струна","Бас","Орган","Флейта"],"hy":["Խաղերի խմբագիր","Բեմ","Կերպարներ","Անիմացիաներ","Մակարդակներ","Նկարել","Կիրառել","Չեղարկել","Աշխարհի լայնություն","Աշխարհի բարձրություն","Ֆոնի գույն","Ֆոնի պատկեր","Ոչ մեկը","Վերբեռնել պատկեր","Նոր կերպար","Ընտրել պատկեր","Ջնջել","Անուն","Պատկեր","X","Y","Լայնություն","Բարձրություն","Շերտ (Z)","Տեսանելի","Հայելային","Ընտրեք կերպար բեմում կամ ցանկում։","Զգեստներ","Ավելացնել զգեստ","Ժամանակ յուրաքանչյուր զգեստի համար (մվ)","Նվագել հավելվածը բացելիս","Նախադիտում","Նոր մակարդակ","Սալիկներ","Նոր սալիկ՝","Պինդ","Վրձին","Ռետին","Լցնել","Սյունակներ","Տողեր","Սալիկի չափ","Աշխարհը հարմարեցնել մակարդակին","Ստեղծեք մակարդակ՝ սալիկները նկարելու համար։","Գույն","Պատկեր","Պահել պատկերը","Մաքրել","Ֆայլի անուն","Պահվեց նախագծի մեդիայում","Մեծացում","Քաշեք կերպարները՝ դրանք տեղափոխելու համար։ Մակարդակներում սեղմեք՝ սալիկներ նկարելու համար։ Կարմիր շրջանակը այն է, ինչ էկրանը ցույց է տալիս սկզբում։","Ավտոմատ","Այս անունն արդեն օգտագործվում է։","Տեսանելի է բացելիս","Ջնջե՞լ այս տարրը","Վերբեռնվում է...","Չափ","Ցանց","Բացել պատկեր","Նիշ","Վեր","Վար","Մատիտ","Դեկորի շերտեր (պարալաքս)","Նոր շերտ","Շարժվում է տեսախցիկի հետ","0-ն մնում է տեղում, 0,2-ը թվում է հեռու, 1-ը շարժվում է աշխարհի հետ։","Շարժվում է ինքնուրույն (px/վ)","Վերև","Կրկնել հորիզոնական","Անթափանցություն","Ձայներ","Էֆեկտներ","Երաժշտություն","Միջերես","Բնություն","Հարվածայիններ","Գործիքներ","Բարձրություն","Տևողություն","Ձայնի ուժգնություն","Նոր տարբերակ","Նվագել","Կանգնեցնել","Ավելացնել խաղին","Յուրաքանչյուր ձայն ստեղծվում է մաթեմատիկայով։ Կարգավորեք, լսեք և ավելացրեք․ էֆեկտները դառնում են Sound, իսկ երաժշտությունը՝ կրկնվող Player։","Այս էկրանի ձայները","Կրկնել","Ցատկ","Մետաղադրամ","Ուժեղացում","Լազեր","Պայթյուն","Հարված","Կրակոց","Ցատկում","Վերցնել","Պարտություն","Հաղթանակ","Ազդանշան","Տագնապ","Տելեպորտ","Շաղ","Արկած","Հանգիստ","Չիփթյուն","Մրցարշավ","Առեղծված","Ուրախ","Սեղմում","Ընտրել","Հետ","Սխալ","Հաջողություն","Ծանուցում","Քամի","Անձրև","Օվկիանոս","Թռչուններ","Որոտ","Կրակ","Մեծ թմբուկ","Փոքր թմբուկ","Հայ-հեթ","Ծափ","Թոմ","Ծնծղա","Դաշնամուր","Զանգ","Կսմիթվող լար","Բաս","Երգեհոն","Ֆլեյտա"],"ja":["ゲームエディター","ステージ","キャラクター","アニメーション","レベル","お絵かき","適用","キャンセル","ワールドの幅","ワールドの高さ","背景色","背景画像","なし","画像をアップロード","新しいキャラクター","画像を選ぶ","削除","名前","画像","X","Y","幅","高さ","レイヤー (Z)","表示","左右反転","ステージかリストでキャラクターを選んでください。","コスチューム","コスチュームを追加","コスチュームごとの時間 (ms)","アプリ起動時に再生","プレビュー","新しいレベル","タイル","新しいタイル:","固い","ブラシ","消しゴム","塗りつぶし","列","行","タイルの大きさ","ワールドをレベルに合わせる","タイルを描くにはレベルを作ってください。","色","画像","画像を保存","すべて消す","ファイル名","プロジェクトのメディアに保存しました","ズーム","キャラクターはドラッグで動かせます。レベルではクリックでタイルを描けます。赤い枠は画面に最初に映る範囲です。","自動","この名前はすでに使われています。","起動時に表示","この項目を削除しますか?","アップロード中...","サイズ","グリッド","画像を開く","文字","上へ","下へ","ペン","背景レイヤー (パララックス)","新しいレイヤー","カメラと一緒に動く量","0 は止まったまま、0.2 は遠くに見え、1 はワールドと一緒に動きます。","自動で動く速さ (px/秒)","上端","横に繰り返す","不透明度","サウンド","効果音","音楽","操作音","自然","ドラム","楽器","音の高さ","長さ","音量","別のバリエーション","再生","停止","ゲームに追加","すべての音は数式で作られます。調整して聴いてから追加してください。効果音は Sound に、音楽は繰り返す Player になります。","この画面のサウンド","繰り返す","ジャンプ","コイン","パワーアップ","レーザー","爆発","ヒット","ショット","バウンド","アイテム取得","負け","勝ち","ピッ","アラーム","テレポート","水しぶき","冒険","おだやか","チップチューン","レース","ミステリー","楽しい","クリック","選択","戻る","エラー","成功","通知","風","雨","海","鳥","雷","炎","バスドラム","スネア","ハイハット","手拍子","タム","シンバル","ピアノ","ベル","はじく弦","ベース","オルガン","フルート"],"ko":["게임 편집기","무대","캐릭터","애니메이션","레벨","그리기","적용","취소","월드 너비","월드 높이","배경색","배경 이미지","없음","이미지 업로드","새 캐릭터","이미지 선택","삭제","이름","이미지","X","Y","너비","높이","레이어 (Z)","보이기","좌우 반전","무대나 목록에서 캐릭터를 선택하세요.","모양","모양 추가","모양당 시간 (ms)","앱이 시작될 때 재생","미리 보기","새 레벨","타일","새 타일:","단단함","붓","지우개","채우기","열","행","타일 크기","월드를 레벨에 맞추기","타일을 그리려면 레벨을 만드세요.","색","이미지","이미지 저장","모두 지우기","파일 이름","프로젝트 미디어에 저장했습니다","확대/축소","캐릭터를 끌어서 옮기세요. 레벨에서는 클릭해서 타일을 그립니다. 빨간 테두리는 화면에 처음 보이는 부분입니다.","자동","이미 사용 중인 이름입니다.","시작할 때 보이기","이 항목을 삭제할까요?","업로드 중...","크기","격자","이미지 열기","문자","위로","아래로","펜","배경 레이어 (패럴랙스)","새 레이어","카메라와 함께 움직이는 정도","0은 멈춰 있고, 0.2는 멀리 보이고, 1은 월드와 함께 움직입니다.","스스로 움직이는 속도 (px/초)","위쪽","가로로 반복","불투명도","소리","효과음","음악","인터페이스","자연","드럼","악기","음높이","길이","볼륨","새 변형","재생","정지","게임에 추가","모든 소리는 수학으로 만들어집니다. 조절하고 들어 본 뒤 추가하세요. 효과음은 Sound가 되고 음악은 반복되는 Player가 됩니다.","이 화면의 소리","반복","점프","동전","파워업","레이저","폭발","타격","발사","튕김","줍기","패배","승리","삐","경보","순간이동","물보라","모험","잔잔한","칩튠","레이스","미스터리","신나는","클릭","선택","뒤로","오류","성공","알림","바람","비","바다","새","천둥","불","베이스 드럼","스네어","하이햇","박수","탐","심벌","피아노","종","뜯는 현","베이스","오르간","플루트"],"zh_CN":["游戏编辑器","舞台","角色","动画","关卡","绘画","应用","取消","世界宽度","世界高度","背景颜色","背景图片","无","上传图片","新角色","选择图片","删除","名称","图片","X","Y","宽度","高度","图层 (Z)","可见","水平翻转","在舞台或列表中选择一个角色。","造型","添加造型","每个造型的时间 (毫秒)","应用启动时播放","预览","新关卡","图块","新图块：","实心","画笔","橡皮擦","填充","列","行","图块大小","让世界适应关卡","先创建一个关卡再绘制图块。","颜色","图片","保存图片","清空","文件名","已保存到项目素材","缩放","拖动角色来移动它们。在“关卡”中点击即可绘制图块。红框是屏幕一开始显示的范围。","自动","此名称已被使用。","启动时显示","删除此项？","正在上传...","大小","网格","打开图片","字符","上移","下移","铅笔","背景图层（视差）","新图层","随相机移动","0 不动，0.2 看起来很远，1 随世界一起移动。","自动移动（像素/秒）","顶部","横向重复","不透明度","声音","音效","音乐","界面","自然","鼓","乐器","音高","时长","音量","新的变化","播放","停止","添加到游戏","每个声音都由数学生成。调整、试听后再添加：音效会成为 Sound，音乐会成为循环播放的 Player。","此屏幕的声音","重复","跳跃","金币","强化","激光","爆炸","击中","射击","弹跳","拾取","失败","胜利","哔声","警报","传送","水花","冒险","平静","芯片音乐","赛车","神秘","欢快","点击","选择","返回","错误","成功","通知","风","雨","海洋","鸟鸣","雷声","火焰","底鼓","军鼓","踩镲","拍手","通鼓","镲片","钢琴","铃","拨弦","贝斯","风琴","长笛"],"zh_TW":["遊戲編輯器","舞台","角色","動畫","關卡","繪圖","套用","取消","世界寬度","世界高度","背景顏色","背景圖片","無","上傳圖片","新角色","選擇圖片","刪除","名稱","圖片","X","Y","寬度","高度","圖層 (Z)","可見","水平翻轉","在舞台或清單中選擇一個角色。","造型","新增造型","每個造型的時間 (毫秒)","應用程式啟動時播放","預覽","新關卡","圖塊","新圖塊：","實心","畫筆","橡皮擦","填滿","欄","列","圖塊大小","讓世界符合關卡","先建立一個關卡再繪製圖塊。","顏色","圖片","儲存圖片","清除","檔案名稱","已儲存到專案媒體","縮放","拖曳角色來移動它們。在「關卡」中點擊即可繪製圖塊。紅框是螢幕一開始顯示的範圍。","自動","此名稱已被使用。","啟動時顯示","要刪除此項目嗎？","上傳中...","大小","格線","開啟圖片","字元","上移","下移","鉛筆","背景圖層（視差）","新圖層","隨相機移動","0 不動，0.2 看起來很遠，1 隨世界一起移動。","自動移動（像素/秒）","頂端","水平重複","不透明度","聲音","音效","音樂","介面","自然","鼓","樂器","音高","長度","音量","新的變化","播放","停止","加入遊戲","每個聲音都由數學產生。調整、試聽後再加入：音效會成為 Sound，音樂會成為重複播放的 Player。","此畫面的聲音","重複","跳躍","金幣","強化","雷射","爆炸","擊中","射擊","彈跳","拾取","失敗","勝利","嗶聲","警報","傳送","水花","冒險","平靜","晶片音樂","賽車","神秘","歡樂","點擊","選擇","返回","錯誤","成功","通知","風","雨","海洋","鳥鳴","雷聲","火焰","大鼓","小鼓","腳踏鈸","拍手","中鼓","鈸","鋼琴","鈴","撥弦","貝斯","風琴","長笛"]};
  var KEYS = ['title', 'stage', 'actors', 'anims', 'levels', 'paint', 'apply', 'cancel',
    'worldW', 'worldH', 'bgColor', 'bgImage', 'none', 'upload', 'addActor', 'fromImage', 'del',
    'name', 'picture', 'x', 'y', 'w', 'h', 'z', 'visible', 'flip', 'pickActor', 'costumes',
    'addCostume', 'interval', 'playing', 'preview', 'addLevel', 'tiles', 'addTile', 'solid',
    'brush', 'eraser', 'fill', 'cols', 'rows', 'tileSize', 'fitWorld', 'noLevel', 'color',
    'image', 'save', 'clear', 'fileName', 'saved', 'zoom', 'hint', 'auto', 'nameTaken',
    'levelShown', 'confirmDel', 'uploading', 'size', 'grid', 'openImage', 'key', 'moveUp',
    'moveDown', 'pen'].concat(['parallax', 'addLayer', 'scroll', 'scrollHint', 'drift', 'top', 'repeat', 'opacity', 'sounds', 'cat_effects', 'cat_music', 'cat_ui', 'cat_nature', 'cat_drums', 'cat_instruments', 'pitch', 'length', 'volume', 'vary', 'play', 'stop', 'addSound', 'soundHint', 'inGame', 'loop', 'sn_jump', 'sn_coin', 'sn_powerUp', 'sn_laser', 'sn_explosion', 'sn_hit', 'sn_shoot', 'sn_bounce', 'sn_pickup', 'sn_lose', 'sn_win', 'sn_blip', 'sn_alarm', 'sn_teleport', 'sn_splash', 'sn_musicAdventure', 'sn_musicCalm', 'sn_musicChip', 'sn_musicRace', 'sn_musicMystery', 'sn_musicHappy', 'sn_click', 'sn_select', 'sn_back', 'sn_error', 'sn_success', 'sn_notify', 'sn_wind', 'sn_rain', 'sn_ocean', 'sn_birds', 'sn_thunder', 'sn_fire', 'sn_kick', 'sn_snare', 'sn_hihat', 'sn_clap', 'sn_tom', 'sn_cymbal', 'sn_piano', 'sn_bell', 'sn_pluck', 'sn_bass', 'sn_organ', 'sn_flute']);

  function lang() {
    var l = '';
    var m = /[?&]locale=([a-zA-Z_]+)/.exec(location.search);
    if (m) l = m[1];
    if (!l) { try { l = localStorage.getItem('capforge.help.lang') || ''; } catch (e) {} }
    if (!l) l = document.documentElement.lang || navigator.language || 'en';
    l = l.replace('-', '_');
    if (/^zh/i.test(l)) return /tw|hk|hant/i.test(l) ? 'zh_TW' : 'zh_CN';
    if (/^pt_?br$/i.test(l)) return 'pt_BR';
    var base = l.slice(0, 2).toLowerCase();
    return I18N[base] ? base : 'en';
  }

  function t(key) {
    var i = KEYS.indexOf(key);
    var row = I18N[lang()] || I18N.en;
    return (row && row[i]) || (I18N.en && I18N.en[i]) || key;
  }

  // ---------- helpers ----------

  function el(tag, attrs, kids) {
    var e = document.createElement(tag);
    if (attrs) {
      for (var k in attrs) {
        if (!attrs.hasOwnProperty(k)) continue;
        var v = attrs[k];
        if (k === 'text') e.textContent = v;
        else if (k === 'cls') e.className = v;
        else if (k === 'style') e.style.cssText = v;
        else if (k.indexOf('on') === 0 && typeof v === 'function') e.addEventListener(k.slice(2), v);
        else if (v !== undefined && v !== null && v !== false) e.setAttribute(k, v === true ? '' : v);
      }
    }
    (kids || []).forEach(function(c) {
      if (c === null || c === undefined) return;
      e.appendChild(typeof c === 'string' ? document.createTextNode(c) : c);
    });
    return e;
  }

  function icon(name) {
    return el('span', {cls: 'cfge-ms', text: name, 'aria-hidden': 'true'});
  }

  function btn(iconName, label, onclick, cls) {
    return el('button', {type: 'button', cls: 'cfge-btn ' + (cls || ''), title: label,
      onclick: onclick}, [iconName ? icon(iconName) : null, label ? el('span', {text: label}) : null]);
  }

  function num(v, d) {
    var n = parseFloat(v);
    return isFinite(n) ? n : d;
  }

  function isTrue(v) {
    return String(v).toLowerCase() === 'true';
  }

  /** App Inventor color (&HAARRGGBB) to css. */
  function aiColor(v, fallback) {
    var m = /^&H([0-9A-Fa-f]{8})$/.exec(String(v || ''));
    if (!m) return fallback;
    var h = m[1];
    var a = parseInt(h.slice(0, 2), 16) / 255;
    return 'rgba(' + parseInt(h.slice(2, 4), 16) + ',' + parseInt(h.slice(4, 6), 16) + ',' +
      parseInt(h.slice(6, 8), 16) + ',' + a.toFixed(3) + ')';
  }

  function aiToHex(v) {
    var m = /^&H[0-9A-Fa-f]{2}([0-9A-Fa-f]{6})$/.exec(String(v || ''));
    return m ? '#' + m[1].toLowerCase() : '#ffffff';
  }

  function hexToAi(hex) {
    return '&HFF' + hex.replace('#', '').toUpperCase();
  }

  function isImageName(n) {
    return /\.(png|jpe?g|gif|webp|bmp|svg)$/i.test(n);
  }

  var imgCache = {};
  function loadImg(url, onload) {
    if (!url) return null;
    var c = imgCache[url];
    if (c) {
      if (!c.complete && onload) c.addEventListener('load', onload);
      return c;
    }
    c = new Image();
    if (onload) c.addEventListener('load', onload);
    c.src = url;
    imgCache[url] = c;
    return c;
  }

  // ---------- tile maps ----------

  function parseTiles(text) {
    var out = [];
    String(text || '').split(/[;\n]/).forEach(function(part) {
      var eq = part.indexOf('=');
      if (eq < 1) return;
      var k = part.slice(0, eq).trim();
      var v = part.slice(eq + 1).trim();
      if (k.length !== 1 || !v) return;
      out.push({k: k, v: v});
    });
    return out;
  }

  function parseMap(text) {
    var rows = String(text || '').replace(/\r/g, '').split(/[\n\/|]/);
    while (rows.length && !rows[rows.length - 1].trim()) rows.pop();
    var cols = 0;
    rows.forEach(function(r) { cols = Math.max(cols, r.length); });
    return rows.map(function(r) {
      var a = [];
      for (var x = 0; x < cols; x++) {
        var c = r.charAt(x);
        a.push(!c || c === ' ' ? '.' : c);
      }
      return a;
    });
  }

  function isColorValue(v) {
    return /^#([0-9a-f]{6}|[0-9a-f]{8})$/i.test(v);
  }

  /** Draws the tiles of one map on a 2d context. urlOf(name) gives the image of an asset. */
  function paintTiles(ctx, map, urlOf, scale, redraw) {
    var size = Math.max(1, num(map.TileSize, 32));
    var tiles = {};
    parseTiles(map.Tiles).forEach(function(e) { tiles[e.k] = e.v; });
    var grid = map.grid || parseMap(map.Map);
    for (var y = 0; y < grid.length; y++) {
      for (var x = 0; x < grid[y].length; x++) {
        var k = grid[y][x];
        if (k === '.' || !tiles[k]) continue;
        var v = tiles[k];
        var px = x * size * scale;
        var py = y * size * scale;
        var s = size * scale;
        if (isColorValue(v)) {
          ctx.fillStyle = v.length === 9 ? '#' + v.slice(3) : v;
          ctx.fillRect(px, py, Math.ceil(s), Math.ceil(s));
        } else {
          var img = loadImg(urlOf(v), redraw);
          if (img && img.complete && img.naturalWidth) {
            ctx.drawImage(img, px, py, Math.ceil(s), Math.ceil(s));
          }
        }
      }
    }
  }

  /**
   * Draws one ParallaxLayer the way the phone does: scaled to its Height, moved by the camera
   * times ScrollFactor, and repeated sideways. layer has the ParallaxLayer properties.
   */
  function paintParallax(ctx, layer, img, camX, camY, viewW, viewH, scale, drift) {
    if (!img || !img.complete || !img.naturalWidth) return;
    if (String(layer.Visible).toLowerCase() === 'false') return;
    var opacity = Math.max(0, Math.min(1, num(layer.Opacity, 1)));
    if (opacity <= 0) return;
    var hh = num(layer.Height, 0) > 0 ? num(layer.Height, 0) : viewH;
    var h = hh * scale;
    var w = img.naturalWidth * h / img.naturalHeight;
    var x = (-camX * num(layer.ScrollFactor, 0.5) + (drift || 0)) * scale;
    var y = (num(layer.Top, 0) - camY * num(layer.ScrollFactorY, 0)) * scale;
    var repX = String(layer.RepeatX).toLowerCase() !== 'false';
    var repY = String(layer.RepeatY).toLowerCase() === 'true';
    var x0 = repX ? (x % w > 0 ? x % w - w : x % w) : x;
    var y0 = repY ? (y % h > 0 ? y % h - h : y % h) : y;
    ctx.save();
    ctx.globalAlpha = opacity;
    ctx.imageSmoothingEnabled = true;
    for (var yy = y0; yy < viewH * scale; yy += h) {
      for (var xx = x0; xx < viewW * scale; xx += w) {
        ctx.drawImage(img, xx, yy, Math.ceil(w) + 1, Math.ceil(h));
        if (!repX) break;
      }
      if (!repY) break;
    }
    ctx.restore();
  }

  function sortParallax(list) {
    return list.slice().sort(function(a, b) {
      return num(a.ScrollFactor, 0.5) - num(b.ScrollFactor, 0.5);
    });
  }

  function drawTiles(layer, w, h, maps) {
    layer._cfArgs = [w, h, maps];
    var ratio = window.devicePixelRatio || 1;
    if (layer.width !== Math.round(w * ratio) || layer.height !== Math.round(h * ratio)) {
      layer.width = Math.round(w * ratio);
      layer.height = Math.round(h * ratio);
    }
    layer.style.width = w + 'px';
    layer.style.height = h + 'px';
    var ctx = layer.getContext('2d');
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    ctx.imageSmoothingEnabled = false;
    ctx.clearRect(0, 0, w, h);
    var pending = false;
    var redraw = function() {
      if (pending) return;
      pending = true;
      setTimeout(function() {
        var a = layer._cfArgs;
        if (a) drawTiles(layer, a[0], a[1], a[2]);
      }, 30);
    };
    var all = maps || [];
    sortParallax(all.filter(function(m) { return m.kind === 'parallax'; })).forEach(function(m) {
      var url = m.url || (m.urls && m.urls[m.Picture]) || '';
      if (url) paintParallax(ctx, m, loadImg(url, redraw), 0, 0, w, h, 1, 0);
    });
    all.forEach(function(m) {
      if (m.kind === 'parallax') return;
      if (String(m.Visible).toLowerCase() === 'false') return;
      paintTiles(ctx, m, function(n) { return (m.urls && m.urls[n]) || ''; }, 1, redraw);
    });
  }

  // ---------- styles ----------

  var styled = false;
  function addStyles() {
    if (styled) return;
    styled = true;
    var ms = 'font-family:\'Material Symbols Rounded\';font-weight:normal;font-style:normal;' +
      'line-height:1;letter-spacing:normal;text-transform:none;white-space:nowrap;' +
      'font-feature-settings:\'liga\';-webkit-font-smoothing:antialiased;';
    var css = [
      '.cfge{position:fixed;inset:0;z-index:100000;background:rgba(15,17,26,.55);display:flex;' +
        'align-items:stretch;justify-content:center;font:14px/1.4 system-ui,-apple-system,' +
        '"Segoe UI",Roboto,sans-serif;color:#1f2937}',
      '.cfge-win{background:#f8fafc;margin:16px;border-radius:16px;flex:1;display:flex;' +
        'flex-direction:column;overflow:hidden;box-shadow:0 20px 60px rgba(0,0,0,.35)}',
      '.cfge-ms{' + ms + 'font-size:20px;vertical-align:middle}',
      '.cfge-head{display:flex;align-items:center;gap:10px;padding:10px 16px;background:#111827;' +
        'color:#fff}',
      '.cfge-head h2{margin:0;font-size:17px;font-weight:600;flex:1;display:flex;gap:8px;' +
        'align-items:center}',
      '.cfge-body{flex:1;display:flex;min-height:0}',
      '.cfge-stagewrap{flex:1;display:flex;flex-direction:column;min-width:0;background:#e5e7eb}',
      '.cfge-tools{display:flex;gap:6px;align-items:center;padding:8px 10px;background:#fff;' +
        'border-bottom:1px solid #e5e7eb;flex-wrap:wrap}',
      '.cfge-scroll{flex:1;overflow:auto;position:relative;' +
        'background:repeating-conic-gradient(#d1d5db 0 25%,#e5e7eb 0 50%) 0 0/20px 20px}',
      '.cfge-stage{display:block;margin:16px;box-shadow:0 2px 10px rgba(0,0,0,.2);' +
        'touch-action:none;cursor:crosshair}',
      '.cfge-side{width:360px;max-width:45vw;background:#fff;border-left:1px solid #e5e7eb;' +
        'display:flex;flex-direction:column;min-height:0}',
      '.cfge-tabs{display:flex;border-bottom:1px solid #e5e7eb;overflow-x:auto}',
      '.cfge-tab{flex:1;border:0;background:none;padding:10px 6px;cursor:pointer;color:#6b7280;' +
        'display:flex;flex-direction:column;align-items:center;gap:2px;font-size:12px;' +
        'border-bottom:3px solid transparent;min-width:64px}',
      '.cfge-tab.on{color:#4f46e5;border-bottom-color:#4f46e5;font-weight:600}',
      '.cfge-panel{flex:1;overflow:auto;padding:14px}',
      '.cfge-row{display:flex;gap:8px;align-items:center;margin:0 0 10px}',
      '.cfge-row label{flex:0 0 42%;color:#4b5563;font-size:13px}',
      '.cfge-row input[type=number],.cfge-row input[type=text],.cfge-row select{flex:1;' +
        'min-width:0;padding:6px 8px;border:1px solid #d1d5db;border-radius:8px;font:inherit;' +
        'background:#fff}',
      '.cfge-row input[type=color]{width:44px;height:32px;border:1px solid #d1d5db;' +
        'border-radius:8px;padding:2px;background:#fff}',
      '.cfge-btn{display:inline-flex;align-items:center;gap:6px;border:1px solid #d1d5db;' +
        'background:#fff;color:#111827;border-radius:10px;padding:6px 10px;cursor:pointer;' +
        'font:inherit;font-size:13px}',
      '.cfge-btn:hover{background:#f3f4f6}',
      '.cfge-btn.pri{background:#4f46e5;border-color:#4f46e5;color:#fff}',
      '.cfge-btn.pri:hover{background:#4338ca}',
      '.cfge-btn.dark{background:transparent;color:#fff;border-color:rgba(255,255,255,.35)}',
      '.cfge-btn.dark:hover{background:rgba(255,255,255,.12)}',
      '.cfge-btn.on{background:#eef2ff;border-color:#4f46e5;color:#4338ca}',
      '.cfge-btn.danger{color:#b91c1c}',
      '.cfge-btn.icon{padding:6px}',
      '.cfge-list{display:flex;flex-direction:column;gap:6px;margin:0 0 12px}',
      '.cfge-item{display:flex;align-items:center;gap:8px;padding:6px;border:1px solid #e5e7eb;' +
        'border-radius:10px;cursor:pointer;background:#fff}',
      '.cfge-item.on{border-color:#4f46e5;background:#eef2ff}',
      '.cfge-sub{display:flex;align-items:center;gap:6px;font-size:14px;margin:16px 0 6px;color:#111827}',
      '.cfge-chips{display:flex;flex-wrap:wrap;gap:6px;margin:0 0 12px}',
      '.cfge-chips .cfge-btn{padding:5px 10px;font-size:12px}',
      '.cfge-row input[type=range]{flex:1}',
      '.cfge-item .nm{flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}',
      '.cfge-thumb{width:36px;height:36px;border-radius:6px;object-fit:contain;flex:0 0 36px;' +
        'background:repeating-conic-gradient(#e5e7eb 0 25%,#fff 0 50%) 0 0/10px 10px;' +
        'image-rendering:pixelated}',
      '.cfge-sw{width:36px;height:36px;border-radius:6px;flex:0 0 36px;border:1px solid #d1d5db}',
      '.cfge-h{font-size:12px;text-transform:uppercase;letter-spacing:.04em;color:#6b7280;' +
        'margin:14px 0 8px;font-weight:600}',
      '.cfge-hint{color:#6b7280;font-size:12px;margin:0 0 10px}',
      '.cfge-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(64px,1fr));gap:6px}',
      '.cfge-pick{border:1px solid #e5e7eb;border-radius:8px;padding:4px;background:#fff;' +
        'cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:2px;' +
        'font-size:10px;overflow:hidden}',
      '.cfge-pick img{width:48px;height:48px;object-fit:contain;image-rendering:pixelated}',
      '.cfge-pick:hover{border-color:#4f46e5}',
      '.cfge-foot{display:flex;gap:8px;justify-content:flex-end;padding:10px 16px;' +
        'border-top:1px solid #e5e7eb;background:#fff}',
      '.cfge-paint{display:block;margin:0 auto 10px;border:1px solid #d1d5db;touch-action:none;' +
        'image-rendering:pixelated;cursor:crosshair;' +
        'background:repeating-conic-gradient(#e5e7eb 0 25%,#fff 0 50%) 0 0/16px 16px}',
      '.cfge-pal{display:flex;flex-wrap:wrap;gap:4px;margin:0 0 10px}',
      '.cfge-pal button{width:24px;height:24px;border-radius:6px;border:2px solid #fff;' +
        'box-shadow:0 0 0 1px #d1d5db;cursor:pointer;padding:0}',
      '.cfge-pal button.on{box-shadow:0 0 0 2px #4f46e5}',
      '.cfge-toast{position:absolute;left:50%;bottom:70px;transform:translateX(-50%);' +
        'background:#111827;color:#fff;padding:8px 14px;border-radius:10px;font-size:13px;' +
        'z-index:3}',
      '.cfge-pop{position:absolute;z-index:4;background:#fff;border:1px solid #d1d5db;' +
        'border-radius:12px;box-shadow:0 10px 30px rgba(0,0,0,.2);padding:10px;width:320px;' +
        'max-height:60vh;overflow:auto}',
      '@media (max-width:760px){.cfge-body{flex-direction:column}.cfge-side{width:auto;' +
        'max-width:none;height:48%;border-left:0;border-top:1px solid #e5e7eb}.cfge-win{margin:0;' +
        'border-radius:0}}'
    ].join('\n');
    document.head.appendChild(el('style', {text: css}));
  }

  // ---------- the editor ----------

  var ACTOR_PROPS = ['X', 'Y', 'Width', 'Height', 'Picture', 'Costumes', 'CostumeInterval',
    'CostumesPlaying', 'FlipHorizontal', 'Z', 'Visible'];
  var TILE_KEYS = '#BGWSDRTLKQPMNHJVXYZabcdefghijklmnopqrstuvwxyz0123456789@$%&*+';
  var PALETTE = ['#000000', '#ffffff', '#9ca3af', '#4b5563', '#ef4444', '#f97316', '#f59e0b',
    '#facc15', '#84cc16', '#22c55e', '#14b8a6', '#06b6d4', '#3b82f6', '#6366f1', '#a855f7',
    '#ec4899', '#7c2d12', '#a16207', '#166534', '#1e3a8a', '#fde68a', '#fecaca', '#bbf7d0',
    '#bfdbfe'];

  function open(state, apply, assetsFn) {
    addStyles();
    var S = {
      canvas: JSON.parse(JSON.stringify(state.canvas.props || {})),
      sprites: (state.sprites || []).map(function(s) {
        return {name: s.name, type: s.type || 'ImageSprite', props: s.props || {}, isNew: false,
          orig: JSON.stringify(s.props || {})};
      }),
      maps: (state.tilemaps || []).map(function(m) {
        return newMapState(m.name, m.props || {}, false);
      }),
      layers: (state.parallax || []).map(function(l) {
        return {name: l.name, isNew: false, props: parallaxProps(l.props || {})};
      }),
      sounds: [],
      removed: [],
      assets: state.assets || [],
      names: (state.names || []).slice(),
      projectId: state.projectId,
      viewW: num(state.canvas.width, 320),
      viewH: num(state.canvas.height, 480)
    };
    var ui = {tab: 'stage', sel: null, level: S.maps.length ? 0 : -1, tool: 'brush',
      tileKey: null, zoom: 1};
    if (S.maps.length) {
      ui.level = 0;
      for (var li = 0; li < S.maps.length; li++) {
        if (isTrue(S.maps[li].props.Visible)) { ui.level = li; break; }
      }
    }

    function parallaxProps(p) {
      return {Picture: p.Picture || '', ScrollFactor: p.ScrollFactor || '0.5',
        ScrollFactorY: p.ScrollFactorY || '0', Top: p.Top || '0', Height: p.Height || '0',
        RepeatX: p.RepeatX === undefined ? 'True' : p.RepeatX,
        RepeatY: p.RepeatY === undefined ? 'False' : p.RepeatY,
        DriftSpeed: p.DriftSpeed || '0', Opacity: p.Opacity || '1',
        Visible: p.Visible === undefined ? 'True' : p.Visible};
    }

    function newMapState(name, props, isNew) {
      var p = {TileSize: props.TileSize || '32', Tiles: props.Tiles || '',
        SolidTiles: props.SolidTiles || '', Map: props.Map || '',
        Visible: props.Visible === undefined ? 'True' : props.Visible};
      var grid = parseMap(p.Map);
      return {name: name, props: p, isNew: isNew, grid: grid, entries: parseTiles(p.Tiles),
        solid: p.SolidTiles.replace(/[\s,;]/g, '').split('')};
    }

    function urlOf(name) {
      for (var i = 0; i < S.assets.length; i++) {
        if (S.assets[i].name === name) return S.assets[i].url;
      }
      return '';
    }

    function imageAssets() {
      return S.assets.filter(function(a) { return isImageName(a.name); });
    }

    function uniqueName(base) {
      var used = {};
      S.names.forEach(function(n) { used[n] = 1; });
      S.sprites.forEach(function(s) { used[s.name] = 1; });
      S.maps.forEach(function(m) { used[m.name] = 1; });
      S.layers.forEach(function(m) { used[m.name] = 1; });
      S.sounds.forEach(function(m) { used[m.name] = 1; });
      var i = 1;
      while (used[base + i]) i++;
      return base + i;
    }

    function worldSize() {
      var w = num(S.canvas.WorldWidth, 0) || S.viewW;
      var h = num(S.canvas.WorldHeight, 0) || S.viewH;
      S.maps.forEach(function(m) {
        if (!isTrue(m.props.Visible) && S.maps.indexOf(m) !== ui.level) return;
        var size = num(m.props.TileSize, 32);
        var cols = m.grid.length ? m.grid[0].length : 0;
        w = Math.max(w, cols * size);
        h = Math.max(h, m.grid.length * size);
      });
      return {w: Math.max(1, w), h: Math.max(1, h)};
    }

    function firstCostume(p) {
      return String(p.Costumes || '').split(',').map(function(s) { return s.trim(); })
        .filter(Boolean)[0] || '';
    }

    function spriteImage(s) {
      var pic = s.props.Picture || firstCostume(s.props);
      return pic ? loadImg(urlOf(pic), requestDraw) : null;
    }

    function dimension(v, img, natural, view) {
      var n = num(v, -1);
      if (n > 0) return n;
      if (n === -2) return view;
      if (n <= -1000) return view * (-n - 1000) / 100;
      return img && img.naturalWidth ? natural : 32;
    }

    function spriteBox(s) {
      var img = spriteImage(s);
      var w = dimension(s.props.Width, img, img ? img.naturalWidth : 32, S.viewW);
      var h = dimension(s.props.Height, img, img ? img.naturalHeight : 32, S.viewH);
      return {x: num(s.props.X, 0), y: num(s.props.Y, 0), w: w, h: h, img: img};
    }

    // ----- layout -----
    var root = el('div', {cls: 'cfge', role: 'dialog', 'aria-modal': 'true'});
    var stage = el('canvas', {cls: 'cfge-stage'});
    var scroll = el('div', {cls: 'cfge-scroll'}, [stage]);
    var toolbar = el('div', {cls: 'cfge-tools'});
    var panel = el('div', {cls: 'cfge-panel'});
    var tabs = el('div', {cls: 'cfge-tabs', role: 'tablist'});
    var win = el('div', {cls: 'cfge-win'}, [
      el('div', {cls: 'cfge-head'}, [
        el('h2', null, [icon('sports_esports'), el('span', {text: t('title')})]),
        btn('close', '', close, 'dark icon')
      ]),
      el('div', {cls: 'cfge-body'}, [
        el('div', {cls: 'cfge-stagewrap'}, [toolbar, scroll]),
        el('div', {cls: 'cfge-side'}, [tabs, panel])
      ]),
      el('div', {cls: 'cfge-foot'}, [
        btn('', t('cancel'), close),
        btn('check', t('apply'), doApply, 'pri')
      ])
    ]);
    win.style.position = 'relative';
    root.appendChild(win);
    document.body.appendChild(root);

    function onKey(e) {
      if (e.key === 'Escape') close();
      if ((e.key === 'Delete' || e.key === 'Backspace') && ui.sel && ui.tab === 'actors' &&
          e.target === document.body) {
        removeActor(ui.sel);
      }
    }
    document.addEventListener('keydown', onKey);

    function close() {
      document.removeEventListener('keydown', onKey);
      stopSound();
      stopPreview();
      if (root.parentNode) root.parentNode.removeChild(root);
    }

    function toast(msg) {
      var n = el('div', {cls: 'cfge-toast', text: msg});
      win.appendChild(n);
      setTimeout(function() { if (n.parentNode) n.parentNode.removeChild(n); }, 2200);
    }

    // ----- tabs -----
    var TABS = [['stage', 'landscape'], ['actors', 'person'], ['anims', 'animation'],
      ['levels', 'grid_on'], ['paint', 'brush'], ['sounds', 'music_note']];
    function renderTabs() {
      tabs.innerHTML = '';
      TABS.forEach(function(tb) {
        tabs.appendChild(el('button', {type: 'button', role: 'tab',
          cls: 'cfge-tab' + (ui.tab === tb[0] ? ' on' : ''),
          'aria-selected': ui.tab === tb[0] ? 'true' : 'false',
          onclick: function() { ui.tab = tb[0]; render(); }},
          [icon(tb[1]), el('span', {text: t(tb[0])})]));
      });
    }

    function render() {
      stopPreview();
      stopSound();
      renderTabs();
      renderToolbar();
      panel.innerHTML = '';
      ({stage: renderStagePanel, actors: renderActorsPanel, anims: renderAnimsPanel,
        levels: renderLevelsPanel, paint: renderPaintPanel, sounds: renderSoundsPanel})[ui.tab]();
      draw();
    }

    // ----- inputs -----
    function row(label, input) {
      return el('div', {cls: 'cfge-row'}, [el('label', {text: label}), input]);
    }

    function numInput(value, onchange, min) {
      var i = el('input', {type: 'number', value: value, step: 'any'});
      if (min !== undefined) i.min = min;
      i.addEventListener('change', function() { onchange(i.value); });
      return i;
    }

    function check(value, onchange) {
      var i = el('input', {type: 'checkbox'});
      i.checked = !!value;
      i.addEventListener('change', function() { onchange(i.checked); });
      i.style.flex = '0 0 auto';
      return i;
    }

    function assetSelect(value, onchange, allowNone) {
      var s = el('select');
      if (allowNone !== false) s.appendChild(el('option', {value: '', text: t('none')}));
      var found = !value;
      imageAssets().forEach(function(a) {
        var o = el('option', {value: a.name, text: a.name});
        if (a.name === value) { o.selected = true; found = true; }
        s.appendChild(o);
      });
      if (!found) s.appendChild(el('option', {value: value, text: value, selected: true}));
      s.addEventListener('change', function() { onchange(s.value); });
      return s;
    }

    /** A pop-up grid of the project's images, with an upload button. */
    function pickImage(anchor, onpick) {
      var pop = el('div', {cls: 'cfge-pop'});
      var grid = el('div', {cls: 'cfge-grid'});
      imageAssets().forEach(function(a) {
        grid.appendChild(el('button', {type: 'button', cls: 'cfge-pick', title: a.name,
          onclick: function() { done(); onpick(a.name); }},
          [el('img', {src: a.url, alt: ''}), el('span', {text: a.name})]));
      });
      pop.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('upload', t('upload'), function() {
          uploadFromDisk(function(name) { done(); onpick(name); });
        }),
        btn('close', '', done, 'icon')
      ]));
      pop.appendChild(grid);
      var r = anchor.getBoundingClientRect();
      var wr = win.getBoundingClientRect();
      pop.style.left = Math.max(8, Math.min(r.left - wr.left, wr.width - 340)) + 'px';
      pop.style.top = Math.max(8, Math.min(r.bottom - wr.top + 4, wr.height - 200)) + 'px';
      win.appendChild(pop);
      function outside(e) { if (!pop.contains(e.target) && e.target !== anchor) done(); }
      setTimeout(function() { document.addEventListener('mousedown', outside); }, 0);
      function done() {
        document.removeEventListener('mousedown', outside);
        if (pop.parentNode) pop.parentNode.removeChild(pop);
      }
    }

    // ----- uploads -----
    function refreshAssets(then) {
      setTimeout(function() {
        try {
          var json = assetsFn && assetsFn();
          if (json) S.assets = typeof json === 'string' ? JSON.parse(json) : json;
        } catch (e) {}
        if (then) then();
      }, 350);
    }

    function uploadBlob(name, blob, then) {
      var pid = S.projectId || (window.HTML5DragDrop_getOpenProjectId &&
        window.HTML5DragDrop_getOpenProjectId());
      var url = '/ode/upload/file/' + pid + '/assets/' + name;
      toast(t('uploading'));
      function done(status, body) {
        if (status === 200) {
          if (window.HTML5DragDrop_handleUploadResponse) {
            window.HTML5DragDrop_handleUploadResponse(String(pid), 'asset', name, body);
          }
          refreshAssets(function() { toast(t('saved')); if (then) then(name); render(); });
        } else if (window.HTML5DragDrop_reportError) {
          window.HTML5DragDrop_reportError(status);
        }
      }
      if (window.HTML5DragDrop_localUpload) {
        blob.arrayBuffer().then(function(buf) {
          window.HTML5DragDrop_localUpload(url, new Uint8Array(buf), done);
        }, function() { done(500, ''); });
        return;
      }
      var xhr = new XMLHttpRequest();
      var fd = new FormData();
      fd.append('uploadFile', blob, name);
      xhr.open('POST', url);
      xhr.onreadystatechange = function() {
        if (xhr.readyState === 4) done(xhr.status, xhr.response);
      };
      xhr.send(fd);
    }

    function safeName(n) {
      return String(n || 'image').replace(/[^A-Za-z0-9_.\-]/g, '_');
    }

    function uploadFromDisk(then) {
      var input = el('input', {type: 'file', accept: 'image/*', style: 'display:none'});
      input.multiple = true;
      input.addEventListener('change', function() {
        var files = Array.prototype.slice.call(input.files || []);
        var first = true;
        files.forEach(function(f) {
          uploadBlob(safeName(f.name), f, first ? then : null);
          first = false;
        });
        if (input.parentNode) input.parentNode.removeChild(input);
      });
      document.body.appendChild(input);
      input.click();
    }

    // ----- toolbar -----
    function renderToolbar() {
      toolbar.innerHTML = '';
      toolbar.appendChild(btn('zoom_out', '', function() {
        ui.zoom = Math.max(0.25, ui.zoom / 1.25); draw();
      }, 'icon'));
      toolbar.appendChild(el('span', {text: Math.round(ui.zoom * 100) + '%',
        style: 'min-width:44px;text-align:center;font-size:13px'}));
      toolbar.appendChild(btn('zoom_in', '', function() {
        ui.zoom = Math.min(4, ui.zoom * 1.25); draw();
      }, 'icon'));
      toolbar.appendChild(btn('fit_screen', '', function() {
        var ws = worldSize();
        ui.zoom = Math.max(0.25, Math.min(4, (scroll.clientWidth - 40) / ws.w,
          (scroll.clientHeight - 40) / ws.h));
        draw();
      }, 'icon'));
      if (ui.tab === 'levels' && S.maps[ui.level]) {
        toolbar.appendChild(el('span', {style: 'width:10px'}));
        [['brush', 'brush'], ['eraser', 'ink_eraser'], ['fill', 'format_color_fill']]
          .forEach(function(tl) {
            toolbar.appendChild(btn(tl[1], t(tl[0]), function() {
              ui.tool = tl[0]; renderToolbar();
            }, ui.tool === tl[0] ? 'on' : ''));
          });
        toolbar.appendChild(btn('grid_4x4', t('grid'), function() {
          ui.grid = !ui.grid; renderToolbar(); draw();
        }, ui.grid ? 'on' : ''));
      }
      toolbar.appendChild(el('span', {cls: 'cfge-hint', text: t('hint'),
        style: 'margin:0 0 0 auto'}));
    }

    // ----- stage drawing -----
    var drawPending = false;
    function requestDraw() {
      if (drawPending) return;
      drawPending = true;
      requestAnimationFrame(function() { drawPending = false; draw(); });
    }

    function draw() {
      var ws = worldSize();
      var z = ui.zoom;
      var ratio = window.devicePixelRatio || 1;
      stage.width = Math.round(ws.w * z * ratio);
      stage.height = Math.round(ws.h * z * ratio);
      stage.style.width = Math.round(ws.w * z) + 'px';
      stage.style.height = Math.round(ws.h * z) + 'px';
      var ctx = stage.getContext('2d');
      ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
      ctx.imageSmoothingEnabled = false;
      ctx.fillStyle = aiColor(S.canvas.BackgroundColor, '#ffffff');
      ctx.fillRect(0, 0, ws.w * z, ws.h * z);
      if (S.canvas.BackgroundImage) {
        var bg = loadImg(urlOf(S.canvas.BackgroundImage), requestDraw);
        if (bg && bg.complete && bg.naturalWidth) ctx.drawImage(bg, 0, 0, ws.w * z, ws.h * z);
      }
      sortParallax(S.layers.map(function(l) { return l.props; })).forEach(function(lp) {
        if (!lp.Picture) return;
        paintParallax(ctx, lp, loadImg(urlOf(lp.Picture), requestDraw), 0, 0,
          ws.w, Math.min(ws.h, S.viewH), z, 0);
      });
      ctx.imageSmoothingEnabled = false;
      S.maps.forEach(function(m, i) {
        var show = i === ui.level || (ui.tab !== 'levels' && isTrue(m.props.Visible));
        if (!show) return;
        m.props.Map = serializeGrid(m.grid);
        m.props.Tiles = serializeEntries(m.entries);
        paintTiles(ctx, {TileSize: m.props.TileSize, Tiles: m.props.Tiles, grid: m.grid},
          urlOf, z, requestDraw);
      });
      var lv = S.maps[ui.level];
      if (ui.tab === 'levels' && lv && ui.grid) {
        var size = num(lv.props.TileSize, 32) * z;
        ctx.strokeStyle = 'rgba(17,24,39,.18)';
        ctx.lineWidth = 1;
        ctx.beginPath();
        for (var gx = 0; gx <= ws.w * z; gx += size) { ctx.moveTo(gx + .5, 0); ctx.lineTo(gx + .5, ws.h * z); }
        for (var gy = 0; gy <= ws.h * z; gy += size) { ctx.moveTo(0, gy + .5); ctx.lineTo(ws.w * z, gy + .5); }
        ctx.stroke();
      }
      sortedSprites().forEach(function(s) {
        if (!isTrue(s.props.Visible === undefined ? 'True' : s.props.Visible) && s !== ui.sel) {
          return;
        }
        var b = spriteBox(s);
        ctx.save();
        if (!isTrue(s.props.Visible === undefined ? 'True' : s.props.Visible)) ctx.globalAlpha = .4;
        if (b.img && b.img.complete && b.img.naturalWidth) {
          if (isTrue(s.props.FlipHorizontal)) {
            ctx.translate((b.x + b.w) * z, b.y * z);
            ctx.scale(-1, 1);
            ctx.drawImage(b.img, 0, 0, b.w * z, b.h * z);
          } else {
            ctx.drawImage(b.img, b.x * z, b.y * z, b.w * z, b.h * z);
          }
        } else {
          ctx.fillStyle = 'rgba(79,70,229,.25)';
          ctx.fillRect(b.x * z, b.y * z, b.w * z, b.h * z);
        }
        ctx.restore();
        if (s === ui.sel) {
          ctx.strokeStyle = '#4f46e5';
          ctx.lineWidth = 2;
          ctx.setLineDash([]);
          ctx.strokeRect(b.x * z - 1, b.y * z - 1, b.w * z + 2, b.h * z + 2);
        }
        if (ui.tab === 'actors' || s === ui.sel) {
          ctx.font = '11px system-ui,sans-serif';
          ctx.fillStyle = 'rgba(17,24,39,.75)';
          var tw = ctx.measureText(s.name).width + 8;
          ctx.fillRect(b.x * z, b.y * z - 15, tw, 14);
          ctx.fillStyle = '#fff';
          ctx.fillText(s.name, b.x * z + 4, b.y * z - 4);
        }
      });
      // The part of the world the phone shows at the start.
      ctx.setLineDash([6, 4]);
      ctx.strokeStyle = 'rgba(220,38,38,.85)';
      ctx.lineWidth = 2;
      ctx.strokeRect(1, 1, S.viewW * z - 2, S.viewH * z - 2);
      ctx.setLineDash([]);
    }

    function sortedSprites() {
      return S.sprites.slice().sort(function(a, b) {
        return num(a.props.Z, 1) - num(b.props.Z, 1) || S.sprites.indexOf(a) - S.sprites.indexOf(b);
      });
    }

    function serializeGrid(grid) {
      return grid.map(function(r) { return r.join(''); }).join('\n');
    }

    function serializeEntries(entries) {
      return entries.map(function(e) { return e.k + '=' + e.v; }).join('; ');
    }

    // ----- stage interaction -----
    var drag = null;
    function worldPoint(e) {
      var r = stage.getBoundingClientRect();
      return {x: (e.clientX - r.left) / ui.zoom, y: (e.clientY - r.top) / ui.zoom};
    }

    function hitSprite(p) {
      var list = sortedSprites().reverse();
      for (var i = 0; i < list.length; i++) {
        var b = spriteBox(list[i]);
        if (p.x >= b.x && p.y >= b.y && p.x <= b.x + b.w && p.y <= b.y + b.h) return list[i];
      }
      return null;
    }

    function paintAt(p, first) {
      var m = S.maps[ui.level];
      if (!m) return;
      var size = num(m.props.TileSize, 32);
      var cx = Math.floor(p.x / size);
      var cy = Math.floor(p.y / size);
      if (cx < 0 || cy < 0) return;
      var key = ui.tool === 'eraser' ? '.' : (ui.tileKey || '.');
      if (ui.tool === 'fill') {
        if (!first) return;
        ensureSize(m, Math.max(cols(m), cx + 1), Math.max(m.grid.length, cy + 1));
        flood(m.grid, cx, cy, key);
      } else {
        ensureSize(m, Math.max(cols(m), cx + 1), Math.max(m.grid.length, cy + 1));
        m.grid[cy][cx] = key;
      }
      requestDraw();
    }

    function cols(m) {
      return m.grid.length ? m.grid[0].length : 0;
    }

    function ensureSize(m, c, r) {
      c = Math.max(1, Math.min(1000, c));
      r = Math.max(1, Math.min(1000, r));
      while (m.grid.length < r) m.grid.push([]);
      m.grid.length = r;
      m.grid.forEach(function(rowArr) {
        while (rowArr.length < c) rowArr.push('.');
        rowArr.length = c;
      });
    }

    function flood(grid, x, y, key) {
      var from = grid[y][x];
      if (from === key) return;
      var stack = [[x, y]];
      var count = 0;
      while (stack.length && count < 200000) {
        var p = stack.pop();
        var px = p[0], py = p[1];
        if (py < 0 || py >= grid.length || px < 0 || px >= grid[py].length) continue;
        if (grid[py][px] !== from) continue;
        grid[py][px] = key;
        count++;
        stack.push([px + 1, py], [px - 1, py], [px, py + 1], [px, py - 1]);
      }
    }

    stage.addEventListener('pointerdown', function(e) {
      var p = worldPoint(e);
      stage.setPointerCapture(e.pointerId);
      if (ui.tab === 'levels' && S.maps[ui.level]) {
        drag = {paint: true};
        paintAt(p, true);
        return;
      }
      var s = hitSprite(p);
      if (s) {
        ui.sel = s;
        var b = spriteBox(s);
        drag = {sprite: s, dx: p.x - b.x, dy: p.y - b.y};
        if (ui.tab !== 'anims') ui.tab = 'actors';
        render();
      } else if (ui.tab === 'actors' || ui.tab === 'anims') {
        ui.sel = null;
        render();
      }
    });
    stage.addEventListener('pointermove', function(e) {
      if (!drag) return;
      var p = worldPoint(e);
      if (drag.paint) {
        paintAt(p, false);
      } else if (drag.sprite) {
        drag.sprite.props.X = String(Math.round(p.x - drag.dx));
        drag.sprite.props.Y = String(Math.round(p.y - drag.dy));
        drag.moved = true;
        requestDraw();
      }
    });
    function endDrag() {
      if (drag && drag.sprite && drag.moved && ui.tab === 'actors') render();
      if (drag && drag.paint) render();
      drag = null;
    }
    stage.addEventListener('pointerup', endDrag);
    stage.addEventListener('pointercancel', endDrag);

    // ----- Stage panel -----
    function renderStagePanel() {
      panel.appendChild(row(t('worldW'), numInput(S.canvas.WorldWidth || '0', function(v) {
        S.canvas.WorldWidth = String(Math.max(0, Math.round(num(v, 0)))); draw();
      }, 0)));
      panel.appendChild(row(t('worldH'), numInput(S.canvas.WorldHeight || '0', function(v) {
        S.canvas.WorldHeight = String(Math.max(0, Math.round(num(v, 0)))); draw();
      }, 0)));
      panel.appendChild(el('p', {cls: 'cfge-hint', text: '0 = ' + t('auto')}));
      var color = el('input', {type: 'color', value: aiToHex(S.canvas.BackgroundColor)});
      color.addEventListener('input', function() {
        S.canvas.BackgroundColor = hexToAi(color.value); draw();
      });
      panel.appendChild(row(t('bgColor'), color));
      panel.appendChild(row(t('bgImage'), assetSelect(S.canvas.BackgroundImage || '', function(v) {
        S.canvas.BackgroundImage = v; draw();
      })));
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('upload', t('upload'), function() {
          uploadFromDisk(function(name) { S.canvas.BackgroundImage = name; render(); });
        })
      ]));
      renderParallaxSection();
    }

    function renderParallaxSection() {
      panel.appendChild(el('h3', {cls: 'cfge-sub'}, [icon('filter_hdr'),
        el('span', {text: t('parallax')})]));
      panel.appendChild(el('p', {cls: 'cfge-hint', text: t('scrollHint')}));
      var list = el('div', {cls: 'cfge-list'});
      S.layers.forEach(function(l) {
        list.appendChild(el('div', {cls: 'cfge-item' + (ui.layer === l ? ' on' : ''),
          onclick: function() { ui.layer = ui.layer === l ? null : l; render(); }},
          [l.props.Picture ? el('img', {cls: 'cfge-thumb', src: urlOf(l.props.Picture), alt: ''})
            : el('div', {cls: 'cfge-thumb'}),
            el('span', {cls: 'nm', text: l.name}),
            isTrue(l.props.Visible) ? icon('visibility') : icon('visibility_off')]));
      });
      panel.appendChild(list);
      var add = btn('add', t('addLayer'), function() {
        pickImage(add, function(name) {
          var l = {name: uniqueName('ParallaxLayer'), isNew: true,
            props: parallaxProps({Picture: name, ScrollFactor: String(
              Math.max(0.1, 0.6 - 0.15 * S.layers.length).toFixed(2))})};
          S.layers.push(l);
          ui.layer = l;
          render();
        });
      });
      panel.appendChild(el('div', {cls: 'cfge-row'}, [add]));
      var l = ui.layer;
      if (!l || S.layers.indexOf(l) < 0) return;
      var p = l.props;
      panel.appendChild(row(t('picture'), assetSelect(p.Picture, function(v) {
        p.Picture = v; render();
      }, false)));
      panel.appendChild(row(t('scroll'), numInput(p.ScrollFactor, function(v) {
        p.ScrollFactor = String(num(v, 0.5)); render();
      })));
      panel.appendChild(row(t('drift'), numInput(p.DriftSpeed, function(v) {
        p.DriftSpeed = String(num(v, 0)); draw();
      })));
      panel.appendChild(row(t('top'), numInput(p.Top, function(v) {
        p.Top = String(Math.round(num(v, 0))); draw();
      })));
      panel.appendChild(row(t('h'), numInput(p.Height, function(v) {
        p.Height = String(Math.max(0, Math.round(num(v, 0)))); draw();
      }, 0)));
      panel.appendChild(row(t('opacity'), numInput(p.Opacity, function(v) {
        p.Opacity = String(Math.max(0, Math.min(1, num(v, 1)))); draw();
      }, 0)));
      panel.appendChild(row(t('repeat'), check(isTrue(p.RepeatX), function(on) {
        p.RepeatX = on ? 'True' : 'False'; draw();
      })));
      panel.appendChild(row(t('visible'), check(isTrue(p.Visible), function(on) {
        p.Visible = on ? 'True' : 'False'; render();
      })));
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('delete', t('del'), function() {
          if (!window.confirm(t('confirmDel'))) return;
          S.layers.splice(S.layers.indexOf(l), 1);
          if (!l.isNew) S.removed.push(l.name);
          ui.layer = null;
          render();
        }, 'danger')
      ]));
    }

    // ----- Sounds panel -----
    var soundNow = null;
    function stopSound() {
      if (soundNow) {
        try { soundNow.pause(); } catch (e) { /* already stopped */ }
        if (soundNow._url) URL.revokeObjectURL(soundNow._url);
      }
      soundNow = null;
    }

    function soundOptions() {
      if (!ui.snd) ui.snd = {cat: 'effects', id: 'jump', pitch: 1, length: 1, volume: 0.8, seed: 1};
      return ui.snd;
    }

    function soundBlob(o) {
      var lib = window.CapForgeSounds;
      var music = lib.isMusic(o.id);
      var rate = music ? 22050 : 22050;
      var samples = lib.render(o.id, {pitch: o.pitch, length: o.length, volume: o.volume,
        seed: o.seed, rate: rate});
      return new Blob([lib.wav(samples, rate, music ? 8 : 16)], {type: 'audio/wav'});
    }

    function playSound(o) {
      stopSound();
      var url = URL.createObjectURL(soundBlob(o));
      var a = new Audio(url);
      a._url = url;
      soundNow = a;
      a.play();
    }

    function renderSoundsPanel() {
      var lib = window.CapForgeSounds;
      if (!lib) {
        panel.appendChild(el('p', {cls: 'cfge-hint', text: 'CapForgeSounds?'}));
        return;
      }
      var o = soundOptions();
      panel.appendChild(el('p', {cls: 'cfge-hint', text: t('soundHint')}));
      var cats = el('div', {cls: 'cfge-chips'});
      lib.categories.forEach(function(c) {
        cats.appendChild(btn(c.icon, t('cat_' + c.id), function() {
          o.cat = c.id; o.id = c.sounds[0]; render();
        }, o.cat === c.id ? 'on' : ''));
      });
      panel.appendChild(cats);
      var cat = lib.categories.filter(function(c) { return c.id === o.cat; })[0];
      var grid = el('div', {cls: 'cfge-chips'});
      cat.sounds.forEach(function(id) {
        var b = btn('', t('sn_' + id), function() {
          o.id = id; o.seed = 1; playSound(o); render();
        }, o.id === id ? 'on' : '');
        grid.appendChild(b);
      });
      panel.appendChild(grid);
      function slider(key, min, max, step) {
        var i = el('input', {type: 'range', min: min, max: max, step: step, value: o[key]});
        i.addEventListener('change', function() { o[key] = Number(i.value); playSound(o); });
        return i;
      }
      panel.appendChild(row(t('pitch'), slider('pitch', 0.5, 2, 0.05)));
      panel.appendChild(row(t('length'), slider('length', 0.5, 2, 0.05)));
      panel.appendChild(row(t('volume'), slider('volume', 0.1, 1, 0.05)));
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('play_arrow', t('play'), function() { playSound(o); }),
        btn('stop', t('stop'), stopSound),
        btn('shuffle', t('vary'), function() { o.seed = (o.seed || 1) + 1; playSound(o); })
      ]));
      var nameIn = el('input', {type: 'text', value: o.name || uniqueName(
        lib.isMusic(o.id) ? 'Music' : 'Sound')});
      nameIn.addEventListener('change', function() { o.name = nameIn.value; });
      panel.appendChild(row(t('name'), nameIn));
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('add', t('addSound'), function() { addSound(o, nameIn.value); }, 'pri')
      ]));
      if (S.sounds.length) {
        panel.appendChild(el('h3', {cls: 'cfge-sub'}, [icon('queue_music'),
          el('span', {text: t('inGame')})]));
        var list = el('div', {cls: 'cfge-list'});
        S.sounds.forEach(function(sd) {
          list.appendChild(el('div', {cls: 'cfge-item'}, [
            icon(sd.type === 'Player' ? 'music_note' : 'volume_up'),
            el('span', {cls: 'nm', text: sd.name + ' (' + sd.props.Source + ')'}),
            btn('close', '', function() {
              S.sounds.splice(S.sounds.indexOf(sd), 1); render();
            }, 'icon')
          ]));
        });
        panel.appendChild(list);
      }
    }

    function addSound(o, compName) {
      var lib = window.CapForgeSounds;
      var name = String(compName || '').replace(/[^A-Za-z0-9_]/g, '');
      if (!/^[A-Za-z]/.test(name)) name = uniqueName(lib.isMusic(o.id) ? 'Music' : 'Sound');
      if (S.names.indexOf(name) >= 0 || S.sounds.some(function(x) { return x.name === name; })) {
        name = uniqueName(name);
      }
      var file = safeName(o.id + (o.seed > 1 ? '_' + o.seed : '') + '.wav');
      var loop = lib.isMusic(o.id) || lib.isLoop(o.id);
      uploadBlob(file, soundBlob(o), function() {
        S.sounds.push(loop
          ? {name: name, type: 'Player', props: {Source: file, Loop: 'True', Volume: '60'}}
          : {name: name, type: 'Sound', props: {Source: file, MinimumInterval: '50'}});
        o.name = '';
        render();
      });
    }

    // ----- Actors panel -----
    function addActor(picture) {
      var ws = worldSize();
      var s = {name: uniqueName('ImageSprite'), type: 'ImageSprite', isNew: true,
        props: {X: String(Math.round(Math.min(ws.w, S.viewW) / 2 - 16)),
          Y: String(Math.round(Math.min(ws.h, S.viewH) / 2 - 16)),
          Picture: picture || '', Visible: 'True', Z: '1'}};
      S.sprites.push(s);
      ui.sel = s;
      ui.tab = 'actors';
      render();
    }

    function removeActor(s) {
      if (!window.confirm(t('confirmDel'))) return;
      S.sprites.splice(S.sprites.indexOf(s), 1);
      if (!s.isNew) S.removed.push(s.name);
      ui.sel = null;
      render();
    }

    function spriteThumb(s) {
      var pic = s.props.Picture || firstCostume(s.props);
      return pic ? el('img', {cls: 'cfge-thumb', src: urlOf(pic), alt: ''})
        : el('div', {cls: 'cfge-thumb'});
    }

    function renderActorsPanel() {
      var add = btn('add', t('addActor'), function() {
        pickImage(add, function(name) { addActor(name); });
      }, 'pri');
      panel.appendChild(el('div', {cls: 'cfge-row'}, [add,
        btn('brush', t('paint'), function() { ui.tab = 'paint'; render(); })]));
      var list = el('div', {cls: 'cfge-list'});
      S.sprites.forEach(function(s) {
        list.appendChild(el('div', {cls: 'cfge-item' + (s === ui.sel ? ' on' : ''),
          onclick: function() { ui.sel = s; render(); }},
          [spriteThumb(s), el('span', {cls: 'nm', text: s.name})]));
      });
      panel.appendChild(list);
      var s = ui.sel;
      if (!s) {
        panel.appendChild(el('p', {cls: 'cfge-hint', text: t('pickActor')}));
        return;
      }
      panel.appendChild(el('div', {cls: 'cfge-h', text: s.name}));
      if (s.isNew) {
        var nm = el('input', {type: 'text', value: s.name});
        nm.addEventListener('change', function() {
          var v = nm.value.replace(/[^A-Za-z0-9_]/g, '');
          if (!/^[A-Za-z]/.test(v) || v !== s.name && (S.names.indexOf(v) >= 0 ||
              S.sprites.some(function(o) { return o.name === v; }) ||
              S.maps.some(function(o) { return o.name === v; }))) {
            toast(t('nameTaken'));
            nm.value = s.name;
            return;
          }
          s.name = v;
          render();
        });
        panel.appendChild(row(t('name'), nm));
      }
      if (s.type === 'ImageSprite') {
        panel.appendChild(row(t('picture'), assetSelect(s.props.Picture || '', function(v) {
          s.props.Picture = v; render();
        })));
      }
      [['X', 'x'], ['Y', 'y']].forEach(function(f) {
        panel.appendChild(row(t(f[1]), numInput(s.props[f[0]] || '0', function(v) {
          s.props[f[0]] = String(num(v, 0)); draw();
        })));
      });
      [['Width', 'w'], ['Height', 'h']].forEach(function(f) {
        var cur = num(s.props[f[0]], -1);
        var auto = check(cur <= 0, function(on) {
          s.props[f[0]] = on ? '-1' : String(Math.round(f[0] === 'Width' ? spriteBox(s).w :
            spriteBox(s).h));
          render();
        });
        var input = numInput(cur > 0 ? cur : Math.round(f[0] === 'Width' ? spriteBox(s).w :
          spriteBox(s).h), function(v) {
          s.props[f[0]] = String(Math.max(1, Math.round(num(v, 32)))); render();
        }, 1);
        input.disabled = cur <= 0;
        panel.appendChild(el('div', {cls: 'cfge-row'}, [el('label', {text: t(f[1])}), input,
          el('span', {text: t('auto'), style: 'font-size:12px;color:#6b7280'}), auto]));
      });
      panel.appendChild(row(t('z'), numInput(s.props.Z || '1', function(v) {
        s.props.Z = String(num(v, 1)); draw();
      })));
      panel.appendChild(row(t('visible'), check(isTrue(s.props.Visible === undefined ? 'True' :
        s.props.Visible), function(on) { s.props.Visible = on ? 'True' : 'False'; draw(); })));
      if (s.type === 'ImageSprite') {
        panel.appendChild(row(t('flip'), check(isTrue(s.props.FlipHorizontal), function(on) {
          s.props.FlipHorizontal = on ? 'True' : 'False'; draw();
        })));
      }
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('animation', t('anims'), function() { ui.tab = 'anims'; render(); }),
        btn('delete', t('del'), function() { removeActor(s); }, 'danger')
      ]));
    }

    // ----- Animations panel -----
    var preview = null;
    function stopPreview() {
      if (preview) { clearInterval(preview); preview = null; }
    }

    function renderAnimsPanel() {
      var sprites = S.sprites.filter(function(s) { return s.type === 'ImageSprite'; });
      var sel = el('select');
      sel.appendChild(el('option', {value: '', text: '-'}));
      sprites.forEach(function(s) {
        sel.appendChild(el('option', {value: s.name, text: s.name, selected: s === ui.sel}));
      });
      sel.addEventListener('change', function() {
        ui.sel = sprites.filter(function(s) { return s.name === sel.value; })[0] || null;
        render();
      });
      panel.appendChild(row(t('actors'), sel));
      var s = ui.sel && ui.sel.type === 'ImageSprite' ? ui.sel : null;
      if (!s) {
        panel.appendChild(el('p', {cls: 'cfge-hint', text: t('pickActor')}));
        return;
      }
      var costumes = String(s.props.Costumes || '').split(',').map(function(x) {
        return x.trim();
      }).filter(Boolean);
      function save() {
        s.props.Costumes = costumes.join(',');
        render();
      }
      panel.appendChild(el('div', {cls: 'cfge-h', text: t('costumes')}));
      var list = el('div', {cls: 'cfge-list'});
      costumes.forEach(function(c, i) {
        list.appendChild(el('div', {cls: 'cfge-item'}, [
          el('img', {cls: 'cfge-thumb', src: urlOf(c), alt: ''}),
          el('span', {cls: 'nm', text: (i + 1) + '. ' + c}),
          btn('arrow_upward', '', function() {
            if (i > 0) { costumes.splice(i - 1, 0, costumes.splice(i, 1)[0]); save(); }
          }, 'icon'),
          btn('arrow_downward', '', function() {
            if (i < costumes.length - 1) {
              costumes.splice(i + 1, 0, costumes.splice(i, 1)[0]); save();
            }
          }, 'icon'),
          btn('delete', '', function() { costumes.splice(i, 1); save(); }, 'icon danger')
        ]));
      });
      panel.appendChild(list);
      var add = btn('add', t('addCostume'), function() {
        pickImage(add, function(name) { costumes.push(name); save(); });
      }, 'pri');
      panel.appendChild(el('div', {cls: 'cfge-row'}, [add]));
      panel.appendChild(row(t('interval'), numInput(s.props.CostumeInterval || '150',
        function(v) { s.props.CostumeInterval = String(Math.max(10, Math.round(num(v, 150))));
          render(); }, 10)));
      panel.appendChild(row(t('playing'), check(isTrue(s.props.CostumesPlaying), function(on) {
        s.props.CostumesPlaying = on ? 'True' : 'False';
      })));
      panel.appendChild(el('div', {cls: 'cfge-h', text: t('preview')}));
      var pv = el('img', {alt: '', style: 'display:block;margin:0 auto;max-width:160px;' +
        'max-height:160px;min-width:64px;image-rendering:pixelated;' +
        (isTrue(s.props.FlipHorizontal) ? 'transform:scaleX(-1);' : '')});
      panel.appendChild(pv);
      var frames = costumes.length ? costumes : [s.props.Picture].filter(Boolean);
      var fi = 0;
      if (frames.length) {
        pv.src = urlOf(frames[0]);
        if (frames.length > 1) {
          preview = setInterval(function() {
            fi = (fi + 1) % frames.length;
            pv.src = urlOf(frames[fi]);
          }, Math.max(10, num(s.props.CostumeInterval, 150)));
        }
      }
    }

    // ----- Levels panel -----
    function addLevel() {
      var size = S.maps.length ? S.maps[S.maps.length - 1].props.TileSize : '32';
      var colsN = Math.max(10, Math.ceil(S.viewW / num(size, 32)));
      var rowsN = Math.max(8, Math.ceil(S.viewH / num(size, 32)));
      var m = newMapState(uniqueName('TileMap'), {TileSize: size, Tiles: '#=#8D6E63; G=#43A047',
        SolidTiles: '#G', Map: '', Visible: S.maps.length ? 'False' : 'True'}, true);
      ensureSize(m, colsN, rowsN);
      for (var x = 0; x < colsN; x++) m.grid[rowsN - 1][x] = '#';
      S.maps.push(m);
      ui.level = S.maps.length - 1;
      ui.tileKey = '#';
      render();
    }

    function renderLevelsPanel() {
      panel.appendChild(el('div', {cls: 'cfge-row'}, [btn('add', t('addLevel'), addLevel, 'pri')]));
      var list = el('div', {cls: 'cfge-list'});
      S.maps.forEach(function(m, i) {
        list.appendChild(el('div', {cls: 'cfge-item' + (i === ui.level ? ' on' : ''),
          onclick: function() { ui.level = i; render(); }},
          [icon('grid_on'), el('span', {cls: 'nm', text: (i + 1) + '. ' + m.name}),
            isTrue(m.props.Visible) ? icon('visibility') : icon('visibility_off')]));
      });
      panel.appendChild(list);
      var m = S.maps[ui.level];
      if (!m) {
        panel.appendChild(el('p', {cls: 'cfge-hint', text: t('noLevel')}));
        return;
      }
      if (!ui.tileKey || !m.entries.some(function(e) { return e.k === ui.tileKey; })) {
        ui.tileKey = m.entries.length ? m.entries[0].k : null;
      }
      panel.appendChild(row(t('levelShown'), check(isTrue(m.props.Visible), function(on) {
        m.props.Visible = on ? 'True' : 'False'; render();
      })));
      panel.appendChild(row(t('tileSize'), numInput(m.props.TileSize, function(v) {
        m.props.TileSize = String(Math.max(4, Math.round(num(v, 32)))); render();
      }, 4)));
      panel.appendChild(row(t('cols'), numInput(cols(m), function(v) {
        ensureSize(m, Math.round(num(v, cols(m))), Math.max(1, m.grid.length)); render();
      }, 1)));
      panel.appendChild(row(t('rows'), numInput(m.grid.length, function(v) {
        ensureSize(m, Math.max(1, cols(m)), Math.round(num(v, m.grid.length))); render();
      }, 1)));
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('fit_page', t('fitWorld'), function() {
          var size = num(m.props.TileSize, 32);
          S.canvas.WorldWidth = String(cols(m) * size);
          S.canvas.WorldHeight = String(m.grid.length * size);
          render();
        }),
        btn('delete', t('del'), function() {
          if (!window.confirm(t('confirmDel'))) return;
          S.maps.splice(ui.level, 1);
          if (!m.isNew) S.removed.push(m.name);
          ui.level = Math.min(ui.level, S.maps.length - 1);
          render();
        }, 'danger')
      ]));
      panel.appendChild(el('div', {cls: 'cfge-h', text: t('tiles')}));
      var tl = el('div', {cls: 'cfge-list'});
      m.entries.forEach(function(e) {
        var solid = m.solid.indexOf(e.k) >= 0;
        var sw = isColorValue(e.v) ? el('div', {cls: 'cfge-sw',
          style: 'background:' + (e.v.length === 9 ? '#' + e.v.slice(3) : e.v)})
          : el('img', {cls: 'cfge-thumb', src: urlOf(e.v), alt: ''});
        var keyIn = el('input', {type: 'text', value: e.k, maxlength: '1', title: t('key'),
          style: 'width:30px;text-align:center;padding:4px;border:1px solid #d1d5db;' +
            'border-radius:6px;font:inherit'});
        keyIn.addEventListener('click', function(ev) { ev.stopPropagation(); });
        keyIn.addEventListener('change', function() {
          var k = keyIn.value.charAt(0);
          if (!k || k === '.' || k === ' ' || k === '=' || k === ';' ||
              m.entries.some(function(o) { return o !== e && o.k === k; })) {
            keyIn.value = e.k;
            toast(t('nameTaken'));
            return;
          }
          var old = e.k;
          m.grid.forEach(function(r) { for (var i = 0; i < r.length; i++) if (r[i] === old) r[i] = k; });
          m.solid = m.solid.map(function(c) { return c === old ? k : c; });
          if (ui.tileKey === old) ui.tileKey = k;
          e.k = k;
          render();
        });
        var solidBox = check(solid, function(on) {
          m.solid = m.solid.filter(function(c) { return c !== e.k; });
          if (on) m.solid.push(e.k);
        });
        solidBox.title = t('solid');
        solidBox.addEventListener('click', function(ev) { ev.stopPropagation(); });
        var change = btn(isColorValue(e.v) ? 'palette' : 'image', '', function(ev) {
          ev.stopPropagation();
          if (isColorValue(e.v)) {
            var c = el('input', {type: 'color', value: e.v.slice(0, 7),
              style: 'position:absolute;opacity:0;pointer-events:none'});
            win.appendChild(c);
            c.addEventListener('input', function() { e.v = c.value.toUpperCase(); draw(); });
            c.addEventListener('change', function() {
              e.v = c.value.toUpperCase();
              if (c.parentNode) c.parentNode.removeChild(c);
              render();
            });
            c.click();
          } else {
            pickImage(change, function(name) { e.v = name; render(); });
          }
        }, 'icon');
        tl.appendChild(el('div', {cls: 'cfge-item' + (ui.tileKey === e.k ? ' on' : ''),
          onclick: function() {
            ui.tileKey = e.k;
            if (ui.tool === 'eraser') ui.tool = 'brush';
            render();
          }}, [sw, keyIn, el('span', {cls: 'nm', text: isColorValue(e.v) ? e.v : e.v}),
          el('span', {text: t('solid'), style: 'font-size:11px;color:#6b7280'}), solidBox, change,
          btn('delete', '', function(ev) {
            ev.stopPropagation();
            m.entries.splice(m.entries.indexOf(e), 1);
            m.solid = m.solid.filter(function(c) { return c !== e.k; });
            render();
          }, 'icon danger')]));
      });
      panel.appendChild(tl);
      function nextKey() {
        for (var i = 0; i < TILE_KEYS.length; i++) {
          var k = TILE_KEYS.charAt(i);
          if (!m.entries.some(function(o) { return o.k === k; })) return k;
        }
        return null;
      }
      var addImg = btn('image', t('image'), function() {
        var k = nextKey();
        if (!k) return;
        pickImage(addImg, function(name) {
          m.entries.push({k: k, v: name});
          m.solid.push(k);
          ui.tileKey = k;
          render();
        });
      });
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        el('span', {text: t('addTile'), style: 'font-size:13px;color:#4b5563'}), addImg,
        btn('palette', t('color'), function() {
          var k = nextKey();
          if (!k) return;
          var color = PALETTE[(m.entries.length * 5 + 4) % PALETTE.length].toUpperCase();
          m.entries.push({k: k, v: color});
          m.solid.push(k);
          ui.tileKey = k;
          render();
        })
      ]));
    }

    // ----- Paint panel -----
    var paintState = {size: 32, color: '#ef4444', tool: 'pen', px: null, name: ''};
    function renderPaintPanel() {
      var P = paintState;
      if (!P.px || P.px.length !== P.size * P.size) {
        P.px = new Array(P.size * P.size);
      }
      var cell = Math.max(6, Math.floor(288 / P.size));
      var cv = el('canvas', {cls: 'cfge-paint', width: String(P.size * cell),
        height: String(P.size * cell)});
      var ctx = cv.getContext('2d');
      function redraw() {
        ctx.clearRect(0, 0, cv.width, cv.height);
        for (var i = 0; i < P.px.length; i++) {
          if (!P.px[i]) continue;
          ctx.fillStyle = P.px[i];
          ctx.fillRect((i % P.size) * cell, Math.floor(i / P.size) * cell, cell, cell);
        }
        ctx.strokeStyle = 'rgba(0,0,0,.06)';
        ctx.beginPath();
        for (var g = 0; g <= P.size; g++) {
          ctx.moveTo(g * cell + .5, 0); ctx.lineTo(g * cell + .5, P.size * cell);
          ctx.moveTo(0, g * cell + .5); ctx.lineTo(P.size * cell, g * cell + .5);
        }
        ctx.stroke();
      }
      function at(e) {
        var r = cv.getBoundingClientRect();
        var x = Math.floor((e.clientX - r.left) / r.width * P.size);
        var y = Math.floor((e.clientY - r.top) / r.height * P.size);
        return x >= 0 && y >= 0 && x < P.size && y < P.size ? y * P.size + x : -1;
      }
      function apply(i, first) {
        if (i < 0) return;
        if (P.tool === 'fill') {
          if (!first) return;
          var from = P.px[i];
          var to = P.color;
          if (from === to) return;
          var stack = [i];
          while (stack.length) {
            var j = stack.pop();
            if (j < 0 || j >= P.px.length || P.px[j] !== from) continue;
            P.px[j] = to;
            var x = j % P.size;
            if (x > 0) stack.push(j - 1);
            if (x < P.size - 1) stack.push(j + 1);
            stack.push(j - P.size, j + P.size);
          }
        } else {
          P.px[i] = P.tool === 'eraser' ? undefined : P.color;
        }
        redraw();
      }
      var down = false;
      cv.addEventListener('pointerdown', function(e) {
        down = true; cv.setPointerCapture(e.pointerId); apply(at(e), true);
      });
      cv.addEventListener('pointermove', function(e) { if (down) apply(at(e), false); });
      cv.addEventListener('pointerup', function() { down = false; });
      var tools = el('div', {cls: 'cfge-row'});
      [['pen', 'edit'], ['eraser', 'ink_eraser'], ['fill', 'format_color_fill']].forEach(
        function(tl) {
          tools.appendChild(btn(tl[1], '', function() { P.tool = tl[0]; render(); },
            'icon' + (P.tool === tl[0] ? ' on' : '')));
        });
      var sizeSel = el('select', {title: t('size'), style: 'flex:0 0 auto'});
      [16, 24, 32, 48, 64].forEach(function(n) {
        sizeSel.appendChild(el('option', {value: String(n), text: n + 'x' + n,
          selected: n === P.size}));
      });
      sizeSel.addEventListener('change', function() {
        P.size = parseInt(sizeSel.value, 10); P.px = null; render();
      });
      tools.appendChild(sizeSel);
      tools.appendChild(btn('delete_sweep', t('clear'), function() { P.px = null; render(); }));
      panel.appendChild(tools);
      var pal = el('div', {cls: 'cfge-pal'});
      PALETTE.forEach(function(c) {
        pal.appendChild(el('button', {type: 'button', title: c,
          cls: P.color === c ? 'on' : '', style: 'background:' + c,
          onclick: function() { P.color = c; if (P.tool === 'eraser') P.tool = 'pen'; render(); }}));
      });
      var custom = el('input', {type: 'color', value: P.color, title: t('color'),
        style: 'width:28px;height:28px;padding:0;border:0;background:none'});
      custom.addEventListener('change', function() { P.color = custom.value; render(); });
      pal.appendChild(custom);
      panel.appendChild(pal);
      panel.appendChild(cv);
      redraw();
      var openSel = assetSelect('', function(v) {
        if (!v) return;
        var img = new Image();
        img.onload = function() {
          var c = document.createElement('canvas');
          c.width = P.size; c.height = P.size;
          var x = c.getContext('2d');
          x.imageSmoothingEnabled = false;
          x.drawImage(img, 0, 0, P.size, P.size);
          var d = x.getImageData(0, 0, P.size, P.size).data;
          for (var i = 0; i < P.size * P.size; i++) {
            P.px[i] = d[i * 4 + 3] < 40 ? undefined : '#' + [d[i * 4], d[i * 4 + 1], d[i * 4 + 2]]
              .map(function(n) { return ('0' + n.toString(16)).slice(-2); }).join('');
          }
          P.name = v.replace(/\.[^.]+$/, '');
          render();
        };
        img.src = urlOf(v);
      });
      panel.appendChild(row(t('openImage'), openSel));
      var nameIn = el('input', {type: 'text', value: P.name || uniqueAssetName(),
        placeholder: 'actor'});
      nameIn.addEventListener('change', function() { P.name = nameIn.value; });
      panel.appendChild(row(t('fileName'), nameIn));
      panel.appendChild(el('div', {cls: 'cfge-row'}, [
        btn('save', t('save'), function() {
          var c = document.createElement('canvas');
          c.width = P.size; c.height = P.size;
          var x = c.getContext('2d');
          for (var i = 0; i < P.px.length; i++) {
            if (!P.px[i]) continue;
            x.fillStyle = P.px[i];
            x.fillRect(i % P.size, Math.floor(i / P.size), 1, 1);
          }
          var name = safeName((nameIn.value || uniqueAssetName()).replace(/\.png$/i, '')) + '.png';
          P.name = name.replace(/\.png$/, '');
          c.toBlob(function(blob) {
            if (blob) uploadBlob(name, blob);
          }, 'image/png');
        }, 'pri')
      ]));
    }

    function uniqueAssetName() {
      var i = 1;
      while (urlOf('drawing' + i + '.png')) i++;
      return 'drawing' + i;
    }

    // ----- apply -----
    function doApply() {
      var result = {canvas: S.canvas, removed: S.removed, sprites: [], tilemaps: [],
        parallax: S.layers.map(function(l) {
          return {name: l.name, isNew: l.isNew, props: l.props};
        }),
        sounds: S.sounds.map(function(sd) {
          return {name: sd.name, type: sd.type, isNew: true, props: sd.props};
        })};
      S.sprites.forEach(function(s) {
        var props = {};
        ACTOR_PROPS.forEach(function(k) {
          if (s.props[k] !== undefined && s.props[k] !== '') props[k] = String(s.props[k]);
          else if (!s.isNew && s.props[k] !== undefined) props[k] = String(s.props[k]);
        });
        result.sprites.push({name: s.name, type: s.type, isNew: s.isNew, props: props});
      });
      S.maps.forEach(function(m) {
        var grid = m.grid.map(function(r) { return r.join(''); });
        result.tilemaps.push({name: m.name, isNew: m.isNew, props: {
          TileSize: String(m.props.TileSize),
          Tiles: serializeEntries(m.entries),
          SolidTiles: m.solid.join(''),
          Map: grid.join('\n'),
          Visible: m.props.Visible
        }});
      });
      close();
      try { apply(result); } catch (e) {
        if (window.console) console.error(e);
      }
    }

    render();
    setTimeout(function() {
      var ws = worldSize();
      ui.zoom = Math.max(0.25, Math.min(2, (scroll.clientWidth - 40) / ws.w,
        (scroll.clientHeight - 40) / ws.h));
      render();
    }, 0);
  }

  window.CapForgeGameEditor = {
    label: function() { return t('title'); },
    open: open,
    drawTiles: drawTiles
  };
})();
