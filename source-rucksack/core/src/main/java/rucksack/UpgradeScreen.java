package rucksack;

import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Liste der Upgrade-Kosten mit Fortschritt; von hier aus Gegenstaende abgeben und das Upgrade freischalten. */
public class UpgradeScreen extends Screen {
    private static final int W = 260;
    private final List<Integer> counts;
    private final boolean unlocked;

    public UpgradeScreen(List<Integer> counts, boolean unlocked) {
        super(Component.translatable("rucksackplus.upgrade.title"));
        this.counts = counts;
        this.unlocked = unlocked;
    }

    @Override
    protected void init() {
        int x0 = (this.width - W) / 2;
        int h = height();
        int y0 = Math.max(4, (this.height - h) / 2);
        int by = y0 + h - 28 - extra() * 24;
        this.addRenderableWidget(Button.builder(Component.literal("Gegenstände abgeben"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(0)))
                .bounds(x0 + 8, by, 118, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(unlocked ? "Freigeschaltet" : "Freischalten (1000 Level)"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(1)))
                .bounds(x0 + 134, by, 118, 20).build());
        int row = 1;
        if (unlocked) {
            this.addRenderableWidget(Button.builder(Component.literal("Zurückverwandeln (normaler Spieler)"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(3)))
                    .bounds(x0 + 8, by + 24 * row, 244, 20).build());
            row++;
        }
        if (creative()) {
            this.addRenderableWidget(Button.builder(Component.literal("Alles abgeben (Kreativ)"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(2)))
                    .bounds(x0 + 8, by + 24 * row, 244, 20).build());
        }
    }

    private int extra() {
        return (unlocked ? 1 : 0) + (creative() ? 1 : 0);
    }

    private static boolean creative() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isCreative();
    }

    private int height() {
        return 28 + (Upgrade.REQS.size() + 1) * 11 + 40 + extra() * 24;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        super.extractRenderState(ctx);
        float delta = ctx.partialTicks();
        int x0 = (this.width - W) / 2;
        int h = height();
        int y0 = Math.max(4, (this.height - h) / 2);
        ctx.fill(x0, y0, x0 + W, y0 + h, 0xE0061018);
        ctx.fill(x0, y0, x0 + W, y0 + 1, 0xFF3CC8DC);
        ctx.fill(x0, y0 + h - 1, x0 + W, y0 + h, 0xFF3CC8DC);
        ctx.fill(x0, y0, x0 + 1, y0 + h, 0xFF3CC8DC);
        ctx.fill(x0 + W - 1, y0, x0 + W, y0 + h, 0xFF3CC8DC);
        ctx.centeredText(this.font, this.title, this.width / 2, y0 + 8, 0xFF7FF0FF);
        int y = y0 + 24;
        int lv = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.experienceLevel : 0;
        line(ctx, x0, y, "Level (beim Freischalten)", Math.min(lv, Upgrade.LEVELS), Upgrade.LEVELS);
        y += 11;
        for (int i = 0; i < Upgrade.REQS.size(); i++) {
            Upgrade.Req r = Upgrade.REQS.get(i);
            int have = i < counts.size() ? counts.get(i) : 0;
            line(ctx, x0, y, r.label(), have, r.count());
            y += 11;
        }
        if (unlocked) {
            ctx.centeredText(this.font, Component.literal("Upgrade ist freigeschaltet"), this.width / 2, y + 2, 0xFF80FF80);
        }
    }

    private void line(GuiGraphicsExtractor ctx, int x0, int y, String label, int have, int need) {
        boolean done = have >= need;
        int c = done ? 0xFF80FF80 : 0xFFFFFFFF;
        ctx.text(this.font, Component.literal((done ? "✔ " : "• ") + label), x0 + 10, y, c);
        String n = have + " / " + need;
        ctx.text(this.font, Component.literal(n), x0 + W - 10 - this.font.width(n), y, done ? 0xFF80FF80 : 0xFFFFC060);
    }
}
