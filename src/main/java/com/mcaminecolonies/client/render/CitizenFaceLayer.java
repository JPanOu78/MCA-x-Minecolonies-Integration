package com.mcaminecolonies.client.render;

import com.mcaminecolonies.client.appearance.CitizenAppearance;
import com.mcaminecolonies.client.model.CitizenMCAModel;
import com.mcaminecolonies.compat.McaEyeCompat;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.Genetics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;

/**
 * Standalone, version-agnostic Face/Eye renderer for MineColonies citizens.
 * Does NOT subclass MCA's FaceLayer (whose signature changed completely in MCA 7.8.1),
 * delegating automatically to:
 * - Mca781FaceRenderer on MCA Reborn 7.8.1+ (EyeDefinition / 3-tone / EyeHeight / Rainbow Eyes)
 * - McaLegacyFaceRenderer on MCA Reborn 7.7.36 .. 7.8.0-beta.5 (FaceList / SCLERA-IRIS-DETAILS)
 */
public final class CitizenFaceLayer {

    private static final int RAINBOW_COLOR_TICKS = 25;
    private static final int DYE_COLOR_COUNT = DyeColor.values().length;

    private CitizenFaceLayer() {
    }

    public static void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractEntityCitizen entity,
            CitizenMCAModel model,
            CitizenAppearance appearance,
            float partialTicks
    ) {
        model.setAllVisible(false);
        model.head.visible = true;
        model.breasts.visible = false;
        model.breastsWear.visible = false;

        poseStack.pushPose();
        // Scale head by 1.004F at draw time so the eye layer sits cleanly 0.004 units in front of base skin,
        // eliminating Z-fighting while staying behind hair bangs (1.008F) and hats/helmets.
        model.head.xScale *= 1.004F;
        model.head.yScale *= 1.004F;
        model.head.zScale *= 1.004F;

        try {
            if (McaEyeCompat.HAS_CLIENT_APPEARANCE_CATALOG) {
                Mca781FaceRenderer.render(poseStack, buffer, packedLight, entity, model, partialTicks);
            } else {
                McaLegacyFaceRenderer.render(poseStack, buffer, packedLight, entity, model, appearance, partialTicks);
            }
        } finally {
            model.head.xScale /= 1.004F;
            model.head.yScale /= 1.004F;
            model.head.zScale /= 1.004F;
            poseStack.popPose();
        }
    }

    static boolean isBlinking(AbstractEntityCitizen entity) {
        if (entity.isSleeping() || entity.isDeadOrDying()) {
            return true;
        }
        if (entity instanceof VillagerLike<?> vl && vl.getGenetics() != null) {
            int seed = (entity.tickCount / 2) + (int) (vl.getGenetics().getGene(Genetics.HEMOGLOBIN) * 65536.0F);
            return seed % 50 == 1 || seed % 57 == 1;
        }
        int seed = (entity.tickCount / 2) + Math.abs(entity.getUUID().hashCode() % 1000);
        return seed % 50 == 1 || seed % 57 == 1;
    }

    public static int rainbowColor(Entity entity, int offset, float partialTicks) {
        int ticks = Math.abs(entity.tickCount) + offset;
        int first = (ticks / RAINBOW_COLOR_TICKS + entity.getId()) % DYE_COLOR_COUNT;
        int next = (first + 1) % DYE_COLOR_COUNT;
        float mix = ((float) (ticks % RAINBOW_COLOR_TICKS) + partialTicks) / RAINBOW_COLOR_TICKS;
        return FastColor.ARGB32.lerp(mix, Sheep.getColor(DyeColor.byId(first)), Sheep.getColor(DyeColor.byId(next)));
    }
}
