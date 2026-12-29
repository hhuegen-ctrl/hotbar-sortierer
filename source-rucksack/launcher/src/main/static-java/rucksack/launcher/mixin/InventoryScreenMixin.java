package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import rucksack.launcher.Backpack;
import rucksack.launcher.UpgradePayload;

/** Macht das Inventar rechts breiter (pro Ausbau 3 Spalten) und zeichnet es wie ein echtes Inventar. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> {
    @Unique
    private ButtonWidget rucksackplus$button;
    @Unique
    private int rucksackplus$level = -1;

    protected InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Unique
    private int rucksackplus$currentLevel() {
        return this.client != null && this.client.player != null ? Backpack.level(this.client.player) : 0;
    }

    /** Vor dem Aufbau die Breite setzen, damit das Fenster richtig zentriert wird. */
    @Inject(method = "init", at = @At("HEAD"))
    private void rucksackplus$widen(CallbackInfo ci) {
        rucksackplus$level = rucksackplus$currentLevel();
        this.backgroundWidth = 176 + 18 * Backpack.COLS_PER_LEVEL * rucksackplus$level;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rucksackplus$addButton(CallbackInfo ci) {
        rucksackplus$button = ButtonWidget.builder(Text.literal("Rucksack+"),
                b -> ClientPlayNetworking.send(new UpgradePayload()))
                .dimensions(this.x + 128, this.y + 62, 46, 18)
                .tooltip(Tooltip.of(Text.literal("Inventar um " + Backpack.COLS_PER_LEVEL
                        + " Spalten erweitern (" + Backpack.COST_LEVELS + " Level)")))
                .build();
        this.addDrawableChild(rucksackplus$button);
        rucksackplus$place();
    }

    @Unique
    private void rucksackplus$place() {
        if (rucksackplus$button == null || this.client == null || this.client.player == null) {
            return;
        }
        PlayerEntity p = this.client.player;
        rucksackplus$button.visible = Backpack.level(p) < Backpack.EXTRA_ROWS;
        rucksackplus$button.active = p.isCreative() || p.experienceLevel >= Backpack.COST_LEVELS;
        rucksackplus$button.setPosition(this.x + 128, this.y + 62);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void rucksackplus$beforeRender(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (rucksackplus$level != rucksackplus$currentLevel()) {
            this.clearAndInit(); // neu aufgebaut mit der neuen Breite
        }
        rucksackplus$place();
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void rucksackplus$drawPanel(DrawContext ctx, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        int level = rucksackplus$currentLevel();
        if (level <= 0) {
            return;
        }
        int xs = this.x + 173;
        int xe = this.x + 176 + 18 * Backpack.COLS_PER_LEVEL * level;
        int y = this.y;
        ctx.fill(xs, y, xe, y + 166, 0xFF000000);
        ctx.fill(xs, y + 1, xe - 1, y + 165, 0xFF555555);
        ctx.fill(xs, y + 1, xe - 3, y + 3, 0xFFFFFFFF);
        ctx.fill(xs, y + 3, xe - 3, y + 163, 0xFFC6C6C6);
        for (int row = 0; row < Backpack.ROWS; row++) {
            for (int col = 0; col < Backpack.COLS_PER_LEVEL * level; col++) {
                int bx = this.x + 169 + col * 18;
                int by = y + 83 + row * 18;
                ctx.fill(bx, by, bx + 18, by + 18, 0xFF373737);
                ctx.fill(bx + 1, by + 1, bx + 18, by + 18, 0xFFFFFFFF);
                ctx.fill(bx + 1, by + 1, bx + 17, by + 17, 0xFF8B8B8B);
            }
        }
    }
}
