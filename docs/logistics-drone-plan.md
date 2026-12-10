# Plan: LOGISTICS drone

Status: **implemented and committed 2026-12-02 (2f52893, 6534ed0); revised with the user's answers.** One deviation: the storage window toggle is a compact `PICKUP: ON/OFF` button in the title bar; the status bar spells out "ALLOW LOGISTICS PICKUP".

Decisions taken (see section 7):
- Buffer size is configurable: a game-wide default in `items.yaml`, adjustable per factory in its window.
- Drone capacity is by **mass and volume**.
- New bulky **hauler** model.
- Per-storage flag **ALLOW LOGISTICS PICKUP**.
- STOP returns cargo aboard to the source it came from.
- Builder drones may strip a factory bare (no change to builders).
- **Game review phase 10 (2026-12-10):** a logistics drone can be given a factory, a settlement or a depot (a storage depot or the player's base station). Each site's wants come from `SiteDemand`: a factory's production lines; one of each need of a settlement's level; for a depot, everything the working outposts in its system hold, fetched from those outposts only. A settlement's wants are its floor, so no other drone takes its upkeep. Drones keep working off-screen (`OffscreenHauling`, an `OffscreenWork.HAULING` round counted in km), between the player's own structures only, as another system's stations are not loaded. A drone serving an NPC factory station waits off-screen.

A logistics drone is assigned to one factory: an NPC factory station (`MarketStation.isFactory`, e.g.
`SOL_FACTORY`) or the player's built `ORBITAL_FACTORY` structure. When a running production line in
that factory is short of an input, the factory has an open **supply request**. The drone finds the item
in another storage in the same system, flies there, loads it, flies back and puts it in the factory's
hangar.

---

## 0. How the code works today (what this plan builds on)

- **Drones** (`Drone`, `DroneController.updateDrones`) only step while they are in the player's
  current system (`d.systemId.equals(s.currentSystemId)`); `systemId` is final, drones never change
  system. Elsewhere they are frozen.
- **Builder drones** (`BuilderDroneController`) are the nearest pattern. `DroneController.stepDroneInSystem`
  hands the drone to `BuilderDroneController.step` first; if it returns true, the generic miner logic is
  skipped. Builders carry `buildCargo` (`Map<String,Integer>`, item id -> units, capacity 6 units), look for
  parts in the ship then in each `MarketStation` hangar of the current system, and avoid double-fetching
  with `stillToFetch` = remaining need − units already aboard other builders on the same structure.
  Recall already empties `buildCargo` into ship cargo (`DroneController.tryUnloadParts`).
- **Factories** (`FactoryController.updateFactories`) run every graph in `s.stationFactories` in *every*
  system each frame. The graph's "hangar" is `s.stationHangars.get(id)` (a station; this is the
  player's own storage at that station) or `PlayerStructure.inventory` (orbital factory). An
  `ASSEMBLER` node runs when it has a `blueprintId`, a wire to an `OUTPUT` node, the graph is `running`,
  every ingredient is wired from an `INPUT` node (matching filter or "ANY"), and the hangar holds
  `ingredient.count` of each. It consumes all inputs at job start (`tryStartJob`), so a line that is
  short just sits idle with `activeJob == false`.
- A station graph is created lazily (`GameState.getFactoryFor` → `FactoryGraph.createDefault()`) when the
  factory window is first opened, so only factories the player has touched are in `stationFactories`.
- **Inventories** (`ShipInventory`) have mass, volume and a 6×12 slot grid; `canAccept(spec, n)` and
  `addOrStack` are all-or-nothing for `n` units. `FactoryController.removeItemUnits` takes units by id.
- **Nothing is ever destroyed today** (no code removes a `PlayerStructure` or a station), and there is
  **no item-reservation concept**. The plan still guards for both.
- **Fleet UI**: orders go through `FleetCommand` (selected drones, or all commandable drones here).
  `FleetButton.Order.SET_TARGET` opens the `TARGETS` page; `FleetChoices.targets` lists structures for
  builders and bodies for miners. `FleetRoster` columns are DRONE / STATUS / TARGET / DROPOFF / CARGO.
  `DroneCard` shows STATE and CARGO for the locked drone.
- **Saves**: `DeployedDroneState` stores drone state by enum *name* (`Drone.State.valueOf`), plus
  `build_structure_id`, `supply_station_id`, `build_cargo`. New enum values and new proto fields are
  backward compatible.

---

## 1. Data model

### 1.1 Config: `items.yaml`

```yaml
# abilities: any of mine, combat, build, haul
# model:     one of mining, combat, builder, logistics
drones:
  LOGISTICS:
    name: "LOGISTICS DRONE"
    code: "L-DRN"
    massKg: 14.0
    volumeM3: 5.0
    abilities: [haul]
    model: logistics
    color: [0.36, 0.62, 1.00]
    cargoMassKg: 400.0      # new, optional; how much the hold carries
    cargoVolumeM3: 200.0    # new, optional

# Logistics drones and factory supply requests.
logistics:
  bufferJobs: 2             # default stock each factory is filled to, in jobs' worth of each input (1..10)
```

Plus a `BP_DRONE_LOGISTICS` blueprint under `blueprints:` and a `factoryMarket` line, mirroring
`BP_DRONE_BUILDER`, so the player can get one.

- `DroneType.Ability` gains `HAUL`; `DroneType` gains `canHaul`, `cargoMassKg`, `cargoVolumeM3`.
- `ItemConfigLoader.readDrone` reads the optional cargo limits (0 for existing drones; a `haul` drone
  without them is a config error at startup). The `logistics:` block is read into a small
  `LogisticsRules` record (like `EconomyRules` / `EconomyConfigLoader`), exposed from `ItemCatalog`.
- `DroneType.Model` gains `LOGISTICS` — see 1.1a.

**Capacity — by mass and volume.** The drone's hold is limited by both `cargoMassKg` and
`cargoVolumeM3`. Units of an item that still fit =
`floor(min(freeMass / unitMassKg, freeVolume / unitVolumeM3))`, skipping a limit whose unit value is 0.
This lives in one helper, `CargoLimits.unitsThatFit(spec, usedMass, usedVolume, maxMass, maxVolume)`,
used by both the drone hold and the requester's hangar check. The hold stays a
`Map<String,Integer>` (`itemCargo`); its used mass/volume is summed from the item specs, so no slot grid
is needed for the drone. The starting numbers (400 kg / 200 m³) are placeholders to tune against real
item masses once the drone is flying.

### 1.1a The hauler model

`DroneMeshFactory.createLogisticsDrone()` — clearly bigger and boxier than the others (about 1.6× the
builder's footprint), built from `addBox` like the existing meshes:

- a long rectangular cargo container as the body (hull, `0.1`), with ribs/frame rails along it (`0.5`);
- a small cab block at the front with an emissive window strip (`0.9`);
- two stacked cargo pods strapped to each side (hull) on dark frame clamps;
- four chunky thruster blocks at the rear corners (emissive) and two docking clamps under the belly.

`createFor` gets a `LOGISTICS` branch; `SceneRenderer` already builds one mesh per `Model` value, so it
needs no change. `HudOverlay`'s drone cargo icon (~line 691) gets a crate-shaped glyph for the new model.
The drone is drawn at the usual drone scale; the bulk comes from the mesh itself.

### 1.2 Drone state

Reuse what exists where possible:

| Field | Use |
|---|---|
| `buildCargo` → **rename to `itemCargo`** | items aboard (builder parts *or* hauled goods). Recall/stow already handles it; proto field `build_cargo` keeps its number and name. |
| `targetName` | factory name, so the roster TARGET column and drone card work unchanged. (Safe: the logistics step runs before `ensureTargetLinked`, exactly as the builder step does.) |
| new `logisticsSiteId` | id of the assigned factory (station id or structure id). |
| new `pickupSiteId` | storage the drone is flying to / loaded from. |
| new `pickupPlan` `Map<String,Integer>` | units it intends to load at `pickupSiteId` (its **claim**). |
| new transient `replanTimer` | so idle drones rescan about once a second, not every frame. |

New `Drone.State` values (labels are what the player sees):

| State | Label | Meaning |
|---|---|---|
| `LOGISTICS_STANDBY` | `STANDBY` | hovering at its factory, no open request it can serve |
| `NO_SOURCE` | `NO SOURCE` | open request(s), but no storage in the system has spare stock |
| `TRANSIT_TO_PICKUP` | `FETCHING` | flying to a storage to load `pickupPlan` |
| `TRANSIT_TO_DROPOFF` | `DELIVERING` | flying back to its factory with goods aboard |
| `DROPOFF_BLOCKED` | `HANGAR FULL` | at its factory, hangar can't take what it carries; retries |
| `RETURNING_CARGO` | `RETURNING` | unassigned while loaded; taking the goods back where they came from |

Loading and unloading happen on arrival in one step (like builders), so no separate LOADING state.
`Drone.isHeadingToShip` is an exhaustive switch, so the compiler will force each new state to be
handled (all `false`). `Drone.hasJob()` and `clearJob()` include `logisticsSiteId` / `pickupSiteId` /
`pickupPlan`.

State machine:

```
            assign                 request + source found
  (any) ───────────► STANDBY ─────────────────────────────► FETCHING
                       ▲  ▲  no source        ┌──────────────┘   │ arrive: load min(plan, spare now)
                       │  └──── NO_SOURCE ◄───┤ nothing loaded   │
                       │        (rescan 1s)   │                  ▼
                       │                      └──────────── DELIVERING
                       │ all unloaded                            │ arrive: unload what fits
                       └─────────────────────────────────────────┤
                                                                 ▼ some left aboard
                                                         HANGAR FULL (retry 2s)
  STOP / factory gone, with cargo ──► RETURNING ──► (unload at pickup site, else ship) ──► FOLLOW_SHIP
  RECALL ──► RECALLING (existing: stow cargo + drone into ship cargo)
```

### 1.3 Where requests live — recommendation: **derived, not stored**

Requests are **computed from the game state**, not kept as objects that must be opened and closed:

```java
record SupplyRequest(String siteId, String itemId, int target, int stock, int inbound) {
    int shortfall() { return Math.max(0, target - stock - inbound); }
}
```

- `target`/`stock` come from the factory graph and its hangar (section 2).
- `inbound` = units of that item aboard drones assigned to this site plus units in their `pickupPlan`.
- A new `LogisticsBoard` computes the current system's requests and spare stock on demand
  (cheap: a handful of graphs, a handful of drones; called from drone replans, ~1 Hz per idle drone,
  and from the factory window when it is drawn).

Why: a stored request list has to be kept in sync with every blueprint change, wire change, pause,
manual hangar edit, sale and save/load. A derived one can't go stale: "cleared when satisfied,
cancelled or blueprint removed" is automatic because the request simply stops being computed. The
only real state is each drone's own claim (`pickupSiteId` + `pickupPlan`) and cargo, which already
lives on the drone and is saved with it.

### 1.4 Save / load

`save_game.proto` (append only, never renumber):

```proto
message DeployedDroneState {
  ...
  string logistics_site_id = 26;
  string pickup_site_id = 27;
  map<string, int32> pickup_plan = 28;
}

message FactoryGraphState {
  ...
  int32 buffer_jobs = 5;           // 0 = game-wide default
}

message SaveGame {
  ...
  // Storages the player has turned ALLOW LOGISTICS PICKUP off for. Absent in older saves: all allowed.
  repeated string logistics_pickup_blocked = 14;
}
```

- `SaveStructureHelper`: read/write `buffer_jobs`.
- `SaveManager` / `GameLoader`: copy `logistics_pickup_blocked` into `GameState.logisticsPickupBlocked`
  (a `Set<String>` of station ids and structure ids).

- `SaveManager.toDroneProto` / `fromDroneProto`: write/read the three fields; `itemCargo` keeps using
  `build_cargo` (25). Put the new mapping in a small `applyDroneLogisticsProto` (or a `SaveDroneHelper`
  class, like `SaveStructureHelper`) so `SaveManager` keeps its Code Health.
- `GameLoader`: nothing new; drones are restored as today. `replanTimer` starts at 0, so a loaded drone
  rescans immediately and re-validates its plan against the loaded hangars.
- Old saves: no logistics drones, new fields absent → empty. A save with a `LOGISTICS` drone opened on a
  build whose config lacks it: `fromDroneProto` already returns null for unknown types (drone dropped).
- Requests are not saved (derived). Nothing else in the save changes.

---

## 2. When a factory needs something

New pure class **`FactoryDemand`** (no `GameState`): given a `FactoryGraph` and its hangar, return
`Map<String itemId, Integer target>`.

An ingredient of an assembler counts only if the line could actually use it:

1. `graph.running`,
2. node is an `ASSEMBLER` with a known blueprint,
3. `hasOutputConnection(graph, node)`,
4. the ingredient is wired (an `INPUT` with that filter, or an "ANY" input) — same rule as
   `canSupplyBlueprint`.

Extract 3 and 4 from `FactoryController` into package-private helpers (`isLive(graph, node)`,
`isWired(inputs, itemId)`) so demand and production use **one** definition and can't drift.

**Target stock = `bufferJobs` jobs' worth**, summed over every live assembler using the item:
`target(item) = Σ bufferJobs × ingredient.count`.

`bufferJobs` is configurable at two levels:
- **Game-wide default**: `logistics.bufferJobs` in `items.yaml` (2: the next job can start the moment
  the current one finishes, since jobs consume inputs at start, without hoarding).
- **Per factory**: a `BUFFER: 2 JOBS [-] [+]` control in the factory window's supply strip (range 1–10).
  Stored on `FactoryGraph.bufferJobs` (0 = use the default) and saved as a new
  `int32 buffer_jobs = 5` on `FactoryGraphState`; old saves read 0 → default.

The same per-factory value is that factory's **floor** when it is a source (section 5), so raising one
factory's buffer also protects more of its stock.

A request exists for `(site, item)` while `stock + inbound < target`.

- **Satisfied**: stock rises to target → shortfall 0 → no request.
- **Cancelled / blueprint removed / line paused / wire removed / output unwired**: item drops out of
  `FactoryDemand` → no request. A drone already flying to pick it up re-checks on arrival (section 4)
  and, if the item is no longer wanted, doesn't load it.
- **Requester is the player's choice**: only sites a logistics drone is assigned to are served; a
  factory with no drone just shows the shortfall in its window (useful on its own).

---

## 3. Assigning and controlling the drone (UI)

**Assigning** (reuse SET TARGET, no new window):

- `FleetCommand.haulers(s)` / `hasHaulers(s)`, like `builders`.
- `FleetButton.Order.SET_TARGET` is available when there are haulers too.
- `FleetChoices.targets` adds `addFactories` when haulers are ordered: every factory site in the system
  — `MarketStation.isFactory` stations and completed (`!proto`) `ORBITAL_FACTORY` structures — with a
  detail such as `SUPPLY - 2 REQUESTS` / `SUPPLY - NOTHING NEEDED`.
- Choosing one calls `LogisticsDroneController.assign(s, site)`: for each ordered hauler, `clearJob()`,
  set `logisticsSiteId`, `targetName = site name`, state `LOGISTICS_STANDBY`. Status:
  `ASSIGNED 2 LOGISTICS DRONE(S) TO SOL FABRICATION YARD`.
- `FleetButton.Select` gains `HAULERS` (check `FleetLayout.selectButton` still fits at `MIN_WIDTH`).
- STOP: haulers unassign; if loaded → `RETURNING` (section 4), else `FOLLOW_SHIP`. RECALL: existing.

**What the player sees:**

- **Fleet roster** (`FleetRoster`): STATUS = new labels (`STANDBY`, `NO SOURCE`, `FETCHING`, `DELIVERING`,
  `HANGAR FULL`, `RETURNING`); TARGET = factory name; DROPOFF column shows the pickup site while
  `FETCHING` (`FROM SOL TRADE EXCHANGE`), else `-`; CARGO = `12/40`.
- **Drone card** (`DroneCard`): `STATE: FETCHING -> SOL TRADE EXCHANGE`, `CARGO: 12/40 IRON` (top item,
  `+2 MORE` if mixed). `Drone.getCargoSummary` gets a hauler branch.
- **Factory window** (`FactoryOverlay`): a small "SUPPLY" strip under the toolbar listing each request:
  `IRON  4 / 16   DRONE #7 FETCHING` / `COPPER 0 / 12   NO SOURCE` / `CARBON 0 / 6   NO DRONE ASSIGNED`,
  and `LOGISTICS DRONES: 2`, plus the `BUFFER: 2 JOBS [-] [+]` control (section 2), handled in
  `FactoryUiController`. Optionally tint an idle live assembler's progress bar with `WAITING FOR INPUT`.
- **Storage window** (`StorageWindow` + its drawing/click code): an `ALLOW LOGISTICS PICKUP: ON / OFF`
  toggle for the open station hangar or structure storage. Status: `LOGISTICS PICKUP OFF AT ORBITAL
  STORAGE DEPOT`.
- Status-bar messages on events, as miners do: `DRONE #7 DELIVERED 16X IRON TO SOL FABRICATION YARD`,
  `SOL FABRICATION YARD HANGAR FULL - DRONE #7 HOLDING CARGO`.

---

## 4. Edge cases — recommended rules

| Case | Rule |
|---|---|
| **How much to carry** | `min(shortfall, spare at source, units that still fit in the hold by mass and volume)`. Just enough, not a full load: overfilling the requester would make that stock spare again and invite the ping-pong in section 5. One trip may load **several items** for the same factory from the **same** source (fill the hold across that factory's requests, oldest first). One source per trip; no multi-stop routes in v1. |
| **Choosing the source** | The site in the system that can cover the most units of the drone's open requests; tie → nearest. Station positions move (orbits), so distance is measured at plan time only. |
| **Two drones, one request** | Works through claims: `inbound` includes other drones' `pickupPlan` and cargo, so the second drone only sees what's still uncovered and goes elsewhere or waits in `STANDBY`. Source spare also subtracts every drone's claim at that source, so two drones never plan the same units. |
| **One drone, several requests** | Requests at its own factory: batched as above. A drone serves only its assigned factory; serving several factories means assigning more drones. |
| **Source runs out en route** (player sold it, a builder took it, another factory line consumed it) | Claims are soft — they bind other logistics drones, not the player, builders or factories. On arrival, recompute spare and load `min(plan, spare now)`. If 0 → release the claim and replan at once (new source or `NO SOURCE`). |
| **Requester hangar full** | Before planning a trip, check the requester can accept at least 1 unit (`canAccept(spec, 1)`); never fetch for a full hangar. On arrival, unload the largest count that fits per item (`CargoLimits.unitsThatFit` against the hangar's mass/volume, plus a free slot or existing stack), keep the rest aboard → `HANGAR FULL`, retry every 2 s. Cargo aboard counts as `inbound`, so no further fetches meanwhile. |
| **Recalled mid-trip** | Existing `RECALLING`: flies to the ship and stows `itemCargo` + drone into ship cargo (already implemented via `tryUnloadParts`). Its claim disappears with `clearJob()`. If ship cargo is full, existing "cannot recall" path applies. |
| **STOP mid-trip** | Unassign; if carrying, `RETURNING` to `pickupSiteId` and unload there (goods go home, no stranded cargo); if that site is gone or full → ship cargo; then `FOLLOW_SHIP`. |
| **Requester gone** (not possible today; guard anyway) | Each step resolves the site by id (`SupplySites.find`). Missing → same as STOP. |
| **Source gone** | Missing at arrival → release claim, replan. |
| **Requester no longer needs it** (blueprint changed while en route) | On arrival at the source: don't load items whose shortfall is now 0. If already loaded: deliver anyway (the hangar is the player's, nothing is lost) — simpler and predictable. |
| **Player jumps system** | *Superseded by game review phase 10: drones now haul off-screen between the player's own structures (see the status above).* Originally, logistics drones paused off-screen like every other drone: drones never change system, a drone in another system is frozen, its factory keeps running and its shortfall just waits. Assignment only lists factories in the drone's system, so cross-system work can't be ordered. Off-screen hauling will be revisited with the background system simulator (`docs/roadmap-background-simulation.md`). |
| **Factory in another system than the player** | Not served while the player is away (drones frozen). Requests are only computed for the current system. |
| **Items reserved by the player** | Per-storage flag **ALLOW LOGISTICS PICKUP** (on by default), a toggle in the storage window (`StorageWindow`) for station hangars and structure storage, including factories. Off → `SupplySites` never offers that storage as a source; it can still *receive* deliveries if it is a factory with a drone assigned. A drone already flying to a storage that gets switched off finds no spare on arrival and replans. The ship's cargo is never a source, and the floor rule (section 5) protects stock other factories need. |
| **Player ship cargo as a source** | **No.** The ship moves, it's the player's working inventory (fuel elements H/O are in it), and builders already show how surprising "drone took it from my ship" is. Could be an opt-in later. |
| **Market stock** | Not a source. The drone moves the player's own goods; it never buys. |
| **Builder drones** | Unchanged, by decision: builders may strip any storage bare, factory buffers included — what they take is mostly sub-components a factory can rebuild. They also ignore logistics claims (claims are soft, so a logistics drone may just arrive to less stock — handled above). If a builder empties a factory's input, that factory simply raises a request. |
| **A requester that is also a source** | Allowed, but only above its own floor for that item (section 5). Its output (e.g. hull plates it makes and doesn't consume) is fully spare — that's how factory chains work. |
| **Player dragging a split stack in that storage window** | Skip loading from an inventory whose storage window is open with a split in hand, so `putBack` can't collide; retry next replan. |

---

## 5. Preventing ping-pong

The risk: factories A and B both use iron; a drone moves A's iron to B, then B's drone moves it back.

**Recommended rules (all three together):**

1. **Floor rule (the core one).** A site's *spare* stock of an item is
   `stock − floor − claimedByOtherDrones`, where `floor = FactoryDemand target` for that item at that
   site, using that factory's own `bufferJobs` (0 for plain storage, and for items the site doesn't
   consume). A storage with ALLOW LOGISTICS PICKUP off has no spare at all. Drones only ever take spare.
   This applies whether or not the source currently has an open request — a factory sitting exactly at
   its buffer is not a source.
2. **Fetch only up to target.** A drone loads at most the requester's shortfall, so after delivery the
   requester's stock ≤ its target ≤ its floor → it has no spare of that item → nothing can take it back.
3. **Claims.** Planned pickups are subtracted from the source's spare and added to the requester's
   `inbound`, so concurrent drones neither double-book stock nor over-deliver.

**Why this can't ping-pong:** every transfer moves units from a site with stock above its floor to a site
with stock below its target, and never pushes either across the line. Total shortfall in the system
strictly decreases with each delivery, so there's no cycle. Two factories that are both short simply
both wait (`NO SOURCE`) rather than robbing each other.

**Ordering when supply is scarce:** first-come — the request that has been open longest gets the
source first. Since requests are derived, "open since" is tracked as a transient
`Map<siteId:itemId, Float>` on `LogisticsBoard` (not saved; after a load, order falls back to site id).
Ties → site id, so it's deterministic and testable. A per-factory priority setting is a possible later
addition, not v1.

**Rules considered and not chosen alone:**
- *"Never take from a site with its own open request for that item"* — too weak: a factory exactly at
  target has no request but would be raided, then open one. The floor rule covers this case and more.
- *"Source must hold more than its own demand"* — this is the floor rule; adopted.
- *Priorities only* — don't stop cycles on their own, only decide who wins.
- *Hysteresis (open at 1 job, fill to 2)* — reduces short trips; can be added on top by changing when a
  request opens, without touching the anti-cycle rules. Not needed for v1.

---

## 6. Implementation order

Each step leaves the game compiling and working; tests are written with each step (the user runs them),
and every touched Java class is checked with CodeScene to 9.0+ (`code_health_score` /
`code_health_review`). The current uncommitted mining-FX work on `dev` must be committed or set aside
first so these changes stay separable.

1. **Config + type.** `DroneType` (`HAUL`, `canHaul`, `cargoMassKg`, `cargoVolumeM3`, `Model.LOGISTICS`),
   `ItemConfigLoader` (cargo limits; `logistics:` block → `LogisticsRules`), `ItemCatalog`, `items.yaml`
   (drone, `logistics.bufferJobs`, blueprint, factory market line).
   *Tests:* `ItemConfigLoaderTest` — haul ability, cargo limits, defaults 0 for other drones, haul drone
   without limits rejected, `bufferJobs` read and range-checked.
2. **Hauler model.** `DroneMeshFactory.createLogisticsDrone` + `createFor` branch; `HudOverlay` crate icon.
   *Tests:* `DroneMeshFactoryTest` — a mesh per model, hauler bounds larger than the builder's.
3. **Factory demand.** Extract `isLive` / `isWired` in `FactoryController`; add `FactoryGraph.bufferJobs`;
   add `FactoryDemand`.
   *Tests:* `FactoryDemandTest` — paused graph, no blueprint, no output wire, unwired ingredient, "ANY"
   input, two assemblers sharing an item sum, default buffer vs per-factory buffer.
   `FactoryControllerTest` still green.
4. **Sites + pickup flag.** `SupplySite` record (id, name, inventory, position supplier, factory graph or
   null, pickupAllowed) and `SupplySites` (`inSystem(s)`, `find(s, id)`): current system's `MarketStation`
   hangars + completed `PlayerStructure` inventories. `GameState.logisticsPickupBlocked`.
   *Tests:* `SupplySitesTest` — proto structures excluded, other-system structures excluded, blocked flag.
5. **Capacity helper + board.** `CargoLimits.unitsThatFit`; `SupplyRequest`; `LogisticsBoard`:
   `requests(s, siteId)`, `spare(s, site, item)`, `inbound(s, siteId, item)`, `planTrip(s, drone)`;
   open-since ordering.
   *Tests:* `CargoLimitsTest` (mass-bound, volume-bound, zero-mass item); `LogisticsBoardTest` — floor rule
   with per-factory buffer, blocked storage has no spare, claims subtract, two drones split a request,
   cargo counts as inbound, requester never its own source, full requester gets no trip, trip limited by
   hold mass/volume, oldest first, **ping-pong scenario** (A and B both use iron, both short → no
   transfer; A over target → only the excess moves to B, nothing moves back over many replans).
6. **Drone state + controller.** `Drone` (new states, fields, rename `buildCargo`→`itemCargo`, hold
   mass/volume, `getCargoSummary`), `LogisticsDroneController` (`assign`, `step`, load/unload on arrival,
   STOP → return cargo to source), hook into `DroneController.stepDroneInSystem` next to the builder hook.
   *Tests:* `LogisticsDroneControllerTest` — full fetch-deliver loop, source emptied en route, pickup
   switched off en route, requester full → HANGAR FULL then recovers, blueprint removed en route, STOP with
   cargo returns it to the source (and to the ship if the source is gone or full), recall stows cargo in
   ship, site missing; `DroneTest` / `BuilderDroneControllerTest` still green after the rename.
7. **Save/load.** Proto fields (drone 26–28, factory `buffer_jobs`, `SaveGame` 14), `SaveManager` (via a
   helper), `SaveStructureHelper`, `GameLoader`.
   *Tests:* `SaveManagerRoundTripTest` (logistics drone mid-trip with plan + cargo; buffer; blocked set),
   `SaveManagerCompatibilityTest` (old save: no fields → defaults), `SaveStructureHelperTest`.
8. **Fleet UI.** `FleetCommand.haulers/hasHaulers`, `FleetButton` (SET_TARGET availability,
   `Select.HAULERS`), `FleetChoices.addFactories`, `FleetRoster` (status, dropoff, cargo columns),
   `DroneCard` (state/cargo lines).
   *Tests:* `FleetChoicesTest`, `FleetButtonTest`, `FleetRosterTest`, `DroneCardTest`, `FleetLayoutTest`
   (buttons still fit).
9. **Factory + storage windows.** `FactoryOverlay` supply strip and buffer control, `FactoryUiController`
   for `[-]`/`[+]`; storage window ALLOW LOGISTICS PICKUP toggle.
   *Tests:* `FactoryOverlayTest` (fetching / no source / no drone rows), `FactoryUiControllerTest`
   (buffer clamps 1–10), `StorageWindowTest` (toggle on/off for station and structure).

New classes: `FactoryDemand`, `SupplySite`, `SupplySites`, `SupplyRequest`, `LogisticsBoard`,
`LogisticsDroneController`, `LogisticsRules`, `CargoLimits` (+ possibly `SaveDroneHelper`).
Changed: `DroneType`, `ItemConfigLoader`, `ItemCatalog`, `items.yaml`, `DroneMeshFactory`, `HudOverlay`,
`FactoryController`, `FactoryGraph`, `Drone`, `DroneController`, `BuilderDroneController` (rename only),
`GameState`, `save_game.proto`, `SaveManager`, `SaveStructureHelper`, `GameLoader`, `FleetCommand`,
`FleetButton`, `FleetChoices`, `FleetRoster`, `DroneCard`, `FactoryOverlay`, `FactoryUiController`,
`StorageWindow` and the code that draws/clicks it.

---

## 7. Decisions (answered 2026-12-02)

1. **Buffer size** — configurable: `logistics.bufferJobs` default in `items.yaml`, per-factory override in
   the factory window.
2. **Capacity** — by mass and volume (`cargoMassKg`, `cargoVolumeM3`).
3. **Model** — new bulky hauler mesh.
4. **Reservations** — per-storage ALLOW LOGISTICS PICKUP flag, on by default.
5. **STOP with cargo** — return it to the source it came from (ship cargo if that's gone or full).
6. **Builders** — may strip storages bare; no change.
7. **Off-screen** — pause for now; revisit with the background system simulator. *Revisited in game review phase 10: they haul off-screen between the player's own structures.*

Still to settle while implementing (small): the starting hold size (400 kg / 200 m³ placeholder), and
whether ALLOW LOGISTICS PICKUP should default to off for anything (current plan: on everywhere).
