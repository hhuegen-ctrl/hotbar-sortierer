package rucksack.launcher.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rucksack.launcher.api.ClientApi;
import rucksack.launcher.api.Hooks;
import rucksack.launcher.api.ScreenOps;

/** Haken im Inventar-Bildschirm (E): leitet alles an den austauschbaren Kern weiter. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> implements ScreenOps {
    protected InventoryScreenMixin(InventoryMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    }

    @Override
    public int ruckX() {
        return this.leftPos;
    }

    @Override
    public int ruckY() {
        return this.topPos;
    }

    @Override
    public void ruckSetSize(int width, int height) {
        ((rucksack.launcher.api.ScreenSize) (Object) this).ruckSetImageSize(width, height);
    }

    @Override
    public void ruckAddButton(Button button) {
        this.addRenderableWidget(button);
    }

    @Override
    public void ruckReinit() {
        this.rebuildWidgets();
    }


    private int rucksackplus$shift() {
        ClientApi c = Hooks.client;
        return c == null ? 0 : c.shiftX(this);
    }

    /** Der normale Hintergrund (176 breit) sitzt um die linken Rucksack-Spalten weiter rechts. */
    @ModifyArg(method = "extractBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"),
            index = 2)
    private int rucksackplus$bgX(int x) {
        return x + rucksackplus$shift();
    }

    @ModifyArg(method = "extractBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"),
            index = 6)
    private int rucksackplus$bgW(int w) {
        return 176;
    }

    @ModifyArg(method = "extractBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"),
            index = 7)
    private int rucksackplus$bgH(int h) {
        return 166;
    }

    @ModifyArg(method = "extractBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/social/EntityPortraitWidget;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V"),
            index = 1)
    private int rucksackplus$entityX1(int x) {
        return x + rucksackplus$shift();
    }

    @ModifyArg(method = "extractBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/social/EntityPortraitWidget;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V"),
            index = 3)
    private int rucksackplus$entityX2(int x) {
        return x + rucksackplus$shift();
    }

    @ModifyArg(method = "extractLabels",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
            index = 2)
    private int rucksackplus$labelX(int x) {
        return x + rucksackplus$shift();
    }

    @Inject(method = "getRecipeBookButtonPosition", at = @At("RETURN"), cancellable = true)
    private void rucksackplus$bookButton(CallbackInfoReturnable<ScreenPosition> cir) {
        ScreenPosition p = cir.getReturnValue();
        cir.setReturnValue(new ScreenPosition(p.x() + rucksackplus$shift(), p.y()));
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"))
    private void rucksackplus$beforeRender(GuiGraphicsExtractor ctx, CallbackInfo ci) {
        ClientApi c = Hooks.client;
        if (c != null) {
            c.beforeRender(this);
        }
    }

    @Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
    private void rucksackplus$drawBackground(GuiGraphicsExtractor ctx, CallbackInfo ci) {
        ClientApi c = Hooks.client;
        if (c != null) {
            c.drawBackground(this, ctx);
        }
    }
}
