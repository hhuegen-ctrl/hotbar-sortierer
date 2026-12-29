package hotbarsorter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** Speichert die Layouts in config/hotbar-sortierer.json. */
public final class SorterConfig {
    public static final int LAYOUTS = 5;
    /** Hotbar 0-8 (so wie im Inventar), Rucksack 9-35, Rüstung 36-39 (Schuhe bis Helm), Zweithand 40. */
    public static final int HOTBAR = 9;
    public static final int MAIN_END = 36;
    public static final int OFFHAND = 40;
    public static final int SLOTS = 41;

    public static final class Layout {
        public String name;
        public String[] slots = new String[SLOTS];

        Layout(String name, Category... cats) {
            this.name = name;
            for (int i = 0; i < SLOTS; i++) {
                slots[i] = (i < cats.length ? cats[i] : Category.NONE).name();
            }
        }

        /** Vorlage "PvP": Diamant statt Netherit, Rucksack voller Totems, Totem in der Zweithand. */
        static Layout pvpTemplate() {
            Layout l = new Layout("PvP");
            applyPvpTemplate(l, true);
            return l;
        }
    }

    public List<Layout> layouts = new ArrayList<>();

    /** Fehlende Items beim Ausruesten automatisch ueber /shop und /ah kaufen (mit Bestaetigung der Summe). */
    public boolean autoBuy = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SorterConfig instance;

    public static SorterConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("hotbar-sortierer.json");
    }

    private static SorterConfig load() {
        SorterConfig cfg = null;
        try {
            Path p = path();
            if (Files.exists(p)) {
                cfg = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), SorterConfig.class);
            }
        } catch (Exception e) {
            cfg = null; // kaputte Datei: mit Standard neu anfangen
        }
        if (cfg == null || cfg.layouts == null) {
            cfg = new SorterConfig();
        }
        cfg.fillDefaults();
        return cfg;
    }

    private static final Category[] OLD_PVP_HOTBAR = {
        Category.SWORD, Category.AXE, Category.ENDER_PEARL, Category.GOLDEN_APPLE,
        Category.TOTEM, Category.POTION, Category.RANGED, Category.FOOD, Category.BLOCK };

    private static String item(net.minecraft.item.Item it) {
        return SlotRule.toText(it, java.util.Collections.emptyMap());
    }

    /**
     * Setzt die PvP-Vorlage. Bei einer aelteren Config (nur Hotbar) bleibt die Hotbar
     * erhalten, wenn der Nutzer sie nicht veraendert hat, wird sie auf Diamant-Items umgestellt.
     */
    static void applyPvpTemplate(Layout l, boolean replaceHotbar) {
        net.minecraft.item.Item[] hotbar = {
            net.minecraft.item.Items.DIAMOND_SWORD, net.minecraft.item.Items.DIAMOND_AXE,
            net.minecraft.item.Items.ENDER_PEARL, net.minecraft.item.Items.GOLDEN_APPLE,
            net.minecraft.item.Items.TOTEM_OF_UNDYING, net.minecraft.item.Items.SHIELD,
            net.minecraft.item.Items.BOW, net.minecraft.item.Items.COOKED_BEEF,
            net.minecraft.item.Items.OBSIDIAN };
        if (replaceHotbar) {
            for (int i = 0; i < HOTBAR; i++) {
                l.slots[i] = item(hotbar[i]);
            }
        }
        for (int i = HOTBAR; i < MAIN_END; i++) {
            l.slots[i] = item(net.minecraft.item.Items.TOTEM_OF_UNDYING);
        }
        l.slots[36] = item(net.minecraft.item.Items.DIAMOND_BOOTS);
        l.slots[37] = item(net.minecraft.item.Items.DIAMOND_LEGGINGS);
        l.slots[38] = item(net.minecraft.item.Items.DIAMOND_CHESTPLATE);
        l.slots[39] = item(net.minecraft.item.Items.DIAMOND_HELMET);
        l.slots[OFFHAND] = item(net.minecraft.item.Items.TOTEM_OF_UNDYING);
    }

    private static boolean isOldPvpHotbar(Layout l) {
        for (int i = 0; i < HOTBAR; i++) {
            if (!OLD_PVP_HOTBAR[i].name().equals(l.slots[i])) {
                return false;
            }
        }
        return true;
    }

    private void fillDefaults() {
        Layout[] defaults = {
            Layout.pvpTemplate(),
            new Layout("Bauen", Category.PICKAXE, Category.AXE, Category.SHOVEL, Category.BLOCK,
                    Category.BLOCK, Category.BLOCK, Category.WATER_BUCKET, Category.FOOD, Category.NONE),
            new Layout("Layout 3"),
            new Layout("Layout 4"),
            new Layout("Layout 5"),
        };
        while (layouts.size() < LAYOUTS) {
            layouts.add(defaults[layouts.size()]);
        }
        for (int li = 0; li < layouts.size(); li++) {
            Layout l = layouts.get(li);
            if (l.name == null) {
                l.name = "Layout";
            }
            boolean legacy = l.slots == null || l.slots.length < SLOTS;
            String[] fixed = new String[SLOTS];
            for (int i = 0; i < SLOTS; i++) {
                fixed[i] = (l.slots != null && i < l.slots.length && l.slots[i] != null)
                        ? l.slots[i] : Category.NONE.name();
            }
            l.slots = fixed;
            if (legacy && li == 0) {
                applyPvpTemplate(l, isOldPvpHotbar(l)); // alte Config: Vorlage auf Layout 1 anwenden
            }
        }
    }

    public Category getCategory(int layout, int slot) {
        return Category.fromName(layouts.get(layout).slots[slot]);
    }

    public void setCategory(int layout, int slot, Category c) {
        layouts.get(layout).slots[slot] = c.name();
    }

    public SlotRule getRule(int layout, int slot) {
        return SlotRule.parse(layouts.get(layout).slots[slot]);
    }

    public void setItem(int layout, int slot, net.minecraft.item.Item item,
            java.util.Map<String, Integer> enchants) {
        layouts.get(layout).slots[slot] = SlotRule.toText(item, enchants);
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // Speichern ist nicht kritisch
        }
    }
}
