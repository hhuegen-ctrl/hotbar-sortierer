package rucksack;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client bittet den Server, den Rucksack auszubauen. */
public record UpgradePayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UpgradePayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "upgrade"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradePayload> CODEC =
            StreamCodec.unit(new UpgradePayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
