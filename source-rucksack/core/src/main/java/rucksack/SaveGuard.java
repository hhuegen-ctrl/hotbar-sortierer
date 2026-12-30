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

    /** Kuerzt zu grosse Stapel in Behaeltern des Spielers. Gibt zurueck, wie viele Stapel gekuerzt wurden. */
    public static int sanitize(ServerPlayer p) {
        try {
            List<ItemStack> overflow = new ArrayList<>();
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
                p.sendSystemMessage(Component.literal("Achtung: In deinem Rucksack lagen Stapel über 99 Stück. Minecraft kann das nicht speichern und der Rucksack wäre beim nächsten Betreten weg gewesen. Ich habe " + changed
                        + " Stapel auf 99 gekürzt, der Rest liegt in deinem Inventar.").withStyle(ChatFormatting.YELLOW));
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
            for (ItemStack it : slots) {
                if (it.isEmpty()) {
                    continue;
                }
                n += fix(it, overflow);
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
