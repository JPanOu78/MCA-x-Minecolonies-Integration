package com.mcaminecolonies.mixin.blueprint;

import net.conczin.mca.server.world.data.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = Structure.class, remap = false)
public interface StructureAccessor {

    @Accessor(value = "logicalBuildingId", remap = false)
    void setLogicalBuildingId(int logicalBuildingId);
}
