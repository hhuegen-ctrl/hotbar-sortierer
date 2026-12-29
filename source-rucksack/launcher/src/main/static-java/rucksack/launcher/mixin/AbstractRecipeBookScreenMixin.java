package rucksack.launcher.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rucksack.launcher.api.ClientApi;
import rucksack.launcher.api.Hooks;

/**
 * Das Inventar baut seine Plaetze in init() auf (AbstractContainerScreen.init). Vorher muss die Groesse stimmen und
 * die Plaetze verschoben sein (HEAD), danach kommt der Ausbau-Knopf dazu (TAIL). Nur fuer das Spieler-Inventar.
 */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
    @Inject(method = "init", at = @At("HEAD"))
    private void rucksackplus$initHead(CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen) {
            ClientApi c = Hooks.client;
            if (c != null) {
                c.initHead((AbstractContainerScreen<?>) (Object) this);
            }
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rucksackplus$initTail(CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen) {
            ClientApi c = Hooks.client;
            if (c != null) {
                c.initTail((AbstractContainerScreen<?>) (Object) this);
            }
        }
    }
}
