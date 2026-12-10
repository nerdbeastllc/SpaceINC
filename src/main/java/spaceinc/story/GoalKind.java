package spaceinc.story;

import spaceinc.combat.TrainingHulk;
import spaceinc.discovery.Site;
import spaceinc.config.InductionRules;
import spaceinc.drones.Drone;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.items.ShipInventory;
import spaceinc.ship.JumpController;
import spaceinc.structures.RefineryController;
import spaceinc.structures.SettlementSites;
import spaceinc.structures.Settlements;
import spaceinc.wells.PlayerGates;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * The kinds of thing a step can ask the player to do. Each reads the game as it is now,
 * against how it was when the step began; none needs a hook in the code it watches, except
 * EVENT, which waits for a story event raised where something happens.
 */
public enum GoalKind {
    /** The ship has flown at least the amount, in km, from where it was. */
    SHIP_MOVED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.position.distance(start.shipAt()) >= goal.amount();
        }
    },
    /** The afterburner is firing. */
    AFTERBURNER_USED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.isAfterburning();
        }
    },
    /** The ship has all but stopped. */
    SHIP_STOPPED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.velocity.length() < STOPPED;
        }
    },
    /** The camera has turned noticeably. */
    CAMERA_TURNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return Math.abs(s.camera.getYaw() - start.yaw()) > TURN;
        }
    },
    /** The camera has zoomed in or out noticeably. */
    CAMERA_ZOOMED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return Math.abs(s.camera.getZoom() - start.zoom()) > start.zoom() * ZOOM;
        }
    },
    /** The camera follows the target: AWAY from the ship, or the SHIP again. */
    CAMERA_FOCUS {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.cameraFocus.isOnShip() == "SHIP".equals(goal.target());
        }

        @Override public String problemWith(String target) {
            return oneOf(target, Set.of("AWAY", "SHIP"));
        }
    },
    /** Something of the target kind is the selected target. */
    TARGET_SELECTED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            TargetInfo t = s.selectedTarget;
            return t != null && TARGETS.get(goal.target()).test(t);
        }

        @Override public String problemWith(String target) {
            return oneOf(target, TARGETS.keySet());
        }
    },
    /** The autopilot is FLYING somewhere, or ORBITING where it went. */
    AUTOPILOT {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return "ORBITING".equals(goal.target()) ? s.ship.autopilot.isInOrbit() : s.ship.autopilot.isActive();
        }

        @Override public String problemWith(String target) {
            return oneOf(target, Set.of("FLYING", "ORBITING"));
        }
    },
    /** The target window is open. */
    WINDOW_OPEN {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return WINDOWS.get(goal.target()).test(s);
        }

        @Override public String problemWith(String target) {
            return oneOf(target, WINDOWS.keySet());
        }
    },
    /** The target window is closed. */
    WINDOW_CLOSED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return !WINDOWS.get(goal.target()).test(s);
        }

        @Override public String problemWith(String target) {
            return oneOf(target, WINDOWS.keySet());
        }
    },
    /** An item of the target kind, such as DRONE, is selected in the cargo hold. */
    CARGO_SELECTED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            ShipInventory.CargoItem item = s.ship.inventory.selectedItem;
            return item != null && goal.target().equals(item.kind);
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name a kind of item, such as DRONE" : null;
        }
    },
    /** At least the amount of drones (1 if none given) are out in this system: BUILDERs, or with no target mining drones. */
    DRONE_DEPLOYED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.deployedHere(s, goal.target()) >= goal.amount();
        }

        @Override public String problemWith(String target) {
            return target == null ? null : oneOf(target, Set.of("BUILDER"));
        }
    },
    /** The company owns at least the amount of drones of the target type, such as MINING: out, in the hold or in a hangar. */
    DRONES_OWNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.dronesOwned(s, goal.target()) >= goal.amount();
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name a drone type, such as MINING" : null;
        }
    },
    /** Exactly the amount of drones are ticked in fleet command. */
    DRONES_SELECTED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.dronesSelected(s) == (int) goal.amount();
        }
    },
    /** The mining drones in this system are mining at least the amount of different targets. */
    MINERS_SPLIT {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.minerTargets(s) >= goal.amount();
        }
    },
    /** The target item is in the hold, a station's hangar, or fitted to the ship. */
    ITEM_OWNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.ownsItem(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name an item id" : null;
        }
    },
    /** The hold is at least the amount full, in percent, by mass or by volume. */
    HOLD_FULL {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.holdPercent(s) >= goal.amount();
        }
    },
    /** There are wrecks in this system to salvage. */
    WRECKS_HERE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.wrecksHere(s);
        }
    },
    /** A mining drone has been given an asteroid to mine. */
    DRONES_ASSIGNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.deployedDrones.stream().anyMatch(d -> MINING.contains(d.state));
        }
    },
    /** A mining drone delivers its ore to the target: a STATION's hangar, or the SHIP. */
    DRONE_DROPOFF {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            Drone.DepositMode mode = "STATION".equals(goal.target())
                ? Drone.DepositMode.STATION : Drone.DepositMode.PLAYER_SHIP;
            return s.deployedDrones.stream().anyMatch(d -> d.type.canMine && d.depositMode == mode);
        }

        @Override public String problemWith(String target) {
            return oneOf(target, Set.of("STATION", "SHIP"));
        }
    },
    /** The hold has gained at least the amount of the target: an item id, or ids starting with a prefix ending in _. */
    CARGO_GAINED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return cargo(s, goal.target()) - start.count() >= goal.amount();
        }

        @Override int count(GameState s, InductionRules.Goal goal) {
            return cargo(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name an item, or a prefix such as ORE_" : null;
        }
    },
    /** The ship is close enough to a station to trade and move cargo: any, or with target FACTORY a fabrication yard. */
    IN_TRADE_RANGE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.inTradeRange(s, FACTORY.equals(goal.target()));
        }

        @Override public String problemWith(String target) {
            return target == null ? null : oneOf(target, Set.of(FACTORY));
        }
    },
    /** The warp drive is on. */
    WARP_ENGAGED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.isWarping();
        }
    },
    /** The warp drive is off. */
    WARP_OFF {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return !s.ship.isWarping();
        }
    },
    /** The refinery open at a station has an input, a refinery and an output wired together. */
    REFINERY_WIRED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.refinerySite() != null && RefineryController.isWired(s.refinerySite().graph(s));
        }
    },
    /** A weapon is fitted to the ship. */
    WEAPON_FITTED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.fitting.fittedCount(ModSlotType.WEAPON) > 0;
        }
    },
    /** The ship has a shield. */
    SHIELD_FITTED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.maxShieldHp() > 0f;
        }
    },
    /** The weapons are on HOLD, or FREE to fire. */
    WEAPONS {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.combat.weaponsFree == "FREE".equals(goal.target());
        }

        @Override public String problemWith(String target) {
            return oneOf(target, Set.of("HOLD", "FREE"));
        }
    },
    /** A target is locked: any, or with target HULK the training hulk. */
    TARGET_LOCKED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            boolean hulk = s.combat.lock.target() instanceof TrainingHulk;
            return s.combat.lock.isLocked() && (goal.target() == null || hulk);
        }

        @Override public String problemWith(String target) {
            return target == null ? null : oneOf(target, Set.of(HULK));
        }
    },
    /** A fitted weapon can reach the target being fought. */
    IN_WEAPON_RANGE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.inWeaponRange(s);
        }
    },
    /** The ship circles the target it is fighting, or holds its distance from it. */
    ENGAGED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.ship.autopilot.isEngaging();
        }
    },
    /** The training hulk is destroyed, and has not yet been replaced. */
    HULK_DESTROYED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.combat.hulk.isDestroyed();
        }
    },
    /** A mining drone is salvaging wrecks. */
    SALVAGING {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.salvaging(s);
        }
    },
    /** A blueprint is in the hold or a station's hangar. */
    BLUEPRINT_OWNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.ownsBlueprint(s);
        }
    },
    /** An assembler has a blueprint chosen. */
    ASSEMBLER_SET {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.assemblerSet(s);
        }
    },
    /** Factories have finished at least the amount of jobs since the step began. */
    FACTORY_MADE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.jobsDone(s) - start.count() >= goal.amount();
        }

        @Override int count(GameState s, InductionRules.Goal goal) {
            return GoalChecks.jobsDone(s);
        }
    },
    /** The company has at least the amount in credits. */
    CREDITS {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.credits >= goal.amount();
        }
    },
    /** The ship has found a fabrication yard: selected it, or come close enough to trade with it. */
    FACTORY_FOUND {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.factoryFound(s);
        }
    },
    /** A proto structure has been placed and is waiting to be built. */
    PROTO_PLACED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.playerStructures.stream().anyMatch(ps -> ps.proto);
        }
    },
    /** A builder drone is in the hold or out in space. */
    BUILDER_OWNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.ownsBuilder(s);
        }
    },
    /** A builder drone is owned, or the company has at least the amount in credits to buy one. */
    BUILDER_AFFORDABLE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.ownsBuilder(s) || s.credits >= goal.amount();
        }
    },
    /** A builder drone has a structure to build. */
    BUILDERS_ASSIGNED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return GoalChecks.buildersAssigned(s);
        }
    },
    /** At least the amount of minutes of play have passed since the step began. */
    MINUTES_PASSED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.playClock.seconds() - start.at() >= goal.amount() * 60.0;
        }
    },
    /** The target story event has been raised since the step began. */
    EVENT {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return start.heard().contains(goal.target());
        }

        @Override public String problemWith(String target) {
            String event = target == null ? null : target.split(":", 2)[0];
            return oneOf(event, Arrays.stream(StoryEvent.values()).map(Enum::name).toList());
        }
    },
    /** The target lasting story event has been raised at any time in the game (StoryEvents.LASTING). */
    EVER_RAISED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return StoryEvents.everRaised(s, goal.target());
        }

        @Override public String problemWith(String target) {
            String event = target == null ? null : target.split(":", 2)[0];
            return oneOf(event, StoryEvents.LASTING.stream().map(Enum::name).toList());
        }
    },
    /** The ship is in the target system. */
    IN_SYSTEM {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return goal.target().equals(s.currentSystemId);
        }

        @Override public String problemWith(String target) {
            return MissionChecks.problemWithSystem(target);
        }
    },
    /** The ship is near the target: the RELAY, the ELDEST, the WELL, a HERD or a DARK_OUTPOST here, or a STATION to trade with. */
    NEAR {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.near(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return oneOf(target, MissionChecks.SITES);
        }
    },
    /** At least the amount of choir resin gathered gently, by staying near the Choir. */
    GENTLE_RESIN {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return count(s, goal) - start.count() >= goal.amount();
        }

        @Override int count(GameState s, InductionRules.Goal goal) {
            return s.choir.gentleResin();
        }
    },
    /** Standing with a faction is at a band or better: the target is FACTION:BAND, such as HOLDOUTS:FRIENDLY. */
    STANDING {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.standingAtLeast(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return MissionChecks.problemWithStanding(target);
        }
    },
    /** The target campaign has been won, by any ending. */
    CAMPAIGN_WON {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.company.campaigns.hasWon(goal.target());
        }

        @Override public String problemWith(String target) {
            return MissionChecks.problemWithCampaign(target);
        }
    },
    /** An option was chosen in a story mission: the target is MISSION.step.OPTION. */
    CHOSEN {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.chose(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return MissionChecks.problemWithChoice(target);
        }
    },
    /** The target story mission is done. */
    MISSION_DONE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.story.missions.isDone(goal.target());
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name a mission" : null;
        }
    },
    /** The Directive is settled: by the target ending, or by ANY, at least the amount of minutes of play ago. */
    ENDING {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.ending(s, goal.target(), goal.amount());
        }

        @Override public String problemWith(String target) {
            return oneOf(target, MissionChecks.ENDINGS);
        }
    },
    /** The eldest has decided: either way, or as the target says, STIR or CLOSED. */
    ELDEST_DECIDED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.eldestDecided(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return target == null ? null : oneOf(target, java.util.List.of(MissionChecks.STIR, MissionChecks.CLOSED));
        }
    },
    /** The company is at least the amount in rank. */
    RANK {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.company.rank() >= goal.amount();
        }
    },
    /** The company has at least the amount of structures built. */
    STRUCTURES {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.structuresBuilt(s) >= goal.amount();
        }
    },
    /** The company has at least the amount of settlements, colonists landed. */
    SETTLEMENTS {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return Settlements.all(s).size() >= goal.amount();
        }
    },
    /** A world in this system that could be settled has been surveyed. */
    SETTLEABLE_SURVEYED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return SettlementSites.settleableHere(s, false);
        }
    },
    /** A world in this system that could be settled has a working outpost on it. */
    SETTLEABLE_OUTPOST {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return SettlementSites.settleableHere(s, true);
        }
    },
    /** At least the amount of contracts have been completed since the step began. */
    CONTRACTS_DONE {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return count(s, goal) - start.count() >= goal.amount();
        }

        @Override int count(GameState s, InductionRules.Goal goal) {
            return s.company.contracts.completed();
        }
    },
    /** The target tour, such as combat_training, was taken to the end (homework and all, or not) or skipped. */
    TOUR_OVER {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.tourOver(s, goal.target());
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name a tour" : null;
        }
    },
    /** The scripted first contact has happened, and no hostiles are left in the system. */
    FIRST_CONTACT_OVER {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.combat.threat.firstContactDone && s.combat.hostiles.isEmpty();
        }
    },
    /** The target discovery site, by id, has been identified by a scan (or salvaged). */
    SITE_FOUND {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.siteAtLeast(s, goal.target(), Site.State.FOUND);
        }

        @Override public String problemWith(String target) {
            return MissionChecks.problemWithSite(target);
        }
    },
    /** The target discovery site, by id, has been salvaged by the ship. */
    SITE_SALVAGED {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return MissionChecks.siteAtLeast(s, goal.target(), Site.State.SALVAGED);
        }

        @Override public String problemWith(String target) {
            return MissionChecks.problemWithSite(target);
        }
    },
    /** What rank amount needs, other than a mission, is met: contracts, net worth and so on. */
    RANK_READY {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return s.company.ranking.ready(s, (int) goal.amount());
        }
    },
    /** The jump drive can jump out and back: a full xenon tank, or one that can be filled, and a spare unit after. */
    DRIVE_READY {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return JumpController.canJumpAndReturn(s);
        }
    },
    /** The hold has at least the amount of the target item id, however long it has been there. */
    CARGO_HELD {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return cargo(s, goal.target()) >= goal.amount();
        }

        @Override public String problemWith(String target) {
            return target == null ? "must name an item" : null;
        }
    },
    /** The company has finished at least the amount of jump gates, however long ago: a count, not an event. */
    GATES_BUILT {
        @Override boolean met(GameState s, InductionRules.Goal goal, StepStart start) {
            return PlayerGates.finished(s) >= goal.amount();
        }
    };

    /** Radians the camera must turn to count as turned. */
    private static final float TURN = 0.2f;
    /** The share of its zoom the camera must change by to count as zoomed. */
    private static final float ZOOM = 0.1f;
    /** Below this speed the ship counts as stopped. */
    private static final float STOPPED = 0.5f;

    private static final String FACTORY = "FACTORY";
    private static final String HULK = "HULK";

    private static final Set<Drone.State> MINING = EnumSet.of(Drone.State.TRANSIT_TO_TARGET, Drone.State.ORBIT_MINING,
        Drone.State.RETURN_TO_SHIP, Drone.State.WAITING_FOR_PLAYER);

    private static final Map<String, Predicate<TargetInfo>> TARGETS = Map.of(
        "ASTEROID", t -> t.marketStation == null && t.combatTarget == null && t.category != null
            && t.category.contains("ASTEROID"),
        "STATION", t -> t.marketStation != null,
        "TRADE_EXCHANGE", t -> t.marketStation != null && !t.marketStation.isFactory,
        FACTORY, t -> t.marketStation != null && t.marketStation.isFactory,
        HULK, t -> t.combatTarget instanceof TrainingHulk,
        "GATE", t -> t.jumpTargetSystemId != null);

    private static final Map<String, Predicate<GameState>> WINDOWS = Map.ofEntries(
        Map.entry("INVENTORY", s -> s.inventoryOpen),
        Map.entry("FLEET", s -> s.fleet.open),
        Map.entry("HANGAR", s -> s.stationHangarOpen),
        Map.entry("REFINERY", s -> s.refineryOpen),
        Map.entry(FACTORY, s -> s.factoryOpen),
        Map.entry("MATERIALS", s -> s.materialsStructureId != null),
        Map.entry("GALAXY_MAP", s -> s.galaxyMapOpen),
        Map.entry("BUILD_MENU", s -> s.buildMenuOpen),
        Map.entry("FITTING", s -> s.fittingOpen),
        Map.entry("COMMS_LOG", s -> s.storyWindows.logOpen),
        Map.entry("MARKET_BUY", s -> "BUY".equals(s.marketMode)),
        Map.entry("MARKET_SELL", s -> "SELL".equals(s.marketMode)));

    /** True if the goal is met now. */
    abstract boolean met(GameState s, InductionRules.Goal goal, StepStart start);

    /** What the goal counts, for a step to measure what has changed since it began; most count nothing. */
    int count(GameState s, InductionRules.Goal goal) {
        return 0;
    }

    /** What is wrong with this target for the kind, or null if it is fine. */
    public String problemWith(String target) {
        return target == null ? null : "is not used by " + name();
    }

    private static String oneOf(String target, Collection<String> allowed) {
        if (target != null && allowed.contains(target)) return null;
        return "is " + target + ", which is not one of " + new TreeSet<>(allowed);
    }

    /** Units in the ship's hold of an item id, or of all ids with a prefix ending in _. */
    static int cargo(GameState s, String target) {
        boolean prefix = target.endsWith("_");
        int units = 0;
        for (ShipInventory.CargoItem item : s.ship.inventory.items) {
            if (prefix ? item.id.startsWith(target) : item.id.equals(target)) units += item.count;
        }
        return units;
    }
}
