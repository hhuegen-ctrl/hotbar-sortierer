package rucksack.launcher.mixin;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Im Kaefer-Zustand schwebt in der Ich-Perspektive keine Hand mit Gegenstand im Bild (Auswahl = null: nichts wird gezeichnet). */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class HideGiantHandMixin {
    private static final Identifier RUCKSACKPLUS_GIANT = Identifier.fromNamespaceAndPath("rucksackplus", "giant_flag");

    @Inject(method = "extractRenderState(Lnet/minecraft/client/player/LocalPlayer;FLnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V",
            at = @At("TAIL"))
    private void rucksackplus$noHand(LocalPlayer player, float partialTicks, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale != null && scale.hasModifier(RUCKSACKPLUS_GIANT)) {
            state.handRenderSelection = null;
        }
    }
}
