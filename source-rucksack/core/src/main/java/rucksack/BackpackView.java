package rucksack;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Das Rucksack-Fenster als Inventar mit 6 Reihen: oben bis zu 5 Reihen Inhalt (gesperrte Reihen als Platzhalter),
 * ganz unten die Leiste mit dem Ausbau-Knopf.
 */
public class BackpackView extends SimpleInventory {
    public static final int CONTENT_SLOTS = Backpack.MAX_SLOTS; // 45
    public static final int UPGRADE_SLOT = 49;
    public static final int TOTAL = 54;

    private final ServerPlayerEntity player;
    private int openRows;
    private boolean loading;

    public BackpackView(ServerPlayerEntity player) {
        super(TOTAL);
        this.player = player;
        this.openRows = 0;
        refresh(true);
        addListener(inv -> save());
    }

    public int rows() {
        return Backpack.rows(player);
    }

    /** Slot gehoert nicht dem Spieler: gesperrte Reihe oder Leiste unten. */
    public boolean isBlocked(int slot) {
        return slot >= rows() * 9 && slot < TOTAL;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return slot >= 0 && slot < rows() * 9;
    }

    /** Baut die Anzeige neu auf, z. B. nach einem Ausbau. */
    public void refresh(boolean fromData) {
        loading = true;
        int rows = rows();
        List<ItemStack> data = fromData ? Backpack.contents(player) : null;
        for (int i = 0; i < CONTENT_SLOTS; i++) {
            if (i < rows * 9) {
                if (fromData) {
                    setStack(i, i < data.size() ? data.get(i).copy() : ItemStack.EMPTY);
                } else if (i >= openRows * 9) {
                    setStack(i, ItemStack.EMPTY); // frisch freigeschaltet
                }
            } else {
                setStack(i, lockedStack());
            }
        }
        for (int i = CONTENT_SLOTS; i < TOTAL; i++) {
            setStack(i, i == UPGRADE_SLOT ? upgradeButton() : filler());
        }
        openRows = rows;
        loading = false;
    }

    private void save() {
        if (loading) {
            return;
        }
        int rows = rows();
        List<ItemStack> out = new ArrayList<>(CONTENT_SLOTS);
        for (int i = 0; i < CONTENT_SLOTS; i++) {
            out.add(i < rows * 9 ? getStack(i).copy() : ItemStack.EMPTY);
        }
        Backpack.setContents(player, out);
    }

    private static ItemStack named(ItemStack s, Text name, Text... lore) {
        s.set(DataComponentTypes.CUSTOM_NAME, name);
        if (lore.length > 0) {
            s.set(DataComponentTypes.LORE, new LoreComponent(List.of(lore)));
        }
        return s;
    }

    private static ItemStack lockedStack() {
        return named(new ItemStack(Items.BARRIER), Text.literal("Gesperrt").formatted(Formatting.RED),
                Text.literal("Mit dem Knopf unten freischalten.").formatted(Formatting.GRAY));
    }

    private static ItemStack filler() {
        return named(new ItemStack(Items.GRAY_STAINED_GLASS_PANE), Text.literal(" "));
    }

    private ItemStack upgradeButton() {
        int rows = rows();
        if (rows >= Backpack.MAX_ROWS) {
            return named(new ItemStack(Items.NETHER_STAR), Text.literal("Rucksack voll ausgebaut").formatted(Formatting.GOLD),
                    Text.literal(rows + " von " + Backpack.MAX_ROWS + " Reihen").formatted(Formatting.GRAY));
        }
        return named(new ItemStack(Items.EXPERIENCE_BOTTLE),
                Text.literal("Nächste Reihe freischalten").formatted(Formatting.GREEN),
                Text.literal("Kosten: " + Backpack.COST_LEVELS + " Level").formatted(Formatting.YELLOW),
                Text.literal("Jetzt: " + rows + " von " + Backpack.MAX_ROWS + " Reihen").formatted(Formatting.GRAY),
                Text.literal("Klick zum Kaufen").formatted(Formatting.GRAY));
    }
}
