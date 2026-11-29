# GitHub-Updates

Die App prüft beim Öffnen der Startseite und auf Wunsch manuell das neueste öffentliche GitHub Release. Der Download läuft im Browser, die Installation über Android. Android erzwingt Paketname und gleiche Signatur. Eine direkte In-App-Installation, Prüfsummenprüfung durch die App und Play-Routing sind noch nicht implementiert.

## Signierung

Einmalig einen PKCS12-Schlüssel mit Alias meiworkout erzeugen und dauerhaft sicher sichern. GitHub Actions Secret MEIWORKOUT_SIGNING_JSON ist ein JSON-Objekt mit alias (meiworkout), password und keystore (Base64 der PKCS12-Datei). Niemals Schlüssel oder Passwort committen. Die Signatur muss für alle folgenden Veröffentlichungen gleich bleiben.

CI baut auf PRs Debug-APKs. Nur ein Push auf main mit [release] im Commit veröffentlicht nach erfolgreichem Build eine signierte APK und SHA-256-Datei. Ohne Secret schlägt der Release-Job bewusst fehl. Die bisherige Debug-Installation kann eine andere Signatur haben; vor einem notwendigen Wechsel Daten sichern (Export ist noch nicht vorhanden).
