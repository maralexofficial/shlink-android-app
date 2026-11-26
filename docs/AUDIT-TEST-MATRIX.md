# LinkPilot – Audit-Testmatrix

**Stand:** 2026-11-26  
**Status:** Teilweise implementiert. Unit-Tests sind Bestandteil der CI; Android-Instrumentationstests wurden ergänzt, aber noch nicht ausgeführt.

| Finding / Bereich | Testfall | Erwartetes Ergebnis | Testebene |
| --- | --- | --- | --- |
| ARC-001 | HTTP 401/403/404/409/422/429/5xx | Domain-/App-Fehler korrekt gemappt; ViewModel kennt Data-Exception nicht | Unit |
| ARC-001 | unbekannter API-/Transportfehler | generischer, sicherer UI-Fehler ohne Implementierungsdetails | Unit |
| ARC-002 | zwei Save-Aufrufe unmittelbar nacheinander | genau ein Test- und Save-Vorgang | Coroutine Unit |
| ARC-002 | Save schlägt fehl oder wird abgebrochen | Saving-Lock wird freigegeben | Coroutine Unit |
| ARC-003 | Profil A Request langsam, danach Profil B aktiv | verspätete A-Antwort überschreibt B-State nicht | Coroutine Unit |
| ARC-003 | Metadaten-Requests schnell nacheinander | nur aktuellste Generation aktualisiert State | Coroutine Unit |
| ARC-005 | gültige HTTP-/HTTPS-Ziel-URL | Domain-Use-Case akzeptiert Eingabe | Domain Unit |
| ARC-005 | fehlendes Schema/Host, ungültige URI, javascript:/file: | Domain-Use-Case lehnt Eingabe ab | Domain Unit |
| ARC-006 | wiederholte Requests desselben Profils | Client-/Service-Wiederverwendung | Data Unit |
| ARC-006 | verschiedene Profile mit unterschiedlichen API-Keys | Header bleiben strikt profilgebunden | MockWebServer |
| ARC-006 | Key-/URL-Update oder Profil-Löschung | Cache wird invalidiert; alte Credentials nicht weiterverwendet | Data Unit |
| ARC-007 | Theme-API | Parameter und tatsächliches Scheme stimmen überein | Unit/Compose |
| ARC-008 | Ressourcenprüfung | alle sichtbaren UI-Texte in Deutsch und Englisch vorhanden | Build/Static |
| SEC-001 | ungültiges Base64 | kontrollierter CredentialUnavailableException | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-001 | Payload kürzer/gleich IV-Länge | kontrollierter CredentialUnavailableException | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-001 | falsche Profil-ID/AAD oder veränderter GCM-Tag | Entschlüsselung schlägt kontrolliert fehl | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-001 | gültiger Ciphertext | Roundtrip liefert exakt ursprünglichen Key | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-002 | State-Holder nach Secret-Eingabe leeren | State enthält anschließend leeren String | Unit – ergänzt |
| SEC-002 | Editor-Abbruch und erfolgreicher Save schließen | zentrale Close-Funktion leert vor Dialog-Schluss | Code Review; Gerätetest ausstehend |
| SEC-003 | Profil speichern/lesen/löschen | Secret wird korrekt verschlüsselt, erhalten bzw. entfernt | Android Instrumentation – ergänzt, Ausführung ausstehend |
| SEC-003 | fehlender Keystore-Key | CredentialUnavailableException, kein Crash | Manuell/Instrumentation – offen |
| Security | HTTP/cleartext-Profil | Profilvalidierung lehnt ab | Domain Unit |
| Security | Redirect-Antwort des Servers | Client folgt Redirect nicht; API-Key wird nicht weitergeleitet | MockWebServer |
| Security | Health-Check | kein API-Key-Header am Health-Endpunkt | MockWebServer |
| Security | Backup-Konfiguration | keine App-Daten werden durch Android Auto Backup gesichert | Manifest/Device |
| Security | WebView-Vorschau | keine Datei-/Content-Zugriffe, kein Mixed Content, keine JS-Bridge, nur HTTP(S)-Top-Level-Navigation | Code Review/Device |
| Phase 3 | Paging und Filterkombinationen | korrekte Datenmenge/Reihenfolge/Seitenmetadaten | MockWebServer |
| Phase 3 | fehlerhafte/partielle JSON-Antwort | kontrollierter Fehler, keine App-Abstürze | MockWebServer |
| Phase 5 | Profilwechsel während Request/Mutation | kein Cross-Profile-State oder Credential-Leak | Coroutine/MockWebServer |
| Phase 6 | CI Pipeline | `./gradlew --no-daemon test lint assembleDebug` erfolgreich | GitHub Actions |
| Phase 6 | Instrumentation | Keystore-/UI-Sonderfälle auf echtem Gerät | Manuell |

## Ausführungsregeln

- Tests werden erst nach Implementierungsfreigabe als umgesetzt markiert.
- CI-Tests sind von manuellen Gerätetests zu unterscheiden.
- Fehlgeschlagene Tests erzeugen Findings oder blockieren die Schließung des zugehörigen Findings.
- Keine Emulator-Pflicht in der bestehenden CI-Strategie.
undefined