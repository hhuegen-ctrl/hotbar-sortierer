package rucksack;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); // Spieler in der Naehe bekommen den neuen Besitzer
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        if (owner != null) {
            view.putString("owner", owner.toString());
            view.putString("owner_name", ownerName);
        }
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        String s = view.getStringOr("owner", "");
        UUID u = null;
        if (!s.isEmpty()) {
            try {
                u = UUID.fromString(s);
            } catch (IllegalArgumentException ignored) {
                // kaputter Eintrag: ignorieren
            }
        }
        this.owner = u;
        this.ownerName = view.getStringOr("owner_name", "");
    }
}
