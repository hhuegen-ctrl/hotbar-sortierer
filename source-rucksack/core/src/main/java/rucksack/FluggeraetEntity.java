package rucksack;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Der grosse Koerper (Kaefer, 5x5 Hitbox, 3 hoch). Folgt dem Spieler. Ist der Spieler in der Basis, bleibt der Koerper stehen,
 * kann angegriffen werden, und jeder Treffer geht auf die Herzen des Spielers.
 */
public class FluggeraetEntity extends Entity {
    private static final EntityDataAccessor<Boolean> WINGS = SynchedEntityData.defineId(FluggeraetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IN_BASE = SynchedEntityData.defineId(FluggeraetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(FluggeraetEntity.class, EntityDataSerializers.INT);
    private UUID owner;

    public FluggeraetEntity(EntityType<? extends FluggeraetEntity> type, Level world) {
        super(type, world);
        this.setNoGravity(true);
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public boolean hasWings() {
        return this.entityData.get(WINGS);
    }

    public void setWings(boolean v) {
        this.entityData.set(WINGS, v);
    }

    public boolean isInBase() {
        return this.entityData.get(IN_BASE);
    }

    public void setInBase(boolean v) {
        this.entityData.set(IN_BASE, v);
    }

    /** Netzwerk-Kennung des Besitzers (damit der Client weiss, welcher Koerper zu ihm gehoert). */
    public int getOwnerId() {
        return this.entityData.get(OWNER_ID);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER_ID, -1);
        builder.define(WINGS, false);
        builder.define(IN_BASE, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel sw) || (this.tickCount % 20 != 0 && this.tickCount > 2) || owner == null) {
            return;
        }
        ServerPlayer p = sw.getServer().getPlayerList().getPlayer(owner);
        if (p != null && getOwnerId() != p.getId()) {
            this.entityData.set(OWNER_ID, p.getId());
        }
        // Gehoert der Koerper nicht mehr zum aktuellen Koerper des Spielers (z.B. nach dem Tod), verschwindet er
        if (p != null && !this.getUUID().equals(Aircraft.bodyUuid(p))) {
            this.discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
        if (!isInBase() || owner == null) {
            return false;
        }
        return forward(world.getServer().getPlayerList().getPlayer(owner), source, amount);
    }

    /** Leitet einen Schlag auf den Koerper an den Spieler in der Basis weiter und warnt ihn. */
    public static boolean forward(ServerPlayer p, DamageSource source, float amount) {
        if (p == null || !p.isAlive()) {
            return false;
        }
        p.hurtServer(p.level(), source, amount);
        p.sendOverlayMessage(Component.literal("Dein Körper wird angegriffen!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0f, 0.6f);
        return true;
    }

    /** Nur angreifbar, solange der Spieler in der Basis ist (sonst ist der Spieler selbst das Ziel). */
    @Override
    public boolean isPickable() {
        return !isRemoved() && isInBase();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        String s = view.getStringOr("owner", "");
        try {
            this.owner = s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            this.owner = null;
        }
        setWings(view.getBooleanOr("wings", false));
        setInBase(view.getBooleanOr("in_base", false));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        if (owner != null) {
            view.putString("owner", owner.toString());
        }
        view.putBoolean("wings", hasWings());
        view.putBoolean("in_base", isInBase());
    }
}
