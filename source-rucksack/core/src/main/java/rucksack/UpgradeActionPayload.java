package rucksack;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> Server: 0 = Truhe zum Abgeben oeffnen, 1 = Upgrade freischalten (1000 Level). */
public record UpgradeActionPayload(int action) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UpgradeActionPayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "upgrade_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradeActionPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(UpgradeActionPayload::new, UpgradeActionPayload::action).cast();

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
