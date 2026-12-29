package dev.thor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class ClientSpin {
    public static final IClientItemExtensions EXT = new IClientItemExtensions() {
        private HumanoidModel.ArmPose pose;

        @Override public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand hand, ItemStack s) {
            if (!e.isUsingItem() || e.getUsedItemHand() != hand) return null;
            if (pose == null) pose = HumanoidModel.ArmPose.create("THOR_SPIN", false, (model, entity, arm) -> {
                float a = -((entity.tickCount % 360) * 1.1f);
                if (arm == HumanoidArm.RIGHT) { model.rightArm.xRot = a; model.rightArm.zRot = 0.25f; }
                else { model.leftArm.xRot = a; model.leftArm.zRot = -0.25f; }
            });
            return pose;
        }

        @Override public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm arm, ItemStack s,
                                                         float partial, float equip, float swing) {
            if (!p.isUsingItem() || p.getUseItem() != s) return false;
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            ps.translate(side * 0.55, -0.25, -0.9);
            ps.mulPose(Axis.XP.rotationDegrees(-(p.tickCount + partial) * 65));
            return true;
        }
    };
}
