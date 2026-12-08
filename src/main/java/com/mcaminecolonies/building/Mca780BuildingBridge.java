package com.mcaminecolonies.building;

import com.mcaminecolonies.mixin.blueprint.StructureAccessor;
import net.conczin.mca.server.world.data.Building;
import net.conczin.mca.server.world.data.FloorGeometry;
import net.conczin.mca.server.world.data.Structure;
import net.conczin.mca.server.world.data.StructureFloor;
import net.conczin.mca.server.world.data.Village;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Isolated bridge for MCA Reborn 7.8.0-beta.1+ (FloorGeometry / registerStructure API).
 * Loaded lazily only when FloorGeometry is present on the classpath.
 */
final class Mca780BuildingBridge {

    private Mca780BuildingBridge() {
    }

    static Building registerHut(
            Village village,
            int buildingId,
            String mcaType,
            BlockPos hutPos,
            BlockPos pos0,
            BlockPos pos1
    ) {
        int minX = pos0.getX();
        int minY = pos0.getY();
        int minZ = pos0.getZ();
        int maxX = pos1.getX();
        int maxY = pos1.getY();
        int maxZ = pos1.getZ();

        int sizeX = maxX - minX + 1;
        int sizeZ = maxZ - minZ + 1;
        int ceilingY = Math.max(minY + 2, maxY);

        long footprintArea = (long) sizeX * (long) sizeZ;
        List<BlockPos> footprint = new ArrayList<>((int) Math.min(footprintArea, 65536L));
        List<FloorGeometry.Cell> floorCells = new ArrayList<>((int) Math.min(footprintArea, 65536L));
        if (footprintArea > 0 && footprintArea <= 65536L) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos cellPos = new BlockPos(x, minY, z);
                    footprint.add(cellPos);
                    floorCells.add(new FloorGeometry.Cell(cellPos, ceilingY));
                }
            }
        } else {
            BlockPos fallbackPos = new BlockPos(hutPos.getX(), minY, hutPos.getZ());
            footprint.add(fallbackPos);
            floorCells.add(new FloorGeometry.Cell(fallbackPos, ceilingY));
        }

        Building mcaBuilding = new Building(hutPos);
        mcaBuilding.setId(buildingId);
        mcaBuilding.setType(mcaType);
        mcaBuilding.setTypeForced(true);
        mcaBuilding.setStructureId(buildingId);
        mcaBuilding.setFloorId(0);
        mcaBuilding.setGeometry(pos0, pos1, footprint);

        FloorGeometry floorGeometry = new FloorGeometry(floorCells, Collections.emptyMap());
        StructureFloor floor = new StructureFloor(0, 0, floorGeometry);
        Structure mcaStructure = new Structure(buildingId, hutPos, Collections.singletonList(floor));
        ((StructureAccessor) (Object) mcaStructure).setLogicalBuildingId(buildingId);

        village.getBuildings().put(buildingId, mcaBuilding);
        village.registerStructure(mcaStructure, mcaBuilding);
        village.setMainRoom(mcaBuilding);
        return mcaBuilding;
    }
}
