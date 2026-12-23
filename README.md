# Schaf Klopper (Beta)

Tap-Game für Android: 60 Sekunden lang ein Cartoon Schaf verkloppen. Gezählt werden Schlagposition, Häufigkeit und Frequenz.

## Installieren

- **Handy und Tablet:** `Schaf-Klopper.apk` herunterladen und öffnen (ab Android 6)
- **PC:** `Schaf-Klopper-PC.html` herunterladen und im Browser öffnen

## Automatische Updates

Die App lädt `update.json` aus diesem Repo und installiert neue Versionen selbst. Sie nimmt nur Updates an, die mit dem Schlüssel der App signiert sind. Dafür muss das Repo öffentlich sein.

## Selbst bauen

Gebraucht werden `aapt`, `apksigner`, `zipalign`, `dalvik-exchange`, `libandroid-23-java`, ein JDK und `openssl` (alles in den Ubuntu Paketquellen).

```
export KEY_PASS=...   # Passwort des Schlüssels key.jks
bash build.sh         # baut Schaf-Klopper.apk
python3 update.py     # baut und signiert update.json
```

Für jedes Update `code`, `name` und `news` bei `VER` in `assets/index.html` anpassen. `key.jks` gehört nie ins Repo.
