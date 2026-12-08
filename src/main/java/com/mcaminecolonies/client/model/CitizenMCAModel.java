package com.mcaminecolonies.client.model;

import com.google.common.collect.ImmutableList;
import com.mcaminecolonies.client.appearance.CitizenAgeState;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.Collections;

/**
 * Humanoid model for MineColonies Citizens using standard 64x64 Player / MCA villager geometry,
 * including 3D breasts and breastsWear geometry with MCA-accurate positions and rotations.
 */
public class CitizenMCAModel extends PlayerModel<AbstractEntityCitizen> {

    public final ModelPart breasts;
    public final ModelPart breastsWear;

    public CitizenMCAModel(ModelPart root, boolean slim) {
        super(root, slim);
        this.breasts = root.hasChild("breasts") ? root.getChild("breasts") : new ModelPart(Collections.emptyList(), Collections.emptyMap());
        this.breastsWear = root.hasChild("breastsWear") ? root.getChild("breastsWear") : new ModelPart(Collections.emptyList(), Collections.emptyMap());
    }

    public static LayerDefinition createLayerDefinition(boolean slim) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        PartDefinition root = mesh.getRoot();

        // Breasts geometry matching MCA Reborn VillagerEntityBaseModelMCA and VillagerEntityModelMCA
        root.addOrReplaceChild("breasts",
                CubeListBuilder.create().texOffs(18, 21).addBox(-3.25F, -1.25F, -1.5F, 6.0F, 3.0F, 3.0F, CubeDeformation.NONE),
                PartPose.ZERO
        );
        root.addOrReplaceChild("breastsWear",
                CubeListBuilder.create().texOffs(18, 37).addBox(-3.25F, -1.25F, -1.5F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return ImmutableList.of(
                this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, this.hat,
                this.jacket, this.rightSleeve, this.leftSleeve, this.rightPants, this.leftPants
        );
    }

    @Override
    public void setAllVisible(boolean visible) {
        super.setAllVisible(visible);
        this.breasts.visible = visible;
        this.breastsWear.visible = visible;
    }

    public void setupBreasts(boolean isFemale, boolean isAdult, float breastSize) {
        if (!isFemale || !isAdult || breastSize <= 0.0F) {
            this.breasts.visible = false;
            this.breastsWear.visible = false;
            return;
        }

        // Exact formula from MCA Reborn CommonVillagerModel.applyVillagerDimensions
        float y = (float) (5.0 - Math.pow(breastSize, 0.5) * 2.5);
        float z = -1.5F + breastSize * 0.25F;

        this.breasts.setRotation(0.9424779F, 0.0F, 0.0F);
        this.breasts.setPos(0.25F, y, z);

        this.breastsWear.setRotation(0.9424779F, 0.0F, 0.0F);
        this.breastsWear.setPos(0.25F, y, z);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, color);

        if (this.breasts.visible && this.body.visible) {
            poseStack.pushPose();
            this.body.translateAndRotate(poseStack);
            this.breasts.render(poseStack, buffer, packedLight, packedOverlay, color);
            poseStack.popPose();
        }
        if (this.breastsWear.visible && this.body.visible) {
            poseStack.pushPose();
            this.body.translateAndRotate(poseStack);
            this.breastsWear.render(poseStack, buffer, packedLight, packedOverlay, color);
            poseStack.popPose();
        }
    }

    public void applyAgeProportions(CitizenAgeState ageState) {
        this.young = false;

        float headScale = ageState.getHeadScale();
        this.head.xScale = headScale;
        this.head.yScale = headScale;
        this.head.zScale = headScale;
        this.hat.xScale = headScale;
        this.hat.yScale = headScale;
        this.hat.zScale = headScale;
    }

    @Override
    public void setupAnim(AbstractEntityCitizen entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        if (entity.isSleeping()) {
            this.head.xRot = 0.0F;
            this.head.yRot = 0.0F;
        }
    }

    @Override
    public void copyPropertiesTo(HumanoidModel<AbstractEntityCitizen> target) {
        super.copyPropertiesTo(target);
        if (target instanceof CitizenMCAModel mcaTarget) {
            mcaTarget.breasts.visible = this.breasts.visible;
            mcaTarget.breasts.copyFrom(this.breasts);
            mcaTarget.breastsWear.visible = this.breastsWear.visible;
            mcaTarget.breastsWear.copyFrom(this.breastsWear);
        }
    }
}
