package com.mcaminecolonies.mixin.blueprint;

import net.conczin.mca.server.world.data.Village;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Village.class)
public interface VillageAccessor {
    @Accessor("world")
    ServerLevel getWorld();

    @Accessor("beds")
    void setBeds(int beds);
}
