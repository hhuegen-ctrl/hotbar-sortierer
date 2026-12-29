package rucksack;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> Server: 0 = Truhe zum Abgeben oeffnen, 1 = Upgrade freischalten (1000 Level). */
public record UpgradeActionPayload(int action) implements CustomPayload {
    public static final CustomPayload.Id<UpgradeActionPayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "upgrade_action"));
    public static final PacketCodec<RegistryByteBuf, UpgradeActionPayload> CODEC =
            PacketCodecs.VAR_INT.xmap(UpgradeActionPayload::new, UpgradeActionPayload::action).cast();

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
