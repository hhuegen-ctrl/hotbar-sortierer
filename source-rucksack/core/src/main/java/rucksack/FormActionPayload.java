package rucksack;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> Server: 0 = verwandeln (normal <-> gross), 1 = Fluegel aus/ein, 2 = ins Innere (Basis) gehen. */
public record FormActionPayload(int action) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FormActionPayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "form_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FormActionPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(FormActionPayload::new, FormActionPayload::action).cast();

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
