package rucksack;

import java.util.UUID;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

/** Server sagt dem Client: Labor-Menue oeffnen, Hologramm von diesem Spieler zeigen. */
public record OpenLabPayload(UUID owner, String name) implements CustomPayload {
    public static final CustomPayload.Id<OpenLabPayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "open_lab"));
    public static final PacketCodec<RegistryByteBuf, OpenLabPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, OpenLabPayload::owner,
            PacketCodecs.STRING, OpenLabPayload::name,
            OpenLabPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
