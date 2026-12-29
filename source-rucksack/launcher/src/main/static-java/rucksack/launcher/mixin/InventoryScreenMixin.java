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
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import rucksack.launcher.Backpack;
import rucksack.launcher.UpgradePayload;

/** Zeichnet den Rucksack-Bereich unter dem Inventar und den Ausbau-Knopf. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> {
    @Unique
    private ButtonWidget rucksackplus$button;

    protected InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void rucksackplus$taller(PlayerEntity player, CallbackInfo ci) {
        this.backgroundHeight = 166 + 74;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rucksackplus$addButton(CallbackInfo ci) {
        rucksackplus$button = ButtonWidget.builder(Text.literal("Reihe freischalten (" + Backpack.COST_LEVELS + " Level)"),
                b -> ClientPlayNetworking.send(new UpgradePayload()))
                .dimensions(this.x + 8, this.y + 173, 160, 20).build();
        this.addDrawableChild(rucksackplus$button);
        rucksackplus$place();
    }

    @Unique
    private void rucksackplus$place() {
        if (rucksackplus$button == null || this.client == null || this.client.player == null) {
            return;
        }
        PlayerEntity p = this.client.player;
        int level = Backpack.level(p);
        rucksackplus$button.visible = level < Backpack.EXTRA_ROWS;
        rucksackplus$button.active = p.isCreative() || p.experienceLevel >= Backpack.COST_LEVELS;
        rucksackplus$button.setPosition(this.x + 8, this.y + 173 + level * 18 + (level > 0 ? 4 : 0));
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void rucksackplus$beforeRender(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        rucksackplus$place();
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void rucksackplus$drawPanel(DrawContext ctx, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.client == null || this.client.player == null) {
            return;
        }
        int level = Backpack.level(this.client.player);
        int top = this.y + 165;
        int h = 8 + level * 18 + (level < Backpack.EXTRA_ROWS ? (level > 0 ? 4 : 0) + 20 + 2 : 0) + 8;
        int left = this.x;
        ctx.fill(left, top, left + 176, top + h, 0xFF000000);
        ctx.fill(left + 1, top, left + 175, top + h - 1, 0xFFFFFFFF);
        ctx.fill(left + 2, top, left + 174, top + h - 2, 0xFFC6C6C6);
        for (int row = 0; row < level; row++) {
            for (int col = 0; col < 9; col++) {
                int bx = this.x + 7 + col * 18;
                int by = this.y + 173 + row * 18;
                ctx.fill(bx, by, bx + 18, by + 18, 0xFF373737);
                ctx.fill(bx + 1, by + 1, bx + 18, by + 18, 0xFFFFFFFF);
                ctx.fill(bx + 1, by + 1, bx + 17, by + 17, 0xFF8B8B8B);
            }
        }
    }
}
