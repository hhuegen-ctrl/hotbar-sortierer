package de.pvphud;
import net.minecraft.client.*;
import net.minecraft.server.level.ParticleStatus;
import java.util.*;
/** FPS-Boost: ändert Grafikeinstellungen nur, solange er an ist. In options.txt bleiben immer die eigenen Werte des Spielers. */
public final class Boost {
    static final String[] NAMES = {"AUS", "NORMAL", "MAX", "KAMPF"};
    private record Old(Object own, Object boosted) {}
    private static final Map<OptionInstance<?>, Old> changed = new LinkedHashMap<>();
    static void apply(int level) {
        restore(); if (level <= 0) return;
        Options o = Minecraft.getInstance().options; boolean max = level >= 2, war = level >= 3;
        set(o.cloudStatus(), CloudStatus.OFF); set(o.entityShadows(), false); set(o.vignette(), false);
        set(o.biomeBlendRadius(), max ? 0 : 1); set(o.textureFiltering(), TextureFilteringMethod.NONE);
        set(o.chunkSectionFadeInTime(), 0.0); set(o.menuBackgroundBlurriness(), 0); set(o.improvedTransparency(), false);
        set(o.weatherRadius(), Math.min(o.weatherRadius().get(), max ? 3 : 5));
        if (o.particles().get() != ParticleStatus.MINIMAL) set(o.particles(), max ? ParticleStatus.MINIMAL : ParticleStatus.DECREASED);
        set(o.renderDistance(), Math.min(o.renderDistance().get(), war ? 6 : max ? 8 : 12));
        set(o.simulationDistance(), Math.min(o.simulationDistance().get(), war ? 5 : max ? 6 : 8));
        if (max) { set(o.cutoutLeaves(), false); set(o.ambientOcclusion(), false); }
        if (war) { set(o.entityDistanceScaling(), .5); set(o.enableVsync(), false); set(o.framerateLimit(), 260); set(o.bobView(), false); set(o.glintSpeed(), 0.0); }
        o.broadcastOptions();
    }
    static int level() { Config c = Config.get(); return c.perServerBoost ? c.serverBoost.getOrDefault(Style.server(), c.boost) : c.boost; }
    static void set(int l) { Config c = Config.get(); if (c.perServerBoost && Minecraft.getInstance().level != null) c.serverBoost.put(Style.server(), l); else c.boost = l; apply(l); Config.save(); }
    private static <T> void set(OptionInstance<T> i, T v) {
        T own = i.get(); if (own.equals(v)) return;
        i.set(v); changed.put(i, new Old(own, i.get()));
    }
    /** Hat der Spieler einen Wert inzwischen selbst geändert, bleibt seine Änderung. */
    @SuppressWarnings("unchecked") private static void restore() {
        changed.forEach((i, x) -> { if (i.get().equals(x.boosted)) ((OptionInstance<Object>) i).set(x.own); }); changed.clear();
    }
    private static boolean swapped;
    @SuppressWarnings("unchecked") public static void beforeSave() {
        changed.entrySet().removeIf(e -> !e.getKey().get().equals(e.getValue().boosted));
        changed.forEach((i, x) -> ((OptionInstance<Object>) i).value = x.own); swapped = true;
    }
    @SuppressWarnings("unchecked") public static void afterSave() {
        if (!swapped) return; swapped = false;
        changed.forEach((i, x) -> ((OptionInstance<Object>) i).value = x.boosted);
        if (!changed.isEmpty()) Minecraft.getInstance().options.broadcastOptions();
    }
}
