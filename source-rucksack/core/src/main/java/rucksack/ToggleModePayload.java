package rucksack;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client bittet den Server, das Multitool zwischen Behutsamkeit und Glueck umzuschalten. */
public record ToggleModePayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ToggleModePayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "toggle_mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleModePayload> CODEC =
            StreamCodec.unit(new ToggleModePayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
