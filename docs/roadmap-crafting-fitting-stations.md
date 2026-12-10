# SpaceINC Roadmap: Tiered Equipment, Crafting & Player-Built Space Infrastructure

This document captures the planned progression from raw ore harvesting and refining into **blueprint-driven manufacturing**, **tiered drones and equipment (Mk. I / II / III)**, and **player-built space stations and deployables**.

**Status (2026-12-09, commit 921cc1d): partly built, under different names. The rest of this document is the original plan.**

Built:
- Blueprints and sub-components: `blueprints` and `subcomponents` in `items.yaml`. Item ids are `BP_*` and `SUB_*`, with names such as WIRE_HARNESS and HULL_PLATE rather than the ones below.
- Factories run on `structures.FactoryGraph`: input nodes, assemblers and output nodes, wired in the factory window. There is no crafting queue.
- Mk II weapons and the Mk II shield generator (`MOD_*_MK2`). The Mk II shield (650 shield, 16 a second) is the strongest, above the Aegis (550, 14). Their blueprints drop in the frontier, are Archive rewards, or are sold in FREE PLAY.
- The four parts of a storage depot (structural beam, hull plate, deck plating, wire harness) are sold at trade exchanges, at about 1.8 times what stations pay for them, so the first structure needs no blueprint. Every other sub-component is made in a factory; blueprints are an optimisation, not the way in.
- Player structures are placed from the build menu (`structures.StructureType`). This includes the base station, storage depot, factory, weapon battery, shield array, surface mine, gas harvester, settlement and jump gate. They are not `DEPLOY_*` cargo items.

Not built:
- Tiered drones (`DRONE_*_MK2`/`_MK3`).
- Any Mk III item.
- `tier` and `fitTargets` on mods, and `EquipmentFitting`.
- The `SHIP_FABRICATOR` facility.
- `maxAssemblers` tier gating.
- Fitting slots on stations. Only weapon batteries have a 4-gun panel.

For what is planned next for structures and blueprints, see `docs/game-review-roadmap.md` (phases 4 and 9).

---

## Phase 1: Tiered Drones & Equipment (`Mk. I` / `Mk. II` / `Mk. III`)

### 1.1 Tiered Drones
- Keep existing `MINING`, `COMBAT`, and `BUILDER` entries in `config/items.yaml` as **Tier 1** (`DRONE_MINING`, `DRONE_COMBAT`, `DRONE_BUILDER`) for save compatibility.
- Add `_MK2` and `_MK3` variants (`DRONE_MINING_MK2`, `DRONE_MINING_MK3`, etc.) with `tier: 1 | 2 | 3` and data-driven stats in `DroneType` (`speed`, `miningRate`, `cargoCapacity`, `dps`, `buildRate`).
- **Substantial Rank Upgrades:** Each rank from `Mk. I -> Mk. II -> Mk. III` delivers major gains in power, efficiency, flight speed, agility, cargo capacity, and offensive/defensive capability.
- **Factory Tier Gating & Loot:**
  - **NPC Factory Stations** (`maxAssemblers = 3`) can only manufacture **Mk. I** drones/gear.
  - **Player-Built Orbital Factories** (`maxAssemblers = 6`) are required to manufacture **Mk. II** and **Mk. III** drones/gear.
  - **Mk. III Blueprints** are not sold at NPC stations — they drop exclusively from killing hostile NPCs and destroying hostile stations.
- Render `I` / `II` / `III` tier badges on cargo tiles and upgraded thruster/trim accents on 3D drone meshes.

### 1.2 Tiered Ship & Station Equipment
- Add `tier: 1 | 2 | 3` (default `1`) and `fitTargets: [SHIP]` or `[SHIP, STATION]` (default `[SHIP]`) to `mods:` in `config/items.yaml` and `ModSpec`.
- Add `_MK2` and `_MK3` variants across Weapons, Shields, Propulsion, and Utility mods.
- Generalize `ShipFitting` into `EquipmentFitting(FitTarget target, Map<ModSlotType, Integer> slotCounts)` so ships and player-built stations share the same fitting UI (`FittingOverlay` / `FittingUiController`) and category/target validation:
  - **Ship-only (`[SHIP]`):** Propulsion (`AFTERBURNER`, `CRUISE_DRIVE`, `RCS_GYROS`).
  - **Shared (`[SHIP, STATION]`):** Weapons (turrets), Shields (generators, boosters, armor plating — reusing `SceneRenderer.renderShieldBubble` scaled to station radius), and Utility (`CARGO_EXPANDER`, `DRONE_LINK`, `ORE_SCANNER`).

---

## Phase 2: Blueprint & Subcomponent Crafting System

### 2.1 Item Hierarchy (`Raw Ore -> Elements -> Subcomponents -> Finished Gear / Deployables`)
1. **Raw Ores & Gases** (`ORE_*`) — mined/harvested in space.
2. **Refined Elements** (`EL_*`) — produced via station/ship/factory refineries (`RefineryGraph`).
3. **Subcomponents** (`SUB_*`, new category in `config/items.yaml`) — intermediate manufactured parts built from refined elements (and lower-tier subcomponents):
   - *Structural:* `SUB_ALLOY_FRAME`, `SUB_TITANIUM_HULL_PLATE`, `SUB_PRESSURE_CORE`
   - *Electronics:* `SUB_MICROCHIP`, `SUB_TARGETING_ARRAY`, `SUB_DRONE_AI_CORE`
   - *Energy & Propulsion:* `SUB_CAPACITOR_BANK`, `SUB_FUSION_COIL`, `SUB_THRUSTER_NOZZLE`, `SUB_SHIELD_EMITTER`
   - *Ordnance:* `SUB_MAG_RAIL_COIL`, `SUB_WARHEAD_CORE`, `SUB_OPTICAL_LENS`
4. **Blueprints** (`BP_*`) — reusable or run-limited recipes specifying:
   - `output`: target item ID (`SUB_*`, `MOD_*`, `DRONE_*`, or `DEPLOY_*`) and `outputCount`
   - `inputs`: list of `{ item, count }` (elements + subcomponents)
   - `buildTimeSec`: base fabrication duration
   - `facility`: where it can be crafted (`SHIP_FABRICATOR`, `STATION_FACTORY`, or `BUILDER_DRONE`)
   - `tier`: `1 | 2 | 3` (Mk. II / Mk. III blueprints require higher-tier subcomponents and rare elements)
5. **Finished Equipment & Deployables**:
   - Ship/Station Mods (`MOD_*` Mk. I–III)
   - Drones (`DRONE_*` Mk. I–III)
   - Space Deployables (`DEPLOY_*`)

### 2.2 Crafting Execution
- **Blueprint Library / Fabrication UI:** Select a blueprint, inspect required elements/subcomponents (highlighting missing materials), queue batch jobs, and track progress.
- **Builder Drones (`DRONE_BUILDER`):** Required to assemble large deployables and player-built structures in space; higher-tier Builder Drones (`Mk. II`, `Mk. III`) reduce build time and unlock advanced structures.

---

## Phase 3: Player-Built Stations & Space Deployables

Deployables are crafted as packed cargo items (`DEPLOY_*`), carried in ship/hauler cargo, and deployed into orbit or open space via **Builder Drones**.

### 3.1 Deployable Types
- **Player Station (`DEPLOY_STATION`):**
  - Central player hub in a star system with configurable fitting slots (e.g., `WEAPON`, `SHIELD`, `UTILITY`, `0` `PROPULSION`), hangar storage, and docking/drone dropoff support.
  - **Built (game review phase 9):** the finished `PLAYER_STATION` card has a **REFINERY** button: no fee, up to 8 refinery nodes (`refinery.playerMaxRefineries`), starting at 60% efficiency instead of an NPC station's 50% (`refinery.playerEfficiency`; `structures.RefinerySite`). A row on its card sells oxygen, hydrogen and xenon packs at the core list price straight into the hold within 22 km (`economy.playerStation.supplyPacks`; `economy.StationSupplies`). Tows and rescues go to the nearest working base station (`ship.TowDestination`). Its description reads "FREE REFINING, AIR & FUEL, TOW POINT". Fitting slots are still not built.
- **Orbital Weapon Battery (`DEPLOY_WEAPON_BATTERY`):**
  - Autonomous defense platform with `WEAPON` (and optional `SHIELD`) fitting slots to guard mining zones or player stations once hostiles are implemented.
- **Area Shield Generator (`DEPLOY_SHIELD_ARRAY`):**
  - Large-radius defensive bubble projector (reusing `shield.vert` / `shield.frag`) protecting nearby structures or mining operations.
- **Orbital Factory (`DEPLOY_FACTORY`):**
  - Automated crafting/refining facility that runs queued element-to-subcomponent and subcomponent-to-component blueprints continuously in-system.
- **Orbital Storage Depot (`DEPLOY_STORAGE`):**
  - High-capacity modular cargo depot for bulk ore, element, and subcomponent buffering (expandable via fitted `CARGO_EXPANDER` modules).

### 3.2 Persistence & Integration
- Extend `save_game.proto` / `SaveManager` with `PlayerStructureState` (system ID, structure type, position, fitted `FittedModState` list, inventory, and active crafting queue).
- Register player-built structures in `StarSystem` target picking, `ObjectListOverlay`, and `DroneController` dropoff targets.
