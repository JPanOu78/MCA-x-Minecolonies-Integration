# MCA x MineColonies: Integration Bridge

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.20.1-brightgreen.svg)](https://minecraft.net/)
[![Loaders](https://img.shields.io/badge/ModLoader-NeoForge%20%7C%20Forge-orange.svg)](https://neoforged.net/)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)

A dedicated compatibility bridge for **Minecraft 1.21.1 (NeoForge)** and **Minecraft 1.20.1 (Forge)** that connects **MineColonies** with **MCA Reborn (Minecraft Comes Alive)**.

Rather than running as two disconnected systems, this mod builds a bidirectional bridge: MineColonies manages all citizen AI, colony jobs, building, and pathfinding, while MCA Reborn drives citizen rendering, genetics, age scaling, dialogue trees, balanced social interactions, and village Blueprint visualization.

---

## What the Bridge Does

```
┌─────────────────────────────────┐               ┌─────────────────────────────────┐
│          MineColonies           │               │           MCA Reborn            │
│  - Colony AI & Pathfinding      │ ◄───────────► │  - 3D Humanoid Models           │
│  - Citizen Jobs & Workplaces    │   INTEGRATION │  - Hair, Eyes & Skin Genetics   │
│  - Village Growth & Housing     │     BRIDGE    │  - Dialogue & Fatigue Systems   │
│  - Colony Huts & Schematics     │               │  - Blueprint Map & Auto Scan    │
└─────────────────────────────────┘               └─────────────────────────────────┘
```

---

### 1. Visual & Model Bridge
*Bridges MineColonies citizen rendering to MCA's player-like humanoid models.*
- **Custom Render Pipeline**: Intercepts `EntityCitizen` rendering and binds MCA's 3D humanoid models (Alex 3px slim with 3D chest geometry for females, Steve 4px standard for males).
- **Genetics Attachment**: Attaches MCA genetics to MineColonies citizens, generating unique multi-layered hair (RGB-dyed), heterochromia (dual eye colors), and biome-adaptive melanin/hemoglobin skin tones.
- **Dynamic Uniform & Skin Library Support**: Translates MineColonies profession uniforms onto MCA clothing geometry (with Immersive Library texture support) and persists appearance directly inside MineColonies colony save files (`colony_X.dat`).
- **Editor & Tool Sync**: Connects MCA styling tools (Comb, Shears, Needle & Thread wardrobe GUI, Dyes, Gender Potions) and the MCA Villager Editor directly to MineColonies citizens.

---

### 2. Age, Growth & Family Bridge
*Adapts MCA's life stages to preserve MineColonies' active child AI.*
- **Mobile Toddler Adaptation**: Maps the earliest life stage to an **active walking Toddler** so MineColonies children can pathfind to food, beds, and school, progressing through **Toddler**, **Child**, **Teen**, and **Adult**.
- **Dynamic Hitbox Scaling**: Scales citizen collision boxes and eye heights in real-time according to MCA's `VillagerDimensions`.
- **Automatic Colony Birth & Adoption**: MCA infants born in colony territory automatically enroll as MineColonies citizens, inheriting parental stats, MCA traits (`Athletic`, `Tough`, `Weak`), and family links.

---

### 3. Dialogue & UI Bridge
*Connects MineColonies citizen windows to MCA's interaction screen and packet protocols.*
- **In-GUI Talk Button**: Injects a Talk Button into MineColonies' `MainWindowCitizen` that opens MCA's native `InteractScreen`.
- **Network Packet Translation**: Intercepts MCA dialogue packets (`InteractionDialogueInitMessage`, `InteractionDialogueMessage`) on the server and routes them to MineColonies citizen entities with gender-matched MCA voices.
- **Fatigue Enforcement**: Bridges MCA's interaction fatigue tracker (`Fatigue >= 4`) so exhausted citizens politely refuse conversations until rested.

---

### 4. Gifting & Economy Bridge
*Replaces unrestricted citizen gifting with MCA's satisfaction algorithms.*
- **Dynamic Scoring & Trait Analysis**: Evaluates gifts through MCA's item scoring engine and personality traits, returning detailed `AnalysisResults`.
- **Inventory Transfer & Anti-Spam Saturation**: Accepted gifts are transferred into MineColonies `InventoryCitizen` while enforcing MCA's diminishing-returns saturation limits.

---

### 5. Colony & Blueprint Bridge
*Synchronizes MineColonies huts directly into MCA Reborn's Blueprint map.*
- **10 Visible Blueprint Categories**: Automatically maps all 55 MineColonies huts into MCA's 10 visible Blueprint building types (`big_house`, `inn`, `armory`, `blacksmith`, `library`, `infirmary`, `storage`, `graveyard`, `prison`, `music_store`).
- **Schematic-Based Auto Scan (No Size Limits)**: Auto Scan and manual Scan/Add Building read MineColonies schematic bounding boxes directly (`getCorners()` / `calculateCorners()`), completely bypassing MCA Reborn's `minBuildingSize`, `maxBuildingSize`, and `maxBuildingRadius` limits. Works even on roofless, unsealed, or newly placed huts.
- **Hybrid Custom MCA Buildings**: Players can build and add their own non-MineColonies houses or rooms via the MCA Blueprint inside the same MCA x MineColonies Village; custom buildings are preserved across Auto Scans and colony refreshes.
- **Live Colony Sync**: Synchronizes colony name, citizen count, bed capacity, and village renaming between the MCA Blueprint and MineColonies, and accurately switches maps when moving between different colonies or vanilla MCA villages.

---

### 6. UI Compatibility & Modularity Bridge
*Resolves UI conflicts between the two mods and ensures clean modularity.*
- **Tavern Visitor Protection**: Prevents Tavern recruit interaction windows from prematurely falling back to `MainWindowCitizen`.
- **Native Stats Passthrough**: Preserves MineColonies' native **"Show citizen stats"** button inside visitor recruitment dialogs.
- **Addon Compatibility**: Recognizes extra professions from MineColonies addons (`MineColonies_Compatibility`, `MineColonies Irons`, etc.).

---

## Requirements

### Minecraft 1.21.1 (NeoForge)
| Mod | Required Version | Note |
|---|---|---|
| **Minecraft** | `1.21.1` | Java Edition (Java 21) |
| **NeoForge** | `21.1.x`+ | Mod Loader |
| **MineColonies** | `1.21.1` | Plus dependencies (`Structurize`, `BlockUI`, `Multi-Piston`, `Domum Ornamentum`) |
| **MCA Reborn** | `7.7.36` through `7.8.1`+ | Supports `7.7.36`, `7.8.0-beta.x`, and `7.8.1+` automatically |

### Minecraft 1.20.1 (Forge)
| Mod | Required Version | Note |
|---|---|---|
| **Minecraft** | `1.20.1` | Java Edition (Java 17) |
| **Forge** | `47.3.0`+ | Mod Loader |
| **MineColonies** | `1.20.1-1.1.x` | Plus dependencies (`Structurize`, `BlockUI`, `Multi-Piston`, `Domum Ornamentum`) |
| **MCA Reborn** | `7.7.2`–`7.7.4+1.20.1` | No Architectury API required on `7.7.x` |

---

## Installation

1. Install **Minecraft 1.21.1 (NeoForge)** or **Minecraft 1.20.1 (Forge)**.
2. Place the matching mod JAR along with **MineColonies** and **MCA Reborn** into your `mods` folder:
   - **1.21.1 NeoForge:** `mcaminecolonies-neoforge-1.21.1-1.0.9-Hotfix.jar`
   - **1.20.1 Forge:** `mcaminecolonies-forge-1.20.1-1.0.9-Hotfix.jar`
3. Launch the game. Existing and newly spawned colony citizens and huts will automatically synchronize through the bridge.

---

## Building from Source

```bash
# 1.21.1 NeoForge
./gradlew build
# Output: build/libs/mcaminecolonies-neoforge-1.21.1-1.0.9-Hotfix.jar

# 1.20.1 Forge (in the 1.20.1 project directory)
./gradlew build
# Output: build/libs/mcaminecolonies-forge-1.20.1-1.0.9-Hotfix.jar
```

---

## License & Credits

Licensed under the **GNU General Public License v3.0 (GPL-3.0)**.
- **MineColonies** is developed by the MineColonies Team.
- **MCA Reborn** is developed by the MCA Team.
