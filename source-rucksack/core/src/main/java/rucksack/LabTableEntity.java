package rucksack;

import java.util.UUID;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;

/** Merkt sich, welcher Spieler den Labortisch zuletzt geoeffnet hat (fuer das Hologramm). */
public class LabTableEntity extends BlockEntity {
    private UUID owner;
    private String ownerName = "";

    public LabTableEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.LAB_TABLE_ENTITY, pos, state);
    }

    public UUID getOwner() {
        return owner;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwner(UUID id, String name) {
        this.owner = id;
        this.ownerName = name == null ? "" : name;
        markDirty();
        if (world != null && !world.isClient()) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3); // Spieler in der Naehe bekommen den neuen Besitzer
        }
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createComponentlessNbt(registries);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (owner != null) {
            view.putString("owner", owner.toString());
            view.putString("owner_name", ownerName);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        String s = view.getString("owner", "");
        UUID u = null;
        if (!s.isEmpty()) {
            try {
                u = UUID.fromString(s);
            } catch (IllegalArgumentException ignored) {
                // kaputter Eintrag: ignorieren
            }
        }
        this.owner = u;
        this.ownerName = view.getString("owner_name", "");
    }
}
