package com.fpvmod.client;

import com.fpvmod.FpvMod;
import com.fpvmod.entity.FpvDroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * FPV quadcopter: carbon X frame, battery with a strap on top, camera in front,
 * four green motors with propellers and an olive munition strapped under the frame.
 * Texture size is 256x256. The drone's front is -Z, ground is y = 24.
 * All "absolute y" numbers below are model-space pixels (ground = 24).
 */
public class FpvDroneModel<T extends FpvDroneEntity> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(FpvMod.MODID, "fpv_drone"), "main");

    private static final float QUARTER_PI = (float) (Math.PI / 4.0D);
    private static final float[] MOTOR_X = {-12.0F, 12.0F, -12.0F, 12.0F};
    private static final float[] MOTOR_Z = {-12.0F, -12.0F, 12.0F, 12.0F};

    private final ModelPart root;
    private final ModelPart bomb;
    private final ModelPart[] blades = new ModelPart[4];
    private final ModelPart[] discs = new ModelPart[4];

    public FpvDroneModel(ModelPart root) {
        this.root = root;
        this.bomb = root.getChild("bomb");
        for (int i = 0; i < 4; i++) {
            this.blades[i] = root.getChild("blade_" + i);
            this.discs[i] = root.getChild("disc_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ---- frame -----------------------------------------------------
        // bottom carbon plate (abs y 16..17) and top plate (abs y 11..12)
        root.addOrReplaceChild("bottom_plate",
                CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, 16.0F, -11.0F, 14.0F, 1.0F, 22.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("top_plate",
                CubeListBuilder.create().texOffs(0, 24).addBox(-6.0F, 11.0F, -9.0F, 12.0F, 1.0F, 18.0F),
                PartPose.ZERO);

        // four red standoffs between the plates (abs y 12..16)
        float[] standX = {-5.0F, 5.0F, -5.0F, 5.0F};
        float[] standZ = {-7.0F, -7.0F, 7.0F, 7.0F};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("standoff_" + i,
                    CubeListBuilder.create().texOffs(0, 44).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                    PartPose.offset(standX[i], 12.0F, standZ[i]));
        }

        // battery with strap on top of the stack (abs y 5..11)
        root.addOrReplaceChild("battery",
                CubeListBuilder.create().texOffs(0, 52).addBox(-5.0F, 5.0F, -9.0F, 10.0F, 6.0F, 18.0F),
                PartPose.ZERO);

        // camera module at the front + lens
        root.addOrReplaceChild("camera",
                CubeListBuilder.create().texOffs(60, 52).addBox(-3.0F, 11.0F, -15.0F, 6.0F, 5.0F, 6.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("lens",
                CubeListBuilder.create().texOffs(90, 52).addBox(-1.5F, 12.0F, -16.0F, 3.0F, 3.0F, 1.0F),
                PartPose.ZERO);

        // antenna at the back
        root.addOrReplaceChild("antenna",
                CubeListBuilder.create().texOffs(120, 52).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                PartPose.offset(3.0F, 0.0F, 8.0F));

        // two crossed carbon arms (abs y 13..15), rotated 45 degrees => X frame
        root.addOrReplaceChild("arm_a",
                CubeListBuilder.create().texOffs(0, 80).addBox(-18.0F, 0.0F, -2.0F, 36.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, QUARTER_PI, 0.0F));
        root.addOrReplaceChild("arm_b",
                CubeListBuilder.create().texOffs(0, 80).addBox(-18.0F, 0.0F, -2.0F, 36.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0F, -QUARTER_PI, 0.0F));

        // ---- motors and propellers -------------------------------------
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("motor_" + i,
                    CubeListBuilder.create().texOffs(0, 90).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 5.0F, 5.0F),
                    PartPose.offset(MOTOR_X[i], 8.0F, MOTOR_Z[i]));
            // resting propeller blade (visible when the drone is parked)
            root.addOrReplaceChild("blade_" + i,
                    CubeListBuilder.create().texOffs(0, 102).addBox(-11.0F, 0.0F, -1.5F, 22.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(MOTOR_X[i], 7.0F, MOTOR_Z[i], 0.0F, 0.6F + i * 0.5F, 0.0F));
            // dithered "motion blur" disc (visible while flying)
            root.addOrReplaceChild("disc_" + i,
                    CubeListBuilder.create().texOffs(0, 110).addBox(-11.0F, 0.0F, -11.0F, 22.0F, 1.0F, 22.0F),
                    PartPose.offset(MOTOR_X[i], 7.0F, MOTOR_Z[i]));
        }

        // ---- munition strapped under the frame (abs y 17..24) ----------
        PartDefinition bomb = root.addOrReplaceChild("bomb", CubeListBuilder.create(), PartPose.ZERO);
        // octagonal body: two square prisms, one turned by 45 degrees
        bomb.addOrReplaceChild("body_a",
                CubeListBuilder.create().texOffs(0, 136).addBox(-3.0F, 17.0F, -10.0F, 6.0F, 6.0F, 20.0F),
                PartPose.ZERO);
        bomb.addOrReplaceChild("body_b",
                CubeListBuilder.create().texOffs(0, 136).addBox(-3.0F, -3.0F, -10.0F, 6.0F, 6.0F, 20.0F),
                PartPose.offsetAndRotation(0.0F, 20.0F, 0.0F, 0.0F, 0.0F, QUARTER_PI));
        // nose cone: two steps
        bomb.addOrReplaceChild("nose_a",
                CubeListBuilder.create().texOffs(56, 136).addBox(-2.0F, 18.0F, -14.0F, 4.0F, 4.0F, 4.0F),
                PartPose.ZERO);
        bomb.addOrReplaceChild("nose_b",
                CubeListBuilder.create().texOffs(56, 136).addBox(-2.0F, -2.0F, -14.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 20.0F, 0.0F, 0.0F, 0.0F, QUARTER_PI));
        bomb.addOrReplaceChild("tip",
                CubeListBuilder.create().texOffs(80, 136).addBox(-1.0F, 19.0F, -16.0F, 2.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        // open rear end of the tube
        bomb.addOrReplaceChild("rear",
                CubeListBuilder.create().texOffs(100, 136).addBox(-3.0F, 17.0F, 10.0F, 6.0F, 6.0F, 2.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        // While flying (or with a pilot) the propellers are shown as a blur disc, otherwise as blades.
        boolean active = entity.isVehicle() || !entity.onGround();
        for (int i = 0; i < 4; i++) {
            this.blades[i].visible = !active;
            this.discs[i].visible = active;
        }
        this.bomb.visible = entity.hasBomb();
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
