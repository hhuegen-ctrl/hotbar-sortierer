package rucksack;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/** Kleines Klick-Menue (wie eine Truhe, aber nichts darin ist herausnehmbar). */
public final class Gui extends ChestMenu {
    /** Wird bei einem normalen Klick auf einen Platz des Menues aufgerufen. */
    public interface Click {
        void on(ServerPlayer p, int slot, Gui gui);
    }

    public final SimpleContainer box;
    private final Click click;
    private final BiConsumer<ServerPlayer, SimpleContainer> fill;
    private final ServerPlayer owner;

    private Gui(MenuType<?> type, int id, Inventory inv, ServerPlayer owner, SimpleContainer box, int rows,
            BiConsumer<ServerPlayer, SimpleContainer> fill, Click click) {
        super(type, id, inv, box, rows);
        this.owner = owner;
        this.box = box;
        this.fill = fill;
        this.click = click;
        refresh();
    }

    /** Fuellt das Menue neu (nach einem Klick). */
    public void refresh() {
        for (int i = 0; i < box.getContainerSize(); i++) {
            box.setItem(i, item(Items.STAINED_GLASS_PANE.gray(), Component.literal(" ")));
        }
        fill.accept(owner, box);
        broadcastChanges();
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (slot >= 0 && slot < box.getContainerSize()) {
            if (player instanceof ServerPlayer sp && input == ContainerInput.PICKUP && click != null) {
                click.on(sp, slot, this);
            }
            return;
        }
        if (input == ContainerInput.PICKUP_ALL || input == ContainerInput.QUICK_MOVE) {
            return;
        }
        super.clicked(slot, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    public static Gui open(ServerPlayer p, Component title, int rows, BiConsumer<ServerPlayer, SimpleContainer> fill, Click click) {
        MenuType<?> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
        Gui[] holder = new Gui[1];
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> {
            holder[0] = new Gui(type, id, inv, p, new SimpleContainer(rows * 9), rows, fill, click);
            return holder[0];
        }, title));
        return holder[0];
    }

    public static ItemStack item(Item item, Component name, Component... lore) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, name.copy().withStyle(st -> st.withItalic(false)));
        if (lore.length > 0) {
            s.set(DataComponents.LORE, new ItemLore(List.of(lore)));
        }
        return s;
    }

    public static Component grey(String s) {
        return Component.literal(s).withStyle(ChatFormatting.GRAY);
    }
}
