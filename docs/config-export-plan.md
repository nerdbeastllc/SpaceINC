# Config Export Plan

Candidates for moving hard-coded game data out of the Java source and into
config files under `src/main/resources/config/`. The existing pattern is
`star_system.yaml`, which `StarSystemConfig.java` loads.

Status: **plan only, nothing implemented yet.** Each step should be its own
commit, and the game should play the same after it.

## Tier 1: Game content tables (highest value)

1. **`GalaxyMap.java`**: the 16 systems (id, name, star type, core or frontier,
   map x/y, seed, gate links) are still hard-coded. Commit `971f378` says these
   moved to YAML, but only the star types and the planets within each system
   did. Add a `galaxy:` section to `star_system.yaml` and load it through
   `StarSystemConfig`.
2. **`MineralRegistry.java`**: the biggest data block.
   - 45 elements (symbol, name)
   - 22 ore types and the elements each one refines into
   - 6 ore pools: rocky, volcanic, icy, stony, metallic, gas
   - Hand-written deposits for Earth, Mercury, Venus, Mars and Titan, which
     belong next to those planets in `star_system.yaml`
   - Purity ranges for core and frontier systems (18/82, 14/68, 12–26/65–95)

   The `Element` and `OreType` enums are used across the code, so they stay as
   enums, with their data loaded from YAML the way `StarType` already works.
3. **`MarketCatalog.java`**: 7 market listings (mass, volume, buy and sell
   prices). A natural `items.yaml`.
4. **`ShipInventory.java:82-86`**: the starter cargo re-declares the same items
   as `MarketCatalog`, with the masses and volumes copied by hand. It should
   list item ids and quantities and look up the details from the shared item
   table.
5. **`RefineryController.java:121-127`**: a hard-coded mapping from item ids to
   ore types (`"ORE_HEM"` → HEMATITE, and two more), plus a fixed mass and
   volume for every refined element. Both should come from the item and ore
   data. Today any ore other than those three can't be refined from a market
   item.

## Tier 2: Entity definitions (enum data)

6. **`DroneType.java`**: 3 drones (item id, name, mass, volume, abilities,
   accent color). The file comment already says new types should be data-only.
7. **`AsteroidType.java`**: 3 asteroid types (name prefix, category, shader
   surface id, tone, color multipliers).
8. **`AsteroidField.java:45-60`**: belt and Oort cloud settings (radius, orbit
   speed, height spread, size). Pairs well with #7 in an `asteroids.yaml`.

## Tier 3: Gameplay tuning numbers

These could all go into one `gameplay.yaml`:

9. **`Ship.java`**: start position, max speed and acceleration with and without
   boost, turn rate, drag.
10. **`DroneController.java:12-14`** and **`Drone.java:49`**: drone speed,
    docking distance, mining time per unit, cargo capacity of 8.
11. **`GameState.java:95`**: starting credits, 10000.
12. **Station hangar size, 500,000 kg and 250,000 m³**: duplicated in
    `DroneController:296`, `GameState:105` and `UiController:488`.
13. **`RefineryController:13`** and **`RefineryGraph:11-12`**: refinery cycle
    time, base max yield, efficiency cap.
14. **`StarSystem.java:256-273`**: market station orbit and size, jump gate
    spacing. The `"SOL"` → Earth station rule could become a per-system field.
15. **Orbit speed and galaxy map size**: if the slower orbits (10x) and the 80%
    galaxy map are reapplied on `dev`, those two settings go here too.

## Tier 4: Display labels (optional)

16. **`StarSystem.java:111-176`**: the category labels shown for planet and moon
    types ("GAS GIANT", "ICY OCEAN MOON" and so on). These could live with the
    planet types in YAML.

## What stays in code

- `RefineryNodeKind` (it defines which ports each node has, which the code
  relies on)
- The inventory grid size in `ShipInventory`
- `UiController` button layout and the other pixel positions in the UI
- `BloomRenderer` and `SceneRenderer` shader values
- `IsometricCamera`
- Status messages

These are tied to layout or rendering, and exporting them adds indirection
without making the game easier to change.

## Suggested order

1. Galaxy systems (#1)
2. A shared item table covering #3, #4, #5 and #6, which removes the duplicated
   item data
3. Minerals (#2)
4. Asteroids (#7, #8)
5. Gameplay tuning (#9–15)

## Open question

`AGENTS.md` requires a CodeScene Code Health score of 9.0+ on every Java file
touched. It points to the scoring tool at `/opt/homebrew/bin/cs-mcp`, a macOS
path, so the check can't run on Windows unless CodeScene is installed there.
