package rucksack;

import java.util.UUID;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

/** Labor-Menue: ein sich drehendes Hologramm (mit Skin und Ausruestung) des Spielers, der den Tisch geoeffnet hat. */
public class LabScreen extends Screen {
    private static final int W = 220;
    private static final int H = 210;
    private final UUID owner;
    private final String name;

    public LabScreen(UUID owner, String name) {
        super(Text.translatable("rucksackplus.lab.title"));
        this.owner = owner;
        this.name = name;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;
        int cy = 0xFF3CC8DC;
        // Rahmen und Hintergrund
        ctx.fill(x0, y0, x0 + W, y0 + H, 0xE0061018);
        ctx.fill(x0, y0, x0 + W, y0 + 1, cy);
        ctx.fill(x0, y0 + H - 1, x0 + W, y0 + H, cy);
        ctx.fill(x0, y0, x0 + 1, y0 + H, cy);
        ctx.fill(x0 + W - 1, y0, x0 + W, y0 + H, cy);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, y0 + 8, 0xFF7FF0FF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(name), this.width / 2, y0 + 20, 0xFFFFFFFF);

        int mx1 = x0 + 30;
        int my1 = y0 + 36;
        int mx2 = x0 + W - 30;
        int my2 = y0 + H - 30;
        ctx.fill(mx1, my1, mx2, my2, 0x40104050);

        MinecraftClient mc = MinecraftClient.getInstance();
        Entity e = mc.world != null ? mc.world.getPlayerByUuid(owner) : null;
        if (e instanceof PlayerEntity p) {
            float t = (mc.world.getTime() + delta) * 3.0f;
            try {
                drawSpinning(ctx, mx1, my1, mx2, my2 - 10, 62, p, t % 360.0f);
            } catch (Throwable ex) {
                // lieber kein Bild als ein Absturz
                ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Hologramm nicht verfügbar"), this.width / 2, (my1 + my2) / 2, 0xFFAAAAAA);
            }
        } else {
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("rucksackplus.lab.away"), this.width / 2, (my1 + my2) / 2, 0xFFAAAAAA);
        }
        // Hologramm-Optik: Scanlinien, Sockel
        for (int y = my1; y < my2; y += 3) {
            ctx.fill(mx1, y, mx2, y + 1, 0x1840E0F0);
        }
        int px = (mx1 + mx2) / 2;
        ctx.fill(px - 34, my2 - 8, px + 34, my2 - 6, 0xA040E0F0);
        ctx.fill(px - 28, my2 - 6, px + 28, my2 - 4, 0x6040E0F0);
        ctx.fill(px - 20, my2 - 4, px + 20, my2 - 2, 0x3040E0F0);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("rucksackplus.lab.hint"), this.width / 2, y0 + H - 16, 0xFF6090A0);
    }

    /** Wie das Inventar-Bild des Spielers, aber mit frei einstellbarem Drehwinkel (Grad). */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void drawSpinning(DrawContext ctx, int x1, int y1, int x2, int y2, int size, PlayerEntity p, float angle) {
        MinecraftClient mc = MinecraftClient.getInstance();
        EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(p);
        EntityRenderState st = renderer.getAndUpdateRenderState(p, 1.0f);
        st.light = 15728880;
        st.shadowPieces.clear();
        st.outlineColor = 0;
        HoloLook.hideHeldItems(st);
        if (st instanceof LivingEntityRenderState ls) {
            ls.bodyYaw = 180.0f + angle;
            ls.relativeHeadYaw = 0.0f;
            ls.pitch = 0.0f;
            ls.width = ls.width / ls.baseScale;
            ls.height = ls.height / ls.baseScale;
            ls.baseScale = 1.0f;
        }
        Vector3f offset = new Vector3f(0.0f, st.height / 2.0f + 0.0625f, 0.0f);
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf cam = new Quaternionf().rotateX(-0.12f);
        rot.mul(cam);
        ctx.addEntity(st, (float) size, offset, rot, cam, x1, y1, x2, y2);
    }
}
