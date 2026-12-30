package rucksack;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Schuetzt vor einem Speicherfehler: Minecraft kann keinen Behaelter speichern (Rucksack, Schulkerkiste),
 * in dem ein Stapel groesser als 99 liegt. Dann wird das ganze Anhaenge-Feld des Spielers verworfen und der
 * getragene Rucksack ist beim naechsten Betreten weg. Hier werden solche Stapel vor dem Speichern auf 99
 * gekuerzt; der Rest kommt ins Inventar.
 */
public final class SaveGuard {
    static final int LIMIT = 99;
    /** Zielgroesse: Stapel werden auf 64 aufgeteilt (die Stapelgroesse ist wieder 64). */
    static final int TARGET = 64;
    private static boolean inited;

    private SaveGuard() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> sanitize(handler.player));
        ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> all(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(SaveGuard::all);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 100 == 0) {
                all(server);
            }
        });
    }

    private static void all(MinecraftServer server) {
        for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
            sanitize(p);
        }
    }

    /**
     * Stapel im Inventar, die groesser sind als die Stapelgroesse des Gegenstands (zum Beispiel 128er aus der Zeit, als die Grenze noch bei 128 lag),
     * werden aufgeteilt: die ersten 64 bleiben im Slot, der Rest kommt in leere Inventarslots. Ist kein Slot frei, bleibt der Rest, wo er ist
     * (nichts geht verloren und nichts wird auf den Boden geworfen). Gibt die Zahl der aufgeteilten Stapel zurueck.
     */
    static int splitOversize(ServerPlayer p) {
        int split = 0;
        net.minecraft.world.entity.player.Inventory inv = p.getInventory();
        int main = Math.min(36, inv.getContainerSize());
        for (int i = 0; i < main; i++) {
            ItemStack s = inv.getItem(i);
            int max = Math.max(1, Math.min(TARGET, s.getMaxStackSize()));
            if (s.isEmpty() || s.getCount() <= max) {
                continue;
            }
            boolean did = false;
            while (s.getCount() > max) {
                int free = -1;
                for (int j = 0; j < main; j++) {
                    if (inv.getItem(j).isEmpty()) {
                        free = j;
                        break;
                    }
                }
                if (free < 0) {
                    s.setCount(max);   // kein Platz: der Rest wird geloescht
                    did = true;
                    break;
                }
                int move = Math.min(max, s.getCount() - max);
                ItemStack extra = s.copy();
                extra.setCount(move);
                s.shrink(move);
                inv.setItem(free, extra);
                did = true;
            }
            if (did) {
                split++;
            }
        }
        return split;
    }

    /** Kuerzt zu grosse Stapel in Behaeltern des Spielers. Gibt zurueck, wie viele Stapel gekuerzt wurden. */
    public static int sanitize(ServerPlayer p) {
        try {
            List<ItemStack> overflow = new ArrayList<>();
            int split = splitOversize(p);
            if (split > 0) {
                p.sendSystemMessage(Component.literal("Die Stapelgröße ist wieder 64. " + split + " zu große Stapel habe ich auf leere Inventarslots aufgeteilt, was nicht mehr passte, ist gelöscht.").withStyle(ChatFormatting.YELLOW));
            }
            int changed = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                changed += fix(p.getInventory().getItem(i), overflow);
            }
            ItemStack worn = TravelerPack.worn(p);
            int w = fix(worn, overflow);
            if (w > 0) {
                TravelerPack.refresh(p);
            }
            changed += w;
            if (changed > 0) {
                for (ItemStack extra : overflow) {
                    if (!p.getInventory().add(extra)) {
                        net.minecraft.world.level.block.Block.popResource(p.level(), p.blockPosition(), extra);
                    }
                }
                p.sendSystemMessage(Component.literal("Stapel über 64 in deinen Rucksäcken und Kisten wurden aufgeteilt (" + changed
                        + " Stapel). Was nicht mehr hineinpasste, ist gelöscht.").withStyle(ChatFormatting.YELLOW));
            }
            return changed;
        } catch (RuntimeException e) {
            System.out.println("[Rucksack Plus] SaveGuard: " + e);
            return 0;
        }
    }

    /** Kuerzt Stapel ueber 99 in allen Behaelter-Komponenten (auch verschachtelt). Der Rest kommt in overflow. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    static int fix(ItemStack s, List<ItemStack> overflow) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        int n = 0;
        List<TypedDataComponent<?>> comps = new ArrayList<>();
        for (TypedDataComponent<?> t : s.getComponents()) {
            comps.add(t);
        }
        for (TypedDataComponent<?> t : comps) {
            if (!(t.value() instanceof ItemContainerContents icc)) {
                continue;
            }
            List<ItemStack> slots = icc.itemCopies().collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            int before = n;
            for (int si = 0; si < slots.size(); si++) {
                ItemStack it = slots.get(si);
                if (it.isEmpty()) {
                    continue;
                }
                n += fix(it, overflow);
                int tmax = Math.max(1, Math.min(TARGET, it.getMaxStackSize()));
                while (it.getCount() > tmax) {
                    int free = -1;
                    for (int j = 0; j < slots.size(); j++) {
                        if (slots.get(j).isEmpty()) {
                            free = j;
                            break;
                        }
                    }
                    if (free < 0) {
                        it.setCount(tmax);   // kein Platz im Behaelter: der Rest wird geloescht
                        n++;
                        break;
                    }
                    int move = Math.min(tmax, it.getCount() - tmax);
                    ItemStack extra = it.copy();
                    extra.setCount(move);
                    it.shrink(move);
                    slots.set(free, extra);
                    n++;
                }
                while (it.getCount() > LIMIT) {
                    int over = Math.min(it.getCount() - LIMIT, LIMIT);
                    ItemStack extra = it.copy();
                    extra.setCount(over);
                    it.shrink(over);
                    overflow.add(extra);
                    n++;
                }
            }
            if (n > before) {
                s.set((DataComponentType) t.type(), icc.copyWithContents(slots.stream()));
            }
        }
        return n;
    }
}
