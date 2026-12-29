package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import rucksack.launcher.api.ClientApi;
import rucksack.launcher.api.Hooks;
import rucksack.launcher.api.ScreenOps;

/** Haken im Inventar-Bildschirm (E): leitet alles an den austauschbaren Kern weiter. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> implements ScreenOps {
    protected InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    public int ruckX() {
        return this.x;
    }

    @Override
    public int ruckY() {
        return this.y;
    }

    @Override
    public void ruckSetSize(int width, int height) {
        this.backgroundWidth = width;
        this.backgroundHeight = height;
    }

    @Override
    public void ruckAddButton(ButtonWidget button) {
        this.addDrawableChild(button);
    }

    @Override
    public void ruckReinit() {
        this.clearAndInit();
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void rucksackplus$initHead(CallbackInfo ci) {
        ClientApi c = Hooks.client;
        if (c != null) {
            c.initHead(this);
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rucksackplus$initTail(CallbackInfo ci) {
        ClientApi c = Hooks.client;
        if (c != null) {
            c.initTail(this);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void rucksackplus$beforeRender(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ClientApi c = Hooks.client;
        if (c != null) {
            c.beforeRender(this);
        }
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void rucksackplus$drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        ClientApi c = Hooks.client;
        if (c != null) {
            c.drawBackground(this, ctx);
        }
    }
}
