# Config Export Plan

*Status checked 2026-12-09 at commit `921cc1d`.*

Moving hard-coded game data out of the Java source and into config files under
`src/main/resources/config/`.

Each step should be its own commit, and the game should play the same after it.
Define each thing once: other sections refer to it by id.

## Done: items (`items.yaml`)

Every item is defined in `items.yaml`, loaded by `ItemConfigLoader.java` into
`ItemCatalog.java`. Mistakes in the file stop the game at startup with the
failing path.

| Section | Contents |
|---|---|
| `economy` | Starting credits, station demand, refining rules: `refinery.maxRefineries` (nodes an NPC station runs, 3), `refinery.playerMaxRefineries` (nodes a player structure runs, 8), `refinery.playerEfficiency` (a player station's starting refinery efficiency, 0.60; NPC stations 0.50), the fee and the yield by rarity, and `playerStation.supplyPacks` (oxygen, hydrogen and xenon units a base station sells per pack) |
| `survival` | Oxygen, hydrogen and xenon tanks: which element fills each, how long a tank lasts |
| `combat` | Shield recharge, repair cost, damage by type against shields and hulls |
| `hostiles` | Hostile factions, their hulls, squads and timings |
| `defaultSellPrice` | Price for items the market does not list |
| `defaultTileColor` | Cargo tile color for items with no category color |
| `categories` | Default mass, volume and cargo tile color per category |
| `elements` | 45 elements, produced by refining ore (item id `EL_<symbol>`) |
| `ores` | 25 raw ores and what each refines into (`ORE_<key>`) |
| `logistics` | Logistics drone and factory supply settings |
| `threat` | How raids grow: ramp, warnings, wealth and heat |
| `droneCombat` | Shield and hull of each drone type, and how drones fare in a fight |
| `structureCombat` | Shield and hull of each structure, repair kits |
| `frontier` | Hostile tactics in the outer systems, tribute, outposts, loot |
| `defence` | Point defence, ammunition, distress calls, faction adaptation |
| `sounds` | Combat sound files, volumes and hearing range |
| `drones` | 5 drones: mass, volume, abilities, model, color (`DRONE_<key>`) |
| `mods` | Ship mods: weapons, shields and other fittings |
| `refineryMods` | Refinery mods: speed, yield, cost |
| `subcomponents` | Manufactured parts (`SUB_<key>`) |
| `blueprints` | Manufacturing blueprints (`BP_<key>`): inputs and output |
| `goods` | Any other item: `DATA_CORE`, Holdout goods, `VOID_CORE`, `CHOIR_RESIN`, `METALLIC_HYDROGEN`, `VOLATILE_ICES` |
| `market` | Items stations buy and sell, with prices. An item with no `buy` is bought but not sold. Of the sub-components only the four storage depot parts and the repair kit are sold |
| `factoryMarket` | Blueprints sold at fabrication yards |
| `freePlayFactoryMarket` | Extra blueprints sold at fabrication yards in FREE PLAY only |
| `starterCargo` | Cargo aboard a new ship |

The drones are `MINING`, `COMBAT`, `BUILDER`, `LOGISTICS` and `REPAIR`.

New items need no code changes. Two limits:

- A new ore can be bought, sold and refined, and appears on planets, moons and
  asteroids once it is added to a pool in `deposits.yaml`.
- A new drone picks one of the five built-in models (`mining`, `combat`,
  `builder`, `logistics`, `repair`) and any of the abilities `mine`, `combat`,
  `build`, `haul`, `repair` and `warp`.

Saved games take each item's current definition from `items.yaml`. An id the
file no longer defines keeps the values stored in the save; a deployed drone or
drone ore cargo of a removed type is dropped on load.

## Done: other config files

Each file sits in `src/main/resources/config/`.

| File | Contents |
|---|---|
| `star_system.yaml` | World scale, jump gate look, star types, system stars and planets |
| `bodies.yaml` | Planet and moon surveys, and what outposts on them produce |
| `stations.yaml` | Trade station names, owners, market leanings and extra stations |
| `story.yaml` | The prologue, comms speakers and lines, faction reputation |
| `missions.yaml` | Story missions: chains of steps |
| `campaigns.yaml` | Campaigns: stages against one faction across systems |
| `choir.yaml` | The Choir: drifters, leviathans and choir resin |
| `directive.yaml` | The Halcyon command relay and the Directive's endings |
| `archive.yaml` | Archive entries and chain rewards |
| `discoveries.yaml` | Signals, scans, salvage and the hand-placed sites |
| `settlements.yaml` | Holdout settlements and colonies: founding, mood, income |
| `allies.yaml` | Federation patrols, hired escorts, Holdout militia, convoys |
| `wells.yaml` | Wells and the rules for player-built jump gates |
| `company.yaml` | Contracts, company ranks and livery |
| `tips.yaml` | LEDGER's tips and when each is said |
| `tours/` | Guided tours: induction, two miners, fabrication, combat training |
| `title_screen.yaml` | The picture behind the main menu |

## Remaining

### Game content

1. **Galaxy systems (`GalaxyMap.java`)**: the 16 systems (id, name, star type,
   core or frontier, map x/y, gate links). Merge them into each system's entry in
   `star_system.yaml`, not into a separate section keyed by the same ids.
2. ~~**Ore placement (`MineralRegistry.java`)**~~ *Done in phase 6 of
   `docs/game-review-roadmap.md`*: the ore pools, the Earth, Mercury, Venus,
   Mars and Titan deposits, star and giant deposits, purity ranges, the purity
   yield and the rare-ore weights are in `config/deposits.yaml` (its own file, not
   `bodies.yaml`, which is about surveys and outposts). Pool order still affects
   the generated deposits.
3. **`AsteroidType.java`**: 3 asteroid types (name prefix, category, shader
   surface id, tone, color multipliers).
4. **`AsteroidField.java`**: belt and Oort cloud settings (radius, orbit speed,
   height spread, size). Pairs well with #3 in an `asteroids.yaml`.

### Gameplay tuning numbers

These could all go into one `gameplay.yaml`:

5. **`Ship.java`**: start position, max speed and acceleration with and without
   boost, turn rate, drag.
6. **`DroneController.java`** and **`Drone.java`**: drone speed, docking
   distance, mining time per unit. Base cargo capacity is now
   `DroneBoosts.BASE_CARGO`.
7. ~~**`GameState.java`**: starting credits.~~ **Done**: `items.yaml`
   `economy.startingCredits`, read in `GameState` and `GameLoader`.
8. **Station hangar size** (`500_000` kg, `250_000` m³): hard-coded in
   `GameState.java:276`, `GameLoader.java:117`, `DroneController.java:204` and
   `PlayerStructure.java:26`.
9. **`RefineryController.java`** and **`RefineryGraph.java`**: refinery cycle
   time, base max yield, efficiency cap.
10. **`StarSystem.java`**: market station orbit and size, jump gate spacing.
    *Partly done*: `star_system.yaml` `jumpGates` holds the gate look and size,
    and station names come from `stations.yaml` through `StationRules`. Still
    in code: the station size, the gate spacing, and the `"SOL"` special case
    (Earth hosts the exchange, and the fabrication yard is added) at
    `StarSystem.java:358–365`. This could become a per-system field.

### Display labels (optional)

11. **`StarSystem.java`**: the category labels shown for planet and moon types.
    These could live with the planet types in YAML.

## What stays in code

- `RefineryNodeKind` (it defines which ports each node has, which the code
  relies on)
- Drone meshes and tile icons
- The inventory grid size in `ShipInventory`
- `UiController` button layout and the other pixel positions in the UI
- `BloomRenderer` and `SceneRenderer` shader values
- `IsometricCamera`
- Status messages

These are tied to layout or rendering, and exporting them adds indirection
without making the game easier to change.

## Suggested order

1. Galaxy systems (#1)
2. ~~Ore placement (#2)~~ (done)
3. Asteroids (#3, #4)
4. Gameplay tuning (#5–10)

## Open question

`AGENTS.md` requires a CodeScene Code Health score of 9.0+ on every Java file
touched. It points to the scoring tool at `/opt/homebrew/bin/cs-mcp`, a macOS
path. On Windows, run the check through the CodeScene MCP server instead.
