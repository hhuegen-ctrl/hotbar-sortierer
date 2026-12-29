# Hotbar-Sortierer

Minecraft-Mod (Fabric, 1.21.11): sortiert die Hotbar per Taste nach selbst eingestellten Layouts.

- Menü öffnen: Taste **K** (in den Steuerungs-Einstellungen änderbar)
- 5 Layouts, jedes mit eigener einstellbarer Taste
- Aktualisiert sich beim Spielstart selbst (gilt nach dem nächsten Neustart)

## So funktioniert das Selbst-Update

Die Mod besteht aus zwei Teilen:

- **Launcher** (die Datei im `mods`-Ordner): fest, ändert sich nicht. Enthält eine Kopie des Kerns.
- **Kern** (`releases/1.21.11/core-<Version>.jar`): die eigentliche Mod. Der Launcher fragt beim Start
  `releases/1.21.11/update.json` ab. Ist dort eine neuere Version eingetragen, lädt er die Datei herunter,
  prüft die SHA-256-Prüfsumme und startet sie beim nächsten Spielstart.

Schutz: Eine Version mit falscher Prüfsumme wird verworfen. Stürzt eine Version beim Start ab,
wird sie markiert und nicht mehr benutzt, dann gilt wieder die eingebaute Version.

## Neue Version veröffentlichen

1. `core_version` in `source/gradle.properties` erhöhen und den Code ändern.
2. In `source/` mit `gradle build` bauen.
3. `source/core/build/libs/core-<Version>.jar` nach `releases/1.21.11/` kopieren.
4. `update.json` mit neuer Version, Dateiname und SHA-256 anpassen.

Wer in dieses Repository schreiben darf, kann den Code ändern, den alle Spieler automatisch laden.
Darum das GitHub-Konto mit Zwei-Faktor-Anmeldung schützen.
