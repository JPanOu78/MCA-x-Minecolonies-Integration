package com.mcaminecolonies.mixin.blueprint;

import com.mcaminecolonies.building.ColonyBuildingSyncHandler;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import net.conczin.mca.server.world.data.Building;
import net.conczin.mca.server.world.data.Village;
import net.conczin.mca.server.world.data.VillageManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillageManager.class)
public class VillageManagerMixin {

    @Shadow
    @Final
    private ServerLevel world;

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        ColonyBuildingSyncHandler.tickAutoScan(this.world);
    }

    @Inject(method = "processBuilding", at = @At("HEAD"), cancellable = true)
    private void onProcessBuilding(BlockPos pos, CallbackInfoReturnable<Building.validationResult> cir) {
        IColonyManager colonyManager = IColonyManager.getInstance();
        IColony colony = colonyManager.getIColony(this.world, pos);
        if (colony == null) {
            IBuilding b = colonyManager.getBuilding(this.world, pos);
            if (b != null) {
                colony = b.getColony();
            }
        }
        // Only intercept MCA's vanilla scanner when the position is inside a MineColonies hut.
        // Custom non-MineColonies buildings inside the colony can be scanned and added normally by MCA!
        if (colony != null && ColonyBuildingSyncHandler.isInsideMineColoniesHut(colony, pos)) {
            Village village = ColonyBuildingSyncHandler.getOrCreateColonyVillage(colony, this.world);
            if (village.isAutoScan()) {
                ColonyBuildingSyncHandler.syncColonyToMCAVillage(colony, this.world);
            }
            cir.setReturnValue(Building.validationResult.SUCCESS);
        }
    }

    @Inject(method = "fullScan", at = @At("HEAD"))
    private void onFullScanHead(Village village, CallbackInfoReturnable<Building.validationResult> cir) {
        if (ColonyBuildingSyncHandler.isColonyVillage(village)) {
            // Temporarily clear MineColonies huts so MCA's fullScan only rescans custom player buildings
            ColonyBuildingSyncHandler.clearColonySyncedHuts(village);
        }
    }

    @Inject(method = "fullScan", at = @At("RETURN"))
    private void onFullScanReturn(Village village, CallbackInfoReturnable<Building.validationResult> cir) {
        if (ColonyBuildingSyncHandler.isColonyVillage(village)) {
            IColony colony = ColonyBuildingSyncHandler.getColonyForVillage(village, this.world);
            if (colony != null) {
                ColonyBuildingSyncHandler.syncColonyToMCAVillage(colony, this.world);
            }
        }
    }
}
