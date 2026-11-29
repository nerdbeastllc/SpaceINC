# Config Export Plan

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
| `categories` | Default mass, volume and cargo tile color per category |
| `elements` | 45 elements, produced by refining ore (item id `EL_<symbol>`) |
| `ores` | 22 raw ores and what each refines into (`ORE_<key>`) |
| `drones` | 3 drones: mass, volume, abilities, model, color (`DRONE_<key>`) |
| `goods` | Any other item (empty for now) |
| `market` | Items stations sell, with buy and sell prices |
| `starterCargo` | Cargo aboard a new ship |
| `defaultSellPrice` | Price for items the market does not list |

New items need no code changes. Two limits:

- A new ore can be bought, sold and refined, but it only appears on planets,
  moons and asteroids once it is added to `MineralRegistry.java` (step 2).
- A new drone picks one of the three built-in models and any of the abilities
  `mine`, `combat` and `build`.

Saved games take each item's current definition from `items.yaml`. An id the
file no longer defines keeps the values stored in the save; a deployed drone or
drone ore cargo of a removed type is dropped on load.

## Remaining

### Game content

1. **Galaxy systems (`GalaxyMap.java`)**: the 16 systems (id, name, star type,
   core or frontier, map x/y, gate links). Merge them into each system's entry in
   `star_system.yaml`, not into a separate section keyed by the same ids.
2. **Ore placement (`MineralRegistry.java`)**
   - 5 ore pools: rocky, volcanic, icy, stony, metallic (pool order affects the
     generated deposits)
   - Hand-written deposits for Earth, Mercury, Venus, Mars and Titan, which
     belong next to those bodies in `star_system.yaml`
   - Star and gas giant deposits
   - Purity ranges for core and frontier systems
3. **`AsteroidType.java`**: 3 asteroid types (name prefix, category, shader
   surface id, tone, color multipliers).
4. **`AsteroidField.java`**: belt and Oort cloud settings (radius, orbit speed,
   height spread, size). Pairs well with #3 in an `asteroids.yaml`.

### Gameplay tuning numbers

These could all go into one `gameplay.yaml`:

5. **`Ship.java`**: start position, max speed and acceleration with and without
   boost, turn rate, drag.
6. **`DroneController.java`** and **`Drone.java`**: drone speed, docking
   distance, mining time per unit, cargo capacity.
7. **`GameState.java`**: starting credits.
8. **Station hangar size**: duplicated in `DroneController`, `GameState` and
   `UiController`.
9. **`RefineryController.java`** and **`RefineryGraph.java`**: refinery cycle
   time, base max yield, efficiency cap.
10. **`StarSystem.java`**: market station orbit and size, jump gate spacing. The
    `"SOL"` → Earth station rule could become a per-system field.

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
2. Ore placement (#2)
3. Asteroids (#3, #4)
4. Gameplay tuning (#5–10)

## Open question

`AGENTS.md` requires a CodeScene Code Health score of 9.0+ on every Java file
touched. It points to the scoring tool at `/opt/homebrew/bin/cs-mcp`, a macOS
path. On Windows, run the check through the CodeScene MCP server instead.
