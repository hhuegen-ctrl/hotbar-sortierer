package rucksack;

import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Liste der Upgrade-Kosten mit Fortschritt; von hier aus Gegenstaende abgeben und das Upgrade freischalten. */
public class UpgradeScreen extends Screen {
    private static final int W = 260;
    private final List<Integer> counts;
    private final boolean unlocked;

    public UpgradeScreen(List<Integer> counts, boolean unlocked) {
        super(Text.translatable("rucksackplus.upgrade.title"));
        this.counts = counts;
        this.unlocked = unlocked;
    }

    @Override
    protected void init() {
        int x0 = (this.width - W) / 2;
        int h = height();
        int y0 = Math.max(4, (this.height - h) / 2);
        int by = y0 + h - 28 - extra() * 24;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Gegenstände abgeben"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(0)))
                .dimensions(x0 + 8, by, 118, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal(unlocked ? "Freigeschaltet" : "Freischalten (1000 Level)"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(1)))
                .dimensions(x0 + 134, by, 118, 20).build());
        int row = 1;
        if (unlocked) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Zurückverwandeln (normaler Spieler)"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(3)))
                    .dimensions(x0 + 8, by + 24 * row, 244, 20).build());
            row++;
        }
        if (creative()) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Alles abgeben (Kreativ)"), b -> ClientPlayNetworking.send(new UpgradeActionPayload(2)))
                    .dimensions(x0 + 8, by + 24 * row, 244, 20).build());
        }
    }

    private int extra() {
        return (unlocked ? 1 : 0) + (creative() ? 1 : 0);
    }

    private static boolean creative() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && mc.player.isCreative();
    }

    private int height() {
        return 28 + (Upgrade.REQS.size() + 1) * 11 + 40 + extra() * 24;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x0 = (this.width - W) / 2;
        int h = height();
        int y0 = Math.max(4, (this.height - h) / 2);
        ctx.fill(x0, y0, x0 + W, y0 + h, 0xE0061018);
        ctx.fill(x0, y0, x0 + W, y0 + 1, 0xFF3CC8DC);
        ctx.fill(x0, y0 + h - 1, x0 + W, y0 + h, 0xFF3CC8DC);
        ctx.fill(x0, y0, x0 + 1, y0 + h, 0xFF3CC8DC);
        ctx.fill(x0 + W - 1, y0, x0 + W, y0 + h, 0xFF3CC8DC);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, y0 + 8, 0xFF7FF0FF);
        int y = y0 + 24;
        int lv = MinecraftClient.getInstance().player != null ? MinecraftClient.getInstance().player.experienceLevel : 0;
        line(ctx, x0, y, "Level (beim Freischalten)", Math.min(lv, Upgrade.LEVELS), Upgrade.LEVELS);
        y += 11;
        for (int i = 0; i < Upgrade.REQS.size(); i++) {
            Upgrade.Req r = Upgrade.REQS.get(i);
            int have = i < counts.size() ? counts.get(i) : 0;
            line(ctx, x0, y, r.label(), have, r.count());
            y += 11;
        }
        if (unlocked) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Upgrade ist freigeschaltet"), this.width / 2, y + 2, 0xFF80FF80);
        }
    }

    private void line(DrawContext ctx, int x0, int y, String label, int have, int need) {
        boolean done = have >= need;
        int c = done ? 0xFF80FF80 : 0xFFFFFFFF;
        ctx.drawTextWithShadow(this.textRenderer, Text.literal((done ? "✔ " : "• ") + label), x0 + 10, y, c);
        String n = have + " / " + need;
        ctx.drawTextWithShadow(this.textRenderer, Text.literal(n), x0 + W - 10 - this.textRenderer.getWidth(n), y, done ? 0xFF80FF80 : 0xFFFFC060);
    }
}
