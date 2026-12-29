package rucksack;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client bittet den Server, das Multitool zwischen Behutsamkeit und Glueck umzuschalten. */
public record ToggleModePayload() implements CustomPayload {
    public static final CustomPayload.Id<ToggleModePayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "toggle_mode"));
    public static final PacketCodec<RegistryByteBuf, ToggleModePayload> CODEC =
            PacketCodec.unit(new ToggleModePayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
