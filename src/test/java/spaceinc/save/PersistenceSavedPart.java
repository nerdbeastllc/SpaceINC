package spaceinc.save;

import spaceinc.combat.Wreck;
import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.threat.DistressCall;
import spaceinc.drones.Drone;
import spaceinc.economy.MarketDemand;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.FactoryGraph;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.RefineryGraph;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Each part of a game that is saved, written out as plain values so that two games can
 * be compared field by field.
 */
public enum PersistenceSavedPart {
    PLACE(s -> List.of(s.currentSystemId, s.starSystem.systemName, s.starSystem.orbitSeconds())),
    MONEY(s -> s.credits),
    SHIP(s -> List.of(vector(s.ship.position), s.ship.yaw)),
    DAMAGE(s -> List.of(s.ship.hitpoints.shieldDamage(), s.ship.hitpoints.hullDamage())),
    PLAY_TIME(s -> s.playClock.seconds()),
    HOSTILES(s -> List.of(s.combat.hostiles.nextId(),
        s.combat.hostiles.all().stream().map(PersistenceSavedPart::hostile).toList())),
    THREAT(s -> List.of(s.combat.threat.firstContactDone, s.combat.threat.nextSightingAt,
        s.combat.threat.nextEncounterAt, new TreeMap<>(s.combat.threat.graceUntil), pendingRaids(s),
        new TreeMap<>(s.combat.heat.all()), new TreeMap<>(s.combat.patrol.contractUntil))),
    FRONTIER(s -> List.of(new TreeMap<>(s.combat.threat.tributeUntil), demands(s),
        new TreeMap<>(s.combat.heat.quietUntil()), new TreeMap<>(s.combat.outposts.standingToSave()),
        new TreeMap<>(s.combat.outposts.rebuildAt()))),
    ESCORTS(s -> List.of(s.combat.allies.escorts.saved())),
    DEFENCE(s -> List.of(s.combat.threat.nextDistressAt, s.combat.threat.escapes, distress(s.combat.threat.distress))),
    PLAYER_WRECKS(s -> s.combat.playerWrecks.all().stream()
        .map(w -> List.of(w.systemId, vector(w.position), items(w.cargo), w.expiresAt)).toList()),
    WRECKS(s -> List.of(s.combat.wrecks.nextId(), s.combat.wrecks.all().stream().map(PersistenceSavedPart::wreck).toList())),
    TANKS(s -> Arrays.stream(ShipTanks.Tank.values()).map(s.ship.tanks::level).toList()),
    CARGO(s -> items(s.ship.inventory)),
    FITTING(PersistenceSavedPart::fitting),
    HANGARS(s -> sorted(s.stationHangars, PersistenceSavedPart::items)),
    DRONES(s -> s.deployedDrones.stream().map(PersistenceSavedPart::drone).toList()),
    REFINERIES(s -> sorted(s.stationRefineries, PersistenceSavedPart::refinery)),
    FACTORIES(s -> sorted(s.stationFactories, PersistenceSavedPart::factory)),
    STRUCTURES(s -> s.playerStructures.stream().map(PersistenceSavedPart::structure).toList()),
    MARKET(s -> s.marketDemand.snapshot().stream()
        .sorted(Comparator.comparing(MarketDemand.Glut::stationId)).toList()),
    NEXT_IDS(s -> List.of(s.nextDroneId, s.nextStructureId)),
    LOGISTICS_PICKUP_BLOCKED(s -> new java.util.TreeSet<>(s.logisticsPickupBlocked)),
    COMPANY(s -> List.of(s.company.rank(), s.company.name(), s.company.livery(), s.company.contracts.completed(),
        s.company.contracts.held().stream().map(c -> List.of(c.terms, c.progress(), c.deadline(), c.warned())).toList(),
        s.company.campaigns.saved())),
    LANDINGS(s -> List.copyOf(s.settlements.landings())),
    WELLS(s -> s.wells.saved()),
    DISCOVERIES(s -> List.of(new TreeMap<>(s.discoveries.saved().sites()), s.discoveries.saved().archive()));

    private final Function<GameState, Object> values;

    PersistenceSavedPart(Function<GameState, Object> values) {
        this.values = values;
    }

    public Object of(GameState s) {
        return values.apply(s);
    }

    private static List<Float> vector(Vector3f v) {
        return List.of(v.x, v.y, v.z);
    }

    private static <T> Map<String, Object> sorted(Map<String, T> byId, Function<T, Object> describe) {
        Map<String, Object> result = new TreeMap<>();
        byId.forEach((id, value) -> result.put(id, describe.apply(value)));
        return result;
    }

    static List<Object> items(ShipInventory inventory) {
        return items(inventory.items);
    }

    static List<Object> items(List<ShipInventory.CargoItem> cargo) {
        return cargo.stream().<Object>map(i -> List.of(i.id, i.name, i.shortCode, i.kind, i.count,
            i.stackable, i.unitMassKg, i.unitVolumeM3, i.gridCol, i.gridRow)).toList();
    }

    private static Object fitting(GameState s) {
        List<String> fitted = new ArrayList<>();
        for (ModSlotType type : ModSlotType.values()) {
            for (int i = 0; i < s.ship.fitting.slotCount(type); i++) {
                ModSpec mod = s.ship.fitting.get(type, i);
                fitted.add(type + " " + i + " " + (mod == null ? "-" : mod.item().id));
            }
        }
        return List.of(fitted, s.ship.inventory.maxMassKg, s.ship.inventory.maxVolumeM3);
    }

    private static Object hostile(Hostile h) {
        Map<String, Integer> loot = new TreeMap<>();
        h.loot.forEach((ore, n) -> loot.put(ore.key, n));
        return List.of(h.id, h.hull.key(), h.mode, vector(h.position), h.hitpoints.shieldDamage(),
            h.hitpoints.hullDamage(), loot, h.age, h.isProvoked(), h.goods.toSave(), h.faction.key(), h.squad,
            h.launched, h.home == null ? List.of() : vector(h.home));
    }

    private static Object wreck(Wreck w) {
        return List.of(w.id, w.systemId, w.name, vector(w.position), w.salvage(), w.expiresAt);
    }

    private static Object pendingRaids(GameState s) {
        Map<String, Object> raids = new TreeMap<>();
        s.combat.threat.pending.forEach((id, raid) -> raids.put(id, List.of(raid.secondsLeft, raid.budget, raid.angle, raid.faction)));
        return raids;
    }

    private static Object distress(DistressCall call) {
        return call == null ? List.of() : List.of(call.systemId, call.faction, call.budget, call.secondsLeft);
    }

    private static Object demands(GameState s) {
        Map<String, Object> demands = new TreeMap<>();
        s.combat.threat.demands.forEach((id, d) -> demands.put(id, List.of(d.faction, d.amount, d.secondsLeft)));
        return demands;
    }

    private static Object drone(Drone d) {
        return Stream.of(d.id, d.type.key, d.systemId, vector(d.position), d.yaw, d.state, d.targetName,
            vector(d.lastTargetPos), d.targetRadius, d.depositMode, d.depositStationId, d.depositStationName,
            vector(d.depositStationPos), d.cargoHold, d.buildStructureId, d.supplyStationId, d.itemCargo,
            d.logisticsSiteId, d.pickupSiteId, d.pickupPlan, d.hitpoints.shieldDamage(), d.hitpoints.hullDamage(),
            d.order, offscreen(d))
            .map(String::valueOf).toList();
    }

    /** An away drone's round, with the ore mix of its target. */
    private static Object offscreen(Drone d) {
        if (d.offscreen == null) return "-";
        List<Object> ores = d.targetDeposits.stream()
            .<Object>map(o -> List.of(o.ore.key, o.percent, o.purityPercent)).toList();
        return List.of(d.offscreen.legKm, d.offscreen.kmLeft(), ores);
    }

    private static Object refinery(RefineryGraph g) {
        List<Object> nodes = g.nodes.stream().<Object>map(n -> Stream.of(n.id, n.kind, n.x, n.y, n.progress,
            n.getFilterLabel(), n.processingOre == null ? "-" : n.processingOre.key,
            String.valueOf(n.modItemId)).toList()).toList();
        List<Object> wires = g.wires.stream().<Object>map(w -> List.of(w.fromNodeId, w.toNodeId)).toList();
        return List.of(g.baseEfficiency, g.running, g.nextNodeId, nodes, wires);
    }

    static Object factory(FactoryGraph g) {
        List<Object> nodes = g.nodes.stream().<Object>map(n -> Stream.of(n.id, n.kind, n.x, n.y, n.progress,
            n.activeJob, n.filterItemId, n.blueprintId).map(String::valueOf).toList()).toList();
        List<Object> wires = g.wires.stream()
            .<Object>map(w -> List.of(w.fromNodeId, w.toNodeId, w.toPort)).toList();
        return List.of(g.running, g.nextNodeId, nodes, wires, g.bufferJobs);
    }

    static Object structure(PlayerStructure ps) {
        return List.of(ps.id, ps.systemId, ps.type, vector(ps.position), ps.proto,
            new TreeMap<>(ps.delivered), items(ps.inventory), structureCombat(ps), settlement(ps), String.valueOf(ps.gateTo));
    }

    private static Object settlement(PlayerStructure ps) {
        var people = ps.settlement;
        if (people == null) return "-";
        return List.of(people.name, people.habitable, people.level, people.mood, new TreeMap<>(people.dueAt),
            people.contentSince, people.nextHourAt, people.hitsSeen);
    }

    private static Object structureCombat(PlayerStructure ps) {
        List<String> guns = new ArrayList<>();
        for (int i = 0; i < ps.guns.slotCount(ModSlotType.WEAPON); i++) {
            ModSpec gun = ps.guns.get(ModSlotType.WEAPON, i);
            guns.add(gun == null ? "-" : gun.item().id);
        }
        return List.of(ps.hitpoints.shieldDamage(), ps.hitpoints.hullDamage(), ps.offline,
            new TreeMap<>(ps.repairRemaining), guns);
    }
}
