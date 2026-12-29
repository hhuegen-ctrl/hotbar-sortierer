package rucksack;

import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.item.ItemStack;

/** Gemeinsames Aussehen des Hologramms (Menue und schwebend): ohne Gegenstand in den Haenden. */
final class HoloLook {
    private HoloLook() {
    }

    static void hideHeldItems(EntityRenderState st) {
        if (st instanceof ArmedEntityRenderState a) {
            a.rightHandItemState.clear();
            a.leftHandItemState.clear();
            a.rightHandItem = ItemStack.EMPTY;
            a.leftHandItem = ItemStack.EMPTY;
            a.rightArmPose = BipedEntityModel.ArmPose.EMPTY;
            a.leftArmPose = BipedEntityModel.ArmPose.EMPTY;
            a.handSwingProgress = 0.0f;
        }
        if (st instanceof net.minecraft.client.render.entity.state.PlayerEntityRenderState p) {
            p.spyglassState.clear();
        }
    }
}
