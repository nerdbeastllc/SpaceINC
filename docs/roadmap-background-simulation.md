# SpaceINC Roadmap: Background / Off-Screen System Simulation

This document defines how drones, refineries, factories, and future player structures continue operating across all star systems without loading every system's 3D scene into memory.

**Status (2026-12-09):** sections 1 to 4 are the original design. What was built is in section 5, "As Built", and differs in places: factories run on `FactoryGraph` (there is no `CraftingQueue`), drones have no tiers, and away rounds are counted in km (`offscreen_leg_km`, `offscreen_km_left`) rather than with a `state_timer`. Logistics drones haul off-screen since game review phase 10 (between the player's own structures: outposts into depots, settlement upkeep, orbital factories); away drones do not work wrecks, wells or strip sites.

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
- **Mining rounds off-screen:** `drones.OffscreenDrones` steps every away drone once a second (`TICK_SECONDS = 1`), driven from `Simulation.updateWorld`. A drone's round (`OffscreenRound`) counts its flights in **km** rather than seconds, so the telemetry link's speed bonus still applies while it is away. `OffscreenMining` runs the round: fly out, mine at the on-screen rate (ore scanner included, ore mix kept, threat heat added as on-screen), at the same purity-scaled rate as on-screen (`DroneController.secondsPerUnit`, from game-review phase 6), then a station-bound drone delivers to its station hangar and goes back out; a ship-bound drone waits, full, in `WAITING_FOR_PLAYER`. A full hangar keeps the ore aboard and is retried each second.
- **Who works away:** mining drones on their round (`TRANSIT_TO_TARGET`, `ORBIT_MINING`, or `RETURN_TO_SHIP` to a station) at a target that never runs out. Wrecks, strip sites and wells (targets with `takeTargetUnit`) and all other drone kinds stay frozen, as before.
- **Hand-off:** `GameState.jumpToSystem` calls `OffscreenDrones.leave` before the old scene is unloaded (the round is worked out from the drone's 3D position, its target and its station) and `OffscreenDrones.arrive` once the new scene is loaded (the target is relinked, the drone is put on its target's mining orbit or part way along its flight by the share flown, and the round is dropped).
- **Saves:** `DeployedDroneState` gained `offscreen_leg_km`, `offscreen_km_left` and `offscreen_ores` (a repeated `OreShare`: ore, percent, purity), written by `save.OffscreenSaves`. The ore mix is saved because it can only be read from the target while its system is loaded. A drone with no saved ores (every older save) is simply not working off-screen.
- **Tests:** `drones.OffscreenDronesTest`, `save.OffscreenSavesTest`; the round-trip fixture has an away miner.
- **Left for later phases:** builder and repair drones off-screen (built in phase 3); logistics drones stayed paused off-screen, as their plan said, until game review phase 10 gave them an `OffscreenWork.HAULING` round (`drones/logistics/OffscreenHauling`).

### Phase 2: Away drones in the fleet window
- `ui.fleet.FleetRoster` shows a miner working off-screen (or one waiting, full, for the player) with its real status (`EN ROUTE`, `MINING`, `DELIVERING`, `WAITING`) and its target after the system: `IN VEGA · VEGA II`. Drones that cannot work away still read `AWAY` / `IN VEGA`. Cargo and dropoff were already shown for away drones. Away rows stay greyed and cannot be ordered or viewed.
- **Tests:** three new cases in `FleetRosterTest`.

### Phase 3: Builder and repair drones off-screen
- `drones.OffscreenWork` names the three kinds of away work (`MINING`, `BUILDING`, `REPAIRING`): which drones can start each as the player leaves, one step of each, and how each rejoins the scene. `OffscreenDrones` now dispatches through it.
- **Builders** (`OffscreenBuilding`): a builder on a job (`TRANSIT_TO_SUPPLY`, `TRANSIT_TO_TARGET` or `ORBIT_BUILDING`) installs the parts it carries at the usual pace, then fetches more from a station's hangar in that system. The station is picked as the player leaves: one holding parts the structure needs, else the one it used last, else the system's first station. The ship is not there to fetch from, so with no parts at the station the builder waits there and looks again each second. Finishing a structure has the same effects as on-screen (status, story event, construction contracts), via `BuilderDroneController.install`. If the structure is gone or done, the builder's job ends and it idles until the player returns. On arrival it is put beside its structure, or part way between it and its station.
- **Repair drones** (`OffscreenRepairs`): one keeping by the ship or repairing mends the nearest damaged drone or finished structure in its system at its usual rate, bringing disabled drones back into action and structures back online. Its flights between patients are not counted, and no beam is drawn. On arrival it stays where it was.
- **Saves:** `DeployedDroneState.offscreen` (bool, 36) marks any drone with a round, since builders and repair drones have no ore mix. A miner's round saved before this flag (ores only) still loads.
- **Fleet window:** an away builder shows `GETTING PARTS` / `EN ROUTE` / `BUILDING` and its structure; an away repair drone shows `REPAIRING` while it mends and `AWAY` otherwise.
- **Tests:** `drones.OffscreenBuildingTest`, `drones.OffscreenRepairsTest`; new cases in `save.OffscreenSavesTest` and `ui.fleet.FleetRosterTest`.

### Combat drones through jumps (branch `feature/combat-drones`, 4b769fa)
- Combat drones (the `warp` ability) jump with the ship to the next system and come out circling it (`drones.DroneJump`), except those defending miners and any that are knocked out. They are not off-screen workers: a combat drone left behind on DEFEND MINERS stays with its miners and does nothing in fights settled without the player (`PaperFight`).
