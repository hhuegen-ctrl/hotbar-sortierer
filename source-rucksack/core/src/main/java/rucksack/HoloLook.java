package rucksack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.item.ItemStack;

/** Gemeinsames Aussehen des Hologramms (Menue und schwebend): ohne Gegenstand in den Haenden. */
final class HoloLook {
    private HoloLook() {
    }

    static void hideHeldItems(EntityRenderState st) {
        if (st instanceof ArmedEntityRenderState a) {
            a.rightHandItemState.clear();
            a.leftHandItemState.clear();
            a.rightHandItemStack = ItemStack.EMPTY;
            a.leftHandItemStack = ItemStack.EMPTY;
            a.rightArmPose = HumanoidModel.ArmPose.EMPTY;
            a.leftArmPose = HumanoidModel.ArmPose.EMPTY;
            a.swingAnimation = 0.0f;
            a.currentSwing = null;
        }
        if (st instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState p) {
            p.heldOnHead.clear();
        }
    }
}
