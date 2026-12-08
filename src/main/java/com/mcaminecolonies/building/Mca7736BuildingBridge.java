package com.mcaminecolonies.building;

import com.mcaminecolonies.MCAMinecolonies;
import com.mcaminecolonies.mixin.blueprint.StructureAccessor;
import net.conczin.mca.server.world.data.Building;
import net.conczin.mca.server.world.data.Structure;
import net.conczin.mca.server.world.data.StructureFloor;
import net.conczin.mca.server.world.data.Village;
import net.minecraft.core.BlockPos;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Reflection-based compatibility bridge for MCA Reborn 7.7.36 (BuildingFloorRegion API),
 * allowing the same 1.21.1 JAR to run seamlessly on both 7.7.36 and 7.8.0-beta.1+.
 */
final class Mca7736BuildingBridge {

    private static boolean initialized = false;
    private static Constructor<Building> buildingCtor;
    private static Method setInheritanceEnabledMethod;
    private static Method setGeometryMethod;
    private static Method fromFootprintMethod;
    private static Constructor<StructureFloor> floorCtor;
    private static Constructor<Structure> structureCtor;
    private static Field mainRoomIdField;

    private Mca7736BuildingBridge() {
    }

    private static void init() throws Exception {
        if (initialized) {
            return;
        }
        initialized = true;

        Class<?> floorRegionClass = Class.forName("net.conczin.mca.server.world.data.BuildingFloorRegion");
        buildingCtor = Building.class.getConstructor(BlockPos.class, boolean.class);

        try {
            setInheritanceEnabledMethod = Building.class.getMethod("setInheritanceEnabled", boolean.class);
        } catch (NoSuchMethodException ignored) {
        }

        setGeometryMethod = Building.class.getDeclaredMethod("setGeometry", BlockPos.class, BlockPos.class, int.class, floorRegionClass);
        setGeometryMethod.setAccessible(true);

        fromFootprintMethod = floorRegionClass.getDeclaredMethod("fromFootprint", int.class, Collection.class);
        fromFootprintMethod.setAccessible(true);

        floorCtor = StructureFloor.class.getConstructor(int.class, int.class, int.class, int.class, floorRegionClass);
        structureCtor = Structure.class.getConstructor(int.class, BlockPos.class, BlockPos.class, BlockPos.class, List.class);

        try {
            mainRoomIdField = Structure.class.getDeclaredField("mainRoomId");
            mainRoomIdField.setAccessible(true);
        } catch (NoSuchFieldException ignored) {
        }
    }

    static Building registerHut(
            Village village,
            int buildingId,
            String mcaType,
            BlockPos hutPos,
            BlockPos pos0,
            BlockPos pos1
    ) {
        try {
            init();

            int minX = pos0.getX();
            int minY = pos0.getY();
            int minZ = pos0.getZ();
            int maxX = pos1.getX();
            int maxY = pos1.getY();
            int maxZ = pos1.getZ();

            int sizeX = maxX - minX + 1;
            int sizeY = maxY - minY + 1;
            int sizeZ = maxZ - minZ + 1;
            int size = (int) Math.min(Integer.MAX_VALUE, (long) sizeX * (long) sizeY * (long) sizeZ);

            Object floorRegion = null;
            try {
                long footprintArea = (long) sizeX * (long) sizeZ;
                if (footprintArea > 0 && footprintArea <= 65536L) {
                    List<BlockPos> footprint = new ArrayList<>((int) footprintArea);
                    for (int x = minX; x <= maxX; x++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            footprint.add(new BlockPos(x, minY, z));
                        }
                    }
                    floorRegion = fromFootprintMethod.invoke(null, minY, footprint);
                }
            } catch (Throwable ignored) {
            }

            Building mcaBuilding = buildingCtor.newInstance(hutPos, true);
            mcaBuilding.setId(buildingId);
            mcaBuilding.setType(mcaType);
            mcaBuilding.setTypeForced(true);
            if (setInheritanceEnabledMethod != null) {
                setInheritanceEnabledMethod.invoke(mcaBuilding, false);
            }
            mcaBuilding.setStructureId(buildingId);
            mcaBuilding.setFloorId(0);
            setGeometryMethod.invoke(mcaBuilding, pos0, pos1, size, floorRegion);

            StructureFloor floor = floorCtor.newInstance(0, minY, maxY, 0, floorRegion);
            Structure mcaStructure = structureCtor.newInstance(buildingId, hutPos, pos0, pos1, Collections.singletonList(floor));
            if (mainRoomIdField != null) {
                mainRoomIdField.setInt(mcaStructure, buildingId);
            }
            ((StructureAccessor) (Object) mcaStructure).setLogicalBuildingId(buildingId);

            village.getBuildings().put(buildingId, mcaBuilding);
            village.getStructures().put(buildingId, mcaStructure);
            return mcaBuilding;
        } catch (Throwable t) {
            MCAMinecolonies.LOGGER.error("Failed to register MineColonies hut in MCA 7.7.36 compatibility mode", t);
            return null;
        }
    }
}
