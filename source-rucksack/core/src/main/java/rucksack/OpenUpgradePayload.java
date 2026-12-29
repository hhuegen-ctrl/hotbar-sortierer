package rucksack;

import java.util.List;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server -> Client: Liste der Upgrade-Kosten mit dem Fortschritt anzeigen. */
public record OpenUpgradePayload(List<Integer> counts, boolean unlocked) implements CustomPayload {
    public static final CustomPayload.Id<OpenUpgradePayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "open_upgrade"));
    public static final PacketCodec<RegistryByteBuf, OpenUpgradePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT.collect(PacketCodecs.toList()), OpenUpgradePayload::counts,
            PacketCodecs.BOOLEAN, OpenUpgradePayload::unlocked,
            OpenUpgradePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
