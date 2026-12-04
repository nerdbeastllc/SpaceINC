package spaceinc.story;

import spaceinc.combat.CombatTarget;
import spaceinc.combat.weapons.WeaponMount;
import spaceinc.config.ItemCatalog;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.drones.FleetCommand;
import spaceinc.game.GameState;
import spaceinc.items.ModSlotType;
import spaceinc.items.ModSpec;
import spaceinc.items.ShipInventory;
import spaceinc.structures.FactoryNodeKind;
import spaceinc.ui.inventory.StorageWindow;
import spaceinc.world.StarSystem;

import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** What the combat and fabrication goals read from the game, kept apart so each goal stays one line. */
final class GoalChecks {
    /** The builder drone's item id. */
    static final String BUILDER = "DRONE_BUILDER";
    /** The start of every drone's item id, before its type's key. */
    static final String DRONE_ITEM = "DRONE_";

    private GoalChecks() {}

    /** The target being fought: the one locked or being locked, else a selected one that can be fought. */
    static CombatTarget fighting(GameState s) {
        CombatTarget locked = s.combat.lock.target();
        if (locked != null || s.selectedTarget == null) return locked;
        return s.selectedTarget.combatTarget;
    }

    /** True if a fitted weapon can reach the target being fought. */
    static boolean inWeaponRange(GameState s) {
        CombatTarget target = fighting(s);
        if (target == null) return false;
        float distance = s.ship.position.distance(target.position());
        for (WeaponMount mount : s.combat.weapons.fitted()) {
            if (distance <= mount.weapon.range()) return true;
        }
        return false;
    }

    /** True if a blueprint is in the hold or in any station's hangar. */
    static boolean ownsBlueprint(GameState s) {
        return stored(s).anyMatch(item -> item.count > 0 && ItemCatalog.get().blueprints.containsKey(item.id));
    }

    /** Everything in the hold and in every station's hangar. */
    private static Stream<ShipInventory.CargoItem> stored(GameState s) {
        Stream<ShipInventory> holds = Stream.concat(Stream.of(s.ship.inventory), s.stationHangars.values().stream());
        return holds.flatMap(h -> h.items.stream());
    }

    /** Units of an item in the hold and every station's hangar. */
    static int storedUnits(GameState s, String id) {
        return stored(s).filter(item -> item.id.equals(id)).mapToInt(item -> item.count).sum();
    }

    /** True if the item is in the hold, a station's hangar, or fitted to the ship. */
    static boolean ownsItem(GameState s, String id) {
        return storedUnits(s, id) > 0 || fitted(s).anyMatch(mod -> mod.item().id.equals(id));
    }

    private static Stream<ModSpec> fitted(GameState s) {
        return Stream.of(ModSlotType.values())
            .flatMap(type -> IntStream.range(0, s.ship.fitting.slotCount(type)).mapToObj(i -> s.ship.fitting.get(type, i)))
            .filter(Objects::nonNull);
    }

    /** Drones of a type the company owns, by its key such as MINING: out in space, in the hold or in a hangar. */
    static int dronesOwned(GameState s, String type) {
        long out = s.deployedDrones.stream().filter(d -> d.type.key.equals(type)).count();
        return (int) out + storedUnits(s, DRONE_ITEM + type);
    }

    /** Drones ticked in fleet command that can take orders here. */
    static int dronesSelected(GameState s) {
        return FleetCommand.selected(s).size();
    }

    /** How many different things the mining drones here are mining. */
    static int minerTargets(GameState s) {
        return (int) s.deployedDrones.stream()
            .filter(d -> d.type.canMine && d.systemId.equals(s.currentSystemId) && d.targetName != null)
            .map(d -> d.targetName).distinct().count();
    }

    /** How full the hold is, in percent: by mass or by volume, whichever is fuller. */
    static double holdPercent(GameState s) {
        ShipInventory hold = s.ship.inventory;
        double mass = hold.maxMassKg > 0 ? hold.getUsedMassKg() / hold.maxMassKg : 0.0;
        double volume = hold.maxVolumeM3 > 0 ? hold.getUsedVolumeM3() / hold.maxVolumeM3 : 0.0;
        return Math.max(mass, volume) * 100.0;
    }

    /** True if there are wrecks in this system to salvage. */
    static boolean wrecksHere(GameState s) {
        return !s.combat.wrecks.inSystem(s.currentSystemId).isEmpty();
    }

    /** Drones of the kind out in this system: BUILDER, or by default a mining drone. */
    static int deployedHere(GameState s, String target) {
        return (int) s.deployedDrones.stream()
            .filter(d -> d.systemId.equals(s.currentSystemId) && isKind(target, d)).count();
    }

    /** True if an assembler at any factory has a blueprint chosen. */
    static boolean assemblerSet(GameState s) {
        return s.stationFactories.values().stream().flatMap(g -> g.nodes.stream())
            .anyMatch(n -> n.kind == FactoryNodeKind.ASSEMBLER && n.blueprintId != null);
    }

    /** Jobs finished by every factory so far. */
    static int jobsDone(GameState s) {
        return s.stationFactories.values().stream().mapToInt(g -> g.jobsDone).sum();
    }

    /** True if the ship has found a fabrication yard. */
    static boolean factoryFound(GameState s) {
        return !s.story.found.isEmpty();
    }

    /** True if the ship is close enough to trade with a station, a fabrication yard if only one will do. */
    static boolean inTradeRange(GameState s, boolean factoryOnly) {
        for (StarSystem.MarketStation st : s.starSystem.marketStations) {
            if (factoryOnly && !st.isFactory) continue;
            if (s.ship.position.distance(st.position) <= StorageWindow.TRANSFER_RANGE) return true;
        }
        return false;
    }

    /** True if a builder drone is in the hold or out in space. */
    static boolean ownsBuilder(GameState s) {
        return GoalKind.cargo(s, BUILDER) > 0 || s.deployedDrones.stream().anyMatch(d -> d.type.canBuild);
    }

    /** True if a builder drone has been given a structure to build. */
    static boolean buildersAssigned(GameState s) {
        return s.deployedDrones.stream().anyMatch(d -> d.type.canBuild && d.buildStructureId != null);
    }

    /** True if a mining drone is salvaging wrecks. */
    static boolean salvaging(GameState s) {
        return s.deployedDrones.stream().anyMatch(d -> d.salvaging);
    }

    /** True if a drone of the kind is out: BUILDER, or by default a mining drone. */
    static boolean isKind(String target, Drone d) {
        return "BUILDER".equals(target) ? d.type.canBuild : d.type.model == DroneType.Model.MINING;
    }
}
