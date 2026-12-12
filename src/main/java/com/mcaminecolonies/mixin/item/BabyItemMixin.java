package com.mcaminecolonies.mixin.item;

import com.mcaminecolonies.entity.ColonyAdoptionHelper;
import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.item.BabyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = BabyItem.class, remap = false)
public abstract class BabyItemMixin {

    /**
     * MCA Reborn 7.8.0+ / 7.8.1 signature:
     * protected final Optional<VillagerEntityMCA> birthChild(ItemStack, ServerLevel, Player, Vec3, BlockPos)
     */
    @Inject(
        method = "birthChild(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;)Ljava/util/Optional;",
        at = @At("RETURN"),
        require = 0
    )
    private void mcaminecolonies$onBirthChild780(
        ItemStack stack,
        ServerLevel level,
        Player player,
        Vec3 pos,
        BlockPos blockPos,
        CallbackInfoReturnable<Optional<VillagerEntityMCA>> cir
    ) {
        Optional<VillagerEntityMCA> optional = cir.getReturnValue();
        if (optional == null || optional.isEmpty()) return;
        ServerPlayer serverPlayer = player instanceof ServerPlayer sp ? sp : null;
        mcaminecolonies$handleBirthedChild(optional.get(), level, serverPlayer);
    }

    /**
     * MCA Reborn 7.7.36 legacy signature:
     * protected VillagerEntityMCA birthChild(ItemStack, ServerLevel, ServerPlayer)
     */
    @Inject(
        method = "birthChild(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;)Lnet/conczin/mca/entity/VillagerEntityMCA;",
        at = @At("RETURN"),
        require = 0
    )
    private void mcaminecolonies$onBirthChild7736(
        ItemStack stack,
        ServerLevel level,
        ServerPlayer player,
        CallbackInfoReturnable<VillagerEntityMCA> cir
    ) {
        mcaminecolonies$handleBirthedChild(cir.getReturnValue(), level, player);
    }

    @Unique
    private static void mcaminecolonies$handleBirthedChild(VillagerEntityMCA birthed, ServerLevel level, ServerPlayer player) {
        if (birthed == null || birthed.isRemoved()) return;

        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getIColony(level, birthed.blockPosition());
        if (colony == null && player != null) {
            colony = IMinecoloniesAPI.getInstance().getColonyManager().getIColony(level, player.blockPosition());
        }
        if (colony == null && player != null) {
            colony = IMinecoloniesAPI.getInstance().getColonyManager().getIColonyByOwner(level, player);
        }

        if (colony != null) {
            ColonyAdoptionHelper.convertMCAChildToCitizen(birthed, colony, level, player);
        }
    }
}
