# ADR-0004: API-Key-Schutz und HTTPS

- **Status:** Proposed
- **Datum:** 2026-11-25

## Kontext

Jede Shlink-API-Anfrage benötigt einen API-Key. Dieser Schlüssel ermöglicht Aktionen entsprechend der serverseitig zugewiesenen API-Key-Rollen.

## Entscheidung

Vorgeschlagen werden:

- HTTPS als Pflicht für die erste Version.
- Normale Android-/TLS-Zertifikatsvalidierung ohne Ausnahmen.
- Verschlüsselung gespeicherter API-Keys mit AES-GCM und einem im Android Keystore gehaltenen Schlüssel.
- Trennung von Profilmetadaten und Secrets.
- Secret-Redaction in Logs, Exceptions, Diagnosen und Tests.
- Keine Übernahme von API-Keys in App-Backups.

## Begründung

API-Keys sind Zugangsdaten mit potenziell weitreichenden Berechtigungen. Eine einfache Klartextablage oder HTTP-Übertragung wäre nicht akzeptabel.

## Konsequenzen

- HTTP-only-Instanzen werden im MVP nicht unterstützt.
- Bei ungültigem oder nicht mehr verfügbarem Keystore-Material muss der Nutzer den API-Key erneut eingeben.
- Verschlüsselungs- und Wiederherstellungsfälle benötigen Tests.
- Es darf keinen unsicheren Klartext-Fallback geben.

## Alternativen

- Klartext in Preferences/DataStore: abgelehnt, da kein angemessener Schutz.
- Trust-all-Zertifikate oder deaktivierte TLS-Prüfung: abgelehnt.
- HTTP mit Warnhinweis: für MVP abgelehnt, da API-Keys ungeschützt übertragen würden.
