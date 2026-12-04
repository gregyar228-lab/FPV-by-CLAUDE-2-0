package com.fpvmod.client;

import com.fpvmod.FpvMod;
import com.fpvmod.entity.FpvDroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FpvDroneRenderer extends MobRenderer<FpvDroneEntity, FpvDroneModel<FpvDroneEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(FpvMod.MODID, "textures/entity/fpv_drone.png");

    /** The model is drawn a bit larger than its hitbox, then scaled down. */
    private static final float MODEL_SCALE = 0.65F;

    public FpvDroneRenderer(EntityRendererProvider.Context context) {
        super(context, new FpvDroneModel<>(context.bakeLayer(FpvDroneModel.LAYER_LOCATION)), 0.4F);
    }

    @Override
    protected void scale(FpvDroneEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }

    /** Lean the drone: nose down when flying forward, bank when strafing. */
    @Override
    protected void setupRotations(FpvDroneEntity entity, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTicks) {
        super.setupRotations(entity, poseStack, ageInTicks, rotationYaw, partialTicks);
        float pitch = Mth.lerp(partialTicks, entity.tiltPitchO, entity.tiltPitch);
        float roll = Mth.lerp(partialTicks, entity.tiltRollO, entity.tiltRoll);
        poseStack.translate(0.0D, 0.35D, 0.0D);
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-roll));
        poseStack.translate(0.0D, -0.35D, 0.0D);
    }

    @Override
    public ResourceLocation getTextureLocation(FpvDroneEntity entity) {
        return TEXTURE;
    }
}
