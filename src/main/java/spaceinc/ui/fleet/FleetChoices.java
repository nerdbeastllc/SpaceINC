package spaceinc.ui.fleet;

import spaceinc.drones.BuilderDroneController;
import spaceinc.drones.FleetCommand;
import spaceinc.drones.SalvageOrder;
import spaceinc.drones.logistics.LogisticsDroneController;
import spaceinc.drones.logistics.SupplySite;
import spaceinc.drones.logistics.SupplySites;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.structures.PlayerStructure;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The lists the fleet command window offers when giving an order: places to work and
 * places to deliver to.
 */
final class FleetChoices {
    /** One line of a list, and the order it gives. */
    record Choice(String label, String detail, Runnable order) {}

    private FleetChoices() {}

    /** The list on the window's current page; empty on the drone list. */
    static List<Choice> of(GameState s) {
        return switch (s.fleet.page) {
            case TARGETS -> targets(s);
            case DROPOFFS -> dropoffs(s);
            case ROSTER -> List.of();
        };
    }

    /** The locked target first, since it is the only way to pick an asteroid. */
    private static List<Choice> targets(GameState s) {
        List<Choice> choices = new ArrayList<>();
        addLockedTarget(choices, s);
        if (!FleetCommand.miners(s).isEmpty()) addSalvage(choices, s);
        if (!FleetCommand.builders(s).isEmpty()) addStructures(choices, s);
        if (!FleetCommand.haulers(s).isEmpty()) addFactories(choices, s);
        if (!FleetCommand.miners(s).isEmpty()) addBodies(choices, s);
        return choices;
    }

    private static void addLockedTarget(List<Choice> choices, GameState s) {
        TargetInfo locked = s.selectedTarget;
        if (FleetCommand.miners(s).isEmpty() || !FleetCommand.hasDeposits(locked)) return;
        choices.add(new Choice("LOCKED: " + locked.name, oreNames(locked),
            () -> FleetCommand.assignMiningTarget(s, locked)));
    }

    /** Salvaging every wreck in turn, nearest first, for as long as there are any. */
    private static void addSalvage(List<Choice> choices, GameState s) {
        int wrecks = s.combat.wrecks.inSystem(s.currentSystemId).size();
        String detail = wrecks == 0 ? "NEAREST WRECK, THEN THE NEXT - NONE YET"
            : "NEAREST WRECK, THEN THE NEXT - " + wrecks + " HERE";
        choices.add(new Choice("SALVAGE WRECKS", detail, () -> SalvageOrder.give(s)));
    }

    private static void addStructures(List<Choice> choices, GameState s) {
        for (PlayerStructure ps : s.playerStructures) {
            if (!ps.proto || !ps.systemId.equals(s.currentSystemId)) continue;
            String detail = "BUILD - " + Math.round(ps.completionFraction() * 100f) + "% DONE";
            choices.add(new Choice(ps.type.displayName, detail,
                () -> BuilderDroneController.assignBuildTarget(s, ps)));
        }
    }

    /** Factories to supply, settlements to keep in upkeep, and depots to empty this system's outposts into. */
    private static void addFactories(List<Choice> choices, GameState s) {
        for (SupplySite site : SupplySites.served(s)) {
            long needs = s.logistics.requests(s, site).size();
            String detail = needs == 0 ? job(site) + " - NOTHING NEEDED" : job(site) + " - " + needs + " REQUEST(S)";
            choices.add(new Choice(site.name(), detail, () -> LogisticsDroneController.assign(s, site)));
        }
    }

    private static String job(SupplySite site) {
        return switch (site.role()) {
            case SETTLEMENT -> "UPKEEP";
            case DEPOT -> "EMPTY OUTPOSTS";
            default -> "SUPPLY";
        };
    }

    private static void addBodies(List<Choice> choices, GameState s) {
        StarSystem system = s.starSystem;
        for (StarSystem.StarBody star : system.stars) addBody(choices, s, system.describe(star));
        for (StarSystem.Planet planet : system.planets) {
            addBody(choices, s, system.describe(planet));
            for (StarSystem.Moon moon : planet.moons) addBody(choices, s, system.describe(moon));
        }
    }

    private static void addBody(List<Choice> choices, GameState s, TargetInfo body) {
        if (!FleetCommand.hasDeposits(body)) return;
        choices.add(new Choice(body.name, oreNames(body), () -> FleetCommand.assignMiningTarget(s, body)));
    }

    private static String oreNames(TargetInfo target) {
        return target.deposits.stream().map(d -> d.ore.displayName).collect(Collectors.joining(", "));
    }

    private static List<Choice> dropoffs(GameState s) {
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice("PLAYER CORVETTE", "YOUR CARGO HOLD", () -> FleetCommand.dropOffAtShip(s)));
        for (StarSystem.MarketStation station : s.starSystem.marketStations) {
            choices.add(new Choice(station.name, "STATION HANGAR",
                () -> FleetCommand.dropOffAtStation(s, station)));
        }
        return choices;
    }
}
