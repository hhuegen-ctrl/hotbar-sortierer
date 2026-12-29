package rucksack;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/**
 * Der grosse Koerper (Kaefer, 5x5 Hitbox, 3 hoch). Folgt dem Spieler. Ist der Spieler in der Basis, bleibt der Koerper stehen,
 * kann angegriffen werden, und jeder Treffer geht auf die Herzen des Spielers.
 */
public class FluggeraetEntity extends Entity {
    private static final TrackedData<Boolean> WINGS = DataTracker.registerData(FluggeraetEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> IN_BASE = DataTracker.registerData(FluggeraetEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private UUID owner;

    public FluggeraetEntity(EntityType<? extends FluggeraetEntity> type, World world) {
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
        return this.dataTracker.get(WINGS);
    }

    public void setWings(boolean v) {
        this.dataTracker.set(WINGS, v);
    }

    public boolean isInBase() {
        return this.dataTracker.get(IN_BASE);
    }

    public void setInBase(boolean v) {
        this.dataTracker.set(IN_BASE, v);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(WINGS, false);
        builder.add(IN_BASE, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.getEntityWorld() instanceof ServerWorld sw) || this.age % 20 != 0 || owner == null) {
            return;
        }
        ServerPlayerEntity p = sw.getServer().getPlayerManager().getPlayer(owner);
        // Gehoert der Koerper nicht mehr zum aktuellen Koerper des Spielers (z.B. nach dem Tod), verschwindet er
        if (p != null && !this.getUuid().equals(Aircraft.bodyUuid(p))) {
            this.discard();
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (!isInBase() || owner == null) {
            return false;
        }
        return forward(world.getServer().getPlayerManager().getPlayer(owner), source, amount);
    }

    /** Leitet einen Schlag auf den Koerper an den Spieler in der Basis weiter und warnt ihn. */
    public static boolean forward(ServerPlayerEntity p, DamageSource source, float amount) {
        if (p == null || !p.isAlive()) {
            return false;
        }
        p.damage(p.getEntityWorld(), source, amount);
        p.sendMessage(Text.literal("Dein Körper wird angegriffen!").formatted(Formatting.RED, Formatting.BOLD), true);
        p.getEntityWorld().playSound(null, p.getBlockPos(), SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1.0f, 0.6f);
        return true;
    }

    /** Nur angreifbar, solange der Spieler in der Basis ist (sonst ist der Spieler selbst das Ziel). */
    @Override
    public boolean canHit() {
        return !isRemoved() && isInBase();
    }

    @Override
    public boolean isCollidable(Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readCustomData(ReadView view) {
        String s = view.getString("owner", "");
        try {
            this.owner = s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            this.owner = null;
        }
        setWings(view.getBoolean("wings", false));
        setInBase(view.getBoolean("in_base", false));
    }

    @Override
    protected void writeCustomData(WriteView view) {
        if (owner != null) {
            view.putString("owner", owner.toString());
        }
        view.putBoolean("wings", hasWings());
        view.putBoolean("in_base", isInBase());
    }
}
