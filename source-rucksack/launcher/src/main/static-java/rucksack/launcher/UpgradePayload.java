package rucksack.launcher;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client bittet den Server, die naechste Rucksack-Reihe freizuschalten. */
public record UpgradePayload() implements CustomPayload {
    public static final CustomPayload.Id<UpgradePayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "upgrade"));
    public static final PacketCodec<RegistryByteBuf, UpgradePayload> CODEC =
            PacketCodec.unit(new UpgradePayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
