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
