package rucksack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /tpa: Teleport-Anfrage an einen Mitspieler. Der andere nimmt mit /tpaccept an oder lehnt mit /tpdeny ab. */
public final class Tpa {
    static final long TIMEOUT_MS = 60_000;

    private record Request(UUID from, ServerPlayer ref, long time) {
    }

    /** Ziel-Spieler -> offene Anfrage (nur die neueste pro Ziel). */
    private static final Map<UUID, Request> OPEN = new HashMap<>();

    private Tpa() {
    }

    public static boolean request(ServerPlayer from, ServerPlayer to) {
        if (from.getUUID().equals(to.getUUID())) {
            from.sendSystemMessage(Component.literal("Du kannst dich nicht zu dir selbst teleportieren.").withStyle(ChatFormatting.RED));
            return false;
        }
        OPEN.put(to.getUUID(), new Request(from.getUUID(), from, System.currentTimeMillis()));
        from.sendSystemMessage(Component.literal("Anfrage an " + to.getGameProfile().name() + " geschickt (60 Sekunden gültig).").withStyle(ChatFormatting.GREEN));
        Component yes = Component.literal("[Annehmen]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true).withClickEvent(new ClickEvent.RunCommand("/tpaccept")));
        Component no = Component.literal("[Ablehnen]").withStyle(s -> s.withColor(ChatFormatting.RED).withBold(true).withClickEvent(new ClickEvent.RunCommand("/tpdeny")));
        to.sendSystemMessage(Component.literal(from.getGameProfile().name() + " möchte sich zu dir teleportieren. ").withStyle(ChatFormatting.GOLD)
                .append(yes).append(Component.literal(" ")).append(no));
        return true;
    }

    /** Gibt den Anfragenden zurueck (und loescht die Anfrage), oder null wenn keine gueltige da ist. */
    private static ServerPlayer take(ServerPlayer target) {
        Request r = OPEN.remove(target.getUUID());
        if (r == null) {
            target.sendSystemMessage(Component.literal("Es gibt keine offene Anfrage.").withStyle(ChatFormatting.RED));
            return null;
        }
        if (System.currentTimeMillis() - r.time() > TIMEOUT_MS) {
            target.sendSystemMessage(Component.literal("Die Anfrage ist abgelaufen.").withStyle(ChatFormatting.RED));
            return null;
        }
        ServerPlayer from = target.level().getServer().getPlayerList().getPlayer(r.from());
        if (from == null && !r.ref().isRemoved()) {
            from = r.ref();
        }
        if (from == null) {
            target.sendSystemMessage(Component.literal("Der Spieler ist nicht mehr online.").withStyle(ChatFormatting.RED));
        }
        return from;
    }

    public static boolean accept(ServerPlayer target) {
        ServerPlayer from = take(target);
        if (from == null) {
            return false;
        }
        from.teleportTo((net.minecraft.server.level.ServerLevel) target.level(), target.getX(), target.getY(), target.getZ(), Set.of(), target.getYRot(), target.getXRot(), true);
        from.sendSystemMessage(Component.literal("Teleport zu " + target.getGameProfile().name() + "!").withStyle(ChatFormatting.GREEN));
        target.sendSystemMessage(Component.literal(from.getGameProfile().name() + " ist bei dir angekommen.").withStyle(ChatFormatting.GREEN));
        return true;
    }

    public static boolean deny(ServerPlayer target) {
        ServerPlayer from = take(target);
        target.sendSystemMessage(Component.literal("Anfrage abgelehnt.").withStyle(ChatFormatting.YELLOW));
        if (from != null) {
            from.sendSystemMessage(Component.literal(target.getGameProfile().name() + " hat deine Anfrage abgelehnt.").withStyle(ChatFormatting.RED));
        }
        return true;
    }

    /** Fuer Tests. */
    static boolean hasRequest(ServerPlayer target) {
        return OPEN.containsKey(target.getUUID());
    }
}
