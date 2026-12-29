package rucksack.launcher.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import rucksack.launcher.api.ScreenSize;

/** Macht Breite und Hoehe des Container-Fensters aenderbar (seit 26.x sind sie final). */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ScreenSize {
    @Mutable
    @Final
    @Shadow
    protected int imageWidth;

    @Mutable
    @Final
    @Shadow
    protected int imageHeight;

    @Override
    public void ruckSetImageSize(int width, int height) {
        this.imageWidth = width;
        this.imageHeight = height;
    }
}
