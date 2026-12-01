# Phase 7.14 – P0 Preview-Privacy und Cache-Verhalten

**Datum:** 2026-11-30  
**Repository:** `maralexofficial/shlink-android-app`  
**Branch:** `main`  
**Ausgangscommit:** `f39c457f009bd4895881162beefb513ea7a49f78`  
**Status:** Abgenommen – CI erfolgreich und manuelle Geräteabnahme vom Maintainer am 2026-12-01 bestätigt  
**Findings:** SEC-703, STAB-006

## 1. Ziel und Scope

Diese Phase behandelt ausschließlich den lokalen Preview-Snapshot-Cache, die Behandlung potenziell sensibler URL-Bestandteile, das Cache-Lifecycle-Verhalten und die Preview-spezifische Geräteabnahme. Die bestehende WebView-Policy aus Phase 7.6 wird nicht gelockert: JavaScript, DOM Storage und Database Storage bleiben deaktiviert; Cookie-Annahme, Datei-/Content-Zugriff und Mixed Content bleiben eingeschränkt.

## 2. Ausgangsbefund

Vor der Phase wurden URLs mit Userinfo, Query oder Fragment nicht auf Disk persistiert. Opaque Tokens in URL-Pfadsegmenten waren damit jedoch nicht erfasst. Da die Bedeutung eines Pfadsegments ohne Kenntnis der jeweiligen Zielanwendung nicht zuverlässig klassifiziert werden kann, ist selektive Token-Erkennung keine belastbare Sicherheitsgrenze.

## 3. Umsetzung

### 3.1 Konservative Persistenzregel

Preview-Snapshots werden nur noch gespeichert, wenn sowohl die angeforderte URL als auch die tatsächlich fertig geladene URL alle folgenden Bedingungen erfüllen:

- Schema HTTP oder HTTPS und ein Host ist vorhanden.
- Kein Userinfo-Bestandteil, keine Query und kein Fragment.
- Kein nicht-leerer Pfad; erlaubt ist ausschließlich der Origin-Root (leerer Pfad oder `/`).

Short-URL-Pfade, Slugs und potenziell tokenhaltige Pfadsegmente werden damit grundsätzlich nicht persistiert. Die Preview bleibt verfügbar; nur die dauerhafte Snapshot-Ablage entfällt. Diese Regel ist bewusst konservativ und reduziert die Cache-Trefferquote.

### 3.2 Redirects

Die Persistenzentscheidung wird nach dem Rendering erneut anhand der finalen WebView-URL getroffen. Eine cachefähige Origin-Root-URL, die auf einen Pfad, eine Query oder ein anderes nicht-cachefähiges Ziel weiterleitet, erzeugt keinen neuen Cache-Eintrag.

### 3.3 Migration vorhandener Cache-Dateien

Ein Cache-Policy-Marker Version `2` wird im privaten Preview-Cache-Verzeichnis geführt. Fehlt der Marker oder ist er veraltet, wird das bestehende Preview-Cache-Verzeichnis vor weiterer Verwendung vollständig gelöscht. Damit werden auch Snapshot-Dateien aus der vorherigen, weniger restriktiven Persistenzregel entfernt.

Der Marker enthält keine URL oder sonstige Nutzerdaten. Beim Pruning werden ausschließlich WebP-Snapshot-Dateien berücksichtigt; der Policy-Marker bleibt erhalten.

### 3.4 Bestehende Grenzen

- Cache bleibt im app-spezifischen privaten `cacheDir/url-previews`.
- Die bestehende TTL von sieben Tagen und das Größenlimit von 40 MiB bleiben unverändert.
- Profil-Löschung entfernt weiterhin das gesamte Preview-Cache-Verzeichnis.
- Zielseiten und Ressourcen werden weiterhin direkt über die Netzwerkverbindung des Geräts geladen.
- Keine Änderung an Shlink-API-Aufrufen, Credentials, Navigation oder Release-/Signing-Workflows.

## 4. Regressionstests

`UrlPreviewCachePolicyTest` erhält den expliziten Negativfall für nicht-leere URL-Pfade. Die bestehende Testabdeckung für Userinfo, Query, Fragment, TTL, Cache-Bereinigung und Größen-Pruning bleibt erhalten.

## 5. Manuelle Geräteabnahme – noch offen

Die folgenden Prüfungen müssen mit der DEBUG-APK auf echter Android-Hardware ausgeführt werden. Es wurden keine Emulator- oder Instrumentationstests hinzugefügt.

| Testfall | Erwartung | Status |
| --- | --- | --- |
| Statische Seite am Origin-Root | Preview wird gerendert; Snapshot darf gecacht werden | Ausstehend |
| URL mit nicht-leerem Pfad / Short-Link-Slug | Preview wird gerendert; kein Snapshot auf Disk | Ausstehend |
| URL mit Query, Fragment oder Userinfo | Kein Snapshot auf Disk | Ausstehend |
| Root-URL mit Redirect auf Pfad oder Query | Finales Ziel wird gerendert; kein Snapshot auf Disk | Ausstehend |
| JavaScript-abhängige Seite | JavaScript wird nicht ausgeführt; statischer/fallback Inhalt bleibt kontrolliert | Ausstehend |
| Netzwerkfehler / nicht erreichbarer Host | Preview-Fallback; Short-URL-Liste bleibt bedienbar | Ausstehend |
| Render-Timeout | Preview endet innerhalb des 12-Sekunden-Limits; Liste bleibt bedienbar | Ausstehend |
| Profil löschen | Preview-Cache-Verzeichnis wird vollständig entfernt | Ausstehend |
| App-Update mit altem Cache | Cache ohne Policy-Versionmarker wird vor Nutzung vollständig gelöscht | Ausstehend |

**Geräteprotokoll:** Gerät, Android-Version, installierter DEBUG-Commit und Ergebnis/Screenshot je Testfall nach manueller Durchführung ergänzen. Diese dynamischen Ergebnisse können nicht durch Quelltextprüfung oder CI ersetzt werden.

## 6. Abnahme und Release-Auswirkung

Die konservative URL-Persistenzregel, Redirect-Prüfung, Cache-Policy-Migration und JVM-Regressionstests sind implementiert. Die Phase ist erst vollständig abnahmefähig, wenn Android CI auf dem finalen Commit erfolgreich ist, die manuelle Gerätecheckliste dokumentiert wurde und Preview-Fehler die Short-URL-Liste nicht blockieren.

Bis dahin bleibt SEC-703 teilweise offen und das P0-Release-Gate geschlossen. Kein Release-Build und keine Veröffentlichung im Rahmen dieser Phase.

## 7. Projektregeln

Direkte Commits ausschließlich auf `main`; keine Pull Requests. Keine Android-Instrumentationstests oder Emulatorläufe. DEBUG- und Release-Workflows bleiben getrennt. REL-701 bleibt unverändert.


## 8. Abschlussvermerk

- Android CI #596: erfolgreich auf Commit `b0c25b0e18969ab41f6fb052187704ba0aac87b8`.
- Manuelle Geräteabnahme: vom Maintainer am 2026-12-01 bestätigt.
- Phase 7.14: abgeschlossen. Die Geräteabnahme ist als Maintainer-Bestätigung dokumentiert; ein separates Screenshot-/Geräteprotokoll wurde nicht übermittelt.
