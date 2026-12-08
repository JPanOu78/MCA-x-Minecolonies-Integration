package com.mcaminecolonies.mixin.network;

import com.mcaminecolonies.building.ColonyBuildingSyncHandler;
import net.conczin.mca.network.c2s.GetVillageRequest;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GetVillageRequest.class)
public class GetVillageRequestMixin {
    @Inject(method = "sendResponse", at = @At("HEAD"), cancellable = true)
    private static void onSendResponse(ServerPlayer player, CallbackInfo ci) {
        if (ColonyBuildingSyncHandler.handleGetVillageRequest(player)) {
            ci.cancel();
        }
    }
}
