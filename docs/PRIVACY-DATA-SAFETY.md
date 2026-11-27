# LinkPilot – Privacy, Data Safety und Play-Store-Prüfung

**Prüfstand:** 2026-11-27  
**Ergebnis:** Technische Bestandsaufnahme erstellt; keine rechtliche oder Google-Play-Freigabe.

## 1. Im Repository belegte technische Fakten

| Bereich | Beobachtung | Quelle |
| --- | --- | --- |
| Netzwerk | `INTERNET` und `ACCESS_NETWORK_STATE` sind deklariert | `app/src/main/AndroidManifest.xml` |
| Transport | Cleartext-Traffic ist deaktiviert | `app/src/main/AndroidManifest.xml` |
| Android Backup | `allowBackup=false` | `app/src/main/AndroidManifest.xml` |
| API-Zugang | Der API-Key wird für Requests im Header `X-Api-Key` an die konfigurierte Shlink-Instanz gesendet | Data-Repository / Connection-Tester |
| Credential-Speicherung | API-Key-Payload wird AES-GCM-verschlüsselt; Schlüssel liegt im Android Keystore; Profil-ID wird als AAD gebunden | `AndroidKeyStoreCredentialVault.kt` |
| Fehlerdaten | API-Key wird aus Problem-Details entfernt, bevor strukturierte Fehlerwerte exponiert werden | `RetrofitShortUrlRepository.kt` |
| Redirects | API-Clients folgen HTTP- und HTTPS-Redirects nicht automatisch | Retrofit-Repositories / Connection-Tester |

## 2. Daten, die bei der Nutzung verarbeitet werden

- Vom Nutzer eingegebene Shlink-Server-URL und Profilbezeichnung.
- Shlink-API-Key: lokal verschlüsselt gespeichert und für authentifizierte API-Aufrufe an genau die konfigurierte Server-URL übermittelt.
- Von der Shlink-Instanz gelieferte Short-URL-Daten, Tags, Domains, Metadaten und Besuchszahlen.
- Vom Nutzer erstellte oder bearbeitete Ziel-URLs, Slugs, Titel und Tags.

Die konkrete Datenverarbeitung auf der selbst gewählten Shlink-Instanz unterliegt zusätzlich deren Betreiber und Datenschutzinformationen.

## 3. Vor Play-Store-Veröffentlichung zwingend zu klären

- Datenschutzrichtlinie mit Betreiber-/Kontaktangaben, Zweck, Rechtsgrundlage, Speicherdauer, Empfängern und Betroffenenrechten veröffentlichen.
- Prüfen, ob die App Daten an Entwickler-/Drittanbieter-Systeme übermittelt (einschließlich Crash-Reporting, Analytics, Logging oder externe Bibliotheken). Nur durch Dependency- und Laufzeitprüfung abschließen.
- Google-Play-Data-Safety-Angaben für alle tatsächlich erhobenen, geteilten und lokal verarbeiteten Daten konsistent ausfüllen.
- Lösch-/Exportmöglichkeiten und Verhalten bei Profil-/Credential-Löschung nachvollziehbar beschreiben.
- Zielgruppen-/Content-Rating, Berechtigungen, Store-Listing, Supportkontakt und Datenschutz-URL ergänzen.
- Play App Signing und Upload-Key-Prozess finalisieren.
- Datenschutzhinweise und Data-Safety-Angaben durch den verantwortlichen Betreiber rechtlich/fachlich bestätigen.

## 4. Status und Einschränkungen

Diese Datei ist eine technische Inventur aus Repository-Artefakten, keine vollständige Datenschutz-Folgenabschätzung und keine Rechtsberatung. Aus den Manifest- und Quellcodebefunden allein lässt sich keine Google-Play-Data-Safety-Erklärung abschließend ableiten.

**Release-Gate:** offen, bis Datenflüsse einschließlich aller Abhängigkeiten geprüft, Datenschutzrichtlinie veröffentlicht und Play-Console-Angaben vom Betreiber bestätigt wurden.
