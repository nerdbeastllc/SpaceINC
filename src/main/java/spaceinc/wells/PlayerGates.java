package spaceinc.wells;

import spaceinc.config.WellRules;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * Jump gates the company builds: one is begun on a well and linked to another known well, builders
 * bring its parts, and once it is finished its far end appears at the other well. While both ends
 * are working the two systems are gate-linked, and each end is a jump gate like the core's.
 */
public final class PlayerGates {
    private PlayerGates() {}

    /** The well the targeted object is, if it is the well in the system the ship is in; else null. */
    public static WellRules.Well targetedWell(GameState s) {
        WellRules.Well well = s.selectedTarget == null ? null : s.selectedTarget.well;
        return well != null && well.system().equals(s.currentSystemId) ? well : null;
    }

    /** JUMP GATE from the build menu: checks the targeted well, then asks where the gate leads. */
    public static String begin(GameState s) {
        WellRules.Gate rules = s.wells.rules.gate();
        if (s.company.rank() < rules.rank()) return "A JUMP GATE NEEDS COMPANY RANK " + rules.rank();
        WellRules.Well well = targetedWell(s);
        if (well == null) return "TARGET A WELL TO BUILD A JUMP GATE ON IT";
        if (gateAt(s, well.system()) != null) return "THIS WELL HOLDS A GATE ALREADY";
        if (!reachesCore(s, well)) return "THE CORE HOLDS AS MANY COMPANY GATES AS IT CAN";
        if (destinations(s, well.system()).isEmpty()) return "NO OTHER KNOWN WELL IS FREE. FIND ONE FIRST";
        s.storyWindows.closeAll();
        s.buildMenuOpen = false;
        s.storyWindows.gateFrom = well.system();
        s.storyWindows.gateArmed = null;
        return "CHOOSE WHERE THE GATE LEADS";
    }

    /** The known wells a gate from this one may lead to: free of gates, and the core while it has room. */
    public static List<WellRules.Well> destinations(GameState s, String fromSystem) {
        List<WellRules.Well> to = new ArrayList<>();
        WellRules.Well from = s.wells.rules.in(fromSystem);
        for (WellRules.Well w : s.wells.known()) {
            if (w.system().equals(fromSystem) || gateAt(s, w.system()) != null) continue;
            boolean bothCore = from != null && from.kind() == WellRules.Kind.CORE && w.kind() == WellRules.Kind.CORE;
            if (!bothCore && reachesCore(s, w)) to.add(w);
        }
        return to;
    }

    /** False for the core well once as many gates reach it as the rules allow. */
    static boolean reachesCore(GameState s, WellRules.Well well) {
        if (well.kind() != WellRules.Kind.CORE) return true;
        long atCore = s.playerStructures.stream().filter(ps -> ps.type.isGate())
            .filter(ps -> s.wells.rules.in(ps.systemId).kind() == WellRules.Kind.CORE).count();
        return atCore < s.wells.rules.gate().coreGates();
    }

    /**
     * Builds a gate from the well being linked to another. A living well at either end needs a second
     * click. @return what the status line says
     */
    public static String build(GameState s, String toSystem) {
        String fromSystem = s.storyWindows.gateFrom;
        WellRules.Well from = fromSystem == null ? null : s.wells.rules.in(fromSystem);
        WellRules.Well to = s.wells.rules.in(toSystem);
        String refusal = refusal(s, from, to);
        if (refusal != null) return refusal;
        if (needsSecondClick(s, from, to)) {
            s.storyWindows.gateArmed = toSystem;
            StoryEvents.raise(s, StoryEvent.GATE_LIVING_WARNING, null);
            return "A LIVING WELL: THE HOLDOUTS AND THE DRIFTBORN WILL NOT FORGIVE IT. CLICK AGAIN TO BUILD";
        }
        return start(s, from, to);
    }

    /** Why a gate cannot be built between these wells now, or null when it can. */
    private static String refusal(GameState s, WellRules.Well from, WellRules.Well to) {
        if (!canLink(s, from, to)) return "THAT WELL CANNOT TAKE A GATE";
        if (!from.system().equals(s.currentSystemId)) return "RETURN TO THE WELL TO BUILD";
        int fee = s.wells.rules.gate().fee();
        return s.credits < fee ? String.format("A JUMP GATE NEEDS %,d CR", fee) : null;
    }

    private static boolean canLink(GameState s, WellRules.Well from, WellRules.Well to) {
        if (from == null || to == null) return false;
        return destinations(s, from.system()).contains(to);
    }

    /** A living well at either end asks twice: the first click arms, the second builds. */
    private static boolean needsSecondClick(GameState s, WellRules.Well from, WellRules.Well to) {
        return Stir.gateCosts(s, from, to) && !to.system().equals(s.storyWindows.gateArmed);
    }

    private static String start(GameState s, WellRules.Well from, WellRules.Well to) {
        WellRules.Gate rules = s.wells.rules.gate();
        s.credits -= rules.fee();
        PlayerStructure gate = new PlayerStructure("PSTRUCT_" + (s.nextStructureId++), from.system(), StructureType.JUMP_GATE, from.position());
        gate.gateTo = to.system();
        s.playerStructures.add(gate);
        boolean living = Stir.gateCosts(s, from, to);
        if (living) {
            rules.living().standing().forEach((faction, by) -> StoryEvents.standing(s, faction, by));
            s.wells.harm(rules.living().harm());
        }
        s.storyWindows.gateFrom = null;
        s.storyWindows.gateArmed = null;
        s.selectedTarget = TargetInfo.forStructure(gate);
        StoryEvents.raise(s, StoryEvent.GATE_BEGUN, living ? WellRules.Kind.LIVING.name() : WellRules.Kind.EMPTY.name());
        return "JUMP GATE TO " + name(s, to.system()) + " BEGUN - ASSIGN BUILDER DRONES";
    }

    /** Finished gates get their far end, and the gates here are kept in the system's list of jump gates. */
    static void update(GameState s) {
        for (PlayerStructure gate : List.copyOf(s.playerStructures)) {
            if (needsFarEnd(s, gate)) finish(s, gate);
        }
        sync(s);
    }

    /** A gate just finished, whose far end has not appeared yet. */
    private static boolean needsFarEnd(GameState s, PlayerStructure gate) {
        if (!gate.type.isGate() || gate.proto) return false;
        return farEnd(s, gate) == null;
    }

    private static void finish(GameState s, PlayerStructure gate) {
        WellRules.Well far = s.wells.rules.in(gate.gateTo);
        PlayerStructure end = new PlayerStructure("PSTRUCT_" + (s.nextStructureId++), far.system(), StructureType.JUMP_GATE, far.position());
        end.proto = false;
        end.gateTo = gate.systemId;
        s.playerStructures.add(end);
        boolean living = Stir.gateCosts(s, far, s.wells.rules.in(gate.systemId));
        s.setStatus("JUMP GATE FINISHED: " + name(s, gate.systemId) + " <-> " + name(s, far.system()));
        StoryEvents.raise(s, StoryEvent.GATE_FINISHED, living ? WellRules.Kind.LIVING.name() : WellRules.Kind.EMPTY.name());
    }

    /** Puts a jump gate at each working company gate here, and takes away any that stopped working. */
    public static void sync(GameState s) {
        List<StarSystem.JumpGate> list = s.starSystem.jumpGates;
        list.removeIf(g -> g.isPlayerBuilt);
        for (PlayerStructure gate : s.playerStructures) {
            if (!worksHere(s, gate)) continue;
            GalaxyMap.SystemNode far = s.galaxyMap.findById(gate.gateTo);
            list.add(new StarSystem.JumpGate(far.id, far.name, !far.isCoreFederation, gate.position, true));
        }
    }

    private static boolean worksHere(GameState s, PlayerStructure gate) {
        if (!gate.type.isGate() || !gate.systemId.equals(s.currentSystemId)) return false;
        return isLinked(s, gate);
    }

    /** The company's finished jump gates: pairs whose far end has appeared, each counted once. */
    public static int finished(GameState s) {
        int ends = 0;
        for (PlayerStructure gate : s.playerStructures) {
            if (gate.type.isGate() && !gate.proto && farEnd(s, gate) != null) ends++;
        }
        return ends / 2;
    }

    /** The company gate on a system's well, either end, or null. */
    public static PlayerStructure gateAt(GameState s, String systemId) {
        for (PlayerStructure ps : s.playerStructures) {
            if (ps.type.isGate() && ps.systemId.equals(systemId)) return ps;
        }
        return null;
    }

    /** The other end of a gate, once it is finished; null before. */
    static PlayerStructure farEnd(GameState s, PlayerStructure gate) {
        PlayerStructure far = gateAt(s, gate.gateTo);
        return far != null && gate.systemId.equals(far.gateTo) ? far : null;
    }

    /** True while both ends of a gate are working: finished and not knocked out. */
    public static boolean isLinked(GameState s, PlayerStructure gate) {
        PlayerStructure far = farEnd(s, gate);
        return gate.isWorking() && far != null && far.isWorking();
    }

    /** True if a company gate on this system's well works, so the jump gate stands in for the well. */
    static boolean isLinkedHere(GameState s, String systemId) {
        PlayerStructure gate = gateAt(s, systemId);
        return gate != null && isLinked(s, gate);
    }

    /** The systems gate-linked to this one: by the core's gates, and by company gates that work. */
    public static List<String> links(GameState s, String systemId) {
        List<String> links = new ArrayList<>(s.galaxyMap.findById(systemId).gateLinks);
        PlayerStructure gate = gateAt(s, systemId);
        if (gate != null && isLinked(s, gate)) links.add(gate.gateTo);
        return links;
    }

    private static String name(GameState s, String systemId) {
        return s.galaxyMap.findById(systemId).name;
    }
}
