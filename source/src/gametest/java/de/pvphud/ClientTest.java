package de.pvphud;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
public class ClientTest implements FabricClientGameTest {
    static void check(boolean b, String s) { if (!b) throw new AssertionError(s); PvpMod.LOG.info("TEST OK: {}", s); }
    /** Konto-Schlüssel, unterschrieben wie von Mojang. */
    static net.minecraft.world.entity.player.ProfileKeyPair acc(java.security.KeyPair mojang, java.security.KeyPair k, java.util.UUID id, int hours) throws java.security.GeneralSecurityException {
        var ex = java.time.Instant.ofEpochMilli(System.currentTimeMillis() + hours * 3600_000L); byte[] e = k.getPublic().getEncoded(); var b = java.nio.ByteBuffer.allocate(24 + e.length).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).putLong(ex.toEpochMilli()).put(e); var s = java.security.Signature.getInstance("SHA1withRSA"); s.initSign(mojang.getPrivate()); s.update(b.array());
        return new net.minecraft.world.entity.player.ProfileKeyPair(k.getPrivate(), new net.minecraft.world.entity.player.ProfilePublicKey(new net.minecraft.world.entity.player.ProfilePublicKey.Data(ex, k.getPublic(), s.sign())), ex);
    }
    static void sinkClear(net.minecraft.client.Minecraft mc) { Smp.DONUT.knobs().homes.clear(); Smp.DONUT.knobs().own.clear(); }
    static int step(int[] s) { return Math.min(26, (sz2(s) - 72) / 10); }
    static int sz2(int[] s) { return Math.min(290, s[1] - 6); }
    public void runTest(ClientGameTestContext c) {
        var in = c.getInput();
        c.runOnClient(mc -> { mc.options.guiScale().set(3); mc.options.renderDistance().set(5); mc.options.simulationDistance().set(5); mc.options.menuBackgroundBlurriness().set(0); mc.getWindow().setWindowed(320, 180); });
        try (var w = c.worldBuilder().create()) {
            var sv = w.getServer();
            for (String s : new String[]{"time set noon","difficulty easy","gamemode survival @a","fill -8 -60 6 8 -55 6 stone","setblock 0 -59 5 gold_block","setblock 3 -60 5 diamond_block","tp @a 0.5 -60 -3.5 0 5",
                "item replace entity @a armor.head with diamond_helmet[damage=100]","item replace entity @a armor.chest with elytra[damage=300]","item replace entity @a armor.legs with netherite_leggings","item replace entity @a armor.feet with iron_boots[damage=185]",
                "item replace entity @a weapon.mainhand with netherite_sword[damage=531]","item replace entity @a weapon.offhand with totem_of_undying","give @a totem_of_undying 4","give @a end_crystal 64","give @a golden_apple 12","effect give @a hunger 6 40"}) sv.runCommand(s);
            c.waitTicks(200); c.runOnClient(mc -> mc.getWindow().setWindowed(1280, 800)); c.waitTicks(10);
            sv.runCommand("execute as @a run damage @s 14"); c.waitTicks(45);
            shot(c, "01_hud_an");
            c.runOnClient(mc -> { mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.FPS, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON); mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON);
                check(mc.getDebugOverlay().showDebugScreen(), "FPS dauerhaft an wie beim Nutzer"); check(PvpHud.active(), "Anzeige trotzdem aktiv"); }); c.waitTicks(3); shot(c, "00_mit_fps");
            c.runOnClient(mc -> mc.debugEntries.setOverlayVisible(true)); c.waitTicks(3); shot(c, "00b_f3"); c.runOnClient(mc -> mc.debugEntries.setOverlayVisible(false)); c.waitTicks(2);
            c.runOnClient(mc -> check(PvpHud.count(mc.player, mc.player.getOffhandItem()) == 5, "Totems gezählt"));
            in.pressKey(GLFW.GLFW_KEY_J); c.waitTicks(5); shot(c, "02_menue");
            check(PvpHud.heartText(10).equals("5") && PvpHud.heartText(9).equals("4.5") && PvpHud.heartText(.3f).equals("0.5") && PvpHud.heartText(20).equals("10"), "10 Leben = 5 Herzen");
            check(PvpHud.redTarget(8, 4) == 0 && PvpHud.redTarget(7.5f, 4) > 0 && PvpHud.redTarget(2, 4) > PvpHud.redTarget(6, 4) && PvpHud.redTarget(2, 0) == 0, "Rot erst unter 4 Herzen, bei weniger stärker");
            c.runOnClient(mc -> mc.setScreen(null)); for (float hp : new float[]{8, 7, 2}) { c.runOnClient(mc -> mc.player.setHealth(hp)); float keep = hp; sv.runOnServer(m -> m.getPlayerList().getPlayers().get(0).setHealth(keep)); c.waitTicks(25); shot(c, "40_rot_" + (int) hp); }
            sv.runOnServer(m -> m.getPlayerList().getPlayers().get(0).setHealth(7)); c.waitTicks(10);
            sv.runCommand("effect give @a absorption 60 0"); c.waitTicks(8); shot(c, "31_gross"); c.runOnClient(mc -> Config.get().hearts = 1); shot(c, "32_klein"); c.runOnClient(mc -> { Config.get().hearts = 2; check(PvpHud.showNumber(), "Großes Herz da"); Config.get().hud = false; check(!PvpHud.showNumber(), "PvP-Anzeige aus: großes Herz auch weg"); }); shot(c, "33_hud_aus"); c.runOnClient(mc -> { Config.get().hud = true; check(PvpHud.showNumber(), "PvP-Anzeige an: Herz wieder da"); }); sv.runCommand("effect clear @a absorption"); c.waitTicks(3);
            for (int k = 0; k < 10; k++) { int q = k; c.runOnClient(mc -> { MenuScreen.open = q; mc.setScreen(new MenuScreen()); }); c.waitTicks(4); shot(c, "30_menue_" + k); }
            c.runOnClient(mc -> { MenuScreen.open = 0; Config.get().ping = Config.get().facing = Config.get().clock = true; mc.setScreen(new MenuScreen()); }); c.waitTicks(3);
            double gs = c.computeOnClient(mc -> (double) mc.getWindow().getGuiScale()); int[] sz = c.computeOnClient(mc -> new int[]{mc.screen.width, mc.screen.height});
            int mpx = (sz[0] - Math.min(420, sz[0] - 8)) / 2, mpy = Math.max(2, (sz[1] - Math.min(290, sz[1] - 6)) / 2), cx = mpx + 200;
            tap(c, gs, cx, mpy + 46 + 8); c.waitTicks(4); c.runOnClient(mc -> check(Config.get().closed.contains("PvP-Anzeige/Leben"), "Untergruppe zugeklappt")); shot(c, "34_zu"); tap(c, gs, cx, mpy + 46 + 8); c.runOnClient(mc -> check(Config.get().closed.isEmpty(), "Untergruppe aufgeklappt"));
            tap(c, gs, mpx + 40, mpy + 47 + step(sz) + 8); c.runOnClient(mc -> check(MenuScreen.open == 1, "Klick öffnet Obergruppe Waypoints"));
            boolean lab = c.computeOnClient(mc -> Config.get().labels); tap(c, gs, cx, mpy + 46 + 18 + 56 + 10); c.runOnClient(mc -> check(Config.get().labels != lab, "Klick auf Karte schaltet um")); tap(c, gs, cx, mpy + 46 + 18 + 56 + 10);
            tap(c, gs, mpx + 50, mpy + 34); in.typeChars("jap"); c.waitTicks(2); c.runOnClient(mc -> check(mc.screen instanceof MenuScreen, "J in der Suche schließt nicht")); for (int i = 0; i < 3; i++) in.pressKey(GLFW.GLFW_KEY_BACKSPACE); in.typeChars("freund"); c.waitTicks(4); shot(c, "35_suche"); in.pressKey(GLFW.GLFW_KEY_ESCAPE); c.waitTicks(2); c.runOnClient(mc -> check(mc.screen instanceof MenuScreen, "ESC leert erst die Suche"));
            tap(c, gs, mpx + 40, mpy + 47 + 9 * step(sz) + 8); tap(c, gs, cx, mpy + 46 + 18 + 56 + 10); in.pressKey(GLFW.GLFW_KEY_O); c.waitTicks(2); c.runOnClient(mc -> check(PvpMod.name(PvpMod.WP).equals("O"), "Taste geändert")); tap(c, gs, cx, mpy + 46 + 18 + 56 + 10); in.pressKey(GLFW.GLFW_KEY_U); c.waitTicks(2); c.runOnClient(mc -> check(PvpMod.name(PvpMod.WP).equals("U"), "Taste zurück"));
            c.waitTicks(20); c.runOnClient(mc -> check(Music.playing() && Music.current().equals("neon"), "Musik passend zum Design läuft im Menü"));
            c.runOnClient(mc -> { MenuScreen.open = 8; mc.setScreen(new MenuScreen()); }); c.waitTicks(10);
            for (int k = 0; k < 8; k++) { int q = k; c.runOnClient(mc -> Look.set(q)); c.waitTicks(6); shot(c, "80_design_" + k); }
            c.waitTicks(5); tap(c, gs, cx, mpy + 46 + 18 + 28 * 2 + 10); c.runOnClient(mc -> check(Look.index() == 2, "Klick auf Karte wählt Design Inferno")); c.waitTicks(30); c.runOnClient(mc -> check(Music.playing() && Music.current().equals("feuer"), "Musik wechselt mit"));
            tap(c, gs, mpx + 83, mpy + sz2(sz) - 14); c.runOnClient(mc -> check(Look.index() == 3, "Pfeil unten schaltet weiter")); tap(c, gs, mpx + 13, mpy + sz2(sz) - 14); tap(c, gs, mpx + 13, mpy + sz2(sz) - 14); c.runOnClient(mc -> check(Look.index() == 1, "Pfeil unten schaltet zurück"));
            tap(c, gs, mpx + 99, mpy + sz2(sz) - 14); c.waitTicks(30); c.runOnClient(mc -> check(!Music.playing() && Config.get().music == 0, "Note schaltet Musik aus")); shot(c, "81_stumm"); tap(c, gs, mpx + 99, mpy + sz2(sz) - 14); c.waitTicks(10); c.runOnClient(mc -> check(Music.playing(), "Note schaltet Musik an"));
            c.runOnClient(mc -> mc.setScreen(new FriendsScreen(mc.screen))); c.waitTicks(10); c.runOnClient(mc -> check(Music.playing(), "Musik läuft im Freunde-Menü weiter")); c.runOnClient(mc -> mc.setScreen(null)); c.waitTicks(30); c.runOnClient(mc -> check(!Music.playing(), "Im Spiel ist die Musik aus"));
            c.runOnClient(mc -> Config.get().musicGame = true); c.waitTicks(30); c.runOnClient(mc -> { check(mc.screen == null && Music.playing() && Music.level(mc) == 20, "Eingeschaltet läuft sie auch im Spiel, aber leise"); MenuScreen.open = 8; Config.get().closed.add("Aussehen/Designs"); mc.setScreen(new MenuScreen()); }); c.waitTicks(14); shot(c, "84_musik"); String tr = c.computeOnClient(mc -> { check(Music.playing() && Music.level(mc) == 40, "Im Menü gilt die andere Lautstärke"); return Music.current(); });
            c.runOnClient(mc -> mc.setScreen(null)); c.waitTicks(20); c.runOnClient(mc -> { check(Music.playing() && Music.current().equals(tr), "Menü zu: dasselbe Stück läuft weiter"); Config.get().closed.remove("Aussehen/Designs"); Config.get().music = 0; }); c.waitTicks(30); c.runOnClient(mc -> { check(!Music.playing(), "Musik AUS gilt auch im Spiel"); Config.get().music = 1; Config.get().musicGame = false; });
            // DonutSMP und HugoSMP
            check(Smp.DONUT.match("play.donutsmp.net:25565") && Smp.DONUT.match("donutsmp.net") && Smp.HUGO.match("hugosmp.net") && !Smp.DONUT.match("hugosmp.net") && !Smp.DONUT.match("notdonutsmp.net") && !Smp.HUGO.match(null), "Server richtig erkannt");
            check(Smp.check("login abc") != null && Smp.check("rtp") == null && Smp.check("") != null, "Keine Passwörter als Knopf");
            var cmds = new java.util.ArrayList<String>(); int rtp = mpy + 46 + 18 + 10; c.runOnClient(mc -> { Smp.sink = cmds::add; MenuScreen.open = 4; mc.setScreen(new MenuScreen()); }); c.waitTicks(12); shot(c, "90_nicht_dort"); tap(c, gs, cx, rtp); c.runOnClient(mc -> check(cmds.isEmpty() && mc.screen instanceof MenuScreen, "Nicht auf dem Server: Knopf gesperrt"));
            c.runOnClient(mc -> { Smp.test = Smp.DONUT; mc.setScreen(new MenuScreen()); }); c.waitTicks(12); shot(c, "91_donut"); tap(c, gs, cx, rtp); c.runOnClient(mc -> check(cmds.equals(java.util.List.of("rtp")) && mc.screen == null, "Klick schickt genau einmal /rtp und schließt das Menü"));
            c.runOnClient(mc -> { Smp.DONUT.run("spawn"); }); c.runOnClient(mc -> check(cmds.size() == 1, "Doppelklick schickt nichts doppelt")); c.waitTicks(15);
            c.runOnClient(mc -> { Smp.DONUT.knobs().homes.add("base"); Smp.DONUT.knobs().own.add("ah netherite sword"); Config.get().closed.add("DonutSMP/Teleport"); mc.setScreen(new MenuScreen()); }); c.waitTicks(12); shot(c, "92_homes"); int hy = mpy + 46 + 18 + 4 + 18 + 28 + 10; tap(c, gs, cx, hy); c.runOnClient(mc -> check(cmds.size() == 2 && cmds.get(1).equals("home base"), "Home-Knopf: " + cmds)); c.waitTicks(15);
            c.runOnClient(mc -> mc.setScreen(new MenuScreen())); c.waitTicks(12); tap(c, gs, cx, hy + 28); c.waitTicks(12); c.runOnClient(mc -> check(mc.screen instanceof AskScreen, "Fenster für neuen Home-Knopf")); in.typeChars("farm"); shot(c, "93_neuer_home"); in.pressKey(GLFW.GLFW_KEY_ENTER); c.waitTicks(3); c.runOnClient(mc -> check(mc.screen instanceof MenuScreen && Smp.DONUT.knobs().homes.contains("farm") && cmds.size() == 2, "Home-Knopf angelegt")); c.waitTicks(10); shot(c, "94_angelegt");
            in.setCursorPos(cx * gs, hy * gs); c.waitTicks(1); in.pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT); c.waitTicks(2); c.runOnClient(mc -> check(!Smp.DONUT.knobs().homes.contains("base") && Smp.DONUT.knobs().homes.contains("farm") && cmds.size() == 2, "Rechtsklick löscht den Knopf"));
            sv.runOnServer(m -> m.getPlayerList().op(m.getPlayerList().getPlayers().get(0).nameAndId())); c.waitTicks(5);
            c.runOnClient(mc -> { Smp.sink = null; Smp.DONUT.run("give @s minecraft:stick 3"); }); c.waitTicks(10); c.runOnClient(mc -> check(mc.player.getInventory().countItem(net.minecraft.world.item.Items.STICK) == 3, "Befehl kommt wirklich beim Server an"));
            c.runOnClient(mc -> { Smp.test = Smp.HUGO; Smp.sink = cmds::add; MenuScreen.open = 5; mc.setScreen(new MenuScreen()); }); c.waitTicks(12); shot(c, "95_hugo"); tap(c, gs, cx, rtp); c.waitTicks(3); c.runOnClient(mc -> check(cmds.size() == 2 && mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen, "Hugo: Befehl steht nur im Chat")); shot(c, "96_hugo_chat"); c.runOnClient(mc -> { mc.setScreen(null); Smp.test = null; Smp.sink = null; Config.get().closed.remove("DonutSMP/Teleport"); sinkClear(mc); });
            // Geld, Verkaufen, Server
            check(PayScreen.money("10k") == 10000 && PayScreen.money("1,5m") == 1500000 && PayScreen.money("1.25k") == 1250 && PayScreen.money("5000 $") == 5000 && PayScreen.money("2B") == 2000000000L, "Beträge richtig gelesen"); for (String b : new String[]{"1.000", "0", "-5", "", "abc", "1,000k", "9999b", "1e9", "k"}) check(PayScreen.money(b) == -1, "Betrag abgelehnt: " + b); check(PayScreen.nice(1500000).equals("1.500.000 $"), "Zahl ausgeschrieben");
            check(Smp.MCPVP.match("eu.mcpvp.club") && Smp.MCPVP.match("mcpvp.com") && Smp.HUGOPVP.match("hugopvp.net") && !Smp.HUGO.match("hugopvp.net") && !Smp.DONUT.knobs().direct == false && !Smp.MINEMEN.knobs().direct, "PvP-Server erkannt, dort erst im Chat");
            var c2 = new java.util.ArrayList<String>(); c.runOnClient(mc -> { Smp.sink = c2::add; Smp.test = Smp.DONUT; MenuScreen.open = 4; mc.setScreen(new PayScreen(new MenuScreen(), Smp.DONUT, java.util.List.of("Linus_PvP", "Max"))); }); c.waitTicks(12);
            c.runOnClient(mc -> { var p = (PayScreen) mc.screen; p.who = "Linus_PvP"; p.sum = "1.000"; p.next(); check(mc.screen == p && p.info.startsWith("Betrag"), "Unklarer Betrag geht nicht weiter"); p.sum = "10k"; p.rebuild(); }); c.waitTicks(3); shot(c, "A0_geld"); c.runOnClient(mc -> ((PayScreen) mc.screen).next()); c.waitTicks(14); shot(c, "A1_sicher"); c.runOnClient(mc -> check(mc.screen instanceof SureScreen && c2.isEmpty(), "Geld geht erst nach der Sicherheitsfrage raus"));
            int sy = (sz[1] - (74 + 39)) / 2 + 74 + 39 - 20; tap(c, gs, sz[0] / 2 + 60, sy); c.waitTicks(3); c.runOnClient(mc -> check(mc.screen instanceof MenuScreen && c2.isEmpty(), "Abbrechen schickt kein Geld"));
            c.runOnClient(mc -> { var p = new PayScreen(new MenuScreen(), Smp.DONUT, java.util.List.of()); mc.setScreen(p); p.who = "Max"; p.sum = "1,5m"; p.next(); }); c.waitTicks(14); tap(c, gs, sz[0] / 2 - 60, sy); c.waitTicks(3); c.runOnClient(mc -> check(c2.equals(java.util.List.of("pay Max 1500000")) && mc.screen == null, "Geld schicken: " + c2)); c.waitTicks(12);
            c.runOnClient(mc -> { Smp.test = Smp.HUGO; MenuScreen.open = 5; for (String q : new String[]{"Teleport", "Homes", "Spieler"}) Config.get().closed.add("HugoSMP/" + q); mc.setScreen(new MenuScreen()); }); c.waitTicks(12); shot(c, "A2_hugo_geld"); c.runOnClient(mc -> { Config.get().closed.add("HugoSMP/Geld und mehr"); mc.setScreen(new MenuScreen()); }); c.waitTicks(12); shot(c, "A3_hugo_clan");
            c.runOnClient(mc -> { Config.get().closed.removeIf(q -> q.startsWith("HugoSMP")); Smp.test = Smp.MCPVP; Smp.testCmds = java.util.Set.of("duel", "queue", "leave"); MenuScreen.open = 6; mc.setScreen(new MenuScreen()); }); c.waitTicks(14); shot(c, "A4_mcpvp"); tap(c, gs, cx, mpy + 46 + 18 + 28 + 10); c.waitTicks(3); c.runOnClient(mc -> check(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen && c2.size() == 1, "PvP-Server: Befehl erst im Chat"));
            var sl = new java.util.ArrayList<String>(); c.runOnClient(mc -> { Smp.testCmds = null; Smp.test = null; mc.setScreen(null); var l = new net.minecraft.client.multiplayer.ServerList(mc); l.load(); for (String[] q : new String[][]{{"\u00a7bNoRisk", "advert.norisk.space"}, {"Donutsmp", "Donutsmp.net"}, {"minen", "minemen.club"}}) l.add(new net.minecraft.client.multiplayer.ServerData(q[0], q[1], net.minecraft.client.multiplayer.ServerData.Type.OTHER), false); l.save(); MenuScreen.joiner = d -> sl.add(d.ip); mc.setScreen(new MenuScreen()); }); c.waitTicks(14); shot(c, "A5_server");
            tap(c, gs, cx, mpy + 46 + 18 + 28 + 10); c.waitTicks(14); shot(c, "A6_wechseln"); c.runOnClient(mc -> check(mc.screen instanceof SureScreen && sl.isEmpty(), "Wechsel fragt erst nach")); tap(c, gs, sz[0] / 2 - 60, sy); c.waitTicks(3); check(sl.equals(java.util.List.of("minemen.club")), "Server wechseln: " + sl);
            c.runOnClient(mc -> { MenuScreen.joiner = null; Smp.sink = null; mc.setScreen(null); });
            c.runOnClient(mc -> { Config.get().color = 5; Config.get().anim = false; mc.setScreen(new MenuScreen()); }); c.waitTicks(4); shot(c, "36_farbe"); c.runOnClient(mc -> { Config.get().color = -1; Config.get().anim = true; MenuScreen.open = 0; mc.setScreen(new MenuScreen()); }); c.waitTicks(1); shot(c, "82_aufspringen"); c.waitTicks(12); shot(c, "83_fertig");
            c.runOnClient(mc -> { check(mc.screen instanceof MenuScreen, "Menü offen"); Config.get().hud = false; });
            in.pressKey(GLFW.GLFW_KEY_J); c.waitTicks(5); shot(c, "03_hud_aus");
            c.runOnClient(mc -> { check(mc.screen == null, "Menü zu"); Config.get().hud = true; });
            // Freunde: zweiter Spieler mit eigenem Schlüssel über einen echten Vermittler
            FriendState[] got = new FriendState[1]; Link other; var rel = java.util.List.of("ws://127.0.0.1:9001/mqtt");
            try { other = new Link(Link.newKey(), rel, (k, x) -> got[0] = x); } catch (Exception e) { throw new RuntimeException(e); }
            for (String x : new String[]{"effect give @a strength 90 1","effect give @a speed 200 1","effect give @a night_vision 600","effect give @a regeneration infinite 0","give @a enchanted_golden_apple 2"}) sv.runCommand(x); c.waitTicks(10);
            c.runOnClient(mc -> { Friends.data().relays = new java.util.ArrayList<>(java.util.List.of("ws://127.0.0.1:9001/mqtt", "ws://127.0.0.1:9001/mqtt")); mc.setScreen(new FriendsScreen(null)); });
            c.waitTicks(3); shot(c, "20_freunde_leer");
            // Freunde per Name: eigene Test-Mojang unterschreibt die Konto-Schlüssel
            try {
                var g = java.security.KeyPairGenerator.getInstance("RSA"); g.initialize(2048); var moj = g.generateKeyPair(); var fake = g.generateKeyPair(); java.util.UUID meId = c.computeOnClient(mc -> Names.me()), li = java.util.UUID.randomUUID(), ev = java.util.UUID.randomUUID();
                var mv = net.minecraft.util.SignatureValidator.from(moj.getPublic(), "SHA1withRSA"); var mk = acc(moj, g.generateKeyPair(), meId, 48); var lk = acc(moj, g.generateKeyPair(), li, 48);
                Names.mojang = () -> mv; Names.keys = () -> java.util.concurrent.CompletableFuture.completedFuture(java.util.Optional.of(mk)); Names.lookup = n -> n.equalsIgnoreCase("linus_pvp") ? new Names.Who(li, "Linus_PvP") : null;
                Link lin = new Link(Link.newKey(), rel, (k, x) -> got[0] = x); var hs = new java.util.concurrent.CopyOnWriteArrayList<com.google.gson.JsonObject>(); lin.hellos = (tp, o) -> { if (o.get("f").getAsString().equals(meId.toString())) hs.add(o); }; lin.peers(java.util.List.of(), java.util.Map.of(Names.topic(li, meId), Names.key(li, meId))); String tp = Names.topic(li, meId); byte[] pk = Names.key(li, meId);
                String[] r = new String[1]; c.runOnClient(mc -> Friends.addName("-pvp", x -> r[0] = x)); check(r[0].contains("nur Buchstaben"), "Name mit Bindestrich wird erklärt");
                c.runOnClient(mc -> Friends.addName("gibtsnicht", x -> r[0] = x)); c.waitTicks(10); check(r[0].contains("nicht gefunden"), "Unbekannter Name"); c.runOnClient(mc -> Friends.addName(mc.getUser().getName(), x -> r[0] = x)); check(r[0].contains("selbst"), "Eigener Name");
                in.typeChars("linus_pvp"); c.waitTicks(2); shot(c, "70_name"); in.pressKey(GLFW.GLFW_KEY_ENTER); c.waitTicks(10); c.runOnClient(mc -> check(Friends.data().list.size() == 1 && Friends.data().list.get(0).name.equals("Linus_PvP") && Friends.data().list.get(0).code.isEmpty(), "Name eingetragen, wartet")); shot(c, "71_wartet");
                for (int i = 0; i < 30 && hs.isEmpty(); i++) c.waitTicks(20); long now = System.currentTimeMillis(); check(!hs.isEmpty(), "Anfrage kommt an"); String myc = c.computeOnClient(mc -> Friends.myCode()); check(myc.equals(Names.verify(hs.get(0), meId, li, mv, now)), "Freund kann mein Konto bestätigen"); check(Names.verify(hs.get(0), meId, ev, mv, now) == null && Names.verify(hs.get(0), meId, li, mv, now + 1_000_000) == null, "Falscher Empfänger und alte Anfrage abgelehnt");
                lin.hello(tp, pk, Names.build(acc(fake, g.generateKeyPair(), li, 48), li, meId, lin.code, now, false)); lin.hello(tp, pk, Names.build(acc(moj, g.generateKeyPair(), ev, 48), li, meId, lin.code, now, false)); lin.hello(tp, pk, Names.build(acc(moj, g.generateKeyPair(), li, -24), li, meId, lin.code, now, false)); var bad = Names.build(lk, li, meId, lin.code, now, false); bad.addProperty("c", other.code); lin.hello(tp, pk, bad); c.waitTicks(20);
                c.runOnClient(mc -> check(Friends.data().list.get(0).code.isEmpty(), "Betrüger mit gleichem Namen wird abgelehnt (4 Versuche)"));
                int n0 = hs.size(); lin.hello(tp, pk, Names.build(lk, li, meId, lin.code, System.currentTimeMillis(), true)); c.waitTicks(20); c.runOnClient(mc -> check(Friends.data().list.get(0).code.equals(lin.code), "Echter Freund wird verbunden")); check(hs.size() > n0 && !hs.get(hs.size() - 1).get("w").getAsBoolean(), "Er bekommt sofort Antwort"); shot(c, "72_freund");
                lin.peers(java.util.List.of(myc), java.util.Map.of(tp, pk)); FriendState q = c.computeOnClient(mc -> { var x = Friends.mine(mc); x.n = "Linus_PvP"; return x; }); for (int i = 0; i < 15 && got[0] == null; i++) { q.t = System.currentTimeMillis(); lin.send(myc, q); c.waitTicks(20); } check(got[0] != null, "Danach kommen die Werte an"); c.runOnClient(mc -> check(Friends.state(Friends.data().list.get(0)) != null, "Freund per Name online"));
                Link re = new Link(Link.newKey(), java.util.List.of(), (k, x) -> {}); lin.hello(tp, pk, Names.build(lk, li, meId, re.code, System.currentTimeMillis(), false)); c.waitTicks(20); c.runOnClient(mc -> check(Friends.data().list.size() == 1 && Friends.data().list.get(0).code.equals(re.code), "Neu installiert: neuer Schlüssel wird übernommen")); re.close();
                c.runOnClient(mc -> { Friends.remove(Friends.data().list.get(0)); mc.setScreen(new FriendsScreen(null)); }); lin.close(); got[0] = null; c.waitTicks(20);
            } catch (java.security.GeneralSecurityException e) { throw new RuntimeException(e); }
            c.runOnClient(mc -> { check(Friends.add("Hallo!").startsWith("Kein Code"), "Falscher Code abgelehnt"); check(Friends.add(Friends.myCode()).startsWith("Das ist dein"), "Eigener Code abgelehnt"); check(Friends.add("PVP-" + "A".repeat(43)).contains("ung"), "Kaputter Code abgelehnt");
                mc.keyboardHandler.setClipboard("hier mein code: " + other.code + " bis gleich"); });
            String mine = c.computeOnClient(mc -> Friends.myCode());
            c.runOnClient(mc -> { check(Friends.add("hier mein code: " + other.code + " bis gleich").startsWith("Hinzu"), "Freund hinzugefügt"); mc.setScreen(new FriendsScreen(null)); }); c.waitTicks(60);
            check(got[0] == null, "Ohne Gegenseitigkeit kommt nichts an"); other.peers(java.util.List.of(mine)); 
            FriendState fs = c.computeOnClient(mc -> { var x = Friends.mine(mc); x.n = "Linus_PvP"; x.hp = 13.5f; x.a[0].left = 40; x.a[1] = FriendState.Item.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE), 1); x.a[1].g = true; x.m = FriendState.Item.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.END_CRYSTAL), 128); x.pos = new int[]{30, -60, 0}; return x; });
            for (int i = 0; i < 12 && (got[0] == null || c.computeOnClient(mc -> Friends.state(Friends.data().list.get(0)) == null)); i++) { fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(20); }
            c.runOnClient(mc -> { var st = Friends.state(Friends.data().list.get(0)); check(st != null && st.hp == 13.5f && st.m.c == 128 && st.a[1].g, "Werte vom Freund kommen an"); });
            check(got[0] != null && got[0].on && got[0].a[0].left == 263 && got[0].o.c == 5 && got[0].pos != null && got[0].pos[1] == -60, "Meine Werte und Koordinaten kommen beim Freund an");
            check(got[0].ga == 12 && got[0].ega == 2, "Goldene Äpfel: " + got[0].ga + " und verzauberte: " + got[0].ega);
            check(got[0].fx.length == 3 && got[0].fx[0].i.endsWith(":strength") && got[0].fx[0].a == 1 && got[0].fx[0].d > 60 && got[0].fx[0].d <= 90 && got[0].fx[1].i.endsWith(":speed") && got[0].fx[2].i.endsWith(":regeneration") && got[0].fx[2].d == -1, "Top 3 Effekte mit Restzeit");
            shot(c, "21_freunde"); c.runOnClient(mc -> mc.setScreen(null)); c.waitTicks(3); shot(c, "22_freund_anzeige");
            // Freund als Waypoint, der sich bewegt
            c.runOnClient(mc -> check(FriendMarks.list(mc).isEmpty(), "Auf anderem Server kein Freund-Waypoint")); c.runOnClient(mc -> Friends.testLocal = true);
            fs.pos = new int[]{-6, -60, 20}; fs.dim = "minecraft:overworld"; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(20); shot(c, "50_freund_links");
            double x0 = c.computeOnClient(mc -> FriendMarks.list(mc).get(0).pos().x); fs.pos = new int[]{6, -60, 20}; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(4); double x1 = c.computeOnClient(mc -> FriendMarks.list(mc).get(0).pos().x); c.waitTicks(40); double x2 = c.computeOnClient(mc -> FriendMarks.list(mc).get(0).pos().x);
            check(Math.abs(x0 + 5.5) < .5 && x1 < 6.4 && Math.abs(x2 - 6.5) < .3, "Freund-Waypoint gleitet mit: " + x0 + " -> " + x1 + " -> " + x2); shot(c, "51_freund_rechts");
            fs.dim = "minecraft:the_nether"; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(10); c.runOnClient(mc -> check(FriendMarks.list(mc).isEmpty(), "Freund im Nether: kein Waypoint in der Oberwelt")); fs.dim = "minecraft:overworld"; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(10);
            c.runOnClient(mc -> { Config.get().friendMarks = false; check(FriendMarks.list(mc).isEmpty(), "Schalter aus: kein Freund-Waypoint"); Config.get().friendMarks = true; Friends.data().list.get(0).show = false; check(FriendMarks.list(mc).isEmpty(), "Ausgeblendeter Freund: kein Waypoint"); Friends.data().list.get(0).show = true; Friends.testLocal = false; });
            // Geteilte Waypoints, Zeichen, Hilfe-Alarm
            var evs = new java.util.concurrent.CopyOnWriteArrayList<FriendEvent>(); other.events = (k, e) -> evs.add(e);
            c.runOnClient(mc -> { Friends.testLocal = true; var q = new net.minecraft.core.BlockPos(3, -60, 5); for (int i = 0; i < 13; i++) { var w1 = Waypoint.of(q, q, Waypoints.dim()); w1.name = "Teil " + i; w1.share = i < 12; Waypoints.all().add(w1); } });
            fs.hp = 14; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(70);
            var got12 = evs.stream().filter(e -> e.k.equals("wp") && e.n == 2).toList(); check(got12.size() >= 2 && got12.stream().limit(2).mapToInt(e -> e.list.size()).sum() == 12 && got12.stream().noneMatch(e -> e.list.stream().anyMatch(x -> x.name.equals("Teil 12"))), "12 geteilte Waypoints in 2 Teilen, der nicht geteilte bleibt privat");
            c.runOnClient(mc -> Waypoints.all().clear()); c.waitTicks(30); check(evs.get(evs.size() - 1).list.isEmpty(), "Gelöschte verschwinden auch beim Freund");
            FriendEvent ev = new FriendEvent(); ev.k = "wp"; ev.t = System.currentTimeMillis(); ev.rev = 5; ev.n = 1; var tw = Waypoint.of(new net.minecraft.core.BlockPos(-3, -60, 5), new net.minecraft.core.BlockPos(-1, -59, 5), "minecraft:overworld"); tw.name = "Falle\u00a7c"; tw.cat = 2; tw.color = 0xEF5350; ev.list = java.util.List.of(tw); other.send(mine, ev); c.waitTicks(15);
            c.runOnClient(mc -> { var l = Waypoints.shown(); check(l.size() == 1 && l.get(0).name.equals("Falle c") && l.get(0).extra.contains("Linus_PvP") && Waypoints.all().isEmpty(), "Waypoint vom Freund sichtbar, nicht unter meinen"); Friends.data().list.get(0).show = false; check(Waypoints.shown().isEmpty(), "Freund ausgeblendet: Waypoints weg"); Friends.data().list.get(0).show = true; });
            FriendEvent pg = new FriendEvent(); pg.k = "ping"; pg.t = System.currentTimeMillis(); pg.dim = "minecraft:overworld"; pg.x = 3; pg.y = -60; pg.z = 5; pg.foe = true; other.send(mine, pg); c.waitTicks(10); c.runOnClient(mc -> check(Share.pings.size() == 1 && Share.pings.get(0).foe(), "Zeichen vom Freund kommt an"));
            in.pressKey(GLFW.GLFW_KEY_Z); c.waitTicks(10); var myP = evs.stream().filter(e -> e.k.equals("ping")).findFirst().orElse(null); check(myP != null && !myP.foe && myP.z >= 4, "Mein Zeichen kommt beim Freund an"); shot(c, "60_zeichen");
            fs.hp = 5; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(16); check(Alerts.last().contains("braucht Hilfe"), "Hilfe-Alarm: " + Alerts.last()); shot(c, "61_hilfe");
            fs.hp = 13.5f; ev.t = System.currentTimeMillis(); ev.rev = 6; ev.list = java.util.List.of(); other.send(mine, ev); c.waitTicks(10); c.runOnClient(mc -> { check(Waypoints.shown().isEmpty(), "Freund hört auf zu teilen"); Friends.testLocal = false; });
            // Totem, Abklingzeit, Effekt-Ton
            sv.runCommand("item replace entity @a weapon.offhand with air"); c.waitTicks(25); check(Alerts.last().contains("Nebenhand"), "Totem-Warnung Nebenhand"); sv.runCommand("clear @a totem_of_undying 3"); c.waitTicks(6); check(Alerts.last().contains("Nur noch 1"), "Totem-Warnung letztes"); sv.runCommand("clear @a totem_of_undying"); c.waitTicks(6); check(Alerts.last().contains("Kein Totem mehr"), "Totem-Warnung leer");
            sv.runCommand("give @a ender_pearl 8"); c.waitTicks(3); c.runOnClient(mc -> { mc.player.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL), 200); mc.player.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE), 60); }); shot(c, "62_abkling");
            sv.runCommand("item replace entity @a weapon.offhand with totem_of_undying"); sv.runCommand("give @a totem_of_undying 4"); sv.runCommand("effect clear @a"); sv.runCommand("effect give @a strength 11 1"); c.waitTicks(30); c.runOnClient(mc -> { var ov = mc.gui.overlayMessageString; check(ov != null && ov.getString().contains("10 Sekunden"), "Effekt läuft ab gemeldet"); });
            c.runOnClient(mc -> check(Update.newer("1.12.0", "1.9.0") && !Update.newer("1.9.0", "1.12.0") && !Update.newer("1.12.0", "1.12.0"), "Versionsvergleich")); check("9.9.9".equals(Update.ready), "Update geladen und Prüfsumme richtig: " + Update.status);
            // Viele Freunde: 7 online, einer ausgeschaltet
            var extra = new java.util.ArrayList<Link>(); try { for (int i = 0; i < 6; i++) { var k = new Link(Link.newKey(), rel, (a, b) -> {}); k.peers(java.util.List.of(mine)); extra.add(k); } } catch (Exception e) { throw new RuntimeException(e); }
            c.runOnClient(mc -> { for (var k : extra) check(Friends.add(k.code).startsWith("Hinzu"), "Weiterer Freund"); }); c.waitTicks(40);
            for (int r = 0; r < 2; r++) { for (int i = 0; i < 6; i++) { fs.n = "Freund_" + (i + 2); fs.hp = 20 - i * 3; fs.pos = new int[]{-12345 + i, 64, 9876 * i}; fs.t = System.currentTimeMillis(); extra.get(i).send(mine, fs); c.waitTicks(3); } fs.n = "Linus_PvP"; fs.hp = 13.5f; fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(20); }
            c.runOnClient(mc -> { int on = 0; for (var f : Friends.data().list) if (Friends.state(f) != null) on++; check(on == 7, "7 Freunde online: " + on); }); shot(c, "23_viele");
            c.runOnClient(mc -> { var l = Friends.data().list; for (int i = 1; i < 7; i++) l.get(i).show = i < 3; mc.setScreen(new FriendsScreen(null)); }); c.waitTicks(3); shot(c, "24_auswahl");
            c.runOnClient(mc -> { mc.setScreen(null); var l = Friends.data().list; while (l.size() > 1) Friends.remove(l.get(1)); }); for (var k : extra) k.close(); c.waitTicks(10);
            fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(10);
            int l0 = c.computeOnClient(mc -> { var q = Friends.state(Friends.data().list.get(0)); return q.left(q.fx[0]); }); c.waitTicks(40); int l1 = c.computeOnClient(mc -> { var q = Friends.state(Friends.data().list.get(0)); return q.left(q.fx[0]); }); check(l1 < l0, "Restzeit läuft beim Freund weiter " + l0 + " -> " + l1);
            sv.runCommand("effect clear @a"); fs.t = System.currentTimeMillis(); other.send(mine, fs); c.waitTicks(10);
            fs.t -= 100000; fs.hp = 1; other.send(mine, fs); c.waitTicks(10); c.runOnClient(mc -> check(Friends.state(Friends.data().list.get(0)).hp == 13.5f, "Alte Nachrichten werden ignoriert"));
            FriendState bad = new FriendState(); bad.t = System.currentTimeMillis() + 1; bad.on = true; bad.n = "x x"; other.send(mine, bad); c.waitTicks(10); c.runOnClient(mc -> check(Friends.state(Friends.data().list.get(0)).n.equals("Linus_PvP"), "Ungültige Daten werden verworfen"));
            // Kategorien und Reichweite
            c.runOnClient(mc -> { var a = Waypoint.of(new net.minecraft.core.BlockPos(100, -60, 0), new net.minecraft.core.BlockPos(100, -60, 0), Waypoints.dim()); var pl = mc.player.position();
                a.cat = 2; check(a.inRange(pl), "Trap in 100 Blöcken sichtbar"); a.x1 = a.x2 = 160; check(!a.inRange(pl), "Trap in 160 Blöcken unsichtbar"); a.cat = 0; check(a.inRange(pl), "Base immer sichtbar"); a.cat = 1; check(a.inRange(pl), "Struktur immer sichtbar");
                Waypoint.step(2, 1); check(Config.get().ranges[2] == 200, "Reichweite einstellbar"); a.cat = 2; check(a.inRange(pl), "Trap mit Reichweite 200 sichtbar"); Waypoint.step(2, -1); check(Config.get().ranges[2] == 150, "Reichweite zurück"); Waypoint.step(0, 1); check(Config.get().ranges[0] == 0, "Immer bleibt immer"); });
            // Effekte und Verschieben
            for (String x : new String[]{"strength 90 1","speed 82 1","fire_resistance 480","poison 25","regeneration infinite 0"}) sv.runCommand("effect give @a " + x);
            c.waitTicks(25); shot(c, "15_effekte");
            c.runOnClient(mc -> { check(Effects.time(mc.player.getEffect(net.minecraft.world.effect.MobEffects.STRENGTH)).matches("1:2\\d"), "Restzeit stimmt"); mc.setScreen(new LayoutScreen(null)); }); c.waitTicks(3); shot(c, "16_verschieben");
            double[] sc = c.computeOnClient(mc -> new double[]{mc.getWindow().getGuiScale()});
            in.setCursorPos(60 * sc[0], 60 * sc[0]); c.waitTicks(2); in.scroll(1); c.waitTicks(1); in.scroll(1); c.waitTicks(1); in.scroll(1); c.waitTicks(2);
            c.runOnClient(mc -> check(Math.abs(Config.get().hudPos.scale - 1.3f) < .01, "Mausrad vergrößert auf 130 %"));
            in.holdMouse(0); c.waitTicks(1); in.setCursorPos(60 * sc[0], 140 * sc[0]); c.waitTicks(2); in.releaseMouse(0); c.waitTicks(2);
            c.runOnClient(mc -> check(Config.get().hudPos.y > .3, "Mit der Maus verschoben y=" + Config.get().hudPos.y)); shot(c, "17_verschoben");
            in.pressKey(GLFW.GLFW_KEY_ESCAPE); c.waitTicks(3);
            c.runOnClient(mc -> { var q = Config.read(Config.DIR.resolve("einstellungen.json"), Config.class); check(q.hudPos.scale == Config.get().hudPos.scale && q.hudPos.y > .3, "Platz und Größe gespeichert"); Config.get().hudPos = new Layout(0, 0); });
            sv.runCommand("effect clear @a"); c.waitTicks(5);
            // Eigene Trank-Partikel
            sv.runCommand("effect give @a strength 60 0"); sv.runCommand("summon minecraft:pig 0 -60 0 {NoAI:1b,active_effects:[{id:\"minecraft:speed\",duration:2000,amplifier:0,show_particles:1b}]}");
            c.runOnClient(mc -> { PvpHud.hidden = PvpHud.shown = 0; }); c.waitTicks(60); c.runOnClient(mc -> check(PvpHud.hidden > 0 && PvpHud.shown == 0, "Eigene Partikel ausgeblendet: " + PvpHud.hidden));
            c.runOnClient(mc -> { Config.get().hideParticles = false; PvpHud.hidden = 0; }); c.waitTicks(60); c.runOnClient(mc -> { check(PvpHud.shown > 0 && PvpHud.hidden == 0, "Schalter aus: Partikel wieder da: " + PvpHud.shown); Config.get().hideParticles = true;
                int h = PvpHud.hidden; for (var e : mc.level.entitiesForRendering()) if (e != mc.player) check(!PvpHud.hideParticle(e), "Partikel bei anderen bleiben"); check(h == PvpHud.hidden, "Nur du selbst"); });
            sv.runCommand("kill @e[type=pig]"); sv.runCommand("effect clear @a"); c.waitTicks(5);
            // FPS-Boost
            c.runOnClient(mc -> { var o = mc.options; Config.get().boost = 0; Boost.apply(0); o.graphicsPreset().get().apply(mc); o.renderDistance().set(10); o.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY); o.entityShadows().set(true); });
            c.waitTicks(100); int before = c.computeOnClient(mc -> mc.getFps());
            c.runOnClient(mc -> { Boost.apply(2); var o = mc.options; check(o.renderDistance().get() == 8 && o.cloudStatus().get() == net.minecraft.client.CloudStatus.OFF, "Boost MAX aktiv"); o.save();
                try { String f = java.nio.file.Files.readString(mc.gameDirectory.toPath().resolve("options.txt")); check(f.contains("renderDistance:10") && f.contains("renderClouds:\"true\"") && f.contains("entityShadows:true"), "Eigene Einstellungen bleiben in options.txt"); } catch (java.io.IOException e) { throw new RuntimeException(e); }
                check(o.renderDistance().get() == 8, "Boost nach Speichern noch aktiv"); });
            c.waitTicks(100); int after = c.computeOnClient(mc -> mc.getFps()); PvpMod.LOG.info("TEST OK: FPS ohne {} mit {}", before, after);
            c.runOnClient(mc -> { mc.options.entityShadows().set(true); Boost.apply(0); var o = mc.options; check(o.renderDistance().get() == 10 && o.cloudStatus().get() == net.minecraft.client.CloudStatus.FANCY && o.entityShadows().get(), "Boost aus: alles wie vorher"); o.renderDistance().set(5); Boost.apply(1); }); c.waitTicks(40);
            // Drohne
            Vec3 body = c.computeOnClient(mc -> mc.player.position());
            in.pressKey(GLFW.GLFW_KEY_B); c.waitTicks(3);
            c.runOnClient(mc -> check(Marker.drone, "Drohne an"));
            in.holdKeyFor(GLFW.GLFW_KEY_SPACE, 8); in.holdKeyFor(GLFW.GLFW_KEY_W, 60); c.waitTicks(10);
            c.runOnClient(mc -> { check(Marker.pos.z < 5.81 && Marker.pos.z > 4, "Drohne stoppt an der Wand z=" + Marker.pos.z); check(mc.player.position().distanceTo(body) < .01, "Körper bleibt stehen"); });
            in.holdKeyFor(GLFW.GLFW_KEY_S, 26); c.runOnClient(mc -> { Marker.pos = new Vec3(3.5, -56, -2.5); Marker.yaw = 25; Marker.pitch = 22; Marker.vel = Vec3.ZERO; }); c.waitTicks(5);
            shot(c, "04_drohne");
            // Einzelner Block
            look(c, 0.5, -58.5, 5.0); c.runOnClient(mc -> check(Marker.target != null && Marker.target.getX() == 0 && Marker.target.getY() == -59 && Marker.target.getZ() == 5, "Goldblock anvisiert " + Marker.target));
            in.pressMouse(1); c.waitTicks(5); in.typeChars("Gold"); c.waitTicks(2);
            c.runOnClient(mc -> ((EditScreen) mc.screen).note.setValue("Hier liegt das Gold, 3 Blöcke neben der Truhe")); c.waitTicks(2);
            shot(c, "05_beschriften"); in.pressKey(GLFW.GLFW_KEY_ENTER); c.waitTicks(3);
            c.runOnClient(mc -> check(Waypoints.all().size() == 1 && Waypoints.all().get(0).name.equals("Gold"), "Waypoint gespeichert"));
            // Bereich
            look(c, -5.5, -57.5, 6.0); in.pressMouse(0); c.waitTicks(3); look(c, -2.5, -55.5, 6.0); shot(c, "06_auswahl");
            in.pressMouse(0); c.waitTicks(4); in.typeChars("Wand"); in.pressKey(GLFW.GLFW_KEY_ENTER); c.waitTicks(4);
            c.runOnClient(mc -> { var x = Waypoints.all().get(1); check(x.blocks() == 12, "Bereich 4x3 = " + x.size()); check(mc.level.getBlockState(new net.minecraft.core.BlockPos(0, -59, 5)).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK), "Kein Block abgebaut"); });
            look(c, -1, -57.5, 5); shot(c, "07_waypoints");
            in.pressKey(GLFW.GLFW_KEY_ESCAPE); c.waitTicks(5);
            c.runOnClient(mc -> check(!Marker.active && mc.screen == null, "ESC beendet Drohne")); shot(c, "08_zurueck");
            in.pressKey(GLFW.GLFW_KEY_U); c.waitTicks(3); shot(c, "09_waypoints_aus"); in.pressKey(GLFW.GLFW_KEY_U);
            sv.runCommand("tp @a 0.5 -60 30.5 180 0"); c.waitTicks(20); shot(c, "10_durch_wand");
            c.runOnClient(mc -> mc.setScreen(new ListScreen(null))); c.waitTicks(3); shot(c, "11_liste");
            c.runOnClient(mc -> mc.setScreen(new DroneScreen(null, "play.beispiel.net"))); c.waitTicks(3); shot(c, "12_drohne_frage"); c.runOnClient(mc -> mc.setScreen(null));
            in.pressKey(GLFW.GLFW_KEY_B); c.waitTicks(3); sv.runCommand("execute as @a run damage @s 6"); c.waitTicks(8); c.runOnClient(mc -> check(!Marker.active, "Schaden beendet Drohne"));
            // Ohne Drohne (fremder Server): aus eigener Sicht markieren
            sv.runCommand("tp @a 0.5 -60 0.5 0 0"); c.waitTicks(10); in.pressKey(GLFW.GLFW_KEY_B); c.waitTicks(2); c.runOnClient(mc -> Marker.drone = false); c.waitTicks(3);
            in.pressMouse(0); c.waitTicks(2); in.pressMouse(0); c.waitTicks(4); in.typeChars("Ohne"); shot(c, "14_ohne_drohne"); in.pressKey(GLFW.GLFW_KEY_ENTER); c.waitTicks(3); in.pressKey(GLFW.GLFW_KEY_B); c.waitTicks(3);
            c.runOnClient(mc -> { check(!Marker.active && Waypoints.all().size() == 3, "Markieren ohne Drohne");
                var d = Config.read(Config.DIR.resolve("waypoints").resolve(Waypoints.worldKey() + ".json"), Waypoints.Data.class); check(d.list.size() == 3 && d.list.get(0).note.startsWith("Hier liegt"), "Aus Datei wieder geladen"); });
            // Geschlossener Raum mit 1 Block dünnen Wänden: bei höchstem Tempo in alle Richtungen
            sv.runCommand("fill 20 -60 20 26 -54 26 glass hollow"); sv.runCommand("setblock 25 -57 23 powder_snow"); sv.runCommand("tp @a 23.5 -59 23.5 0 0"); c.waitTicks(15);
            in.pressKey(GLFW.GLFW_KEY_B); c.waitTicks(2);
            for (float[] a : new float[][]{{0,0},{45,0},{90,0},{135,0},{180,0},{225,0},{270,0},{315,0},{17,0},{200,0}}) for (int k : new int[]{GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_LEFT_SHIFT, 0}) {
                c.runOnClient(mc -> { Marker.speed = 40; Marker.yaw = a[0]; }); in.holdKey(GLFW.GLFW_KEY_W); in.holdKey(GLFW.GLFW_KEY_LEFT_CONTROL); if (k != 0) in.holdKey(k); c.waitTicks(8);
                in.releaseKey(GLFW.GLFW_KEY_W); in.releaseKey(GLFW.GLFW_KEY_LEFT_CONTROL); if (k != 0) in.releaseKey(k);
                c.runOnClient(mc -> { Vec3 q = Marker.pos; if (!Marker.drone || q.x < 21.19 || q.x > 25.81 || q.y < -59 + .19 || q.y > -54 - .19 || q.z < 21.19 || q.z > 25.81 || Marker.blocked(mc, q)) throw new AssertionError("Ausgebrochen: " + q); });
            }
            c.runOnClient(mc -> check(true, "30 Fluchtversuche mit Tempo 80, Drohne bleibt im Raum"));
            c.runOnClient(mc -> { Marker.pos = new Vec3(23.5, -56.5, 22.5); Marker.vel = Vec3.ZERO; }); sv.runCommand("setblock 23 -57 22 stone"); c.waitTicks(8);
            c.runOnClient(mc -> check(!Marker.active, "Block auf Drohne gesetzt: zurück zum Spieler"));
            c.runOnClient(mc -> check(Marker.blocked(mc, new Vec3(100000, 0, 100000)), "Nicht geladenes Gebiet gesperrt"));
            c.runOnClient(mc -> check(Marker.blocked(mc, new Vec3(25.5, -56.5, 23.5)), "Pulverschnee gesperrt"));
            FriendState bye = new FriendState(); bye.n = "Linus_PvP"; bye.t = System.currentTimeMillis() + 5; other.send(mine, bye); c.waitTicks(10);
            c.runOnClient(mc -> { check(Friends.state(Friends.data().list.get(0)) == null, "Freund geht offline"); Friends.remove(Friends.data().list.get(0)); check(!Friends.connected(), "Ohne Freunde keine Verbindung"); }); c.waitTicks(20); check(!got[0].on, "Freund merkt das Entfernen"); other.close();
            sv.runCommand("gamerule doImmediateRespawn false"); sv.runCommand("tp @a 0.5 -60 -3.5 0 5"); c.waitTicks(5); sv.runCommand("item replace entity @a weapon.offhand with air"); sv.runCommand("clear @a totem_of_undying"); sv.runCommand("kill @a"); c.waitTicks(10);
            c.runOnClient(mc -> { check(Waypoints.all().stream().filter(x -> x.death > 0).count() == 1, "Todespunkt angelegt"); check(Combat.timer(System.currentTimeMillis()).matches("  noch (5:00|4:59)") && Combat.timer(System.currentTimeMillis() - 400000).contains("abgelaufen"), "Uhr 5 Minuten"); mc.player.respawn(); mc.setScreen(null); }); c.waitTicks(20);
            sv.runCommand("tp @a 0.5 -60 -14.5 0 5"); c.waitTicks(80); c.runOnClient(mc -> check(Waypoints.all().stream().anyMatch(x -> x.death > 0), "Todespunkt bleibt")); shot(c, "63_todespunkt"); sv.runCommand("tp @a 0.5 -60 -3.5 0 5"); c.waitTicks(10); c.runOnClient(mc -> check(Waypoints.all().stream().noneMatch(x -> x.death > 0), "Todespunkt nach Ankunft weg"));
            sv.runCommand("gamemode creative @a"); c.waitTicks(5); shot(c, "13_kreativ");
        }
        c.runOnClient(mc -> MenuScreen.join(new net.minecraft.client.multiplayer.ServerData("Test", "127.0.0.1:1", net.minecraft.client.multiplayer.ServerData.Type.OTHER)));
        c.runOnClient(mc -> check(mc.screen instanceof net.minecraft.client.gui.screens.ConnectScreen || mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen, "Server-Wechsel startet die Verbindung"));
        for (int k = 0; k < 20 && !c.computeOnClient(mc -> mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen); k++) c.waitTicks(10); c.runOnClient(mc -> { check(mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen, "Server aus: normale Fehlermeldung statt Absturz"); mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); c.waitTicks(3);
    }
    static void tap(ClientGameTestContext c, double gs, int x, int y) { c.getInput().setCursorPos(x * gs, y * gs); c.waitTicks(1); c.getInput().pressMouse(0); c.waitTicks(2); }
    static void shot(ClientGameTestContext c, String n) {
        c.waitTicks(2);
        c.runOnClient(mc -> net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget(), i -> { try (i) { var d = java.nio.file.Path.of("/tmp/shots"); java.nio.file.Files.createDirectories(d); i.writeToFile(d.resolve(n + ".png")); } catch (Exception e) { throw new RuntimeException(e); } }));
        c.waitTicks(3);
    }
    static void look(ClientGameTestContext c, double x, double y, double z) {
        c.runOnClient(mc -> { Vec3 d = new Vec3(x, y, z).subtract(Marker.pos).normalize(); Marker.pitch = (float) Math.toDegrees(-Math.asin(d.y)); Marker.yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }); c.waitTicks(4);
    }
}
