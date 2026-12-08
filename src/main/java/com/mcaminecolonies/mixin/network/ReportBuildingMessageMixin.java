package com.mcaminecolonies.mixin.network;

import com.mcaminecolonies.building.ColonyBuildingSyncHandler;
import com.minecolonies.api.colony.IColony;
import net.conczin.mca.network.c2s.ReportBuildingMessage;
import net.conczin.mca.server.world.data.Village;
import net.conczin.mca.server.world.data.VillageManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReportBuildingMessage.class)
public class ReportBuildingMessageMixin {
    @Inject(method = "handleServer", at = @At("HEAD"), cancellable = true)
    private void onHandleServer(ServerPlayer player, CallbackInfo ci) {
        IColony colony = ColonyBuildingSyncHandler.resolvePlayerColony(player);
        if (colony == null) {
            return;
        }

        ServerLevel level = player.serverLevel();
        ReportBuildingMessage msg = (ReportBuildingMessage) (Object) this;
        ReportBuildingMessage.Action action = msg.action();
        Village village = ColonyBuildingSyncHandler.getOrCreateColonyVillage(colony, level);

        if (action == ReportBuildingMessage.Action.AUTO_SCAN) {
            village.toggleAutoScan();
            VillageManager.get(level).setDirty();
            if (village.isAutoScan()) {
                ColonyBuildingSyncHandler.syncColonyToMCAVillage(colony, level);
                player.displayClientMessage(Component.literal("§a[MineColonies] Auto Scan enabled (scanning by Schematic bounds, no size limit)"), true);
            } else {
                player.displayClientMessage(Component.literal("§e[MineColonies] Auto Scan disabled"), true);
            }
            ColonyBuildingSyncHandler.sendVillageResponse(player, colony, village);
            ci.cancel();
            return;
        }

        // For FULL_SCAN, ADD_BUILDING, ADD_ROOM, UPDATE_ROOM, etc., always scan directly from MineColonies schematics
        // without enforcing MCA Reborn's min/max building size limits.
        ColonyBuildingSyncHandler.syncColonyToMCAVillage(colony, level);
        ColonyBuildingSyncHandler.sendVillageResponse(player, colony, village);
        player.displayClientMessage(Component.literal("§a[MineColonies] Colony buildings synced from Schematic bounds"), true);
        ci.cancel();
    }
}
