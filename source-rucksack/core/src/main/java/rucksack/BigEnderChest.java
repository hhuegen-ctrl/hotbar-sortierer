package rucksack;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;

/**
 * Enderkiste mit doppelter Groesse: 54 statt 27 Plaetze. Die ersten 27 sind die normale Enderkiste
 * (alter Inhalt bleibt), die zweiten 27 liegen zusaetzlich am Spieler.
 */
public final class BigEnderChest {
    public static AttachmentType<List<ItemStack>> EXTRA;
    private static boolean inited;

    private BigEnderChest() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        EXTRA = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "ender_extra"),
                b -> b.persistent(ItemStack.OPTIONAL_CODEC.listOf()).copyOnDeath().initializer(ArrayList::new));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !world.getBlockState(hit.getBlockPos()).is(Blocks.ENDER_CHEST)) {
                return InteractionResult.PASS;
            }
            if (player.isShiftKeyDown() && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            if (world.getBlockState(pos.above()).isRedstoneConductor(world, pos.above())) {
                return InteractionResult.PASS;     // zugebaut: normales Verhalten (geht nicht auf)
            }
            if (world instanceof ServerLevel sl && player instanceof ServerPlayer sp && sl.getBlockEntity(pos) instanceof EnderChestBlockEntity ec) {
                open(sl, sp, ec);
            }
            return InteractionResult.SUCCESS;
        });
    }

    public static void open(ServerLevel level, ServerPlayer p, EnderChestBlockEntity ec) {
        PlayerEnderChestContainer vanilla = p.getEnderChestInventory();
        vanilla.setActiveChest(ec);
        Big box = new Big(vanilla, p);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.sixRows(id, inv, box), Component.translatable("container.enderchest")));
        net.minecraft.world.entity.monster.piglin.PiglinAi.angerNearbyPiglins(level, p, true);
    }

    /** Die zusammengesetzte Kiste: 27 normale Plaetze plus 27 zusaetzliche. */
    static final class Big implements Container {
        private final PlayerEnderChestContainer vanilla;
        private final ServerPlayer owner;
        final SimpleContainer extra = new SimpleContainer(27);

        Big(PlayerEnderChestContainer vanilla, ServerPlayer owner) {
            this.vanilla = vanilla;
            this.owner = owner;
            List<ItemStack> saved = owner.getAttached(EXTRA);
            if (saved != null) {
                for (int i = 0; i < saved.size() && i < 27; i++) {
                    extra.setItem(i, saved.get(i).copy());
                }
            }
        }

        private void save() {
            List<ItemStack> list = new ArrayList<>();
            for (int i = 0; i < 27; i++) {
                list.add(extra.getItem(i).copy());
            }
            owner.setAttached(EXTRA, list);
        }

        @Override
        public int getContainerSize() {
            return 54;
        }

        @Override
        public boolean isEmpty() {
            return vanilla.isEmpty() && extra.isEmpty();
        }

        @Override
        public ItemStack getItem(int i) {
            return i < 27 ? vanilla.getItem(i) : extra.getItem(i - 27);
        }

        @Override
        public ItemStack removeItem(int i, int n) {
            ItemStack r = i < 27 ? vanilla.removeItem(i, n) : extra.removeItem(i - 27, n);
            setChanged();
            return r;
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            return i < 27 ? vanilla.removeItemNoUpdate(i) : extra.removeItemNoUpdate(i - 27);
        }

        @Override
        public void setItem(int i, ItemStack s) {
            if (i < 27) {
                vanilla.setItem(i, s);
            } else {
                extra.setItem(i - 27, s);
            }
            setChanged();
        }

        @Override
        public void setChanged() {
            vanilla.setChanged();
            save();
        }

        @Override
        public boolean stillValid(Player player) {
            return vanilla.stillValid(player);
        }

        @Override
        public void startOpen(ContainerUser user) {
            vanilla.startOpen(user);
        }

        @Override
        public void stopOpen(ContainerUser user) {
            save();
            vanilla.stopOpen(user);
        }

        @Override
        public void clearContent() {
            vanilla.clearContent();
            extra.clearContent();
            save();
        }
    }
}
