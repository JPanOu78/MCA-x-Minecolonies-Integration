package com.mcaminecolonies.mixin.network;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import net.conczin.mca.network.c2s.RenameVillageMessage;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenameVillageMessage.class)
public class RenameVillageMessageMixin {
    @Inject(method = "handleServer", at = @At("TAIL"))
    private void onRenameVillage(ServerPlayer player, CallbackInfo ci) {
        RenameVillageMessage msg = (RenameVillageMessage) (Object) this;
        if (msg.id() >= 10000) {
            int colonyId = msg.id() - 10000;
            IColony colony = IColonyManager.getInstance().getColonyByWorld(colonyId, player.serverLevel());
            if (colony != null) {
                colony.setName(msg.name());
                colony.markDirty();
            }
        }
    }
}
