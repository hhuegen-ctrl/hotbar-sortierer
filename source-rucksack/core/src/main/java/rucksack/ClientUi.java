package rucksack;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import rucksack.launcher.api.ClientApi;
import rucksack.launcher.api.ScreenOps;
import rucksack.launcher.api.SlotOps;

/** Zeichnet das breitere/hoehere Inventar und den Ausbau-Knopf. */
public final class ClientUi implements ClientApi {
    private static final class State {
        int level = -1;
        ButtonWidget button;
    }

    private final Map<HandledScreen<?>, State> states = new WeakHashMap<>();

    private static int level() {
        PlayerEntity p = MinecraftClient.getInstance().player;
        return p == null ? 0 : Backpack.level(p);
    }

    private static int widthLevel(int level) {
        return Math.min(level, Backpack.SIDE_LEVELS);
    }

    private static int bottomRows(int level) {
        return Math.max(0, level - Backpack.SIDE_LEVELS);
    }

    private State state(HandledScreen<?> s) {
        return states.computeIfAbsent(s, k -> new State());
    }

    @Override
    public void initHead(HandledScreen<?> screen) {
        State st = state(screen);
        st.level = level();
        ((ScreenOps) screen).ruckSetSize(176 + 18 * Backpack.COLS_PER_LEVEL * widthLevel(st.level),
                166 + 18 * bottomRows(st.level));
        // Die Hotbar rutscht fuer jede neue Reihe 18 Pixel nach unten
        int hotbarY = 142 + 18 * bottomRows(st.level);
        for (int i = 36; i <= 44; i++) {
            Object slot = screen.getScreenHandler().getSlot(i);
            if (slot instanceof SlotOps o) {
                o.ruckSetY(hotbarY);
            }
        }
    }

    @Override
    public void initTail(HandledScreen<?> screen) {
        State st = state(screen);
        ScreenOps ops = (ScreenOps) screen;
        String what = st.level < Backpack.SIDE_LEVELS ? Backpack.COLS_PER_LEVEL + " Spalten" : "1 Reihe";
        st.button = ButtonWidget.builder(Text.literal("Rucksack+"),
                b -> ClientPlayNetworking.send(new UpgradePayload()))
                .dimensions(ops.ruckX() + 128, ops.ruckY() + 62, 46, 18)
                .tooltip(Tooltip.of(Text.literal("Inventar um " + what + " erweitern (" + Backpack.COST_LEVELS + " Level)")))
                .build();
        ops.ruckAddButton(st.button);
        place(screen, st);
    }

    private void place(HandledScreen<?> screen, State st) {
        PlayerEntity p = MinecraftClient.getInstance().player;
        if (st.button == null || p == null) {
            return;
        }
        ScreenOps ops = (ScreenOps) screen;
        st.button.visible = Backpack.level(p) < Backpack.MAX_LEVEL;
        st.button.active = p.isCreative() || p.experienceLevel >= Backpack.COST_LEVELS;
        st.button.setPosition(ops.ruckX() + 128, ops.ruckY() + 62);
    }

    @Override
    public void beforeRender(HandledScreen<?> screen) {
        State st = state(screen);
        if (st.level != level()) {
            ((ScreenOps) screen).ruckReinit(); // neu aufbauen mit der neuen Groesse
            st = state(screen);
        }
        place(screen, st);
    }

    private static void box(DrawContext ctx, int bx, int by) {
        ctx.fill(bx, by, bx + 18, by + 18, 0xFF373737);
        ctx.fill(bx + 1, by + 1, bx + 18, by + 18, 0xFFFFFFFF);
        ctx.fill(bx + 1, by + 1, bx + 17, by + 17, 0xFF8B8B8B);
    }

    @Override
    public void drawBackground(HandledScreen<?> screen, DrawContext ctx) {
        int level = level();
        if (level <= 0) {
            return;
        }
        ScreenOps ops = (ScreenOps) screen;
        int x = ops.ruckX();
        int y = ops.ruckY();
        int wl = widthLevel(level);
        int rows = bottomRows(level);
        int xe = x + 176 + 18 * Backpack.COLS_PER_LEVEL * wl;
        int h = 166 + 18 * rows;
        if (wl > 0) {
            int xs = x + 173;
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
                    int bx = col < 9 ? x + 7 + col * 18 : x + 169 + (col - 9) * 18;
                    box(ctx, bx, y + 137 + row * 18);
                }
            }
            for (int col = 0; col < 9; col++) {
                box(ctx, x + 7 + col * 18, y + 141 + 18 * rows);
            }
        }
        for (int row = 0; row < Backpack.ROWS; row++) {
            for (int col = 0; col < Backpack.COLS_PER_LEVEL * wl; col++) {
                box(ctx, x + 169 + col * 18, y + 83 + row * 18);
            }
        }
    }
}
