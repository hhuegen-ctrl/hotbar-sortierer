package rucksack;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** /magnet: zieht Gegenstaende in der Naehe zum Spieler. */
public final class Magnet {
    public static final int BASE_RADIUS = 6;
    public static AttachmentType<Boolean> ON;
    private static boolean inited;

    private Magnet() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        ON = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "magnet_on"),
                b -> b.persistent(Codec.BOOL).copyOnDeath().initializer(() -> false));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 2 != 0) {
                return;
            }
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (isOn(p) && !p.isSpectator() && p.isAlive()) {
                    pull(p);
                }
            }
        });
    }

    public static boolean isOn(ServerPlayer p) {
        return Boolean.TRUE.equals(p.getAttached(ON));
    }

    public static int radius(ServerPlayer p) {
        return BASE_RADIUS + 2 * Skills.level(p, "sammler");
    }

    public static boolean toggle(ServerPlayer p) {
        boolean now = !isOn(p);
        p.setAttached(ON, now);
        p.sendSystemMessage(Component.literal(now ? "Magnet an (Reichweite " + radius(p) + " Blöcke)." : "Magnet aus.")
                .withStyle(now ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        return now;
    }

    /** Zieht Items ran. Gibt die Anzahl der gezogenen Item-Entities zurueck. */
    public static int pull(ServerPlayer p) {
        if (p.getInventory().getFreeSlot() < 0) {
            return 0;
        }
        int r = radius(p);
        Vec3 target = p.position().add(0, 0.4, 0);
        int n = 0;
        for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(r), x -> x.isAlive() && !x.hasPickUpDelay())) {
            Vec3 d = target.subtract(e.position());
            double len = d.length();
            if (len > r + 1 || len < 0.6) {
                continue;
            }
            e.setDeltaMovement(d.scale(0.5 / len));
            n++;
        }
        return n;
    }
}
