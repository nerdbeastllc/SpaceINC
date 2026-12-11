package spaceinc.save;

import spaceinc.combat.Wreck;
import spaceinc.combat.allies.DroneOrder;
import spaceinc.combat.allies.EscortHire;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.Outposts;
import spaceinc.combat.threat.DistressCall;
import spaceinc.combat.threat.PendingRaid;
import spaceinc.combat.threat.ThreatDirector;
import spaceinc.combat.threat.TributeDemand;
import spaceinc.company.Campaigns;
import spaceinc.wells.GlassField;
import spaceinc.wells.Wells;
import spaceinc.company.Company;
import spaceinc.company.ContractTerms;
import spaceinc.config.CompanyRules;
import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.config.HostileRules;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.OffscreenRound;
import spaceinc.game.GameState;
import spaceinc.items.MineralRegistry;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.ship.PlayerWreck;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.FactoryNode;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefineryGraph;
import spaceinc.structures.RefineryNodeKind;
import spaceinc.story.Induction;
import spaceinc.story.Story;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.Settlement;
import spaceinc.structures.Settlements;
import spaceinc.structures.StructureType;
import spaceinc.config.SettlementRules;
import spaceinc.testsupport.TestGames;

import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/**
 * A game with something in every part that is saved, none of it left at its default.
 */
public final class PersistenceSavedGame {
    static final String SYSTEM = "CENTAURI";

    private PersistenceSavedGame() {}

    public static GameState create() {
        GameState s = TestGames.sol();
        s.starSystem.setOrbitSeconds(4321.5);
        s.jumpToSystem(s.galaxyMap.findById(SYSTEM));
        s.credits = 98765;
        addShip(s);
        addHangar(s);
        addMiner(s);
        addAwayMiner(s);
        addBuilder(s);
        addHauler(s);
        addRefinery(s);
        addFactory(s);
        addStructures(s);
        addCombat(s);
        addStory(s);
        addCompany(s);
        addDiscoveries(s);
        s.marketDemand.sell("STATION_A", "ORE_HEMATITE", 40);
        s.marketDemand.sell("STATION_B", "EL_FE", 25);
        return s;
    }

    /**
     * A pool already said, LEDGER's greeting in the comms log, the induction over with its reserve
     * used, combat training part-way through, and the Sol fabrication yard found.
     */
    private static void addStory(GameState s) {
        s.story.comms.restore(java.util.Set.of("FIRST_CONTACT"));
        StoryEvents.begin(s, StoryEvent.NEW_GAME);
        s.story.comms.update(1.0, 12.5);
        Story.Saved now = s.story.saved();
        java.util.Map<String, Induction.Saved> tours = java.util.Map.of(
            "induction", new Induction.Saved(Induction.Status.HOMEWORK, 38, true),
            "combat_training", new Induction.Saved(Induction.Status.RUNNING, 1, false));
        s.story.restore(new Story.Saved(now.log(), now.said(), now.standing(), now.met(),
            new Story.Places(now.visited(), java.util.Set.of("SOL_FACTORY")), tours));
        // The Directive is chosen (see addDiscoveries), so the missions before the choice are done, as a load
        // would settle them; THE SONG waits on its offer timer.
        spaceinc.story.Mission.Saved done = new spaceinc.story.Mission.Saved(spaceinc.story.Mission.Status.DONE, 0, 0, -1.0);
        spaceinc.story.Mission.Saved waiting = new spaceinc.story.Mission.Saved(spaceinc.story.Mission.Status.NONE, 0, 0, -1.0, 1500.0);
        s.story.missions.restore(new spaceinc.story.Missions.Saved(
            java.util.Map.of("THE_CHARTER", done, "SITE_PREPARATION", done, "THE_HEARING", done, "THE_CODES", done,
                "CASE_FOR_THE_DARK", done, "CASE_FOR_THE_CHOIR", done, "LOT_7", done, "THE_SONG", waiting),
            java.util.Map.of("CLAIMS.rights", "HOLDOUTS")));
    }

    /** A concern at the top rank (the Directive is chosen) with its own name and colours, holding a bounty part-way done. */
    private static void addCompany(GameState s) {
        ContractTerms bounty = new ContractTerms(41, "fed_bounty_small", "FEDERATION", CompanyRules.Type.BOUNTY,
            CompanyRules.Size.SMALL, "SCAVENGERS", 4, "SOL_MARKET", "SOL", 14_000, 3.0, 40.0, "Pests.");
        s.company.restore(new Company.Saved(6, "ACME HAULAGE", 5, true, 12, 57,
            List.of(Company.contract(bounty, 6000.0, 2, true))));
        s.company.campaigns.restore(new Campaigns.Saved("LANTERN", 3, 2, "WAR", List.of("RIGEL_LINE"),
            List.of("LANTERN", "RIGEL_LINE"), 4100.0));
    }

    /** Vega's post salvaged and half stripped, its entry read, a chain paid with a blueprint still owed, two bodies surveyed. */
    private static void addDiscoveries(GameState s) {
        Map<String, Site.Saved> sites = Map.of("vega_listening_post", new Site.Saved(Site.State.SALVAGED, 700));
        Archive.Saved archive = new Archive.Saved(List.of("severance_listening_post", "gate_first"),
            List.of("gate_century"), List.of("BP_RAILGUN_MK2"));
        s.discoveries.restore(s, new Discoveries.Saved(sites, archive, true, List.of("SOL/MARS", "VEGA/VEGA II")));
        s.discoveries.arrive(s);
    }

    private static void addShip(GameState s) {
        s.ship.position.set(12.5f, -3.25f, 80.75f);
        s.ship.yaw = 0.625f;
        s.ship.tanks.setLevel(ShipTanks.Tank.OXYGEN, 0.25);
        s.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 0.5);
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, 0.75);
        for (ModSlotType type : ModSlotType.values()) {
            s.ship.fitting.fit(type, 1, modFor(type));
        }
        s.ship.syncFittingStats();
        s.ship.hitpoints.restore(40.0, 125.0);
        s.playClock.restore(4321.5);
        s.ship.inventory.items.clear();
        s.ship.inventory.items.add(stack("EL_O", 17, 2, 1));
        s.ship.inventory.items.add(stack("ORE_HEMATITE", 4, 5, 3));
        s.ship.inventory.items.add(stack("DRONE_MINING", 1, 0, 0));
    }

    private static void addCombat(GameState s) {
        s.combat.wrecks.leave(new Wreck.Site("SOL", new Vector3f(12f, 1.5f, -30f), "DRONE HULK"), 17, 4321.5);
        HostileRules rules = HostileRules.get();
        Hostile h = s.combat.hostiles.spawn(rules.hull("RAIDER"), rules.profile(1), Hostile.Mode.SIGHTING,
            new Vector3f(30f, 2f, -14f));
        h.hitpoints.restore(20.0, 75.0);
        h.age = 12.5;
        h.provokedBefore = true;
        h.loot.put(MineralRegistry.requireOre("HEMATITE"), 3);
        h.goods.take("PSTRUCT_2", "SUB_COMPUTER_CORE", 2);
        h.faction = HostileRules.get().faction("VOID");
        h.squad = 2;
        h.launched = true;
        h.home = new Vector3f(-20f, 1f, 40f);
        ThreatDirector threat = s.combat.threat;
        threat.firstContactDone = true;
        threat.nextSightingAt = 2500.0;
        threat.nextEncounterAt = 5000.0;
        threat.graceUntil.put("SOL", 4800.0);
        threat.pending.put("VEGA", new PendingRaid(42.5, 63.0, 1.25));
        threat.visits.restore(java.util.Map.of("VEGA", 3000.0));
        s.combat.heat.add("SOL", 27.5);
        s.combat.patrol.contractUntil.put("SOL", 9000.0);
        s.combat.allies.escorts.restore(new EscortHire.Saved("ORBIS", 7200.0, 1));
        threat.pending.put("SIRIUS", new PendingRaid(12.0, 80.0, 2.5, "SYNDICATE"));
        threat.demands.put("VEGA", new TributeDemand("SYNDICATE", 1500, 33.5));
        threat.tributeUntil.put(ThreatDirector.tributeKey("CENTAURI", "SYNDICATE"), 6600.0);
        threat.distress = new DistressCall("RIGEL", "SYNDICATE", 95.0, 121.5);
        threat.nextDistressAt = 9100.0;
        threat.escapes = 2.5;
        s.combat.heat.restoreQuiet(Map.of("EPSILON", 12000.0));
        s.combat.outposts.restore(Map.of("RIGEL", new Outposts.Saved(150.0, 2400.0, true)), Map.of("EPSILON", 15000.0));
        s.combat.playerWrecks.add(new PlayerWreck("SOL", new Vector3f(4f, 0f, 9f),
            List.of(stack("ORE_HEMATITE", 6, 1, 1)), 7000.0));
    }

    private static void addHangar(GameState s) {
        ShipInventory hangar = new ShipInventory(500_000.0, 250_000.0, false);
        hangar.items.add(stack("EL_H", 300, 3, 2));
        s.stationHangars.put("STATION_A", hangar);
    }

    private static void addMiner(GameState s) {
        Drone d = new Drone(4, DroneType.find("MINING"), SYSTEM, new Vector3f(1f, 2f, 3f));
        d.yaw = 1.5f;
        d.state = Drone.State.ORBIT_MINING;
        d.targetName = "ROCK 7";
        d.lastTargetPos.set(4f, 5f, 6f);
        d.targetRadius = 2.5f;
        d.depositMode = Drone.DepositMode.STATION;
        d.depositStationId = "STATION_A";
        d.depositStationName = "FIRST STATION";
        d.depositStationPos.set(7f, 8f, 9f);
        d.cargoHold.put(MineralRegistry.requireOre("HEMATITE"), 3);
        d.cargoHold.put(MineralRegistry.requireOre("QUARTZ"), 2);
        d.salvaging = true;
        s.deployedDrones.add(d);
    }

    /** A miner working in Sol while the player is away, part way out to its target. */
    private static void addAwayMiner(GameState s) {
        Drone d = new Drone(6, DroneType.find("MINING"), "SOL", new Vector3f(10f, 0f, 20f));
        d.state = Drone.State.TRANSIT_TO_TARGET;
        d.targetName = "MARS";
        d.targetDeposits = List.of(new MineralRegistry.OreDeposit(MineralRegistry.requireOre("HEMATITE"), 70, 40),
            new MineralRegistry.OreDeposit(MineralRegistry.requireOre("QUARTZ"), 30, 60));
        d.offscreen = new OffscreenRound(120f, 45f);
        s.deployedDrones.add(d);
    }

    private static void addBuilder(GameState s) {
        Drone d = new Drone(9, DroneType.find("BUILDER"), "SOL", new Vector3f(-1f, -2f, -3f));
        d.state = Drone.State.TRANSIT_TO_SUPPLY;
        d.buildStructureId = "PSTRUCT_1";
        d.supplyStationId = "STATION_B";
        d.itemCargo.put("SUB_HULL_PLATE", 5);
        s.deployedDrones.add(d);
        s.nextDroneId = 10;
    }

    private static void addHauler(GameState s) {
        Drone d = new Drone(5, DroneType.find("LOGISTICS"), "SOL", new Vector3f(-4f, 0.5f, 6f));
        d.state = Drone.State.TRANSIT_TO_PICKUP;
        d.targetName = "ORBITAL FACTORY";
        d.logisticsSiteId = "PSTRUCT_2";
        d.pickupSiteId = "STATION_A";
        d.pickupPlan.put("EL_FE", 16);
        d.hitpoints.restore(12.5, 140.0);
        d.order = DroneOrder.DEFEND_MINERS;
        d.itemCargo.put("EL_TI", 3);
        s.deployedDrones.add(d);
        s.logisticsPickupBlocked.add("STATION_B");
    }

    private static void addRefinery(GameState s) {
        RefineryGraph g = RefineryGraph.createDefault();
        g.baseEfficiency = 0.75f;
        g.running = true;
        g.nodes.get(0).filterOre = MineralRegistry.requireOre("QUARTZ");
        g.nodes.get(1).processingOre = MineralRegistry.requireOre("HEMATITE");
        g.nodes.get(1).progress = 0.375f;
        g.addWire(1, 2);
        g.addWire(2, 3);
        g.addNode(RefineryNodeKind.MODIFIER, 360f, 20f).modItemId = "RMOD_YIELD";
        g.addWire(4, 2);
        s.stationRefineries.put("STATION_A", g);
        RefineryGraph stopped = RefineryGraph.createDefault();
        stopped.running = false;
        s.stationRefineries.put("STATION_B", stopped);
    }

    private static void addFactory(GameState s) {
        FactoryGraph g = FactoryGraph.createDefault();
        g.nodes.get(0).filterItemId = "EL_CU";
        FactoryNode assembler = g.nodes.get(2);
        assembler.blueprintId = ItemCatalog.get().blueprints.keySet().iterator().next();
        assembler.progress = 0.5f;
        assembler.activeJob = true;
        g.bufferJobs = 4;
        s.stationFactories.put("STATION_B", g);
        FactoryGraph stopped = FactoryGraph.createDefault();
        stopped.running = false;
        s.stationFactories.put("PSTRUCT_2", stopped);
    }

    private static void addStructures(GameState s) {
        PlayerStructure unfinished = new PlayerStructure("PSTRUCT_1", SYSTEM,
            StructureType.STORAGE_DEPOT, new Vector3f(10f, 0f, 20f));
        unfinished.delivered.put("SUB_HULL_PLATE", 12);
        PlayerStructure finished = new PlayerStructure("PSTRUCT_2", "SOL",
            StructureType.ORBITAL_FACTORY, new Vector3f(-30f, 1f, 40f));
        finished.proto = false;
        finished.inventory.items.add(stack("SUB_COMPUTER_CORE", 6, 1, 4));
        finished.hitpoints.restore(0.0, 5000.0);
        finished.offline = true;
        finished.repairRemaining.put("SUB_HULL_PLATE", 7);
        PlayerStructure battery = new PlayerStructure("PSTRUCT_3", "SOL",
            StructureType.WEAPON_BATTERY, new Vector3f(-40f, 0f, 45f));
        battery.proto = false;
        battery.guns.fit(ModSlotType.WEAPON, 1, ItemCatalog.get().weapons.values().iterator().next().mod());
        PlayerStructure array = new PlayerStructure("PSTRUCT_4", "SOL",
            StructureType.SHIELD_ARRAY, new Vector3f(-50f, 0f, 45f));
        array.proto = false;
        array.hitpoints.restore(1500.0, 250.0);
        PlayerStructure mine = new PlayerStructure("PSTRUCT_5", "SOL",
            StructureType.SURFACE_MINE, new Vector3f(60f, 0f, -45f));
        mine.proto = false;
        mine.body = "MARS";
        mine.bodyAngle = 1.25f;
        mine.yields.put("ORE_HEMATITE", 40);
        mine.yields.put("ORE_WOLFRAMITE", 14);
        mine.produced = 0.5;
        mine.made = 33;
        PlayerStructure gate = new PlayerStructure("PSTRUCT_7", "PROXIMA",
            StructureType.JUMP_GATE, new Vector3f(80f, 0f, 90f));
        gate.gateTo = "ALDEBARAN";
        gate.delivered.put("ORE_WELL_GLASS", 20);
        s.playerStructures.addAll(List.of(unfinished, finished, battery, array, mine, colony(s), gate));
        s.nextStructureId = 8;
        s.wells.restore(new Wells.Saved(List.of("PROXIMA", "RIGEL"), 10,
            java.util.Map.of("RIGEL", new GlassField.Saved(12, 45.5))));
        s.choir.restore(new spaceinc.choir.Choir.Saved(java.util.Map.of("RIGEL", 9000.0), java.util.Map.of("BETELGEUSE", 18000.0), true, 6));
        s.directive.restore(new spaceinc.directive.Directive.Saved("REWRITE", 54000.0,
            java.util.Map.of("ALDEBARAN", 60000.0), new spaceinc.directive.Eldest.Saved(80.0, true, true)));
    }

    /** A colony on Venus, its needs part-way timed, with another landing on its way to Vega. */
    private static PlayerStructure colony(GameState s) {
        PlayerStructure colony = new PlayerStructure("PSTRUCT_6", "SOL",
            StructureType.SETTLEMENT, new Vector3f(-70f, 0f, 30f));
        colony.proto = false;
        colony.body = "VENUS";
        colony.bodyAngle = 2.5f;
        colony.settlement = new Settlement("HOLDFAST", true);
        colony.settlement.restore(SettlementRules.Level.COLONY, 72.5, 1200.0, 5000.0, 3);
        colony.settlement.dueAt.put("SUB_HULL_PLATE", 6000.0);
        colony.settlement.dueAt.put("VOLATILE_ICES", 7000.0);
        colony.settlement.dueAt.put("METALLIC_HYDROGEN", 8000.0);
        s.settlements.restore(List.of(new Settlements.Landing("VEGA", "VEGA II", 0.75f, 4400.0)));
        return colony;
    }

    public static ShipInventory.CargoItem stack(String itemId, int count, int col, int row) {
        return new ShipInventory.CargoItem(ItemCatalog.get().items.get(itemId), count, col, row);
    }

    /** The first modification in config that goes in this kind of slot. */
    static ModSpec modFor(ModSlotType type) {
        return ItemCatalog.get().mods.values().stream()
            .filter(mod -> mod.slotType() == type).findFirst().orElseThrow();
    }
}
