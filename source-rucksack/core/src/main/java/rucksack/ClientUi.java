package rucksack;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import rucksack.launcher.api.ClientApi;
import rucksack.launcher.api.ScreenOps;
import rucksack.launcher.api.SlotOps;

/** Zeichnet das breitere/hoehere Inventar (links und rechts Spalten, oben Reihen) und den Ausbau-Knopf. */
public final class ClientUi implements ClientApi {
    private static final class State {
        int level = -1;
        Button button;
    }

    private final Map<AbstractContainerScreen<?>, State> states = new WeakHashMap<>();
    /** Wie weit die normalen Slots dieses Fensters aktuell nach rechts geschoben sind. */
    private final Map<AbstractContainerMenu, Integer> applied = new WeakHashMap<>();

    private static int level() {
        Player p = Minecraft.getInstance().player;
        return p == null ? 0 : Backpack.level(p);
    }

    private static int leftPx(int level) {
        return level >= 1 ? Backpack.LEFT_PX : 0;
    }

    private static int rightPx(int level) {
        return level >= 2 ? Backpack.LEFT_PX : 0;
    }

    private static int bottomRows(int level) {
        return Math.max(0, level - Backpack.SIDE_LEVELS);
    }

    private State state(AbstractContainerScreen<?> s) {
        return states.computeIfAbsent(s, k -> new State());
    }

    @Override
    public int shiftX(AbstractContainerScreen<?> screen) {
        return leftPx(level());
    }

    @Override
    public void initHead(AbstractContainerScreen<?> screen) {
        State st = state(screen);
        st.level = level();
        int left = leftPx(st.level);
        int rows = bottomRows(st.level);
        ((ScreenOps) screen).ruckSetSize(176 + left + rightPx(st.level), 166 + 18 * rows);
        // Normale Plaetze rutschen nach rechts, die Hotbar fuer jede neue Reihe 18 Pixel nach unten
        AbstractContainerMenu handler = screen.getMenu();
        int before = applied.getOrDefault(handler, 0);
        for (int i = 0; i <= 45 && i < handler.slots.size(); i++) {
            Slot slot = handler.getSlot(i);
            if ((Object) slot instanceof SlotOps o) {
                o.ruckSetX(slot.x - before + left);
                if (i >= 36 && i <= 44) {
                    o.ruckSetY(142 + 18 * rows);
                }
            }
        }
        applied.put(handler, left);
    }

    @Override
    public void initTail(AbstractContainerScreen<?> screen) {
        State st = state(screen);
        ScreenOps ops = (ScreenOps) screen;
        String what = st.level < Backpack.SIDE_LEVELS ? Backpack.COLS_PER_LEVEL + " Spalten" : "1 Reihe";
        st.button = Button.builder(Component.literal("Rucksack+"),
                b -> ClientPlayNetworking.send(new UpgradePayload()))
                .bounds(ops.ruckX() + leftPx(st.level) + 128, ops.ruckY() + 62, 46, 18)
                .tooltip(Tooltip.create(Component.literal("Inventar um " + what + " erweitern (" + Backpack.COST_LEVELS + " Level)")))
                .build();
        ops.ruckAddButton(st.button);
        place(screen, st);
    }

    private void place(AbstractContainerScreen<?> screen, State st) {
        Player p = Minecraft.getInstance().player;
        if (st.button == null || p == null) {
            return;
        }
        ScreenOps ops = (ScreenOps) screen;
        st.button.setVisible(Backpack.level(p) < Backpack.MAX_LEVEL);
        st.button.active = p.isCreative() || p.experienceLevel >= Backpack.COST_LEVELS;
        st.button.setPosition(ops.ruckX() + leftPx(st.level) + 128, ops.ruckY() + 62);
    }

    @Override
    public void beforeRender(AbstractContainerScreen<?> screen) {
        State st = state(screen);
        if (st.level != level()) {
            ((ScreenOps) screen).ruckReinit(); // neu aufbauen mit der neuen Groesse
            st = state(screen);
        }
        place(screen, st);
    }

    private static void box(GuiGraphicsExtractor ctx, int bx, int by) {
        ctx.fill(bx, by, bx + 18, by + 18, 0xFF373737);
        ctx.fill(bx + 1, by + 1, bx + 18, by + 18, 0xFFFFFFFF);
        ctx.fill(bx + 1, by + 1, bx + 17, by + 17, 0xFF8B8B8B);
    }

    @Override
    public void drawBackground(AbstractContainerScreen<?> screen, GuiGraphicsExtractor ctx) {
        int level = level();
        if (level <= 0) {
            return;
        }
        ScreenOps ops = (ScreenOps) screen;
        int x = ops.ruckX();
        int y = ops.ruckY();
        int left = leftPx(level);
        int right = rightPx(level);
        int rows = bottomRows(level);
        int xe = x + 176 + left + right;
        int h = 166 + 18 * rows;
        if (left > 0) {
            // linker Anbau; die linke Kante des normalen Fensters wird dabei uebermalt
            int x1 = x + left + 3;
            ctx.fill(x, y, x1, y + h, 0xFF000000);
            ctx.fill(x + 1, y + 1, x1, y + h - 1, 0xFF555555);
            ctx.fill(x + 1, y + 1, x1, y + 3, 0xFFFFFFFF);
            ctx.fill(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
            ctx.fill(x + 3, y + 3, x1, y + h - 3, 0xFFC6C6C6);
        }
        if (right > 0) {
            int xs = x + left + 173;
            ctx.fill(xs, y, xe, y + h, 0xFF000000);
            ctx.fill(xs, y + 1, xe - 1, y + h - 1, 0xFF555555);
            ctx.fill(xs, y + 1, xe - 3, y + 3, 0xFFFFFFFF);
            ctx.fill(xs, y + 3, xe - 3, y + h - 3, 0xFFC6C6C6);
        }
        if (rows > 0) {
            // Alles ab der dritten Inventar-Reihe neu zeichnen: neue Reihen, dann die Hotbar weiter unten
            int top = y + 137;
            ctx.fill(x, top, xe, y + h, 0xFF000000);
            ctx.fill(x + 1, top, xe - 1, y + h - 1, 0xFF555555);
            ctx.fill(x + 1, top, x + 3, y + h - 3, 0xFFFFFFFF);
            ctx.fill(x + 3, top, xe - 3, y + h - 3, 0xFFC6C6C6);
            for (int row = 0; row < rows; row++) {
                for (int col = 0; col < Backpack.BOTTOM_COLS; col++) {
                    box(ctx, x + Backpack.bottomX(col) - 1, y + 137 + row * 18);
                }
            }
            for (int col = 0; col < 9; col++) {
                box(ctx, x + left + 7 + col * 18, y + 141 + 18 * rows);
            }
        }
        for (int row = 0; row < Backpack.ROWS; row++) {
            for (int col = 0; col < Backpack.COLS_PER_LEVEL; col++) {
                if (left > 0) {
                    box(ctx, x + 7 + col * 18, y + 83 + row * 18);
                }
                if (right > 0) {
                    box(ctx, x + left + 169 + col * 18, y + 83 + row * 18);
                }
            }
        }
    }
}
