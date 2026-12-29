package rucksack;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client bittet den Server, den Rucksack zu oeffnen. */
public record OpenBackpackPayload() implements CustomPayload {
    public static final CustomPayload.Id<OpenBackpackPayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "open"));
    public static final PacketCodec<RegistryByteBuf, OpenBackpackPayload> CODEC =
            PacketCodec.unit(new OpenBackpackPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
