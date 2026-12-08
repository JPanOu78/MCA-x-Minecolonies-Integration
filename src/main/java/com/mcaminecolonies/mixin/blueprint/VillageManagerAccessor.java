package com.mcaminecolonies.mixin.blueprint;

import net.conczin.mca.server.world.data.Village;
import net.conczin.mca.server.world.data.VillageManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(VillageManager.class)
public interface VillageManagerAccessor {
    @Accessor("villages")
    Map<Integer, Village> getVillages();
}
