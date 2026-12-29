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
    public static final int SLOTS = 9;

    public static final class Layout {
        public String name;
        public String[] slots = new String[SLOTS];

        Layout(String name, Category... cats) {
            this.name = name;
            for (int i = 0; i < SLOTS; i++) {
                slots[i] = (i < cats.length ? cats[i] : Category.NONE).name();
            }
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

    private void fillDefaults() {
        Layout[] defaults = {
            new Layout("PvP", Category.SWORD, Category.AXE, Category.ENDER_PEARL, Category.GOLDEN_APPLE,
                    Category.TOTEM, Category.POTION, Category.RANGED, Category.FOOD, Category.BLOCK),
            new Layout("Bauen", Category.PICKAXE, Category.AXE, Category.SHOVEL, Category.BLOCK,
                    Category.BLOCK, Category.BLOCK, Category.WATER_BUCKET, Category.FOOD, Category.NONE),
            new Layout("Layout 3"),
            new Layout("Layout 4"),
            new Layout("Layout 5"),
        };
        while (layouts.size() < LAYOUTS) {
            layouts.add(defaults[layouts.size()]);
        }
        for (Layout l : layouts) {
            if (l.name == null) {
                l.name = "Layout";
            }
            if (l.slots == null || l.slots.length != SLOTS) {
                String[] fixed = new String[SLOTS];
                for (int i = 0; i < SLOTS; i++) {
                    fixed[i] = (l.slots != null && i < l.slots.length && l.slots[i] != null)
                            ? l.slots[i] : Category.NONE.name();
                }
                l.slots = fixed;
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
