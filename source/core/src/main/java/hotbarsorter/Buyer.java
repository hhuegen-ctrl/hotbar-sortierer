package hotbarsorter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

/**
 * Kauft fehlende Items: erst /shop (Quick Buy), sonst /ah. Zuerst nur Preise lesen,
 * dann die Summe zur Bestaetigung zeigen, erst danach klicken.
 */
public final class Buyer {
    public static final class Want {
        public final SlotRule rule;
        public String source;   // "Shop" oder "Auktionshaus"; null = nicht gefunden
        public double price;    // geschaetzter Preis inkl. Steuer, -1 = unbekannt
        double raw = -1;        // angezeigter Preis ohne Steuer
        String problem;
        boolean bought;

        final int slot;         // Inventar-Index des Slots, fuer den gekauft wird

        Want(SlotRule rule, int slot) {
            this.rule = rule;
            this.slot = slot;
        }

        boolean isBackpack() {
            return slot >= SorterConfig.HOTBAR && slot < SorterConfig.MAIN_END;
        }
    }

    private enum Phase { IDLE, WAIT_SORT, PREVIEW, ASK, BUYING, REPORT }

    private enum Step { OPEN_SHOP, WAIT_SHOP, OPEN_AH, WAIT_AH, AFTER_CLICK, EQUIP }

    private static final double AH_TAX = 1.02;
    private static final int TIMEOUT = 100;

    private static Phase phase = Phase.IDLE;
    private static Step step = Step.OPEN_SHOP;
    private static List<Want> wants = new ArrayList<>();
    private static int layout;
    private static int idx;
    private static int ticks;
    private static boolean keyDown;
    private static boolean equipDone;
    private static boolean equipStarted;
    /** Nur in der Preispruefung: Preise pro Regel, damit gleiche Teile nicht mehrfach gesucht werden. */
    private static final Map<String, Double> SHOP_PRICE = new HashMap<>();
    private static final Map<String, List<Double>> AH_PRICES = new HashMap<>();
    private static final Map<String, Integer> AH_USED = new HashMap<>();

    private Buyer() {
    }

    public static boolean isActive() {
        return phase != Phase.IDLE;
    }

    /** Prueft, welche Item-Slots des Layouts im Inventar fehlen, und startet ggf. den Einkauf. */
    public static void begin(MinecraftClient mc, int layoutIndex) {
        if (mc.player == null || phase != Phase.IDLE) {
            return;
        }
        int[] freeOut = new int[1];
        List<Want> missing = computeMissing(mc, layoutIndex, freeOut);
        int free = freeOut[0];
        if (missing.isEmpty()) {
            return;
        }
        if (free == 0) {
            say(mc, "Dein Inventar ist voll. Räume Platz frei, dann kann ich einkaufen.", false);
            report(mc, layoutIndex, new ArrayList<>());
            return;
        }
        // Platz: Hotbar-Teile bleiben im Inventar, Ruestung/Zweithand werden nach dem Kauf angelegt
        // und geben ihren Platz wieder frei. Der Rucksack kommt zuletzt.
        int hotbarCount = 0;
        for (Want w : missing) {
            if (w.slot < SorterConfig.HOTBAR) {
                hotbarCount++;
            }
        }
        int total = missing.size();
        List<Want> kept = new ArrayList<>();
        int stageA = 0;
        int backpack = 0;
        for (Want w : missing) {
            if (w.isBackpack()) {
                if (backpack < free - hotbarCount) {
                    kept.add(w);
                    backpack++;
                }
            } else if (stageA < free) {
                kept.add(w);
                stageA++;
            }
        }
        missing = kept;
        if (missing.isEmpty()) {
            say(mc, "Zu wenig Platz im Inventar. Räume etwas frei.", false);
            report(mc, layoutIndex, new ArrayList<>());
            return;
        }
        if (missing.size() < total) {
            say(mc, "Platz nur für " + missing.size() + " von " + total
                    + " fehlenden Teilen. Ich kaufe zuerst Hotbar, Rüstung, Zweithand, dann den Rucksack.", false);
        }
        wants = missing;
        layout = layoutIndex;
        SHOP_PRICE.clear();
        AH_PRICES.clear();
        AH_USED.clear();
        phase = Phase.WAIT_SORT;
        say(mc, "Es fehlen " + missing.size() + " Teil(e). Ich prüfe die Preise ...", false);
    }

    /** Welche Item-Regeln des Layouts sind im Inventar nicht erfuellt? Reihenfolge: Hotbar, Ruestung, Zweithand, Rucksack. */
    private static List<Want> computeMissing(MinecraftClient mc, int layoutIndex, int[] freeOut) {
        SorterConfig cfg = SorterConfig.get();
        List<ItemStack> pool = new ArrayList<>();
        int free = 0;
        for (int i = 0; i < SorterConfig.SLOTS; i++) {
            ItemStack st = mc.player.getInventory().getStack(i);
            pool.add(st.copy());
            if (i < SorterConfig.MAIN_END && st.isEmpty()) {
                free++;
            }
        }
        freeOut[0] = free;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < SorterConfig.HOTBAR; i++) {
            order.add(i);
        }
        for (int i = 36; i <= SorterConfig.OFFHAND; i++) {
            order.add(i);
        }
        for (int i = SorterConfig.HOTBAR; i < SorterConfig.MAIN_END; i++) {
            order.add(i);
        }
        List<Want> missing = new ArrayList<>();
        for (int i : order) {
            SlotRule r = cfg.getRule(layoutIndex, i);
            if (!r.isItem()) {
                continue;
            }
            boolean found = false;
            for (ItemStack st : pool) {
                if (r.matches(st)) {
                    st.setCount(0); // ist vergeben
                    found = true;
                    break;
                }
            }
            if (!found) {
                missing.add(new Want(r, i));
            }
        }
        return missing;
    }

    /** Sagt dem Spieler, was nach dem Einkauf noch im Inventar fehlt, damit er es selbst kaufen kann. */
    private static void report(MinecraftClient mc, int layoutIndex, List<Want> history) {
        if (mc.player == null) {
            return;
        }
        List<Want> missing = computeMissing(mc, layoutIndex, new int[1]);
        if (missing.isEmpty()) {
            say(mc, "Alles ist da. Dir fehlt nichts mehr.", false);
            return;
        }
        Map<String, Integer> count = new LinkedHashMap<>();
        Map<String, String> name = new LinkedHashMap<>();
        Map<String, String> reason = new LinkedHashMap<>();
        for (Want w : missing) {
            String k = w.rule.key();
            count.merge(k, 1, Integer::sum);
            name.putIfAbsent(k, w.rule.fullName());
        }
        for (Want h : history) {
            String k = h.rule.key();
            if (h.problem != null && count.containsKey(k)) {
                reason.putIfAbsent(k, h.problem);
            }
        }
        say(mc, "Das fehlt dir noch und musst du selbst kaufen:", false);
        for (Map.Entry<String, Integer> e : count.entrySet()) {
            int n = e.getValue();
            String why = reason.get(e.getKey());
            mc.player.sendMessage(Text.literal(" - " + (n > 1 ? n + "× " : "") + name.get(e.getKey())
                    + (why != null ? " (" + why + ")" : "")), false);
        }
    }

    private static void abort(MinecraftClient mc, String text) {
        closeScreen(mc);
        int l = layout;
        List<Want> history = wants;
        say(mc, text, false);
        report(mc, l, history);
        reset();
    }

    public static void confirmed() {
        if (phase != Phase.ASK) {
            return;
        }
        phase = Phase.BUYING;
        idx = 0;
        ticks = 0;
        equipDone = false;
        equipStarted = false;
        step = Step.OPEN_SHOP;
    }

    public static void cancel(boolean message) {
        if (phase != Phase.IDLE && message) {
            MinecraftClient mc = MinecraftClient.getInstance();
            abort(mc, "Einkauf abgebrochen.");
            return;
        }
        reset();
    }

    private static void reset() {
        phase = Phase.IDLE;
        wants = new ArrayList<>();
        idx = 0;
        ticks = 0;
    }

    private static void say(MinecraftClient mc, String text, boolean actionBar) {
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("[Hotbar-Sortierer] " + text), actionBar);
        }
    }

    // ---------- Hilfen ----------

    private static String title(Screen s) {
        return s.getTitle().getString().toLowerCase();
    }

    private static GenericContainerScreen container(MinecraftClient mc, String titlePart) {
        if (mc.currentScreen instanceof GenericContainerScreen g && title(g).contains(titlePart)) {
            return g;
        }
        return null;
    }

    /** Preis aus der Beschreibung (Lore) lesen. */
    static double priceOf(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) {
            return -1;
        }
        for (Text line : lore.lines()) {
            double p = PriceParser.parse(line.getString());
            if (p >= 0) {
                return p;
            }
        }
        return -1;
    }

    private static boolean hasContent(GenericContainerScreenHandler h) {
        int n = h.getRows() * 9;
        for (int i = 0; i < n; i++) {
            if (!h.getSlot(i).getStack().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Sucht das guenstigste passende Angebot. Gibt {slot, preis} oder null zurueck. */
    private static double[] findOffer(GenericContainerScreenHandler h, SlotRule rule, int slotLimit) {
        int n = Math.min(h.getRows() * 9, slotLimit);
        int best = -1;
        double bestPrice = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            ItemStack st = h.getSlot(i).getStack();
            if (!rule.matches(st)) {
                continue;
            }
            double p = priceOf(st);
            double cmp = p < 0 ? Double.MAX_VALUE / 2 : p;
            if (best < 0 || cmp < bestPrice) {
                best = i;
                bestPrice = cmp;
            }
        }
        if (best < 0) {
            return null;
        }
        return new double[] { best, bestPrice > Double.MAX_VALUE / 4 ? -1 : bestPrice };
    }

    /** Alle lesbaren Preise passender Angebote, aufsteigend. */
    private static List<Double> allPrices(GenericContainerScreenHandler h, SlotRule rule, int slotLimit) {
        int n = Math.min(h.getRows() * 9, slotLimit);
        List<Double> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ItemStack st = h.getSlot(i).getStack();
            if (rule.matches(st)) {
                double p = priceOf(st);
                if (p >= 0) {
                    list.add(p);
                }
            }
        }
        Collections.sort(list);
        return list;
    }

    private static void closeScreen(MinecraftClient mc) {
        if (mc.currentScreen instanceof HandledScreen) {
            mc.player.closeHandledScreen();
        } else if (mc.currentScreen != null) {
            mc.setScreen(null);
        }
    }

    private static void click(MinecraftClient mc, GenericContainerScreenHandler h, int slot) {
        mc.interactionManager.clickSlot(h.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }

    private static void next(Step first) {
        idx++;
        step = first;
        ticks = 0;
    }

    // ---------- Ablauf, einmal pro Tick ----------

    public static void tick(MinecraftClient mc) {
        boolean down = false;
        try {
            down = InputUtil.isKeyPressed(mc.getWindow(), KeyBindingHelper.getBoundKeyOf(CoreMain.openKey).getCode());
        } catch (RuntimeException e) {
            // Taste nicht lesbar: kein Abbruch per Taste
        }
        boolean pressedNow = down && !keyDown;
        keyDown = down;
        if (pressedNow && (phase == Phase.WAIT_SORT || phase == Phase.PREVIEW || phase == Phase.BUYING)) {
            abort(mc, "Einkauf mit K abgebrochen.");
            return;
        }
        if (phase == Phase.IDLE || phase == Phase.ASK) {
            return;
        }
        if (mc.player == null || mc.getNetworkHandler() == null || mc.interactionManager == null) {
            reset();
            return;
        }
        if (phase == Phase.REPORT) {
            ticks++;
            if (!Sorter.isBusy() && ticks >= 25) {
                int l = layout;
                List<Want> history = wants;
                reset();
                report(mc, l, history);
            }
            return;
        }
        if (phase == Phase.WAIT_SORT) {
            if (!Sorter.isBusy()) {
                phase = Phase.PREVIEW;
                idx = 0;
                ticks = 0;
                step = Step.OPEN_SHOP;
            }
            return;
        }
        if (idx >= wants.size()) {
            finishPhase(mc);
            return;
        }
        Want w = wants.get(idx);
        ticks++;

        if (phase == Phase.PREVIEW && step == Step.OPEN_SHOP && ticks == 1) {
            String key = w.rule.key();
            if (SHOP_PRICE.containsKey(key)) {
                w.source = "Shop";
                w.raw = SHOP_PRICE.get(key);
                w.price = w.raw;
                next(Step.OPEN_SHOP);
                return;
            }
            List<Double> cached = AH_PRICES.get(key);
            if (cached != null) {
                int used = AH_USED.getOrDefault(key, 0);
                if (used < cached.size()) {
                    w.source = "Auktionshaus";
                    w.raw = cached.get(used);
                    w.price = w.raw * AH_TAX;
                    AH_USED.put(key, used + 1);
                } else {
                    w.source = null;
                    w.problem = "nicht genug Angebote";
                }
                next(Step.OPEN_SHOP);
                return;
            }
        }
        if (phase == Phase.BUYING && step == Step.OPEN_SHOP && !equipDone && w.isBackpack()
                && w.source != null && w.problem == null) {
            step = Step.EQUIP; // erst Ruestung und Zweithand anlegen, damit Platz frei wird
            ticks = 0;
            equipStarted = false;
            return;
        }
        if (phase == Phase.BUYING && step == Step.OPEN_SHOP && (w.source == null || w.problem != null)) {
            next(Step.OPEN_SHOP); // wurde bei der Preispruefung nicht gefunden: auslassen
            return;
        }
        if (phase == Phase.BUYING && step == Step.OPEN_SHOP && "Auktionshaus".equals(w.source)) {
            step = Step.OPEN_AH;
        }

        switch (step) {
            case OPEN_SHOP:
                if (mc.currentScreen != null) {
                    closeScreen(mc);
                    ticks = 0;
                    return;
                }
                if (ticks < 4) {
                    return;
                }
                mc.getNetworkHandler().sendChatCommand("shop");
                step = Step.WAIT_SHOP;
                ticks = 0;
                return;

            case WAIT_SHOP: {
                GenericContainerScreen g = container(mc, "quick buy");
                if (g != null && ticks >= 3 && hasContent(g.getScreenHandler())) {
                    double[] offer = findOffer(g.getScreenHandler(), w.rule, 54);
                    if (offer == null) {
                        if (phase == Phase.BUYING) {
                            w.problem = "nicht mehr im Shop";
                            next(Step.OPEN_SHOP);
                        } else {
                            step = Step.OPEN_AH;
                            ticks = 0;
                        }
                        return;
                    }
                    if (phase == Phase.PREVIEW) {
                        w.source = "Shop";
                        w.raw = offer[1];
                        w.price = offer[1];
                        SHOP_PRICE.put(w.rule.key(), offer[1]);
                        next(Step.OPEN_SHOP);
                    } else if (w.raw >= 0 && offer[1] > w.raw * 1.10) {
                        w.problem = "Preis gestiegen";
                        next(Step.OPEN_SHOP);
                    } else {
                        click(mc, g.getScreenHandler(), (int) offer[0]);
                        step = Step.AFTER_CLICK;
                        ticks = 0;
                    }
                } else if (ticks > TIMEOUT) {
                    if (phase == Phase.BUYING) {
                        w.problem = "Shop antwortet nicht";
                        next(Step.OPEN_SHOP);
                    } else {
                        step = Step.OPEN_AH; // Shop nicht erreichbar: Auktionshaus versuchen
                        ticks = 0;
                    }
                }
                return;
            }

            case OPEN_AH:
                if (mc.currentScreen != null) {
                    closeScreen(mc);
                    ticks = 0;
                    return;
                }
                if (ticks < 4) {
                    return;
                }
                mc.getNetworkHandler().sendChatCommand("ah " + w.rule.searchQuery());
                step = Step.WAIT_AH;
                ticks = 0;
                return;

            case WAIT_AH: {
                GenericContainerScreen g = container(mc, "auction");
                if (g != null && ticks >= 5 && hasContent(g.getScreenHandler())) {
                    if (phase == Phase.PREVIEW) {
                        List<Double> prices = allPrices(g.getScreenHandler(), w.rule, 45);
                        AH_PRICES.put(w.rule.key(), prices);
                        if (prices.isEmpty()) {
                            w.source = null;
                            w.problem = "nicht gefunden";
                        } else {
                            w.source = "Auktionshaus";
                            w.raw = prices.get(0);
                            w.price = w.raw * AH_TAX;
                            AH_USED.put(w.rule.key(), 1);
                        }
                        next(Step.OPEN_SHOP);
                        return;
                    }
                    double[] offer = findOffer(g.getScreenHandler(), w.rule, 45);
                    if (offer == null || offer[1] < 0) {
                        w.source = null; // nichts Passendes mit lesbarem Preis
                        w.problem = "nicht gefunden";
                        next(Step.OPEN_SHOP);
                    } else if (phase == Phase.PREVIEW) {
                        w.source = "Auktionshaus";
                        w.raw = offer[1];
                        w.price = offer[1] * AH_TAX;
                        next(Step.OPEN_SHOP);
                    } else if (offer[1] > w.raw * 1.02) {
                        w.problem = "Preis gestiegen";
                        next(Step.OPEN_SHOP);
                    } else {
                        click(mc, g.getScreenHandler(), (int) offer[0]);
                        step = Step.AFTER_CLICK;
                        ticks = 0;
                    }
                } else if (ticks > TIMEOUT) {
                    w.source = null;
                    w.problem = "Auktionshaus antwortet nicht";
                    next(Step.OPEN_SHOP);
                }
                return;
            }

            case EQUIP:
                if (mc.currentScreen != null) {
                    closeScreen(mc);
                    ticks = 0;
                    return;
                }
                if (!equipStarted) {
                    if (ticks >= 15) { // Inventar vom Server aktuell abwarten
                        Sorter.start(mc, layout, false);
                        equipStarted = true;
                        ticks = 0;
                    }
                    return;
                }
                if (!Sorter.isBusy() && ticks >= 15) {
                    equipDone = true;
                    step = Step.OPEN_SHOP;
                    ticks = 0;
                }
                return;

            case AFTER_CLICK:
                if (ticks < 10) {
                    return;
                }
                if (mc.currentScreen instanceof GenericContainerScreen g
                        && "Auktionshaus".equals(w.source) && !title(g).contains("auction")) {
                    say(mc, "Ein Bestätigungsfenster ist aufgegangen. Ich höre auf, damit nichts Falsches "
                            + "passiert. Schalte die Bestätigung im Auktionshaus aus oder klicke selbst.", false);
                    report(mc, layout, wants);
                    reset();
                    return;
                }
                w.problem = null;
                w.bought = true;
                next(Step.OPEN_SHOP);
                return;

            default:
                return;
        }
    }

    private static void finishPhase(MinecraftClient mc) {
        closeScreen(mc);
        if (phase == Phase.PREVIEW) {
            double total = 0;
            int found = 0;
            for (Want w : wants) {
                if (w.source != null) {
                    found++;
                    if (w.price > 0) {
                        total += w.price;
                    }
                }
            }
            if (found == 0) {
                say(mc, "Ich habe nichts davon im Shop oder Auktionshaus gefunden.", false);
                report(mc, layout, wants);
                reset();
                return;
            }
            phase = Phase.ASK;
            mc.setScreen(new BuyConfirmScreen(new ArrayList<>(wants), total));
        } else if (phase == Phase.BUYING) {
            int bought = 0;
            StringBuilder skipped = new StringBuilder();
            for (Want w : wants) {
                if (w.bought) {
                    bought++;
                } else {
                    skipped.append(skipped.length() > 0 ? ", " : "").append(w.rule.fullName());
                }
            }
            say(mc, "Einkauf beendet: " + bought + " gekauft.", false);
            Sorter.start(mc, layout, false);
            phase = Phase.REPORT;
            ticks = 0;
        }
    }
}
