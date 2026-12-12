package com.mcaminecolonies.mixin.client;

import com.mcaminecolonies.compat.McaEyeCompat;
import net.conczin.mca.client.gui.VillagerEditorScreen;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures the preview entity (villagerVisualization) mirrors all color dye changes made
 * in the Villager Editor sliders immediately across MCA 7.7.36 through 7.8.1+.
 */
@Mixin(value = VillagerEditorScreen.class, remap = false)
public abstract class VillagerEditorScreenMixin {

    @Shadow
    protected VillagerEntityMCA villager;

    @Shadow
    protected VillagerEntityMCA villagerVisualization;

    @Inject(method = {"refreshHairColor", "refreshSkinColor", "refreshEyeColor"}, at = @At("TAIL"))
    private void mcaminecolonies$syncVisualizationColors(CallbackInfo ci) {
        mcaminecolonies$applyVisualizationSync();
    }

    /**
     * Legacy MCA 7.7.36 .. 7.8.0-beta.5 method (merged into refreshEyeColor in MCA 7.8.1).
     */
    @Inject(method = "refreshEyeLeftColor", at = @At("TAIL"), require = 0)
    private void mcaminecolonies$syncVisualizationLeftEyeColor(CallbackInfo ci) {
        mcaminecolonies$applyVisualizationSync();
    }

    @Unique
    private void mcaminecolonies$applyVisualizationSync() {
        if (this.villager != null && this.villagerVisualization != null) {
            this.villagerVisualization.setHairDye(this.villager.getHairDye());
            this.villagerVisualization.setSkinDye(this.villager.getSkinDye());
            this.villagerVisualization.setEyeDye(this.villager.getEyeDye());
            this.villagerVisualization.setEyeLeftDye(this.villager.getEyeLeftDye());
            if (McaEyeCompat.HAS_MODERN_EYE_SYSTEM) {
                ResourceLocation eyeTex = McaEyeCompat.getEyeTexture(this.villager);
                if (eyeTex != null) {
                    McaEyeCompat.setEyeTexture(this.villagerVisualization, eyeTex);
                }
                McaEyeCompat.setEyeHeightOffset(this.villagerVisualization, McaEyeCompat.getEyeHeightOffset(this.villager));
            }
        }
    }
}

