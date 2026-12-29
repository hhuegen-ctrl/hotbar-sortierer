package rucksack;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Labor-Menue: ein sich drehendes Hologramm (mit Skin und Ausruestung) des Spielers, der den Tisch geoeffnet hat. */
public class LabScreen extends Screen {
    private static final int W = 220;
    private static final int H = 210;
    private final UUID owner;
    private final String name;

    public LabScreen(UUID owner, String name) {
        super(Component.translatable("rucksackplus.lab.title"));
        this.owner = owner;
        this.name = name;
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
        int y0 = (this.height - H) / 2;
        int cy = 0xFF3CC8DC;
        // Rahmen und Hintergrund
        ctx.fill(x0, y0, x0 + W, y0 + H, 0xE0061018);
        ctx.fill(x0, y0, x0 + W, y0 + 1, cy);
        ctx.fill(x0, y0 + H - 1, x0 + W, y0 + H, cy);
        ctx.fill(x0, y0, x0 + 1, y0 + H, cy);
        ctx.fill(x0 + W - 1, y0, x0 + W, y0 + H, cy);
        ctx.centeredText(this.font, this.title, this.width / 2, y0 + 8, 0xFF7FF0FF);
        ctx.centeredText(this.font, Component.literal(name), this.width / 2, y0 + 20, 0xFFFFFFFF);

        int mx1 = x0 + 30;
        int my1 = y0 + 36;
        int mx2 = x0 + W - 30;
        int my2 = y0 + H - 30;
        ctx.fill(mx1, my1, mx2, my2, 0x40104050);

        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level != null ? mc.level.getPlayerByUUID(owner) : null;
        if (e instanceof Player p) {
            float t = (mc.level.getGameTime() + delta) * 3.0f;
            try {
                drawSpinning(ctx, mx1, my1, mx2, my2 - 10, 62, p, t % 360.0f);
            } catch (Throwable ex) {
                // lieber kein Bild als ein Absturz
                ctx.centeredText(this.font, Component.literal("Hologramm nicht verfügbar"), this.width / 2, (my1 + my2) / 2, 0xFFAAAAAA);
            }
        } else {
            ctx.centeredText(this.font, Component.translatable("rucksackplus.lab.away"), this.width / 2, (my1 + my2) / 2, 0xFFAAAAAA);
        }
        // Hologramm-Optik: Scanlinien, Sockel
        for (int y = my1; y < my2; y += 3) {
            ctx.fill(mx1, y, mx2, y + 1, 0x1840E0F0);
        }
        int px = (mx1 + mx2) / 2;
        ctx.fill(px - 34, my2 - 8, px + 34, my2 - 6, 0xA040E0F0);
        ctx.fill(px - 28, my2 - 6, px + 28, my2 - 4, 0x6040E0F0);
        ctx.fill(px - 20, my2 - 4, px + 20, my2 - 2, 0x3040E0F0);
        ctx.centeredText(this.font, Component.translatable("rucksackplus.lab.hint"), this.width / 2, y0 + H - 16, 0xFF6090A0);
    }

    /** Wie das Inventar-Bild des Spielers, aber mit frei einstellbarem Drehwinkel (Grad). */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void drawSpinning(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int size, Player p, float angle) {
        Minecraft mc = Minecraft.getInstance();
        EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(p);
        EntityRenderState st = renderer.createRenderState(p, 1.0f);
        st.lightCoords = 15728880;
        st.shadowPieces.clear();
        st.outlineColor = 0;
        HoloLook.hideHeldItems(st);
        if (st instanceof LivingEntityRenderState ls) {
            ls.bodyRot = 180.0f + angle;
            ls.yRot = 0.0f;
            ls.xRot = 0.0f;
            ls.boundingBoxWidth = ls.boundingBoxWidth / ls.scale;
            ls.boundingBoxHeight = ls.boundingBoxHeight / ls.scale;
            ls.scale = 1.0f;
        }
        Vector3f offset = new Vector3f(0.0f, st.boundingBoxHeight / 2.0f + 0.0625f, 0.0f);
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf cam = new Quaternionf().rotateX(-0.12f);
        rot.mul(cam);
        ctx.entity(st, (float) size, offset, rot, cam, x1, y1, x2, y2);
    }
}
