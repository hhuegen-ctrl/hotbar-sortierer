package rucksack;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server sagt dem Client: Labor-Menue oeffnen, Hologramm von diesem Spieler zeigen. */
public record OpenLabPayload(UUID owner, String name) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenLabPayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "open_lab"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenLabPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OpenLabPayload::owner,
            ByteBufCodecs.STRING_UTF8, OpenLabPayload::name,
            OpenLabPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
