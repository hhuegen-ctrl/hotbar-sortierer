package rucksack;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Kaefig: Rechtsklick auf JEDES Tier/Mob (auch Enderdrache und Wither) oder einen Dorfbewohner faengt es ein, Rechtsklick auf einen Block laesst es wieder frei. */
public final class Cage {
    static final String K_CAGE = "rucksack_cage";
    static final String K_ENTITY = "rucksack_cage_entity";
    private static boolean inited;

    private Cage() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            ItemStack s = player.getItemInHand(hand);
            if (!isCage(s) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (isFull(s) || !canCatch(entity)) {
                return InteractionResult.SUCCESS;
            }
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                capture(sl, sp, hand, entity);
            }
            return InteractionResult.SUCCESS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack s = player.getItemInHand(hand);
            if (!isCage(s) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (!isFull(s)) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                BlockPos at = hit.getBlockPos().relative(hit.getDirection());
                release(sl, sp, hand, at);
            }
            return InteractionResult.SUCCESS;
        });
    }

    /** Leerer Kaefig (genauso wie im Rezept). */
    public static ItemStack empty() {
        ItemStack s = new ItemStack(Items.STICK);
        CompoundTag t = new CompoundTag();
        t.putBoolean(K_CAGE, true);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        s.set(DataComponents.ITEM_MODEL, Identifier.parse("minecraft:iron_bars"));
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        s.set(DataComponents.ITEM_NAME, Component.literal("Käfig"));
        return s;
    }

    public static boolean isCage(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().getBooleanOr(K_CAGE, false);
    }

    public static boolean isFull(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().contains(K_ENTITY);
    }

    public static boolean canCatch(Entity e) {
        return e instanceof Mob && !e.isRemoved();
    }

    public static void capture(ServerLevel level, ServerPlayer p, InteractionHand hand, Entity e) {
        if (e instanceof Leashable l && l.isLeashed()) {
            l.dropLeash();
        }
        // Tier sitzt in Boot/auf Pferd oder hat Reiter: vorher trennen, sonst gaeben es Reiter-Duplikate
        if (e.isPassenger()) {
            e.stopRiding();
        }
        if (e.isVehicle()) {
            e.ejectPassengers();
        }
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        if (!e.save(out)) {
            return;
        }
        CompoundTag tag = out.buildResult();
        tag.remove("UUID");
        ItemStack full = empty();
        CompoundTag data = new CompoundTag();
        data.putBoolean(K_CAGE, true);
        data.put(K_ENTITY, tag);
        full.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        Component name = e.hasCustomName() ? e.getCustomName() : e.getType().getDescription();
        full.set(DataComponents.ITEM_NAME, Component.literal("Käfig: ").append(name));
        full.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        e.discard();
        ItemStack hold = p.getItemInHand(hand);
        if (hold.getCount() <= 1) {
            p.setItemInHand(hand, full);
        } else {
            hold.shrink(1);
            if (!p.getInventory().add(full)) {
                net.minecraft.world.level.block.Block.popResource(level, p.blockPosition(), full);
            }
        }
        level.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 1f);
        p.sendOverlayMessage(Component.literal("Eingefangen: ").append(name).withStyle(ChatFormatting.GREEN));
    }

    public static boolean release(ServerLevel level, ServerPlayer p, InteractionHand hand, BlockPos at) {
        ItemStack s = p.getItemInHand(hand);
        CompoundTag tag = s.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(K_ENTITY);
        if (tag.isEmpty()) {
            return false;
        }
        var in = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag);
        Entity e = EntityType.loadEntityRecursive(in, level, EntitySpawnReason.COMMAND, EntityProcessor.NOP);
        if (e == null) {
            p.sendOverlayMessage(Component.literal("Der Käfig ist kaputt, das Tier konnte nicht freigelassen werden.").withStyle(ChatFormatting.RED));
            return false;
        }
        e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot() + 180f, 0f);
        level.addFreshEntity(e);
        ItemStack back = empty();
        if (s.getCount() <= 1) {
            p.setItemInHand(hand, back);
        } else {
            s.shrink(1);
            if (!p.getInventory().add(back)) {
                net.minecraft.world.level.block.Block.popResource(level, p.blockPosition(), back);
            }
        }
        level.playSound(null, at, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 0.8f);
        return true;
    }
}
