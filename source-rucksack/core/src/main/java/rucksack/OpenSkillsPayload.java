package rucksack;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client bittet den Server, den Skillbaum zu oeffnen (Taste). */
public record OpenSkillsPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenSkillsPayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("rucksackplus", "open_skills"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenSkillsPayload> CODEC =
            StreamCodec.unit(new OpenSkillsPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
