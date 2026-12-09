# SpaceINC Roadmap: Background / Off-Screen System Simulation

This document defines how drones, refineries, factories, and future player structures continue operating across all star systems without loading every system's 3D scene into memory.

---

## 1. Design Principle: Full 3D Local + Abstract Off-Screen Simulation

- **Active System (`s.currentSystemId`):** Runs full 60+ FPS 3D simulation (`StarSystem.update`, orbital positions, ship/drone steering, combat, shaders).
- **Inactive Systems (`d.systemId != s.currentSystemId`):** Never instantiate OpenGL meshes or full `StarSystem` scenes. Instead, run a **lightweight abstract simulation** at a fixed `1.0 Hz` (1-second) tick.

---

## 2. What Runs in the Background

### 2.1 Station Refineries & Orbital Factories
- `RefineryController.updateRefineries(s, dt)` already runs globally across all entries in `s.stationRefineries` using `s.stationHangars`.
- Future **Orbital Factories** (`CraftingQueue`) will follow the exact same pattern: consume elements/subcomponents from their linked hangar/storage and output finished items on a `dt` timer.

### 2.2 Off-Screen Mining Drones (`DroneController`)
When a drone's `systemId != s.currentSystemId`:
- **If `depositMode == PLAYER_SHIP`:** Continue mining until cargo is full, then hold in `WAITING_FOR_PLAYER` until the player returns to the system.
- **If `depositMode == STATION` (or Player Structure / Storage):** Run an abstract state-timer cycle:
  1. `TRANSIT_TO_TARGET`: Wait `travelSec = approxDistance / droneSpeed`.
  2. `ORBIT_MINING`: Accumulate ore units at `1 unit / mineSecondsPerUnit` (scaled by `DroneType` tier & `MOD_ORE_SCANNER` / `MOD_DRONE_LINK` bonuses) until `cargoCapacity` is reached.
  3. `RETURN_TO_SHIP` (station/structure): Wait `travelSec = approxDistance / droneSpeed`.
  4. **Deposit:** Transfer `drone.cargoHold` directly into `s.getHangarFor(stationId)` (or the target player structure's inventory) and loop back to `TRANSIT_TO_TARGET`.

---

## 3. Re-Sync When Jumping Back Into a System

When the player jumps into a system (`GameState.jumpToSystem`):
1. `StarSystem.loadSystem` advances planet, moon, and station orbital angles to the current `elapsed` time.
2. Each drone in that system re-links `targetPosSupplier` / `depositStation` by name/ID and snaps its 3D `position` to match its abstract state (near its mining target or near the station dock) so it resumes seamlessly in 3D.

---

## 4. Persistence (`SaveManager`)
- `DeployedDroneState` already stores `system_id`, `state`, `cargo_hold`, `target_name`, and `deposit_station_id`.
- Adding a `float state_timer` (seconds remaining in current transit/mining step) lets off-screen drone cycles resume cleanly across save/load.

---

## 5. As Built

### Phase 1: Off-screen mining drones (branch `feature/background-sim`)
- **Already in place before this phase:** refineries and factories step every graph in every system each frame (`RefineryController`, `FactoryController`), so they needed no work.
- **Mining rounds off-screen:** `drones.OffscreenDrones` steps every away drone once a second (`TICK_SECONDS = 1`), driven from `Simulation.updateWorld`. A drone's round (`OffscreenRound`) counts its flights in **km** rather than seconds, so the telemetry link's speed bonus still applies while it is away. `OffscreenMining` runs the round: fly out, mine at the on-screen rate (ore scanner included, ore mix kept, threat heat added as on-screen), then a station-bound drone delivers to its station hangar and goes back out; a ship-bound drone waits, full, in `WAITING_FOR_PLAYER`. A full hangar keeps the ore aboard and is retried each second.
- **Who works away:** mining drones on their round (`TRANSIT_TO_TARGET`, `ORBIT_MINING`, or `RETURN_TO_SHIP` to a station) at a target that never runs out. Wrecks, strip sites and wells (targets with `takeTargetUnit`) and all other drone kinds stay frozen, as before.
- **Hand-off:** `GameState.jumpToSystem` calls `OffscreenDrones.leave` before the old scene is unloaded (the round is worked out from the drone's 3D position, its target and its station) and `OffscreenDrones.arrive` once the new scene is loaded (the target is relinked, the drone is put on its target's mining orbit or part way along its flight by the share flown, and the round is dropped).
- **Saves:** `DeployedDroneState` gained `offscreen_leg_km`, `offscreen_km_left` and `offscreen_ores` (a repeated `OreShare`: ore, percent, purity), written by `save.OffscreenSaves`. The ore mix is saved because it can only be read from the target while its system is loaded. A drone with no saved ores (every older save) is simply not working off-screen.
- **Tests:** `drones.OffscreenDronesTest`, `save.OffscreenSavesTest`; the round-trip fixture has an away miner.
- **Left for later phases:** builder and repair drones off-screen (phase 3); logistics drones stay paused off-screen, as their plan says.

### Phase 2: Away drones in the fleet window
- `ui.fleet.FleetRoster` shows a miner working off-screen (or one waiting, full, for the player) with its real status (`EN ROUTE`, `MINING`, `DELIVERING`, `WAITING`) and its target after the system: `IN VEGA · VEGA II`. Drones that cannot work away still read `AWAY` / `IN VEGA`. Cargo and dropoff were already shown for away drones. Away rows stay greyed and cannot be ordered or viewed.
- **Tests:** three new cases in `FleetRosterTest`.
