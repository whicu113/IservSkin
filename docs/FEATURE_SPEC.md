MASTER DEVELOPMENT PROMPT – SURFSKIN CASE OPENING, INVENTORY & QR TRADING

1. Projekt und Ausgangssituation

Du arbeitest an meiner bereits existierenden Android-/Web-App:

GitHub Repository: https://github.com/whicu113/SurfSkin

Die App funktioniert bereits. Deine Aufgabe ist es, ein umfangreiches Collectible-, Case-Opening-, Inventory-, Collection- und QR-Trading-System in die bestehende Anwendung zu integrieren.

ABSOLUT WICHTIG:

- Baue die App NICHT von Grund auf neu.
- Lösche oder ersetze keine bestehenden Funktionen.
- Verändere keine bestehenden Komponenten unnötig.
- Bestehende Navigation, Datenbanken, Authentifizierung und Funktionen müssen erhalten bleiben.
- Analysiere zuerst die gesamte Projektstruktur und verstehe die bestehende Architektur.
- Arbeite mit dem vorhandenen Tech-Stack.
- Vermeide unnötige zusätzliche Abhängigkeiten.
- Sichere bestehende Daten und Strukturen ab, bevor du Änderungen vornimmst.

Grundlegende technische Entscheidung

SurfSkin soll zunächst vollständig ohne eigenen Server, ohne Backend und ohne kostenpflichtige Cloud-Dienste funktionieren.

Es soll keine laufenden Serverkosten geben.

Die App ist zunächst als Hobbyprojekt gedacht.

Alle Spielerdaten werden lokal auf dem jeweiligen Gerät gespeichert.

Dazu gehören:

- Inventar
- Items
- Daily-Case-Status
- Opening History
- Sammlung
- Einstellungen
- QR-Tauschangebote
- Lokale Spielerinformationen

Verwende dafür die bereits vorhandene lokale Speicherlösung oder eine geeignete lokale Datenbank.

Falls noch keine geeignete Lösung existiert, prüfe zuerst, welche kostenlose lokale Speicherlösung am besten zum vorhandenen Tech-Stack passt.

Führe KEIN Supabase, Firebase, eigenes Backend, Hosting oder eine kostenpflichtige Datenbank ein.

---

2. DAS NEUE HAUPTFEATURE: CASE OPENING

Implementiere ein hochwertiges Case-Opening-System, das von der Spannung und Präsentation professioneller Counter-Strike-Case-Openings inspiriert ist.

Die App soll ausschließlich kostenlose Boxen anbieten.

Daily Case

Jeder Spieler erhält:

- Eine kostenlose Truhe alle 24 Stunden.
- Eine zufällige Belohnung aus einem festgelegten Item-Pool.
- Eine Speicherung des erhaltenen Items im lokalen Inventar.

Wichtig:

- Keine zusätzlichen Öffnungen kaufen.
- Keine Echtgeld-Schlüssel.
- Keine Echtgeld-Einsätze.
- Keine Auszahlungen.
- Keine externen Marktplätze.
- Keine wirtschaftlich verwertbaren Gewinne.

Lokale Zufallsberechnung

Da SurfSkin vollständig ohne Server läuft, findet die Zufallsberechnung lokal auf dem Gerät statt.

Anforderungen:

- Verwende einen geeigneten Zufallszahlengenerator.
- Die Drop-Wahrscheinlichkeiten müssen zentral konfigurierbar sein.
- Die Wahrscheinlichkeiten müssen transparent angezeigt werden.
- Der Client muss das gezogene Item vor Beginn der Animation festlegen.
- Die Animation darf das Ergebnis niemals verändern.
- Ein Öffnungsvorgang darf nur eine einzige Belohnung erzeugen.
- Verhindere doppelte Belohnungen durch Doppelklicks oder mehrfaches Auslösen.

Daily-Case-Zeitsteuerung

Da kein Server vorhanden ist, kann die App die Systemzeit nicht zuverlässig überprüfen.

Implementiere deshalb eine lokale 24-Stunden-Sperre.

Wichtig:

- Speichere den letzten Öffnungszeitpunkt dauerhaft.
- Ein Neustart der App darf die Sperre nicht zurücksetzen.
- Verhindere versehentliche Mehrfachöffnungen.
- Zeige einen Countdown bis zur nächsten kostenlosen Truhe.
- Dokumentiere ausdrücklich, dass die Sperre durch Manipulation der Gerätezeit oder lokaler Daten umgangen werden kann.

Das System muss nicht gegen professionelle Manipulation abgesichert werden.

---

3. EXTREM WICHTIG: DIE CASE-OPENING-ANIMATION

Das ist das wichtigste Feature der gesamten Erweiterung.

Die Truhenöffnung muss sich hochwertig, flüssig und befriedigend anfühlen.

Ich möchte eine Präsentation auf dem Niveau professioneller Gaming-Inventare.

Animation beim Öffnen

Der Ablauf soll folgendermaßen aussehen:

1. Der Spieler klickt auf OPEN CASE.
2. Die Truhe erscheint groß und zentral auf dem Bildschirm.
3. Eine kurze Spannungsanimation beginnt.
4. Die Truhe öffnet sich mit einer hochwertigen Animation.
5. Eine horizontale Item-Roulette-Animation startet.
6. Verschiedene Waffen-Skins bewegen sich schnell durch die Mitte des Bildschirms.
7. Die Geschwindigkeit nimmt langsam ab.
8. Das finale Item landet exakt in der Mitte.
9. Die Animation endet mit einem zur Seltenheit passenden Effekt.
10. Das Item wird groß und detailliert präsentiert.
11. Der Spieler bestätigt die Belohnung.
12. Das Item wird dauerhaft im lokalen Inventar gespeichert.

Die Animation darf niemals das bereits ausgewählte Item verändern.

Das Ergebnis muss vor Beginn der Animation feststehen.

Die Animation stellt ausschließlich die Präsentation dieses Ergebnisses dar.

Verschiedene Seltenheitseffekte

- Consumer: dezenter Effekt.
- Industrial: dezenter blauer Effekt.
- Mil-Spec: kräftiger blauer Effekt.
- Restricted: violetter Effekt.
- Classified: intensiver pinker Effekt.
- Covert: roter Effekt mit besonderer Inszenierung.
- Special / Extraordinary: außergewöhnliche Animation mit besonders starkem visuellen Effekt.

Bei seltenen Items darf die Animation länger und dramatischer sein.

Die Animation muss aber fair bleiben. Sie darf keine falschen Gewinnchancen suggerieren.

Technische Anforderungen

- Möglichst stabile 60 FPS.
- Keine unnötigen Re-Renders.
- Keine sichtbaren Ladefehler.
- Keine ruckelnden Item-Bewegungen.
- Keine falschen Endpositionen.
- Keine mehrfachen Belohnungen durch Doppelklicks.
- Mobile und Desktop optimieren.
- Auch auf schwächeren Android-Geräten funktionsfähig.
- Animation optional überspringbar.

---

4. SOUND DESIGN – ABSOLUTE PRIORITÄT

Das Sounddesign ist neben der Animation eines der wichtigsten Features.

Die Sounds sollen professionell, knackig und befriedigend sein.

Benötigt werden:

1. Button-Click-Sound.
2. Chest-Opening-Sound.
3. Mechanisches Öffnungsgeräusch.
4. Roulette-Start-Sound.
5. Schnelle Tick-Sounds während des Durchlaufens.
6. Langsamer werdende Tick-Sounds.
7. Finaler Stop-Sound.
8. Seltenheitsspezifische Reveal-Sounds.
9. Legendary-Reveal-Sound.
10. Hover-Sounds für Items.

Soundqualität

- Hochwertige WAV- oder OGG-Dateien.
- Saubere Lautstärkeabstimmung.
- Keine unangenehmen Frequenzen.
- Keine hörbaren Verzögerungen.
- Sounds müssen exakt mit den Animationen synchronisiert werden.
- Seltene Items sollen ein besonderes akustisches Erlebnis bieten.

Implementiere außerdem:

- Sound an/aus.
- Lautstärkeregelung.
- Speicherung der Sound-Einstellungen.
- Option für reduzierte Animationen.

WICHTIG: Verwende keine urheberrechtlich geschützten Original-Sounds aus Counter-Strike. Nutze selbst erstellte oder eindeutig lizenzierte Sounds.

Alle Sounds müssen lokal in der App gespeichert sein. Es dürfen keine externen kostenpflichtigen Sounddienste benötigt werden.

---

5. WAFFENMODELLE UND SKINS

Als mögliche Ausgangsbasis möchte ich den kostenlosen Waffen-Asset-Pack verwenden:

RETROFLESHED Arsenal – 128 FREE 3D Guns.

Repository beziehungsweise Downloadquelle und Lizenz müssen zuerst überprüft werden.

Prüfe:

- Ist kommerzielle Nutzung erlaubt?
- Darf man die Modelle verändern?
- Dürfen die Modelle in einer veröffentlichten App verwendet werden?
- Welche Weitergabebeschränkungen existieren?
- Welche Credits sind gegebenenfalls erforderlich?

Falls die Lizenz nicht eindeutig ist, verwende die betroffenen Assets nicht.

Integration

Importiere geeignete Waffenmodelle in die bestehende Asset-Struktur.

Erstelle ein einheitliches Item-System mit:

- Item-ID.
- Waffenname.
- Skin-Name.
- Seltenheit.
- Bild beziehungsweise Render.
- 3D-Modell, sofern vorhanden.
- Beschreibung.
- Sammlungszugehörigkeit.

Verwende nicht für jeden Skin ein komplett neues 3D-Modell.

Nutze nach Möglichkeit dasselbe Basismodell mit unterschiedlichen Materialien und Texturen.

Erstelle eine skalierbare Struktur, damit später problemlos weitere Waffen und Skins hinzugefügt werden können.

Keine originalen Valve- oder Counter-Strike-Assets, Markenlogos oder geschützten Skin-Designs übernehmen. Entwickle eine eigene visuelle Identität.

Alle benötigten Assets sollen lokal in der App verfügbar sein.

---

6. NEUER TAB: INVENTORY

Füge einen eigenen Inventory-Tab zur bestehenden Navigation hinzu.

Dieser Bereich soll hochwertig und übersichtlich sein.

Inventory-Ansicht

Der Spieler sieht alle Items, die er lokal besitzt.

Jedes Item soll anzeigen:

- Waffenmodell oder Vorschaubild.
- Namen.
- Seltenheit.
- Anzahl.
- Skin-Design.

Filter

Implementiere:

- Alle Items.
- Waffen.
- Messer.
- Handschuhe.
- Sticker.
- Nach Seltenheit sortieren.
- Nach Namen sortieren.
- Nach Duplikaten filtern.

Die Oberfläche soll einem professionellen Gaming-Inventar ähneln.

Item-Detailansicht

Beim Anklicken eines Items öffnet sich eine Detailansicht.

Dort sollen erscheinen:

- Großes Item-Bild.
- Name.
- Seltenheit.
- Beschreibung.
- Anzahl im Inventar.
- Sammlungszugehörigkeit.
- Option zum Tauschen.

Wenn möglich, soll das Item in einer 3D-Ansicht betrachtet werden können.

Alle Inventardaten werden lokal gespeichert.

---

7. COLLECTION TAB – ALLE ITEMS ENTDECKEN

Zusätzlich zum eigenen Inventar soll es einen Bereich geben, in dem Spieler alle existierenden Items entdecken können.

Die Collection soll alle verfügbaren Items anzeigen.

Unterschied zwischen besessenen und nicht besessenen Items

BESITZT:

- Normales Item-Bild.
- Name.
- Seltenheit.
- Anzahl.

NICHT BESITZT:

- Abgedunkeltes oder ausgegrautes Bild.
- Name kann sichtbar sein.
- Hinweis, dass das Item noch fehlt.

Sammlungsvorschritt

Implementiere eine Fortschrittsanzeige.

Beispiel:

Collection Progress: 37 / 128 Items

Zusätzlich:

- Fortschritt pro Waffentyp.
- Fortschritt pro Seltenheit.
- Vollständige Sammlungen hervorheben.
- Fehlende Items übersichtlich anzeigen.

---

8. TRADING SYSTEM – SPIELERTAUSCH ÜBER QR-CODES

Dies ist ein besonders wichtiges neues Feature.

Es soll ein einfacher Item-zu-Item-Tausch zwischen Spielern möglich sein, OHNE:

- Eigenen Server.
- Backend.
- Datenbank in der Cloud.
- Kostenpflichtige Dienste.
- Benutzerkonten auf einem zentralen Server.
- Externe Handelsplattformen.

Der Handel soll über QR-Codes und lokal erzeugte Tauschangebotsdateien funktionieren.

Grundprinzip

Jeder Spieler besitzt sein eigenes lokales Inventar auf seinem eigenen Gerät.

Ein Tausch wird durch eine QR-Code-basierte Angebots- und Bestätigungsabfolge abgewickelt.

Gewünschter Trading-Ablauf

Schritt 1 – Spieler A erstellt ein Angebot

1. Spieler A öffnet sein Inventar.
2. Er wählt ein Item aus, das er tauschen möchte.
3. Er klickt auf TRADE.
4. Die App erstellt ein Tauschangebot.
5. Das Angebot enthält eine eindeutige Trade-ID.
6. Die App erzeugt einen QR-Code.

Der QR-Code enthält die notwendigen Angebotsdaten oder einen kompakten Verweis auf eine lokal exportierbare Angebotsdatei.

Es darf kein kostenpflichtiger externer Dienst verwendet werden.

Schritt 2 – Spieler B scannt den QR-Code

1. Spieler B öffnet den Trading-Bereich.
2. Er klickt auf SCAN TRADE.
3. Die Kamera öffnet sich.
4. Spieler B scannt den QR-Code von Spieler A.
5. Die App zeigt das Angebot vollständig an.
6. Spieler B kann ein oder mehrere eigene Items als Gegenangebot auswählen.

Schritt 3 – Gegenangebot

Spieler B sieht:

- Das Item, das er erhalten würde.
- Das Item, das er abgeben würde.
- Alle Namen.
- Alle Seltenheiten.
- Alle Vorschaubilder.

Danach erstellt die App einen Gegenangebots-QR-Code.

Schritt 4 – Spieler A bestätigt

1. Spieler A scannt den Gegenangebots-QR-Code.
2. Seine App prüft das Angebot anhand der lokalen Daten.
3. Beide Tauschseiten werden nochmals vollständig angezeigt.
4. Spieler A bestätigt den Tausch.
5. Die App erstellt einen finalen Bestätigungs-QR-Code.

Schritt 5 – Spieler B schließt ab

1. Spieler B scannt den finalen Bestätigungs-QR-Code.
2. Er sieht nochmals die vollständige Tauschübersicht.
3. Er bestätigt den Abschluss.
4. Die App verarbeitet den Tausch lokal.
5. Beide Apps speichern den abgeschlossenen Tausch.

WICHTIG: Technische Grenzen des QR-Tradings

Da es keinen zentralen Server gibt, ist kein vollständig vertrauenswürdiger oder atomarer Online-Tausch möglich.

Das muss ausdrücklich berücksichtigt werden.

Insbesondere:

- Beide Geräte haben getrennte lokale Inventare.
- Eine App kann nicht direkt kontrollieren, was auf dem anderen Gerät gespeichert ist.
- Ein manipulierter Client kann gefälschte Items melden.
- Ein Spieler könnte einen Trade mehrfach versuchen.
- Ein Spieler könnte eine alte Sicherung seines Inventars wiederherstellen.
- Ein QR-Code allein kann keinen tatsächlichen Besitz beweisen.
- Ohne Server kann nicht garantiert werden, dass ein Item nicht gleichzeitig in mehreren Inventaren existiert.

Behaupte daher niemals, dass dieses System so sicher ist wie ein serverseitiger Handel.

Anforderungen an die lokale Trade-Logik

Trotz dieser Einschränkungen soll die Umsetzung möglichst sauber sein.

Implementiere:

- Eindeutige Trade-IDs.
- Eindeutige Item-IDs beziehungsweise Item-Instanz-IDs.
- Ablaufzeiten für Tauschangebote.
- Prüfung, ob das angebotene Item lokal vorhanden ist.
- Prüfung, ob genügend Exemplare vorhanden sind.
- Sperren angebotener Items während eines offenen Trades.
- Verhindern mehrfacher Verarbeitung derselben Trade-ID.
- Speicherung abgeschlossener Trades in einer lokalen Historie.
- Abbruchmöglichkeit vor dem endgültigen Abschluss.
- Vollständige Anzeige beider Tauschseiten vor jeder Bestätigung.
- Verständliche Fehlermeldungen bei ungültigen oder abgelaufenen Angeboten.

Ein Item darf innerhalb derselben lokalen Installation nicht durch einen normalen Trade mehrfach gutgeschrieben werden.

QR-Code-Format

Verwende ein versioniertes und kompaktes Datenformat.

Beispielhafte Struktur:

{
"version": 1,
"type": "trade_offer",
"tradeId": "unique-id",
"senderId": "local-player-id",
"items": [
{
"instanceId": "item-instance-id",
"itemId": "skin-id",
"quantity": 1
}
],
"createdAt": 0,
"expiresAt": 0
}

Das ist nur ein Beispiel. Passe das Format an die tatsächliche Datenstruktur des Projekts an.

Wichtig:

- Keine unnötig großen QR-Codes erzeugen.
- Keine vollständigen 3D-Modelle oder Bilder in QR-Codes speichern.
- Nur kompakte Item-IDs und notwendige Metadaten übertragen.
- Prüfe QR-Daten vor dem Import.
- Begrenze die maximale Größe eingelesener Daten.
- Behandle fehlerhafte QR-Codes sicher.
- Verwende nach Möglichkeit signierte oder mit Prüfsummen versehene Angebotsdaten, um versehentliche Manipulationen zu erkennen.

Eine Signatur oder Prüfsumme beweist ohne vertrauenswürdigen Schlüssel beziehungsweise Server allerdings nicht, dass die Items tatsächlich existieren.

Alternative für größere Angebote

Falls ein QR-Code zu groß wird, implementiere zusätzlich:

- Export als JSON-Datei.
- Teilen über Android Share Sheet.
- Import durch Datei-Auswahl.

QR-Code und Datei sollen dieselbe Datenstruktur verwenden.

Trading-Design

Der Trading-Bereich soll professionell wirken.

Benötigte Ansichten:

- Create Trade.
- Scan QR Code.
- Incoming Offer.
- Outgoing Offer.
- Trade Review.
- Trade Completed.
- Trade History.
- Expired Trade.
- Invalid Trade.

Nutze klare Statusanzeigen und hochwertige Item-Vorschaubilder.

---

9. DESIGN UND USER EXPERIENCE

Das Design soll modern, hochwertig und erwachsen wirken.

Orientiere dich an der Präsentationsqualität von:

- CS2-Inventaren.
- Steam-Inventaren.
- Professionellen Gaming-Marktplätzen.
- Hochwertigen Trading-Card-Games.

Aber erstelle eine eigenständige Marke und kopiere keine geschützten Oberflächen oder Grafiken.

Visuelle Richtung

- Dunkles Design.
- Anthrazit und Schwarz.
- Dezente Akzentfarben.
- Hochwertige Typografie.
- Große Item-Vorschaubilder.
- Flüssige Übergänge.
- Klare Seltenheitsfarben.
- Dezente Hover-Effekte.
- Hochwertige Detailansichten.
- Professionelle Case-Opening-Präsentation.

Die App soll sich nicht wie ein billiges Browsergame anfühlen.

Sie soll wie ein echtes Gaming-Produkt wirken.

---

10. LOKALE DATENARCHITEKTUR

Da SurfSkin ohne Server betrieben werden soll, müssen alle wichtigen Daten lokal gespeichert werden.

Analysiere zuerst die bestehende Speicherarchitektur.

Nutze nach Möglichkeit die bereits vorhandenen Systeme.

Falls zusätzliche lokale Strukturen notwendig sind, implementiere eine saubere Datenstruktur für:

- Items.
- Skins.
- Rarities.
- User Inventory.
- Item Instances.
- Daily Chest Claims.
- Opening History.
- Trades.
- Trade Offers.
- Trade History.
- User Settings.

Besonders wichtig

- Alle Inventardaten müssen Neustarts überstehen.
- Lokale Daten dürfen nicht bei jedem App-Start neu erstellt werden.
- Neue App-Versionen dürfen bestehende Inventare nicht beschädigen.
- Implementiere sinnvolle Datenmigrationen.
- Vermeide doppelte Item-Instanzen.
- Erstelle eine Möglichkeit, Inventardaten lokal zu exportieren und zu sichern.

Lokale Datensicherung

Da kein Cloud-Backup vorhanden ist, implementiere nach Möglichkeit:

- Inventar exportieren.
- Inventar importieren.
- Lokale Sicherungsdatei erstellen.
- Verständliche Warnung vor dem Überschreiben vorhandener Daten.

Die App muss den Spieler darauf hinweisen, dass bei Verlust oder Löschen der lokalen Daten das Inventar verloren gehen kann.

---

11. TESTING UND QUALITÄTSSICHERUNG

Bevor du die Erweiterung als fertig bezeichnest, teste:

- Bestehende App-Funktionen.
- Navigation.
- Daily Chest.
- Lokale Speicherung.
- Case-Opening-Animation.
- Sound-Synchronisation.
- Inventory.
- Collection.
- Item-Duplikate.
- QR-Code-Erzeugung.
- QR-Code-Scanning.
- QR-Code-Import.
- Gegenangebote.
- Trade-Bestätigung.
- Abgelaufene Angebote.
- Wiederholte Trade-IDs.
- Fehlerhafte QR-Daten.
- Inventar-Export.
- Inventar-Import.
- Mobile Darstellung.
- Desktop Darstellung.
- Performance auf schwächeren Geräten.

Teste den QR-Handel mit zwei getrennten App-Installationen beziehungsweise zwei unterschiedlichen Geräten.

Teste insbesondere:

- Ein vollständiger Tausch.
- Ein abgebrochener Tausch.
- Ein abgelaufenes Angebot.
- Ein mehrfach gescannter QR-Code.
- Ein manipuliertes Angebot.
- Ein Item, das im lokalen Inventar nicht existiert.
- Ein Item, das bereits in einem anderen offenen Angebot gesperrt ist.

Behebe alle Fehler, die durch deine Änderungen entstehen.

Verändere keine bestehenden Funktionen nur deshalb, weil eine Neuentwicklung einfacher wäre.

---

12. DEINE ARBEITSWEISE

Arbeite in dieser Reihenfolge:

PHASE 1 – ANALYSE

- Repository vollständig untersuchen.
- Architektur verstehen.
- Vorhandene Funktionen dokumentieren.
- Tech-Stack feststellen.
- Lokale Speicherstruktur prüfen.
- Bestehende Navigation analysieren.
- Risiken und notwendige Änderungen identifizieren.

PHASE 2 – PLANUNG

- Integrationsplan erstellen.
- Neue Komponenten festlegen.
- Lokale Datenstrukturen planen.
- Asset-Integration planen.
- Animations- und Soundarchitektur planen.
- QR-Trading-Ablauf planen.
- Notwendige Abhängigkeiten prüfen.

PHASE 3 – IMPLEMENTIERUNG

1. Item-System.
2. Lokale Datenspeicherung.
3. Daily Chest.
4. Case-Opening-Animation.
5. Sounddesign.
6. Inventory.
7. Collection.
8. QR-Code-Erzeugung und Scanner.
9. Trade-Angebote und Gegenangebote.
10. Lokale Trade-Verarbeitung.
11. Datenexport und Backup.

PHASE 4 – TESTING

- Alle Funktionen testen.
- Bestehende Funktionen erneut testen.
- Performance überprüfen.
- QR-Handel mit zwei Geräten testen.
- Fehler beheben.

PHASE 5 – ABSCHLUSS

- Änderungen dokumentieren.
- Neue lokale Datenstrukturen dokumentieren.
- Lizenzinformationen dokumentieren.
- Neue Assets auflisten.
- Bekannte Einschränkungen nennen.
- Eine Zusammenfassung aller vorgenommenen Änderungen liefern.

---

13. ABSOLUTE PRIORITÄTEN

Die folgenden Punkte haben höchste Priorität:

1. Die bestehende App darf nicht beschädigt werden.
2. Keine laufenden Kosten.
3. Kein eigener Server und kein Backend.
4. Alle Spielerdaten bleiben lokal.
5. Das Case-Opening muss sich extrem hochwertig anfühlen.
6. Animationen und Soundeffekte müssen perfekt synchro
