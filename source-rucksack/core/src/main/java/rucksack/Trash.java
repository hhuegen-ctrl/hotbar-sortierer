package rucksack;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;

/** /trash: ein leeres Fenster. Alles, was beim Schliessen darin liegt, ist weg. */
public final class Trash {
    private Trash() {
    }

    /** Ein frischer, leerer Behaelter pro Oeffnen: nichts wird irgendwo gespeichert. */
    static ChestMenu menu(int id, net.minecraft.world.entity.player.Inventory inv) {
        return ChestMenu.threeRows(id, inv, new SimpleContainer(27));
    }

    public static void open(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> menu(id, inv),
                Component.literal("Mülleimer (Inhalt wird gelöscht)").withStyle(ChatFormatting.DARK_RED)));
    }
}
