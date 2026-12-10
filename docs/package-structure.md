# Package structure

All game code lives under `spaceinc`. Each class sits in the package for what it mainly deals with. To find a class, pick the package whose rule fits it best; the class lists below are a snapshot to make the rules concrete, as of commit 921cc1d (2026-12-09).

## Conventions

- **Rules records and loaders** for a game data file under `src/main/resources/config/` (`items.yaml`, `story.yaml`, `missions.yaml`, ...) or a block of one (`*Rules`, `*ConfigLoader`) live in `spaceinc.config`, whatever the file or block is about. The *definitions of things* (items, star systems, drone types, the market) live with those things.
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

The running game as a whole: shared state, the frame loop, play time, settings, game mode, loading a game, what is picked.

`DataFolder`, `Difficulty`, `GameLoader`, `GameMode`, `GameState`, `Peril`, `PlayClock`, `PlayerSettings`, `Simulation`, `SystemScale`, `TargetInfo`

### `spaceinc.config`

Reading the game data files in `src/main/resources/config/`: `items.yaml`, `story.yaml`, `missions.yaml`, `campaigns.yaml`, `company.yaml`, `allies.yaml`, `stations.yaml`, `settlements.yaml`, `bodies.yaml`, `deposits.yaml`, `discoveries.yaml`, `archive.yaml`, `choir.yaml`, `wells.yaml`, `directive.yaml`, `tips.yaml` and the tours in `tours/*.yaml`. Holds YamlSection, the item catalogue, every *ConfigLoader and the *Rules record of each file or block. (`star_system.yaml` is read by `world.StarSystemConfig` and `title_screen.yaml` by `render.TitleScene`.)

`AllyConfigLoader`, `AllyRules`, `BodyConfigLoader`, `BodyRules`, `CampaignConfigLoader`, `CampaignRules`, `ChoirConfigLoader`, `ChoirRules`, `CombatConfigLoader`, `CombatRules`, `CommsConfigLoader`, `CommsRules`, `CompanyConfigLoader`, `CompanyRules`, `DefenceConfigLoader`, `DefenceRules`, `DepositConfigLoader`, `DepositRules`, `DirectiveConfigLoader`, `DirectiveRules`, `DiscoveryConfigLoader`, `DiscoveryRules`, `DroneCombatConfigLoader`, `DroneCombatRules`, `EconomyConfigLoader`, `EconomyRules`, `FactionConfigLoader`, `FrontierConfigLoader`, `FrontierRules`, `GateParts`, `HostileConfigLoader`, `HostileRules`, `InductionConfigLoader`, `InductionRules`, `ItemCatalog`, `ItemConfigLoader`, `LogisticsRules`, `MissionConfigLoader`, `MissionRules`, `ReputationConfigLoader`, `ReputationRules`, `SettlementConfigLoader`, `SettlementRules`, `SoundConfigLoader`, `SoundRules`, `StationConfigLoader`, `StationRules`, `StoryCard`, `StoryConfigLoader`, `StoryRules`, `StructureCombatConfigLoader`, `StructureCombatRules`, `SurvivalConfigLoader`, `SurvivalRules`, `ThreatConfigLoader`, `ThreatRules`, `TipConfigLoader`, `TipRules`, `WellConfigLoader`, `WellRules`, `YamlSection`

### `spaceinc.items`

Items, cargo and what they are made of: definitions of mods/blueprints/elements/ores and the inventory that holds them. `MineralRegistry` looks up ores and builds each body's deposits from `config/deposits.yaml`, naming no body itself; `SeededDeposits` draws a body's ores from a pool, and `OrePurity` turns purity into mining speed.

`BlueprintSpec`, `CargoLimits`, `ElementRarity`, `InventorySorter`, `MineralRegistry`, `ModSlotType`, `ModSpec`, `OrePurity`, `RefineryModSpec`, `SeededDeposits`, `ShipInventory`

### `spaceinc.economy`

Credits and trade: the station market, prices, selling and who a station will trade with.

`MarketCatalog`, `MarketDemand`, `MarketSales`, `RefinedValue`, `StationSupplies`, `StationTrade`

### `spaceinc.world`

Space itself: the galaxy, star systems and their bodies, orbits and spacing.

`AsteroidType`, `Bodies`, `BodyClearance`, `GalaxyMap`, `JumpGateStyle`, `KeplerSpacing`, `OrbitClearance`, `StarSystem`, `StarSystemConfig`

### `spaceinc.story`

The story told around play: comms lines and the comms log, faction reputation, story events, story missions, the prologue, LEDGER's tours and tips, and free play.

`Comms`, `CommsLog`, `CommsMessage`, `Foreman`, `FreePlay`, `GoalChecks`, `GoalKind`, `IdleDrones`, `Induction`, `Mission`, `MissionChecks`, `MissionChoices`, `MissionOutcome`, `Missions`, `Prologue`, `Reputation`, `RewriteWatch`, `StandingBand`, `StepStart`, `Story`, `StoryEffects`, `StoryEvent`, `StoryEvents`, `StoryWatch`, `SupplyWatch`, `Tips`, `Tours`, `VoiceOut`

### `spaceinc.company`

The player's company: its name, livery and rank, station contract boards and contracts, and campaigns with their stages.

`CampaignEnd`, `CampaignHold`, `CampaignStages`, `Campaigns`, `Company`, `CompanyRank`, `Contract`, `ContractBoard`, `ContractMaker`, `ContractPlaces`, `ContractStations`, `ContractTerms`, `Contracts`, `StageRun`

### `spaceinc.directive`

FOREMAN's directive and the endgame: the relay, the endings and their epilogue, and what the chosen ending does afterwards (post-game, the eldest, Void works).

`Aftermath`, `Directive`, `Eldest`, `Epilogue`, `PostGame`, `Relay`, `RewriteConditions`, `VoidWorks`

### `spaceinc.discovery`

Exploring: hand-placed sites, survey scans of planets and moons, salvaging sites, and LEDGER's Archive.

`Archive`, `BodySurveys`, `Discoveries`, `Site`, `SiteSalvage`, `Sites`, `SurveyScan`

### `spaceinc.choir`

The Choir, the living creatures of space: drifter herds and leviathans, gentle harvesting and hunting them.

`Choir`, `ChoirCreature`, `ChoirHarvest`, `ChoirHunting`, `Herd`, `Leviathan`

### `spaceinc.wells`

The wells: the wells the company knows, their well-glass fields, the gates the company builds between them, and the wells stirring.

`GlassField`, `PlayerGates`, `Stir`, `WellTargets`, `Wells`

### `spaceinc.ship`

The player's ship outside of fighting: hull, fitting, tanks, flying, travel, survival, repair and being disabled.

`Autopilot`, `DisabledShip`, `JumpController`, `NewcomerFees`, `PlayerWreck`, `PlayerWrecks`, `RepairKits`, `Ship`, `ShipFitting`, `ShipTanks`, `StationRepair`, `StationRest`, `SurvivalController`, `TowCall`, `TowDestination`, `WarpDrive`

### `spaceinc.drones`

The player's drones and their work: the drone, its type, deployment and orders, boosts from mods, mining, building, repairing and salvage, jumping and warping with the ship, and work carried on in systems the player is not in (`Offscreen*`).

`BuilderDroneController`, `DeployOrders`, `Drone`, `DroneBoosts`, `DroneController`, `DroneJump`, `DroneType`, `DroneWarp`, `FleetCommand`, `OffscreenArrival`, `OffscreenBuilding`, `OffscreenDrones`, `OffscreenMining`, `OffscreenRepairs`, `OffscreenRound`, `OffscreenWork`, `RepairDroneController`, `SalvageOrder`

### `spaceinc.drones.logistics`

Logistics drones keeping factories supplied.

`LogisticsBoard`, `LogisticsDroneController`, `OffscreenHauling`, `SiteDemand`, `SupplyRequest`, `SupplySite`, `SupplySites`

### `spaceinc.structures`

Player-built structures and the station automation graphs they run (factories, refineries), surface outposts, and settlements and their people.

`FactoryController`, `FactoryDemand`, `FactoryGraph`, `FactoryNode`, `FactoryNodeKind`, `Goods`, `Outposts`, `PlayerStructure`, `RefineryController`, `RefineryGraph`, `RefineryLimit`, `RefineryModSlot`, `RefineryNode`, `RefineryNodeKind`, `RefinerySite`, `Settlement`, `SettlementActions`, `SettlementLife`, `SettlementSites`, `Settlements`, `StructureType`

### `spaceinc.combat`

The fight as a whole: the combat world and frame, what can be targeted and damaged, wrecks and the training hulk.

`AttackAlert`, `CombatController`, `CombatTarget`, `CombatWorld`, `Hitpoints`, `Mover`, `TrainingHulk`, `Wreck`, `WreckField`

### `spaceinc.combat.weapons`

Guns and what they fire: mounts, specs, damage, locking, missiles, point defence, ammunition.

`DamageModel`, `DamageType`, `Gunnery`, `Magazine`, `PointDefence`, `Projectile`, `ProjectileField`, `ShipWeapons`, `TargetLock`, `WeaponMount`, `WeaponSpec`

### `spaceinc.combat.hostiles`

Hostile ships and bases: how they warp in, fly, think, shoot, steal and drop loot, and what they hunt (Prey).

`AllyPrey`, `DronePrey`, `Hostile`, `HostileBrain`, `HostileFleet`, `HostileGuns`, `HostileInbound`, `HostileLoot`, `HostileSpawner`, `HostileSquads`, `HostileSteering`, `HostileTactics`, `HostileTrail`, `KillDrops`, `Outpost`, `OutpostGuns`, `Outposts`, `Prey`, `ShipPrey`, `StolenGoods`, `StructurePrey`, `Tackle`

### `spaceinc.combat.threat`

When and how hard hostiles come: system heat and budgets (both hidden from the player), raids, distress calls, frontier events, tribute, and the system alert the HUD shows instead (CALM / HOSTILE ACTIVITY LIKELY / SYSTEM UNDER ATTACK).

`DistressCall`, `DistressCalls`, `EncounterBudget`, `FrontierEvents`, `HeatWarning`, `NetWorth`, `PaperFight`, `PendingRaid`, `SystemAlert`, `SystemHeat`, `SystemVisits`, `ThreatDirector`, `ThreatEvent`, `ThreatEvents`, `TributeDemand`

### `spaceinc.combat.allies`

The player's side other than the ship: combat drones, drones taking damage or fleeing, and allied ships (Federation patrols, hired escorts, Holdout militia, convoys, a campaign's wing, Void allies).

`AlliedFlight`, `AlliedGunnery`, `AlliedShip`, `Allies`, `CampaignWing`, `ColonyConvoys`, `CombatDroneController`, `CombatDroneGuns`, `CombatDroneTargets`, `Convoy`, `Convoys`, `DroneDamage`, `DroneEvasion`, `DroneOrder`, `EscortHire`, `FederationPatrol`, `HoldoutMilitia`, `VoidAllies`

### `spaceinc.combat.defence`

The player's structures under attack: damage, shield arrays and batteries, repairs.

`StructureDamage`, `StructureDefense`, `StructureRepairs`

### `spaceinc.render`

Drawing the 3D scene with OpenGL: meshes, shaders, cameras, render targets, bloom and scene renderers (including the Choir, the relay, sites and wells).

`AsteroidField`, `BloomRenderer`, `CameraFocus`, `ChoirScene`, `CombatScene`, `DroneMeshFactory`, `GatePreviewRenderer`, `HostileMeshFactory`, `IsometricCamera`, `JumpGateRenderer`, `Mesh`, `RayPick`, `RelayScene`, `RenderTarget`, `SceneRenderer`, `Shader`, `SiteScene`, `TitleScene`, `Viewpoint`, `WellScene`

### `spaceinc.render.fx`

Particle and glow effects: the effect batch, combat effects and mining beams/particles.

`CombatFx`, `CombatFxPainter`, `FxBatch`, `FxPainter`, `MiningBeam`, `MiningEffects`, `MiningEmitter`, `MiningFxPainter`, `MiningFxRenderer`, `MiningParticle`, `MiningSpray`

### `spaceinc.audio`

Sound, music and spoken comms line playback.

`CombatSounds`, `MusicPlayer`, `SoundBank`, `SoundCue`, `SoundMixer`, `Soundtrack`, `TrackShuffle`, `VoicePlayer`

### `spaceinc.save`

Saved games: the protobuf save manager, per-feature save helpers (`*Saves`), autosaves and rescaling old saves.

`AllySaves`, `Autosave`, `AutosaveFiles`, `CampaignSaves`, `ChoirSaves`, `CompanySaves`, `DirectiveSaves`, `DiscoverySaves`, `HostileSaves`, `MissionSaves`, `OffscreenSaves`, `SaveManager`, `SaveStructureHelper`, `SavedScale`, `SettlementSaves`, `StorySaves`, `WellSaves`, `WreckSaves`

### `spaceinc.ui`

Top-level input and window handling: the main UI controller, keys and clicks routed to subsystems, window placement.

`BuildOverlay`, `BuildUiController`, `CombatKeys`, `CombatPicking`, `EscapeKey`, `GalaxyMapController`, `GameWindowMemory`, `GameWindowPlacement`, `UiController`, `UiWindow`, `WindowLayouts`, `WindowRect`

### `spaceinc.ui.hud`

The in-flight HUD: gauges, banners, map marks, info panel and its cards/buttons, survival warnings.

`AllyCard`, `AttackAlertBanner`, `BatteryPanel`, `CampaignMark`, `ChoirCard`, `CombatTargetPanel`, `DirectiveMarks`, `DroneCard`, `EldestCard`, `HudOverlay`, `HullGauges`, `InfoPanelButtons`, `ItemInfoCard`, `MaterialsPanel`, `RelayCard`, `SalvageAllButton`, `SettlementCard`, `SettlementMark`, `StructureCard`, `SupplyButtons`, `SurvivalLayout`, `SurvivalOverlay`, `SurvivalUiController`, `TankGauges`, `ThreatBanner`, `ThreatLine`, `ThreatTierLabel`, `TowButton`, `WellMarks`

### `spaceinc.ui.menu`

Full-screen menus: title, game mode, pause, save/load/settings, controls, system scale, license screen.

`ControlsMenu`, `LegalController`, `LegalDocuments`, `LegalLayout`, `LegalOverlay`, `LegalState`, `LoadMenu`, `MenuButton`, `MenuScreens`, `ModeMenu`, `PauseMenu`, `SaveList`, `SaveMenu`, `SaveMenuOverlay`, `ScaleConfirm`, `SettingsMenu`, `SystemScaleMenu`, `TitleMenu`, `TitleOverlay`

### `spaceinc.ui.inventory`

Cargo, hangar, fitting and market windows.

`FittingOverlay`, `FittingUiController`, `InventorySortButton`, `InventoryUiController`, `LogisticsPickupButton`, `MarketDelivery`, `MarketSellOverlay`, `MarketTerminal`, `SellRows`, `StorageWindow`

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

### `spaceinc.ui.story`

Story windows and cards: comms cards and the comms log, the objective and mission panels, factions, the directive window, and the prologue and ending cards.

`CommsCard`, `CommsLogWindow`, `DirectivePanel`, `DirectiveWindow`, `EndingCard`, `FactionsWindow`, `MissionPanel`, `ObjectivePanel`, `PrologueCard`, `SpeakerStyle`, `StoryCardPage`, `StoryKeys`, `StoryPanel`, `StoryWindowState`, `TextWrap`

### `spaceinc.ui.company`

Company windows and panels: the contracts window and its campaign section, the company card, hires, the gate window and rank banners.

`CampaignSection`, `CompanyCard`, `ContractPanel`, `ContractsButton`, `ContractsWindow`, `EscortHireRow`, `GateWindow`, `Page`, `PatrolHire`, `RankBanner`, `RankText`

### `spaceinc.ui.discovery`

Discovery windows and cards: the Archive window, site and body cards, and the scan bar.

`ArchiveWindow`, `BodyCard`, `ScanBar`, `SiteCard`
