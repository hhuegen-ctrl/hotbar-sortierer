package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import java.util.*;
/** Was ist neu: die letzten Versionen in kurzen Sätzen. */
class News extends Panel {
    record Ver(String v, String... text) {}
    static final List<Ver> ALL = List.of(
        new Ver("1.39.0", "1000 Traps zum Aussuchen: Flat Ground, Sand, Stun, Dripstone, Knockback und mehr", "200 Bases und 500 andere Bauten mit Bild, Suche und Favoriten", "Fläche markieren: Die Mod zeigt, welche Traps dort am besten passen", "Blaue Felder im Bauplan: Hier musst du graben", "Neue Oberkategorie Traps im Menü"),
        new Ver("1.38.0", "Aufnahme: filmen, die besten Stellen schneiden lassen, mit Spielton und Musik", "Kurzvideos hochkant für Shorts und TikTok", "Koordinaten zeigen im Video jede Sekunde andere Zahlen", "Drei neue Musikstücke: Sieg, Drift und Trap", "Baupläne: 9 fertige Fallen und Bauten, eigene Pläne, .litematic laden, Materialliste", "Orbital-Kanone als Item in deinen eigenen Welten"),
        new Ver("1.37.0", "Hüte, Flügel, Heiligenschein, Fußspuren und Name in Farbe, Freunde sehen es auch", "Tänze und Foto-Posen", "Rüstung mit Verzierungen anprobieren, Schild bemalen", "Skin-Regal, Zufalls-Skins, Teile mischen und Farben tauschen", "Umhänge speichern, verschenken und bewegen lassen", "Lexikon für alle Items und Monster, auf Deutsch", "Schnell-Rad auf Taste R", "Stoppuhr, Aufgaben, Kalender, Rechner, Würfel, Zeitkapsel und Jahres-Rückblick", "Favoriten im Menü, Controller, Roboter und ein Geheimnis"),
        new Ver("1.36.0", "7 neue Designs: Weltraum, Unterwasser, Kirschblüte, Halloween, Weihnachten, Pixel-Retro, Gold und Schwarz", "Design nach Uhrzeit, je Server oder als Geschenk an Freunde", "Heller Modus, eckige Knöpfe, größere Schrift, eigener Mauszeiger und eigenes Hintergrundbild", "Schnee, Blätter und Sterne im Menü", "FPS-Boost KAMPF, einfachere Explosionen, weniger Tiere in der Ferne", "Kurven für Ping, FPS und Startzeit, dazu ein Verbindungs-Test", "Übersicht deiner Mods mit Warnung vor verbotenen", "Einstellungen sichern, alte Version zurückholen, Fehler-Bericht"),
        new Ver("1.35.0", "Orbital-Kanone mit Nuke Shot und Stab Shot", "Kämpfe gegen bis zu 1000 Gegner", "Karten bis zu dreimal so groß", "Shulker auch in der Ender-Truhe füllen, Crystal-Shulker mit allem drin", "20 neue Warnungen, jede mit eigenem Ton, dazu stumm schalten und Verlauf", "Kampf-Modus: blendet alles Unwichtige aus", "Eigene Kategorie für dein SMP", "Waypoints mit Ordnern und Favoriten", "Runde Minimap", "Kameras: Zoom, Gruppen, Zeitraffer, Besucher-Bilder und grüne Nachtsicht"),
        new Ver("1.34.0", "16 Karten für die Arena, dazu Größe, Nacht, Regen und Gewitter", "Eigene Arenen und die Lobby selbst bauen", "Ab 15 Gegnern werden die Wellen stärker: Netherite, Totems, Crystals und Bosse", "Kampf-Wiederholung, auch in Zeitlupe", "Parkour, Wind-Charge-Parkour und Minigolf", "Kits an Freunde schicken", "Zuschauer, Leinwand, Feuerwerk und Ehrenhalle"),
        new Ver("1.33.0", "Vor jeder neuen Welle wird die ganze Arena repariert", "Du kannst jetzt bis zum Bedrock runter und dort bleiben"),
        new Ver("1.32.0", "Shulker im Kit-Bau füllen: anklicken, dann „Shulker füllen“", "Jedes Kit hat seine eigene Ender-Truhe", "Fertig gefüllt: Totem-, Crystal- und Wind-Shulker"),
        new Ver("1.31.0", "Trainingswelt mit Lobby: dort wählst du Kit, Kampf und Übungen", "8 fertige Kits, zum Beispiel Mace mit vielen Wind-Charges", "Kit 1 bis Kit 5 selbst bauen, wie im Kreativmenü mit allen Items", "Verzauberungen dafür schaltest du einfach an und aus", "Totems retten dich in der Arena jetzt richtig", "Nach jedem Kampf geht es zurück in die Lobby", "Das Stadion hat jetzt Gras, darunter Erde und Stein"),
        new Ver("1.30.0", "Kampf und Training: eigene Arena-Welt mit Bots, Armeen und Wellen", "Übungen für Perlen, Bogen, Schild und Crystals, dazu Aufwärmen", "Notizen zu Gegnern, Revanche-Liste, Kurve, Wochenziel und Kampf-Berichte", "Checkliste vor dem Duell, Kit-Bild und Lieblings-Taktiken", "Playlisten, Songtitel, weiches Überblenden und Wellen zur Musik", "Regengeräusche, Lautstärke-Profile, Trommel-Spiel, Ton für Freunde", "Banner-Editor mit Anleitung und Uhrzeit aus der Minecraft-Welt", "FPS-Bericht, Hinweis auf bessere Rüstung, Tageslimit für DonutSMP", "Alle Waypoints auf einmal mit Freunden teilen"),
        new Ver("1.29.0", "Kameras laufen viel flüssiger", "Minimap, Combo-Zähler, Klick-Test und Ränge", "Farb-Helfer, Maßband, Nether-Rechner und deine Welt in 3D", "Redstone-Spickzettel, Verzauberungs-Helfer und Brau-Anleitung", "Umhang malen und Hotbar im Design"),
        new Ver("1.27.0", "Kameras haben eine eigene Kategorie", "Klick-Animation nur noch in den Menüs der Mod"),
        new Ver("1.26.0", "Kameras: überall ein Bild, mit der Drohne aufstellen, eigenes Fenster"),
        new Ver("1.25.0", "Bis zu 10 Kameras aufstellen und ansehen"),
        new Ver("1.24.0", "Kill-Effekt, eigene Töne, Notizblock, Wecker und Gruppen-Timer", "Einkaufsliste für Farmen"),
        new Ver("1.23.0", "Kisten-Sucher mit Weg, Skin-Editor in 3D und neue Designs"));
    static boolean fresh() { return !Update.version().equals(Config.get().seenNews) && ALL.get(0).v.equals(Update.version()); }
    private float off, target; private int total; News(Screen p) { super(p, "Was ist neu?", 380, 262); }
    @Override protected void init() { pw = Math.min(380, width - 8); ph = Math.min(262, height - 4); place(); Config c = Config.get(); if (!c.seenNews.equals(Update.version())) { c.seenNews = Update.version(); Config.save(); } addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Alles klar", this::onClose).accent()); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { target = Mth.clamp(target - (float) v * 26, 0, Math.max(0, total - (ph - 60))); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); off += (target - off) * .25f; int top = py + 29, h = ph - 60, y = top - Math.round(off), y0 = y; g.enableScissor(px + 1, top, px + pw - 1, top + h); boolean first = true;
        for (Ver v : ALL) { Draw.round(g, px + 12, y, font.width(v.v) + 12, 13, first ? Draw.dark() : 0xFF2A303A); g.drawString(font, v.v, px + 18, y + 3, 0xFFFFFFFF, false); if (first) g.drawString(font, "gerade installiert", px + 30 + font.width(v.v), y + 3, Draw.MUTED, false); y += 17; for (String s : v.text) { g.fill(px + 16, y + 3, px + 19, y + 6, Draw.ACCENT); for (var l : font.split(Component.literal(s), pw - 44)) { g.drawString(font, l, px + 25, y, first ? Draw.TEXT : 0xFFB4BBC5, false); y += 10; } y += 2; } y += 7; first = false; }
        g.disableScissor(); total = y - y0; if (total > h) { int n = Math.max(16, h * h / total), k = top + Math.round((h - n) * off / (total - h)); g.fill(px + pw - 6, top, px + pw - 4, top + h, 0x22FFFFFF); g.fillGradient(px + pw - 6, k, px + pw - 4, k + n, Draw.ACCENT, Draw.ACCENT2); }
    }
}
