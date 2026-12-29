package rucksack;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> Server: 0 = verwandeln (normal <-> gross), 1 = Fluegel aus/ein, 2 = ins Innere (Basis) gehen. */
public record FormActionPayload(int action) implements CustomPayload {
    public static final CustomPayload.Id<FormActionPayload> ID =
            new CustomPayload.Id<>(Identifier.of("rucksackplus", "form_action"));
    public static final PacketCodec<RegistryByteBuf, FormActionPayload> CODEC =
            PacketCodecs.VAR_INT.xmap(FormActionPayload::new, FormActionPayload::action).cast();

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
