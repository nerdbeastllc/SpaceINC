# Package structure

All game code lives under `spaceinc`. Each class sits in the package for what it mainly deals with. To find a class, pick the package whose rule fits it best; the class lists below are a snapshot to make the rules concrete.

## Conventions

- **Rules records and loaders** for a block of `configitems.yaml` (`*Rules`, `*ConfigLoader`) live in `spaceinc.config`, whatever the block is about. The *definitions of things* (items, star systems, drone types, the market) live with those things.
- **Domain vs. UI**: a class that changes game state lives in its domain package. A class that draws or handles clicks for a window or panel lives under `spaceinc.ui`, even when it is specific to one domain (e.g. the refinery editor is in `ui.automation`, the refinery graph in `structures`).
- **Rendering** that draws 3D things in the world (meshes, scene passes, effects) lives in `spaceinc.render`, not in the domain package of what it draws.
- **Visibility**: members stay package-private unless another package uses them. Moving a class to a new package may mean widening some of its members.
- **Tests** mirror the main layout: `XTest` sits in X's package. Test helpers used across many packages (`TestGames`, `TestSandbox`, `TestUi`, `Graphics`, the `Screen*` helpers, `PersistenceFiles`, `PersistenceIsolatedClasses`, `AutomationKit`, `World*Support`) are in the test-only package `spaceinc.testsupport`. Helpers for one area sit with that area (e.g. `EconomyYaml` in `config`, `CombatDummy` in `combat.weapons`, `PersistenceSavedGame` in `save`).
- Generated protobuf classes are in `spaceinc.proto` (from `src/main/proto/save_game.proto`). The entry point is `spaceinc.Main`.

## Packages

### `spaceinc`

Entry point only.

`Main`

### `spaceinc.game`

The running game as a whole: shared state, the frame loop, play time, settings, loading a game, what is picked.

`DataFolder`, `Difficulty`, `GameLoader`, `GameState`, `Peril`, `PlayClock`, `PlayerSettings`, `Simulation`, `SystemScale`, `TargetInfo`

### `spaceinc.config`

Reading configitems.yaml: YamlSection, the item catalogue, every *ConfigLoader and the *Rules record of each block.

`CombatConfigLoader`, `CombatRules`, `DefenceConfigLoader`, `DefenceRules`, `DroneCombatConfigLoader`, `DroneCombatRules`, `EconomyConfigLoader`, `EconomyRules`, `FactionConfigLoader`, `FrontierConfigLoader`, `FrontierRules`, `HostileConfigLoader`, `HostileRules`, `ItemCatalog`, `ItemConfigLoader`, `LogisticsRules`, `SoundConfigLoader`, `SoundRules`, `StructureCombatConfigLoader`, `StructureCombatRules`, `SurvivalConfigLoader`, `SurvivalRules`, `ThreatConfigLoader`, `ThreatRules`, `YamlSection`

### `spaceinc.items`

Items, cargo and what they are made of: definitions of mods/blueprints/elements/ores and the inventory that holds them.

`BlueprintSpec`, `CargoLimits`, `ElementRarity`, `InventorySorter`, `MineralRegistry`, `ModSlotType`, `ModSpec`, `RefineryModSpec`, `ShipInventory`

### `spaceinc.economy`

Credits and trade: the station market, prices and selling.

`MarketCatalog`, `MarketDemand`, `MarketSales`

### `spaceinc.world`

Space itself: the galaxy, star systems and their bodies, orbits and spacing.

`AsteroidType`, `BodyClearance`, `GalaxyMap`, `JumpGateStyle`, `KeplerSpacing`, `OrbitClearance`, `StarSystem`, `StarSystemConfig`

### `spaceinc.ship`

The player's ship outside of fighting: hull, fitting, tanks, flying, travel, survival, repair and being disabled.

`Autopilot`, `DisabledShip`, `JumpController`, `PlayerWreck`, `PlayerWrecks`, `RepairKits`, `Ship`, `ShipFitting`, `ShipTanks`, `StationRepair`, `SurvivalController`, `WarpDrive`

### `spaceinc.drones`

The player's drones and their work: the drone, its type, deployment and orders, mining and building.

`BuilderDroneController`, `Drone`, `DroneController`, `DroneType`, `FleetCommand`

### `spaceinc.drones.logistics`

Logistics drones keeping factories supplied.

`LogisticsBoard`, `LogisticsDroneController`, `SupplyRequest`, `SupplySite`, `SupplySites`

### `spaceinc.structures`

Player-built structures and the station automation graphs they run (factories, refineries).

`FactoryController`, `FactoryDemand`, `FactoryGraph`, `FactoryNode`, `FactoryNodeKind`, `PlayerStructure`, `RefineryController`, `RefineryGraph`, `RefineryModSlot`, `RefineryNode`, `RefineryNodeKind`, `StructureType`

### `spaceinc.combat`

The fight as a whole: the combat world and frame, what can be targeted and damaged, wrecks and the training hulk.

`AttackAlert`, `CombatController`, `CombatTarget`, `CombatWorld`, `Hitpoints`, `Mover`, `TrainingHulk`, `Wreck`, `WreckField`

### `spaceinc.combat.weapons`

Guns and what they fire: mounts, specs, damage, locking, missiles, point defence, ammunition.

`DamageModel`, `DamageType`, `Gunnery`, `Magazine`, `PointDefence`, `Projectile`, `ProjectileField`, `ShipWeapons`, `TargetLock`, `WeaponMount`, `WeaponSpec`

### `spaceinc.combat.hostiles`

Hostile ships and bases: how they fly, think, shoot, steal and drop loot, and what they hunt (Prey).

`DronePrey`, `Hostile`, `HostileBrain`, `HostileFleet`, `HostileGuns`, `HostileLoot`, `HostileSpawner`, `HostileSquads`, `HostileSteering`, `HostileTactics`, `KillDrops`, `Outpost`, `OutpostGuns`, `Outposts`, `Prey`, `ShipPrey`, `StolenGoods`, `StructurePrey`, `Tackle`

### `spaceinc.combat.threat`

When and how hard hostiles come: heat, budgets, raids, distress calls, frontier events, tribute.

`DistressCall`, `DistressCalls`, `EncounterBudget`, `FrontierEvents`, `NetWorth`, `PaperFight`, `PendingRaid`, `SystemHeat`, `ThreatDirector`, `ThreatEvent`, `ThreatEvents`, `TributeDemand`

### `spaceinc.combat.allies`

The player's side other than the ship: combat drones, drones taking damage or fleeing, Federation patrols.

`AlliedGunnery`, `CombatDroneController`, `CombatDroneGuns`, `CombatDroneTargets`, `DroneDamage`, `DroneEvasion`, `DroneOrder`, `FederationPatrol`, `PatrolShip`

### `spaceinc.combat.defence`

The player's structures under attack: damage, shield arrays and batteries, repairs.

`StructureDamage`, `StructureDefense`, `StructureRepairs`

### `spaceinc.render`

Drawing the 3D scene with OpenGL: meshes, shaders, cameras, render targets, bloom and scene renderers.

`AsteroidField`, `BloomRenderer`, `CameraFocus`, `CombatScene`, `DroneMeshFactory`, `GatePreviewRenderer`, `HostileMeshFactory`, `IsometricCamera`, `JumpGateRenderer`, `Mesh`, `RayPick`, `RenderTarget`, `SceneRenderer`, `Shader`, `TitleScene`, `Viewpoint`

### `spaceinc.render.fx`

Particle and glow effects: the effect batch, combat effects and mining beams/particles.

`CombatFx`, `CombatFxPainter`, `FxBatch`, `FxPainter`, `MiningBeam`, `MiningEffects`, `MiningEmitter`, `MiningFxPainter`, `MiningFxRenderer`, `MiningParticle`, `MiningSpray`

### `spaceinc.audio`

Sound and music playback.

`CombatSounds`, `MusicPlayer`, `SoundBank`, `SoundCue`, `SoundMixer`, `Soundtrack`

### `spaceinc.save`

Saved games: the protobuf save manager, per-system save helpers, autosaves and rescaling old saves.

`Autosave`, `AutosaveFiles`, `HostileSaves`, `SaveManager`, `SaveStructureHelper`, `SavedScale`, `WreckSaves`

### `spaceinc.ui`

Top-level input and window handling: the main UI controller, keys and clicks routed to subsystems, window placement.

`BuildOverlay`, `BuildUiController`, `CombatKeys`, `CombatPicking`, `GalaxyMapController`, `GameWindowMemory`, `GameWindowPlacement`, `UiController`, `UiWindow`, `WindowLayouts`, `WindowRect`

### `spaceinc.ui.hud`

The in-flight HUD: gauges, banners, info panel and its cards/buttons, survival warnings.

`AttackAlertBanner`, `BatteryPanel`, `CombatTargetPanel`, `DroneCard`, `HudOverlay`, `HullGauges`, `InfoPanelButtons`, `ItemInfoCard`, `MaterialsPanel`, `PatrolContractButton`, `StructureCard`, `SurvivalLayout`, `SurvivalOverlay`, `SurvivalUiController`, `TankGauges`, `ThreatBanner`, `ThreatLine`, `ThreatTierLabel`

### `spaceinc.ui.menu`

Full-screen menus: title, pause, save/load/settings, system scale, license screen.

`LegalController`, `LegalDocuments`, `LegalLayout`, `LegalOverlay`, `LegalState`, `LoadMenu`, `MenuButton`, `MenuScreens`, `PauseMenu`, `SaveList`, `SaveMenu`, `SaveMenuOverlay`, `ScaleConfirm`, `SettingsMenu`, `SystemScaleMenu`, `TitleMenu`, `TitleOverlay`

### `spaceinc.ui.inventory`

Cargo, hangar, fitting and market windows.

`FittingOverlay`, `FittingUiController`, `InventorySortButton`, `InventoryUiController`, `LogisticsPickupButton`, `MarketSellOverlay`, `StorageWindow`

### `spaceinc.ui.fleet`

The fleet command window.

`FleetButton`, `FleetChoices`, `FleetController`, `FleetLayout`, `FleetOverlay`, `FleetRoster`, `FleetState`

### `spaceinc.ui.objectlist`

The object list panel.

`ObjectListController`, `ObjectListLayout`, `ObjectListOverlay`, `ObjectListState`, `ObjectListTab`

### `spaceinc.ui.console`

The developer console for play testing: the ~ key opens it, and `cheatMode` turns on cheats such as `grantCredits`, `grantItem` and `startTour`. Cheats are not saved.

`ConsoleCommands`, `ConsoleOverlay`, `DevConsole`

### `spaceinc.ui.automation`

The factory and refinery node-and-wire editor windows.

`FactoryOverlay`, `FactorySupplyPanel`, `FactoryUiController`, `RefineryLayout`, `RefineryOverlay`, `RefineryScroll`, `RefineryUiController`, `RefineryView`
