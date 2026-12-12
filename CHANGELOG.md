# Changelog - MCA x Minecolonies

## [1.0.9-Hotfix] - MCA Reborn 7.8.1+ Dual-Era Compatibility & Mixin Hotfix

### Fixed
- **Full Dual-Era MCA Reborn Compatibility (`7.7.36` through `7.8.1+` / latest GitHub `dev/1.21.1`):**
  - **Fixed `BabyItemMixin` Startup Crash (`InvalidInjectionException`):** Added dual-version `@Inject(..., require = 0)` explicit method descriptors for `BabyItem.birthChild` supporting both MCA `7.7.36` (`(ItemStack, ServerLevel, ServerPlayer) -> VillagerEntityMCA`) and MCA `7.8.0+ / 7.8.1` (`(ItemStack, ServerLevel, Player, Vec3, BlockPos) -> Optional<VillagerEntityMCA>`).
  - **Fixed Citizen Rendering & Genetics Crashes on MCA `7.8.1+` (`NoSuchFieldError`, `NoClassDefFoundError`, `NoSuchMethodError`, `IllegalAccessError`):**
    - Added feature-detected `McaEyeCompat` + isolated `Mca781EyeBridge` to bridge the removed `Genetics.FACE` gene and `FaceList` (`7.7.36`..`7.8.0-beta.5`) with MCA `7.8.1`'s new `VillagerLike.EYE_TEXTURE`, `EYE_HEIGHT`, `EyeStyles`, and `EyeGenetics` APIs.
    - Rewrote `CitizenFaceLayer` into a standalone renderer (no longer subclassing MCA's refactored `FaceLayer`) delegating to `Mca781FaceRenderer` (full 3-tone shading, eye height shifting, heterochromia, and rainbow eyes via public `EyeTextureLayers` + `ClientAppearanceCatalog` APIs) or reflection-backed `McaLegacyFaceRenderer` (`SCLERA`/`IRIS`/`DETAILS` for `7.7.36`..`7.8.0-beta.5`).
    - Added `eyeTexture` and `eyeHeight` persistence to `CitizenMCAData`, `AbstractEntityCitizenMixin`, `EntityCitizenMixin`, and `ColonyAdoptionHelper`, plus `Traits.RAINBOW` hair color support in `CitizenMCARenderer`.
  - **Fixed Mixin & Lifecycle Regressions Across `7.7.36`–`7.8.1+`:**
    - Removed duplicate `Genetics`/`Traits`/`VillagerBrain.createTrackedData` registration in `AbstractEntityCitizenMixin` (already registered by `VillagerLike.createTrackedData` in both `7.7.36` and `7.8.1`).
    - Overrode both `validateClothes()` (`7.7.36`) and `validateAppearance()` (`7.8.1+`) in `AbstractEntityCitizenMixin` so MCA never resets custom citizen appearance on reload.
    - Split legacy `refreshEyeLeftColor` into a `require = 0` hook in `VillagerEditorScreenMixin` and synced `EyeTexture` / `EyeHeight` to the editor preview entity on `7.8.1+`.

## [1.0.9] - Custom Player MCA Buildings Alongside MineColonies Huts

### Added & Changed
- **Hybrid Colony & Custom MCA Building Support:**
  - Players can now build their own custom non-MineColonies houses and structures inside a MineColonies colony and register, edit, force-type, or remove them using MCA Reborn's Blueprint item directly within the same MCA x MineColonies Village.
  - Isolated MineColonies-synced huts into a dedicated high ID range (`COLONY_HUT_ID_OFFSET = 100000`) so Auto Scan and colony refreshes (`clearColonySyncedHuts`) only update MineColonies huts and preserve all custom player-added MCA buildings (`ID < 100000`).
  - Added position-aware Blueprint interception (`ColonyBuildingSyncHandler.isInsideMineColoniesHut`) in `ReportBuildingMessageMixin` and `VillageManagerMixin`: standing inside a MineColonies hut syncs colony huts from schematic bounds, while standing inside a custom player building passes through to MCA's native scanner and room editor.

## [1.0.7] - 1.20.1 Forge Mixin Refmap & Mandatory Dependency Hotfix

### Added & Changed
- **Automatic `neoforge.mods.toml` Version Synchronization (1.21.1 NeoForge):**
  - Configured Gradle `processResources` to automatically expand `mod_version` from `gradle.properties` into `META-INF/neoforge.mods.toml`.

### Fixed
- **Fixed Launch Crash on Forge 1.20.1 (`InvalidInjectionException` / Missing Refmap):**
  - Enabled Mixin SRG remapping on vanilla-overridden target methods in `AbstractEntityCitizenMixin` (`defineSynchedData`, `aiStep`), `EntityCitizenMixin` (`addAdditionalSaveData`, `readAdditionalSaveData`), and `InteractScreenMixin` (`mouseClicked`) so `mcaminecolonies.refmap.json` is properly generated and packaged in the 1.20.1 release JAR.
- **Added Missing Mandatory Dependencies (`mods.toml` & `neoforge.mods.toml`):**
  - Declared `mca` (`[7.5.0,)`) as a required dependency on both 1.21.1 NeoForge and 1.20.1 Forge (plus `architectury` `[9.0.0,)` on 1.20.1 Forge) so the loader displays a clear missing-mod message instead of crashing when MCA Reborn is not installed.

## [1.0.6] - Dual-Version MCA Reborn Compatibility (7.7.36 & 7.8.0-beta.1 / 7.7.2 & 7.7.3)

### Added & Changed
- **Dual-Version MCA Reborn Runtime Bridge (1.21.1 NeoForge):**
  - Added automatic runtime detection (`ColonyBuildingSyncHandler.IS_MCA_780`) with isolated bridges (`Mca780BuildingBridge` and `Mca7736BuildingBridge`) so a single 1.21.1 JAR (`mcaminecolonies-neoforge-1.21.1-1.0.6.jar`) seamlessly supports both **MCA Reborn `7.7.36`** (`BuildingFloorRegion` API) and **MCA Reborn `7.8.0-beta.1+`** (`FloorGeometry` / `Village.registerStructure` API).
  - Kept all existing systems intact across both MCA versions: 55-hut to 10-category Blueprint mapping, Schematic-based Auto Scan without MCA min/max size limits, citizen 3D rendering, genetics, age scaling, dialogue, gifting, and colony adoption.
- **MCA Reborn `7.7.2` & `7.7.3` Support (1.20.1 Forge):**
  - Updated 1.20.1 Forge build (`mcaminecolonies-forge-1.20.1-1.0.6.jar`) and verified compatibility with both `7.7.2+1.20.1` and `7.7.3+1.20.1`.
- **Distinct Loader & Game Version Artifact Naming:**
  - Standardized JAR names to `mcaminecolonies-neoforge-1.21.1-1.0.6.jar` and `mcaminecolonies-forge-1.20.1-1.0.6.jar`.

### Fixed
- Removed obsolete `BuildingInvoker`, `BuildingFloorRegionInvoker`, and `VillageManagerMixin.onRescanStructure` hooks that conflicted with MCA Reborn `7.8.0-beta.1`, replacing legacy `7.7.36` calls with lazy reflection in `Mca7736BuildingBridge`.

## [1.0.5] - MineColonies Blueprint Integration, Schematic Auto Scan & 1.20.1 Forge Port

### Added & Changed
- **Full 55 MineColonies Hut to MCA Blueprint Integration (Schematic Bounding Box):**
  - Integrated all 55 MineColonies colony huts directly into MCA Reborn's Blueprint system (`BlueprintScreen` / `BlueprintMapGeometry`) by synchronizing huts into MCA `Building` and `Structure` data with generated `BuildingFloorRegion` footprints.
  - Mapped all 55 huts across MCA's 10 visible Blueprint categories (`visible: true`):
    - **`big_house` (34 huts):** `townhall`, `residence`, `barrackstower`, `guardtower`, `gatehouse`, `fletcher`, `stonesmeltery`, `stonemason`, `crusher`, `miner`, `simplequarry`, `mediumquarry`, `largequarry`, `concretemixer`, `glassblower`, `builder`, `postbox`, `stash`, `deliveryman`, `farmer`, `plantation`, `composter`, `lumberjack`, `sawmill`, `fisherman`, `shepherd`, `cowboy`, `swineherder`, `chickenherder`, `rabbithutch`, `stable`, `beekeeper`, `sifter`, `netherworker`.
    - **`inn` (4 huts):** `tavern`, `cook` (Dining Hall), `kitchen`, `baker`.
    - **`armory` (3 huts):** `barracks`, `combatacademy`, `archery`.
    - **`blacksmith` (3 huts):** `blacksmith`, `smeltery`, `mechanic`.
    - **`library` (4 huts):** `library`, `school`, `university`, `enchanter`.
    - **`infirmary` (2 huts):** `hospital`, `alchemist`.
    - **`storage` (1 hut):** `warehouse`.
    - **`graveyard` (1 hut):** `graveyard`.
    - **`music_store` (3 huts):** `florist`, `dyer`, `mysticalsite`.
    - **`prison`:** Dynamic compatibility with prison, jail, and dungeon addons.
- **Schematic-Based Auto Scan (No MCA Size Limits):**
  - Added `VillageManagerMixin` to hook `VillageManager.tick()`, `processBuilding`, `fullScan`, and `rescanStructure` for MineColonies colonies.
  - When Auto Scan is enabled on a colony's MCA Village, the server automatically scans and syncs all huts every 100 ticks using exact MineColonies schematic bounds (`getCorners()` -> `calculateCorners()` -> `getInWorldCorners()` -> `getSchematicCorners()`), completely bypassing MCA Reborn's `minBuildingSize`, `maxBuildingSize`, and `maxBuildingRadius` limits.
  - Added `ReportBuildingMessageMixin` so clicking **Auto Scan**, **Full Scan**, or **Add Building** on the Blueprint screen toggles Auto Scan or immediately syncs colony buildings from schematic bounds with English-only status notifications.
- **Colony & Blueprint Data Synchronization (`ColonyBuildingSyncHandler`):**
  - Hooked `GetVillageRequest` to detect the active MineColonies colony and synchronize colony name, citizen population, bed capacity, and building footprints to the Blueprint UI.
  - Linked village renaming (`RenameVillageMessageMixin`) so renaming a village on the Blueprint screen updates the MineColonies colony name.
  - Assigned `mainRoomId` and `logicalBuildingId` (`StructureAccessor`) with Town Hall prioritized as the village main room so all room outlines and icons render on the map.
- **Minecraft 1.20.1 (Forge 47.3.0) Port:**
  - Added full 1.20.1 Forge support (`mcaminecolonies-forge-1.20.1-1.0.5.jar`) with complete feature parity: MCA citizen rendering, genetics, age scaling, dialogue, gifting, relationships, adoption, and Schematic-based Blueprint Auto Scan.

### Fixed
- **Missing Town Hall & Dining Hall on Blueprint & "Building too small!" / "Existing building updated!" Errors:**
  - Fixed an issue where newly placed, unbuilt, or open-roof huts (including Town Hall and Dining Hall) returned single-block `(pos, pos)` corners from MineColonies and failed to appear on the Blueprint map.
  - Added automatic schematic corner calculation (`b.calculateCorners()`), TileEntity corner fallback, and safe footprint synthesis when schematic data is not yet initialized.
  - Intercepted `ReportBuildingMessage` and `VillageManager.processBuilding` inside MineColonies colonies so MCA's vanilla room flood-fill scanner never overwrites huts or triggers false `Building too small!` / `Existing building updated!` errors.
- **Multi-Colony & Multi-Village Switching (`resolvePlayerColony`):**
  - Fixed an issue where moving to another colony or village kept displaying the previous colony's Blueprint. Colony resolution now checks claimed chunks, exact building positions, nearest hut proximity, and colony territory bounds.
- **Mod Version Metadata & Localization:**
  - Updated `neoforge.mods.toml` version to `1.0.5` and replaced all in-game system notifications with English-only messages.

## [1.0.4] - Immersive Skin Library Support, 3D Female Model Geometry, Layer Parity & Gender Voices

### Added
- **3D Female Breasts & BreastsWear Geometry:**
  - Added authentic 3D `breasts` and `breastsWear` (breastplate) model parts to `CitizenMCAModel` matching MCA Reborn's `VillagerEntityBaseModelMCA` and `VillagerEntityModelMCA`.
  - Implemented exact MCA positioning and angle transformations (`0.9424779F` x-rotation, y/z dynamic depth scaling based on `breastSize` genetics) synchronized with `body.translateAndRotate()`.
  - Guaranteed clothing coverage: in the clothing pass, both `breasts` and `breastsWear` are rendered with the clothing texture, ensuring female citizens are never naked or missing chest layers.

### Fixed
- **In-World Headwear & Clothing Hat Layer Order Parity:**
  - Fixed an issue where hats, caps, and headwear from civilian outfits (e.g., Casual #2 leather cap) disappeared in-world while showing in the MCA Editor.
  - Reordered render pipeline in `CitizenMCARenderer`: hair is now rendered before clothing so clothing hats (`model.hat` at 0.5F dilation) sit naturally on top of hairstyles, with bangs sticking out from underneath.
  - Fixed layered hair rendering to check individual `vl.getLayeredHair(category)` pieces directly across `RENDER_ORDER` (`BASE`, `BANGS`, `BACK`, `FRONT`, `EXTRA`), preventing false fallback to solid classic hair blocks.
- **Eye & Face Layer Parity & Permanent Blinking Fix:**
  - Resolved an issue where characters rendered with closed black eyelid slits (`blink.png`) instead of open eyes with sclera, blue irises, and eyelashes.
  - Filtered out `blink.png` from `FaceList.pick("normal", gene)` to guarantee selection of valid open-eye faces (`0.png` - `10.png`).
  - Removed permanent `faceSkin.getPath().contains("blink")` check in `CitizenFaceLayer`, ensuring blinking only occurs during actual sleep, death, or periodic 1-tick eyelid blinks.
  - Set `isTranslucent()` to `true` in `CitizenFaceLayer` matching MCA Reborn, enabling smooth alpha blending for iris highlights and pupils.
- **Needle & Thread Wardrobe GUI & Outfit Customization:**
  - Fixed an issue where right-clicking with Needle & Thread (`mca:needle_and_thread`) failed to change outfits or open the wardrobe screen.
  - Right-clicking now opens MCA's authentic `NeedleScreen` wardrobe GUI via `OpenGuiRequest(Type.NEEDLE_AND_THREAD)`, allowing players to visually browse and select outfits.
  - Shift-Right-Clicking toggles `clothingLocked`, keeping the selected casual outfit active regardless of colony job assignments.
  - Fixed `EntityCitizenMixin` to properly persist casual outfits (`/none/` paths) into `customClothes` and lock clothing upon selection.
- **Dialogue & Interaction Voice Gender Parity:**
  - Fixed an issue where female citizens played deep male villager sounds during dialogue and interactions.
  - Implemented `isFemaleCitizen()` helper in `CitizenDialogueHandler` and `CitizenCommandHandler` prioritizing genetic gender (`Genetics.getGender()`) and `data.isFemale()`, ensuring female voices (`VILLAGER_FEMALE_...`) and female pitch (1.15F) play consistently.
  - Synchronized `citizen.getCitizenData().setGender()` across editor sync requests and entity data saving.
- **Immersive Library Clothing, Skin & Hair Support (Naked Body Bug):**
  - Resolved an issue where equipping outfits or skins from the MCA Skin Library (`SkinLibraryScreen` / Immersive Library) caused citizens to render completely naked.
  - **Dynamic Texture Recognition:** Updated `CitizenMCARenderer.textureExists()` to permit dynamic `immersive_library` textures (which are loaded into Minecraft's `TextureManager` rather than static `ResourceManager` files), preventing clothing and skin layers from being skipped during render passes.
  - **SkinCache Synchronization:** Integrated `SkinCache.getTextureIdentifier(id)` into `CitizenAppearance.resolveMcaTexture` and `CitizenMCARenderer.resolveHairResource`, ensuring library textures are properly requested, cached, and bound.
  - **Editor & World Persistence:** Enhanced `CitizenMCAData`, `AbstractEntityCitizenMixin`, and `EntityCitizenMixin` to accept and serialize `immersive_library:` identifier strings for clothing, skins, and hairstyles across editor synchronization, network packets, and colony save files.

## [1.0.3] - Full MCA Parity, Spasm Fix & Appearance Persistence

### Added
- **Full MCA Reborn Field & Genetic Parity:**
  - Integrated complete genetic and visual field parity with original MCA Reborn into `CitizenMCAData`, `CitizenAppearance`, and entity mixins.
  - **Height & Body Proportions:** Added `size`, `width`, and `breast` genetic scaling (`Genetics.SIZE`, `Genetics.WIDTH`, `Genetics.BREAST`), dynamically scaling citizen models in `CitizenMCARenderer` with safe limits.
  - **Heterochromia & Eye Customization:** Added dual-eye coloring (`eyeColor`, `eyeColorLeft`) and `eyeBrightness` genetics (`Genetics.EYE_BRIGHTNESS`), enabling distinct left/right eye colors and dye persistence.
  - **Layered Hairstyle Elements:** Added individual layer support for `hairBase`, `hairBangs`, `hairBack`, `hairFront`, and `hairExtra`.
  - **MCA Traits System:** Synchronized citizen trait sets (`traits`) between entity data, NBT storage, and MineColonies colony files (`colony_X.dat`).
  - **Mood & Armor Visibility:** Added `mood` and `armorWear` fields, enabling MCA armor toggle and emotional state synchronization.
  - **Clothing Lock Feature:** Shift-Right-Clicking a citizen with a Needle & Thread (`mca:needle_and_thread`) toggles casual clothing lock (`clothingLocked`), preventing MineColonies from forcing job uniforms over custom outfits.
  - **Parent Stat & Trait Inheritance on Colony Birth:**
    - Newly born colony children now inherit skills from their parents based on parental proficiency (inheriting up to +5 bonus levels proportional to parents' MineColonies skill levels).
    - MCA traits are passed down to children with high probability.
    - Added trait synergies: `Athletic` (+2 Athletics, +1 Agility, +1 Stamina, +10% move speed), `Tough` (+2 Strength, +1 Stamina), and `Weak` (-1 Strength, -8% move speed).
  - **Automatic MCA Baby Birth & Colony Adoption (`ColonyAdoptionHelper` & `BabyItemMixin`):**
    - When an MCA infant/child is birthed (`BabyItem.birthChild`) or spawns within a colony's territory, it is automatically converted and enrolled into MineColonies as a full colony citizen (`AbstractEntityCitizen`).
    - Copies all facial, skin tone, hair layers, eye colors, body dimensions, and MCA traits into the new citizen.
    - Automatically links the child to both parents in MineColonies (`cData.setParents`, spouse `addChildren`) and updates MCA's `FamilyTree`.
    - Added Shift-Right Click adoption allowing colony leaders to manually adopt any existing MCA child villager into their colony.

### Fixed
- **Citizen Eye Color, Hair Color & Skin Tone Diversity Generation:**
  - Resolved an issue where citizens exclusively spawned with dark brown/black shades for eyes, hair, and skin.
  - **Eye Color:** Added `NATURAL_EYE_COLORS` palette (Blue, Sky Blue, Sea Green, Emerald Green, Hazel, Amber, Warm Brown, Deep Brown, Slate Grey, and Violet) and hooked `EyeTextureLayers.applyBrightness()` in `CitizenFaceLayer`, enabling vivid iris illumination and heterogeneous heterochromia eyes.
  - **Hair Color:** Expanded `NATURAL_HAIR_COLORS` from 7 limited colors (heavily weighted towards brown/black) to 16 diverse natural colors including Pitch Black, Espresso, Walnut, Russet, Ginger, Copper, Strawberry Blonde, Honey Blonde, Nordic Platinum, and Silver.
  - **Biome-Adaptive Skin Tones (MCA Parity):** Integrated authentic MCA Reborn biome temperature and altitude genetic calculations into `CitizenMCAData.createDefault` and `CitizenMCAManager.getData`:
    - Citizens born or spawning in cold climates (Snowy Plains, Taiga, Frozen Peaks) adapt fair, rosy, and ivory skin tones.
    - Citizens born or spawning in temperate biomes (Plains, Forest, Meadow) adapt warm peach, tan, and golden olive tones.
    - Citizens born or spawning in hot biomes (Desert, Savanna, Badlands, Jungle) adapt rich bronze, caramel, and deep espresso tones.
    - High mountain altitudes naturally reduce melanin and enhance hemoglobin for flushed high-altitude complexions.
    - Incorporates MCA's ~15% immigrant genetics roll so travelers and immigrants from foreign climates naturally settle in any colony regardless of regional climate.
  - **Skin Tone (Melanin & Hemoglobin):** Replaced constrained 0.12F-0.27F melanin range with realistic human spectrum distribution (0.05F - 0.85F), allowing citizens to spawn across fair, ivory, rosy, tan, golden, bronze, and rich espresso complexions. Removed the blunt melanin <= 0.25F whiteout clamp in `CitizenAppearance` for smooth, natural skin colormap tinting.
- **Citizen Clothing Mutating on World Reload:**
  - Resolved an issue where citizen clothing and outfits reset or mutated every time the player exited and re-entered the world.
  - Overrode `randomizeClothes()` and `forceRandomizeClothes()` on `AbstractEntityCitizenMixin` to block MCA's internal random clothing pools from overwriting MineColonies citizens upon reload or state changes.
  - Added full synchronization and serialization for `ClothingIndex`, `ClothingLocked`, and `CustomClothes` in entity root NBT data and `CitizenMCAData`.
  - Fixed `CitizenAppearance` so that customized or entity-assigned outfits (`vClothes`) are respected directly without requiring manual editor flag overrides.
  - Corrected deterministic seed generation in `CitizenMCAData.createDefault` to consistently use immutable entity `UUID`s, eliminating desync jumps between initial client tick and subsequent entity sync packets.
- **Hair Color & Hairstyle Mutating on World Reload:**
  - Resolved an issue where citizen hairstyles and hair colors randomized every time the player exited and re-entered the world.
  - Fixed an overwrite in `EntityCitizenMixin.addAdditionalSaveData` where `vl.getHairDye()` was saving 0 (for undyed natural hair) over persistent `CitizenMCAData` hair colors.
  - Overrode `validateClothes()`, `randomizeHair()`, and `initializeSkin()` on `AbstractEntityCitizenMixin` to prevent MCA's internal validators from forcibly re-randomizing existing citizen hairstyles upon world load.
  - Fixed `CitizenAppearance` so that `data.getHairColor()` is strictly prioritized as the primary source of truth, completely eliminating fallbacks to volatile unseeded `EUMELANIN` and `PHEOMELANIN` genetics.
  - Added full `HairStyle` persistence and serialization to `CitizenMCAData`, synchronizing MCA's layered hair styles directly into MineColonies colony data (`colony_X.dat`) and entity data packets.
  - Implemented deterministic fallback hairstyle resolution (`resolveHairStyle`) mapped from persistent seeds so legacy citizens without explicit hairstyles retain consistent styles across game sessions.
  - Enhanced Comb & Shears interaction to cycle through modern MCA layered hairstyles in addition to classic hair variants.
- **Citizen Face Mutating on Game Reload:**
  - Fixed a critical calculation bug where `Genetics.FACE` was divided by `22.0F` instead of `11.0F` during initialization, causing the citizen's face index to be halved on every game save/load cycle until collapsing to face 0.
  - Corrected face index clamping in `CitizenMCAData` from modulo 22 to modulo 11, matching MCA's 11 face variants (`0.png` through `10.png`).
- **Persistent Colony Storage (`CitizenDataMixin`):**
  - Created `CitizenDataMixin` implementing `IMCACitizenData` to save and load `MCAData` directly inside MineColonies colony data (`colony_X.dat`).
  - Citizen visual traits (face, skin, hair, clothes, genetics) are now permanently retained across entity despawns, recalls, player teleports, and server restarts.
- **Save/Load NBT Tag Synchronization:**
  - Unified `MCAData` and `MCAColoniesData` tag serialization and deserialization across `AbstractEntityCitizenMixin` and `EntityCitizenMixin`.
  - Restored saved appearance data prior to calling `initMCA()`, preventing newly loaded entities from regenerating randomized default traits.
- **Citizen Arm & Torso Spasming / Jittering:**
  - Resolved an issue where non-guard citizens (such as Builders, Crafters, or citizens waiting at their hut blocks with active work requests) suffered from violent, continuous arm and torso twitches/spasms.
  - Removed artificial sine wave oscillation previously injected into `model.attackTime` whenever MineColonies synced `"working"` render metadata.
  - Restored authentic Minecraft swing animations driven directly by entity actions (`entity.getAttackAnim(partialTicks)`), allowing smooth swings when workers physically interact or swing tools.
- **Client Rendering Performance:**
  - Removed redundant per-frame guard detection string checks and held item inspections during the client render pass.

## [1.0.2] - Cross-Mod Job Appearance & Compatibility Update

### Added
- **Mapping for Addon Professions:** Extended `CitizenAppearance.mapMinecoloniesJobToMCA` to recognize jobs added by MineColonies addons:
  - `orchardist` (from `MineColonies_Compatibility`) -> Mapped to MCA 3D Farmer clothing (`"farmer"`).
  - `butcher` (from `MineColonies_Compatibility`) -> Mapped to MCA 3D Butcher clothing (`"butcher"`).
  - `fluid_manager` (from `MineColonies_Compatibility`) -> Mapped to MCA 3D Toolsmith clothing (`"toolsmith"`).
  - `gunner` / `irons_gunner` -> Mapped to MCA 3D Archer / Guard clothing (`"archer"`).
  - `mage` / `irons_mage` -> Mapped to MCA 3D Cleric / Wizard clothing (`"cleric"`).

### Changed
- Improved clothing texture fallback resolution so unmapped addon jobs smoothly resolve to default villager apparel rather than missing texture cubes.

### Compatibility & Standalone Safety
- **Soft Dependency Checks:**
  - Citizen rendering, interactions, dialogue screens, and growth mechanics exclusively hook via duck typing (`VillagerLike`, `CompassionateEntity`) and safe mixins onto `AbstractEntityCitizen`.
  - Fully compatible with `minecolonies`, `mca` (MCA Reborn), `minecolonies_compatibility`, and `gourmetcraft`.
  - Automatically adapts citizen model animations and clothing when external job entries are registered by third-party mods.
