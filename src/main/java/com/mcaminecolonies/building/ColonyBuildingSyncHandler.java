package com.mcaminecolonies.building;

import com.mcaminecolonies.mixin.blueprint.VillageAccessor;
import com.mcaminecolonies.mixin.blueprint.VillageManagerAccessor;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.workerbuildings.ITownHall;
import com.minecolonies.api.colony.permissions.Action;
import net.conczin.mca.network.Network;
import net.conczin.mca.network.s2c.GetVillageResponse;
import net.conczin.mca.resources.Rank;
import net.conczin.mca.resources.Tasks;
import net.conczin.mca.server.world.data.Building;
import net.conczin.mca.server.world.data.Village;
import net.conczin.mca.server.world.data.VillageManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Synchronizes MineColonies Colony Huts into an MCA Reborn Village structure
 * based on Approach 2: Bounding Boxes matching MineColonies schematic corners,
 * strictly mapped to the 10 visible building types on the MCA Blueprint screen.
 */
public final class ColonyBuildingSyncHandler {

    private static final int VILLAGE_ID_OFFSET = 10000;
    public static final int COLONY_HUT_ID_OFFSET = 100000;

    private static final boolean IS_MCA_780 = detectMca780();

    private static boolean detectMca780() {
        try {
            Class.forName("net.conczin.mca.server.world.data.FloorGeometry", false, ColonyBuildingSyncHandler.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static final Map<String, String> EXACT_HUT_MAP = new java.util.HashMap<>();

    static {
        // 1. inn (Tavern / Food & Beverage / Hospitality / Rest / Dining Hall)
        registerHuts("inn", "tavern", "cook", "kitchen", "baker", "bakery", "restaurant", "dining");

        // 2. big_house (Town Hall / Residences / Small Towers / Secondary Crafts / Farming / Animals / Forestry / Nether)
        registerHuts("big_house",
                // 5-6: Town Hall & Residence
                "townhall", "town_hall", "town", "residence", "home", "citizen",
                // 8-9: Barracks Tower & Guard Tower
                "barrackstower", "barracks_tower", "guardtower", "guard_tower", "guard",
                // 12-13: Gatehouse & Fletcher
                "gatehouse", "gate_house", "fletcher",
                // 16-18: Stone Smeltery, Stone Mason, Crusher
                "stonesmeltery", "stone_smeltery", "stonemason", "stone_mason", "mason", "crusher",
                // 20: Miner
                "miner",
                // 21-26: Quarries, Concrete Mixer, Glassblower, Builder
                "simplequarry", "mediumquarry", "largequarry", "quarry", "concretemixer", "concrete",
                "glassblower", "glass", "builder",
                // 34-50: Logistics, Agriculture, Forestry, Fishing, Animal Pens, Sifter
                "postbox", "post_box", "stash", "deliveryman", "delivery", "farmer", "farm", "plantation",
                "composter", "lumberjack", "lumber", "sawmill", "fisherman", "fisher", "shepherd", "sheep",
                "cowboy", "cow", "swineherder", "swine", "pig", "chickenherder", "chicken", "rabbithutch",
                "rabbit", "stable", "horse", "beekeeper", "bee", "apiary", "sifter",
                // 52: Nether Worker
                "netherworker", "nether");

        // 3. armory (Military / Combat Training / Defense / Archery / Barracks)
        registerHuts("armory", "barracks", "combatacademy", "combat_academy", "combat", "archery");

        // 4. blacksmith (Metal Smelting / Smithing / Machinery)
        registerHuts("blacksmith", "blacksmith", "smeltery", "smelt", "mechanic");

        // 5. library (Education / Research / Academics / Magic)
        registerHuts("library", "library", "school", "university", "enchanter");

        // 6. infirmary (Healthcare / Hospital / Medicine / Alchemy / Healing)
        registerHuts("infirmary", "hospital", "alchemist");

        // 7. storage (Central Logistics / Warehouse)
        registerHuts("storage", "warehouse");

        // 8. graveyard (Cemetery / Mortuary)
        registerHuts("graveyard", "graveyard", "cemetery");

        // 9. prison (Detention / Security / Holding Cell / Jail)
        registerHuts("prison", "prison", "jail", "cell", "dungeon");

        // 10. music_store (Entertainment / Recreation / Culture / Monument / Decorative Arts)
        registerHuts("music_store", "mysticalsite", "mystical_site", "monument", "florist",
                "flower", "dyer", "dye", "music", "recreation");
    }

    private static void registerHuts(String mcaType, String... hutNames) {
        for (String name : hutNames) {
            EXACT_HUT_MAP.put(name.toLowerCase(Locale.ROOT), mcaType);
        }
    }

    private ColonyBuildingSyncHandler() {
    }

    /**
     * Maps any MineColonies building hut to one of the 10 visible MCA Blueprint building types:
     * 1. inn
     * 2. big_house
     * 3. armory
     * 4. blacksmith
     * 5. library
     * 6. infirmary
     * 7. storage
     * 8. graveyard
     * 9. prison
     * 10. music_store
     */
    public static String mapHutToVisibleType(IBuilding building) {
        if (building == null) {
            return null;
        }

        // Town Hall checks
        if (building instanceof ITownHall) {
            return "big_house";
        }
        String className = building.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        if (className.contains("townhall") || className.contains("town")) {
            return "big_house";
        }

        // Dining Hall / Cook checks
        if (className.contains("cook") || className.contains("dining") || className.contains("kitchen")) {
            return "inn";
        }

        // Display name checks
        try {
            String displayName = building.getBuildingDisplayName();
            if (displayName != null) {
                String dLower = displayName.toLowerCase(Locale.ROOT);
                if (dLower.contains("town hall") || dLower.contains("townhall")) {
                    return "big_house";
                }
                if (dLower.contains("cook") || dLower.contains("dining") || dLower.contains("kitchen") || dLower.contains("restaurant")) {
                    return "inn";
                }
            }
        } catch (Throwable ignored) {
        }

        if (building.getBuildingType() == null) {
            return "big_house";
        }
        ResourceLocation regName = building.getBuildingType().getRegistryName();
        if (regName == null) {
            return "big_house";
        }
        String path = regName.getPath().toLowerCase(Locale.ROOT);
        if (path.startsWith("blockhut")) {
            path = path.substring("blockhut".length());
        }

        // 1. Direct exact match in registry
        String matched = EXACT_HUT_MAP.get(path);
        if (matched != null) {
            return matched;
        }

        // 2. Guard against substring misclassifications: compound names belonging to big_house
        for (String kw : new String[]{"barrackstower", "barracks_tower", "guardtower", "guard_tower",
                "stonesmeltery", "stone_smeltery", "stonemason", "stone_mason", "gatehouse", "gate_house"}) {
            if (path.contains(kw)) {
                return "big_house";
            }
        }

        // 3. Keyword substring match
        for (Map.Entry<String, String> entry : EXACT_HUT_MAP.entrySet()) {
            if (path.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        // 4. Fallback to big_house so unmapped or addon huts appear as houses
        return "big_house";
    }

    /**
     * Resolves exact schematic corners for any MineColonies building without enforcing
     * MCA Reborn's min/max building size or radius limits.
     * Falls back to a synthesized footprint only if schematic corners are completely unavailable.
     */
    public static Tuple<BlockPos, BlockPos> resolveBuildingCorners(IBuilding b) {
        BlockPos pos = b.getPosition();
        Tuple<BlockPos, BlockPos> corners = b.getCorners();
        boolean valid = isValidCorners(corners);

        // 1. If corners haven't been calculated yet, ask MineColonies to compute them from the schematic blueprint
        if (!valid) {
            try {
                b.calculateCorners();
                corners = b.getCorners();
                valid = isValidCorners(corners);
            } catch (Throwable ignored) {
            }
        }

        // 2. Fallback to TileEntity schematic data (getInWorldCorners first, then relative getSchematicCorners)
        if (!valid) {
            try {
                Object te = b.getTileEntity();
                if (te != null) {
                    try {
                        java.lang.reflect.Method mWorld = te.getClass().getMethod("getInWorldCorners");
                        @SuppressWarnings("unchecked")
                        Tuple<BlockPos, BlockPos> worldCorners = (Tuple<BlockPos, BlockPos>) mWorld.invoke(te);
                        if (isValidCorners(worldCorners)) {
                            corners = worldCorners;
                            valid = true;
                        }
                    } catch (Throwable ignored) {
                    }

                    if (!valid) {
                        java.lang.reflect.Method mRel = te.getClass().getMethod("getSchematicCorners");
                        @SuppressWarnings("unchecked")
                        Tuple<BlockPos, BlockPos> schemCorners = (Tuple<BlockPos, BlockPos>) mRel.invoke(te);
                        if (schemCorners != null && schemCorners.getA() != null && schemCorners.getB() != null
                                && !schemCorners.getA().equals(schemCorners.getB())) {
                            corners = new Tuple<>(pos.offset(schemCorners.getA()), pos.offset(schemCorners.getB()));
                            valid = true;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // 3. Last-resort synthesized bounding box only when no schematic data is available at all
        if (!valid) {
            String name = b.getClass().getSimpleName().toLowerCase(Locale.ROOT);
            int radiusXZ = 6;
            int heightY = 6;
            int depthDown = 1;

            if (b instanceof ITownHall || name.contains("townhall")) {
                radiusXZ = 12;
                heightY = 10;
                depthDown = 2;
            } else if (name.contains("cook") || name.contains("kitchen") || name.contains("dining")) {
                radiusXZ = 9;
                heightY = 8;
                depthDown = 1;
            } else if (name.contains("barracks") || name.contains("warehouse") || name.contains("storage")
                    || name.contains("blacksmith") || name.contains("library") || name.contains("hospital")) {
                radiusXZ = 8;
                heightY = 8;
                depthDown = 1;
            }

            BlockPos cA = pos.offset(-radiusXZ, -depthDown, -radiusXZ);
            BlockPos cB = pos.offset(radiusXZ, heightY, radiusXZ);
            corners = new Tuple<>(cA, cB);
        }

        return corners;
    }

    private static boolean isValidCorners(Tuple<BlockPos, BlockPos> corners) {
        return corners != null
                && corners.getA() != null
                && corners.getB() != null
                && !corners.getA().equals(corners.getB())
                && !corners.getA().equals(BlockPos.ZERO)
                && !corners.getB().equals(BlockPos.ZERO);
    }

    public static boolean isColonyVillage(Village village) {
        return village != null && village.getId() >= VILLAGE_ID_OFFSET;
    }

    /**
     * Checks whether the given world position lies inside any MineColonies hut schematic bounding box
     * in the specified colony. Returns false when the player is in a custom non-MineColonies building.
     */
    public static boolean isInsideMineColoniesHut(IColony colony, BlockPos pos) {
        if (colony == null || pos == null || colony.getServerBuildingManager() == null) {
            return false;
        }
        for (IBuilding b : colony.getServerBuildingManager().getBuildings().values()) {
            if (b == null) {
                continue;
            }
            Tuple<BlockPos, BlockPos> corners = resolveBuildingCorners(b);
            if (corners == null || corners.getA() == null || corners.getB() == null) {
                continue;
            }
            BlockPos cA = corners.getA();
            BlockPos cB = corners.getB();
            int minX = Math.min(cA.getX(), cB.getX()) - 1;
            int minY = Math.min(cA.getY(), cB.getY()) - 2;
            int minZ = Math.min(cA.getZ(), cB.getZ()) - 1;
            int maxX = Math.max(cA.getX(), cB.getX()) + 1;
            int maxY = Math.max(cA.getY(), cB.getY()) + 2;
            int maxZ = Math.max(cA.getZ(), cB.getZ()) + 1;
            if (pos.getX() >= minX && pos.getX() <= maxX
                    && pos.getY() >= minY && pos.getY() <= maxY
                    && pos.getZ() >= minZ && pos.getZ() <= maxZ) {
                return true;
            }
        }
        return false;
    }

    /**
     * Removes only MineColonies-synced huts (ID >= COLONY_HUT_ID_OFFSET) from the MCA Village,
     * preserving all custom player-added MCA buildings and rooms (ID < COLONY_HUT_ID_OFFSET).
     */
    public static void clearColonySyncedHuts(Village village) {
        if (village == null) {
            return;
        }
        java.util.List<Integer> hutStructureIds = new java.util.ArrayList<>();
        for (Integer id : village.getStructures().keySet()) {
            if (id != null && id >= COLONY_HUT_ID_OFFSET) {
                hutStructureIds.add(id);
            }
        }
        for (Integer id : hutStructureIds) {
            try {
                village.removeStructure(id);
            } catch (Throwable ignored) {
                village.getStructures().remove(id);
            }
        }
        village.getBuildings().keySet().removeIf(id -> id != null && id >= COLONY_HUT_ID_OFFSET);
        village.getStructures().keySet().removeIf(id -> id != null && id >= COLONY_HUT_ID_OFFSET);
    }

    public static IColony getColonyForVillage(Village village, ServerLevel level) {
        if (!isColonyVillage(village) || level == null) {
            return null;
        }
        int colonyId = village.getId() - VILLAGE_ID_OFFSET;
        return IColonyManager.getInstance().getColonyByWorld(colonyId, level);
    }

    /**
     * Periodically runs Auto Scan for all MineColonies colonies in the level whose MCA village
     * has Auto Scan enabled, using exact Schematic dimensions without MCA min/max size limits.
     */
    public static void tickAutoScan(ServerLevel level) {
        if (level == null || level.getGameTime() % 100 != 0) {
            return;
        }
        IColonyManager colonyManager = IColonyManager.getInstance();
        for (IColony colony : colonyManager.getIColonies(level)) {
            if (colony == null) {
                continue;
            }
            Village village = getOrCreateColonyVillage(colony, level);
            if (village.isAutoScan()) {
                syncColonyToMCAVillage(colony, level);
            }
        }
    }

    /**
     * Resolves the MineColonies colony the player is currently in or associated with.
     * Searches claimed chunks, building proximity, and overall colony area across all colonies.
     */
    public static IColony resolvePlayerColony(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        IColonyManager colonyManager = IColonyManager.getInstance();

        // 1. Direct chunk claim check
        IColony colony = colonyManager.getIColony(level, pos);
        if (colony != null) {
            return colony;
        }

        // 2. Check if player is standing on or near a registered MineColonies building
        IBuilding bAtPos = colonyManager.getBuilding(level, pos);
        if (bAtPos != null && bAtPos.getColony() != null) {
            return bAtPos.getColony();
        }
        bAtPos = colonyManager.getBuilding(level, pos.below());
        if (bAtPos != null && bAtPos.getColony() != null) {
            return bAtPos.getColony();
        }

        // 3. Check proximity to ANY building of ANY colony across the entire world
        IColony nearestColonyByHut = null;
        double minHutDistSq = Double.MAX_VALUE;
        for (IColony c : colonyManager.getIColonies(level)) {
            if (c.getServerBuildingManager() != null) {
                for (IBuilding b : c.getServerBuildingManager().getBuildings().values()) {
                    double distSq = pos.distSqr(b.getPosition());
                    if (distSq < minHutDistSq) {
                        minHutDistSq = distSq;
                        nearestColonyByHut = c;
                    }
                }
            }
        }
        if (nearestColonyByHut != null && minHutDistSq <= 64 * 64) {
            return nearestColonyByHut;
        }

        // 4. Closest colony by claimed bounds or center distance (within standard colony radius)
        IColony closest = colonyManager.getClosestIColony(level, pos);
        if (closest != null) {
            if (closest.isCoordInColony(level, pos)) {
                return closest;
            }
            if (closest.getCenter() != null && pos.distSqr(closest.getCenter()) <= 300 * 300) {
                return closest;
            }
        }

        return null;
    }

    /**
     * Gets or creates an MCA Village dedicated to the given MineColonies Colony.
     */
    public static Village getOrCreateColonyVillage(IColony colony, ServerLevel level) {
        int villageId = VILLAGE_ID_OFFSET + colony.getID();
        VillageManager vm = VillageManager.get(level);
        Map<Integer, Village> villages = ((VillageManagerAccessor) vm).getVillages();

        Village village = villages.get(villageId);
        if (village == null) {
            village = new Village(villageId, level);
            villages.put(villageId, village);
            vm.setDirty();
        }
        return village;
    }

    /**
     * Synchronizes all qualifying huts in the Colony into MCA Building and Structure objects
     * using schematic bounding boxes and valid BuildingFloorRegions.
     */
    public static Village syncColonyToMCAVillage(IColony colony, ServerLevel level) {
        Village village = getOrCreateColonyVillage(colony, level);
        village.setName(colony.getName());

        // Refresh ONLY MineColonies-synced huts (ID >= COLONY_HUT_ID_OFFSET) so custom player MCA buildings are preserved
        clearColonySyncedHuts(village);

        if (colony.getServerBuildingManager() != null) {
            Map<BlockPos, IBuilding> buildings = colony.getServerBuildingManager().getBuildings();
            int buildingId = COLONY_HUT_ID_OFFSET;
            Building townHallBuilding = null;

            for (IBuilding b : buildings.values()) {
                String mcaType = mapHutToVisibleType(b);
                if (mcaType == null) {
                    continue;
                }

                Tuple<BlockPos, BlockPos> corners = resolveBuildingCorners(b);
                BlockPos cA = corners.getA();
                BlockPos cB = corners.getB();
                int minX = Math.min(cA.getX(), cB.getX());
                int minY = Math.min(cA.getY(), cB.getY());
                int minZ = Math.min(cA.getZ(), cB.getZ());
                int maxX = Math.max(cA.getX(), cB.getX());
                int maxY = Math.max(cA.getY(), cB.getY());
                int maxZ = Math.max(cA.getZ(), cB.getZ());

                BlockPos pos0 = new BlockPos(minX, minY, minZ);
                BlockPos pos1 = new BlockPos(maxX, maxY, maxZ);

                Building mcaBuilding = IS_MCA_780
                        ? Mca780BuildingBridge.registerHut(village, buildingId, mcaType, b.getPosition(), pos0, pos1)
                        : Mca7736BuildingBridge.registerHut(village, buildingId, mcaType, b.getPosition(), pos0, pos1);

                if (mcaBuilding != null) {
                    if (b instanceof ITownHall || b.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("townhall")) {
                        townHallBuilding = mcaBuilding;
                    }
                    buildingId++;
                }
            }

            if (townHallBuilding != null) {
                village.setMainRoom(townHallBuilding);
            } else if (!village.getBuildings().isEmpty()) {
                village.setMainRoom(village.getBuildings().values().iterator().next());
            }
        }

        // Synchronize citizen population to MCA residentNames
        if (colony.getCitizenManager() != null) {
            Map<UUID, String> residentNames = village.getResidentNames();
            residentNames.clear();
            for (ICitizenData citizen : colony.getCitizenManager().getCitizens()) {
                if (citizen.getUUID() != null) {
                    residentNames.put(citizen.getUUID(), citizen.getName());
                }
            }
            ((VillageAccessor) village).setBeds(colony.getCitizenManager().getMaxCitizens());
        }

        village.calculateDimensions();
        village.updateMaxPopulation();

        return village;
    }

    /**
     * Sends the current MCA Village data for the colony to the player's Blueprint screen.
     */
    public static void sendVillageResponse(ServerPlayer player, IColony colony, Village village) {
        int reputation = village.getReputation(player);
        if (reputation <= 0 && colony.getPermissions() != null) {
            if (colony.getPermissions().getOwner().equals(player.getUUID()) ||
                    colony.getPermissions().hasPermission(player, Action.EDIT_PERMISSIONS) ||
                    colony.getPermissions().hasPermission(player, Action.MANAGE_HUTS)) {
                reputation = 100;
            }
        }

        boolean isVillage = village.isVillage();
        Rank rank = Tasks.getRank(village, player);
        Set<String> completedIds = Tasks.getCompletedIds(village, player);

        GetVillageResponse response = new GetVillageResponse(village, rank, reputation, isVillage, completedIds);
        Network.sendToPlayer(response, player);
    }

    /**
     * Intercepts GetVillageRequest when player is in or near a MineColonies colony,
     * synchronizes the colony's huts to an MCA village (when Auto Scan is enabled or village is empty),
     * and sends GetVillageResponse.
     *
     * @return true if handled (caller should cancel vanilla logic); false otherwise.
     */
    public static boolean handleGetVillageRequest(ServerPlayer player) {
        IColony colony = resolvePlayerColony(player);
        if (colony == null) {
            return false;
        }

        ServerLevel level = player.serverLevel();
        Village village = getOrCreateColonyVillage(colony, level);
        if (village.isAutoScan() || village.getBuildings().isEmpty()) {
            village = syncColonyToMCAVillage(colony, level);
        }

        sendVillageResponse(player, colony, village);
        return true;
    }
}
