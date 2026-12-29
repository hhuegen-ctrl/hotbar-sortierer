package rucksack;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> Client: Liste der Upgrade-Kosten mit dem Fortschritt anzeigen. */
public record OpenUpgradePayload(List<Integer> counts, boolean unlocked) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenUpgradePayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "open_upgrade"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenUpgradePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), OpenUpgradePayload::counts,
            ByteBufCodecs.BOOL, OpenUpgradePayload::unlocked,
            OpenUpgradePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
