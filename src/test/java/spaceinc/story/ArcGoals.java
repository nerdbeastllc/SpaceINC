package spaceinc.story;

import spaceinc.choir.Choir;
import spaceinc.config.InductionRules;
import spaceinc.config.WellRules;
import spaceinc.directive.Relay;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.drones.Drone;
import spaceinc.drones.DroneType;
import spaceinc.game.GameState;
import spaceinc.ship.ShipTanks;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.testsupport.TestGames;
import spaceinc.world.GalaxyMap;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Does what a goal asks, as a player would: flies there, finds it, waits for it, or makes it happen. */
final class ArcGoals {
    private final ArcPlayer player;
    private final ArcSandbox sandbox;
    private final ArcLanding landing;
    private final GameState s;

    ArcGoals(ArcPlayer player, ArcSandbox sandbox) {
        this.player = player;
        this.sandbox = sandbox;
        this.s = player.s;
        this.landing = new ArcLanding(player, this);
    }

    void meet(InductionRules.Goal g) {
        switch (g.kind()) {
            case IN_SYSTEM -> travel(g.target());
            case NEAR -> near(g.target());
            case DRIVE_READY -> fuel();
            case CARGO_HELD -> TestGames.give(s.ship.inventory, g.target(), (int) g.amount());
            case SITE_FOUND -> site(g.target(), Site.State.FOUND);
            case SITE_SALVAGED -> site(g.target(), Site.State.SALVAGED);
            case EVENT, EVER_RAISED -> raise(g.target());
            case STANDING -> standing(g.target());
            case GENTLE_RESIN -> resin((int) g.amount());
            case GATES_BUILT -> gate();
            case SALVAGING -> salvaging();
            case MINUTES_PASSED -> sandbox.minutes(g.amount());
            case TOUR_OVER -> sandbox.tourOver(g.target());
            case FIRST_CONTACT_OVER -> sandbox.firstContact();
            case SETTLEABLE_SURVEYED -> landing.survey();
            case SETTLEABLE_OUTPOST -> landing.outpost();
            default -> sandbox.meet(g);
        }
    }

    /** A jump to the system, keeping the hold and tanks. */
    void travel(String system) {
        if (system.equals(s.currentSystemId)) return;
        s.jumpToSystem(s.galaxyMap.findById(system));
        player.note("TRAVEL " + system);
        player.tick();
    }

    private void near(String site) {
        Vector3f to = switch (site) {
            case "RELAY" -> {
                travel("CRAB");
                yield Relay.position();
            }
            case "ELDEST" -> s.directive.eldest.position();
            case "WELL" -> well();
            case "HERD" -> herd();
            case "DARK_OUTPOST" -> darkOutpost();
            default -> s.starSystem.marketStations.isEmpty() ? null : s.starSystem.marketStations.get(0).position;
        };
        if (to == null) {
            player.note("NO " + site + " IN " + s.currentSystemId);
            return;
        }
        s.ship.position.set(to);
        player.note("FLY TO " + site + " IN " + s.currentSystemId);
    }

    private Vector3f well() {
        WellRules.Well well = s.wells.here(s);
        return well == null ? null : well.position();
    }

    private Vector3f herd() {
        if (s.choir.herd() == null) s.choir.update(s, 0.01f);
        return s.choir.herd() == null ? null : new Vector3f(s.choir.herd().centre());
    }

    /** The nearest system with a dark outpost, flown to. */
    private Vector3f darkOutpost() {
        Vector3f here = s.combat.outposts.darkHere(s);
        if (here != null) return here;
        for (GalaxyMap.SystemNode node : s.galaxyMap.systems) {
            travel(node.id);
            here = s.combat.outposts.darkHere(s);
            if (here != null) return here;
        }
        return null;
    }

    private void fuel() {
        s.ship.tanks.setLevel(ShipTanks.Tank.XENON, 1.0);
        if (TestGames.count(s.ship.inventory, "EL_XE") == 0) TestGames.give(s.ship.inventory, "EL_XE", 1);
    }

    /** The site found or stripped, in its own system, with every other site left as it was. */
    private void site(String id, Site.State state) {
        travel(s.discoveries.rules.site(id).systemId());
        Discoveries.Saved now = s.discoveries.saved();
        Map<String, Site.Saved> sites = new HashMap<>(now.sites());
        sites.put(id, new Site.Saved(state, 0));
        s.discoveries.restore(s, new Discoveries.Saved(sites, now.archive(), now.scannerNoted(), now.surveyed()));
        player.note(state + " " + id);
    }

    private void raise(String target) {
        String[] parts = target.split(":", 2);
        StoryEvents.raise(s, StoryEvent.valueOf(parts[0]), parts.length > 1 ? parts[1] : null);
        player.note("EVENT " + target);
    }

    private void standing(String target) {
        String[] parts = target.split(":", 2);
        StandingBand band = StandingBand.valueOf(parts[1]);
        while (!s.story.reputation.band(parts[0]).atLeast(band)) s.story.reputation.adjust(parts[0], 5);
        s.story.reputation.adjust(parts[0], 5);
        player.note("EARN STANDING " + target);
    }

    private void resin(int amount) {
        Choir.Saved now = s.choir.saved();
        s.choir.restore(new Choir.Saved(now.fledUntil(), now.divedUntil(), now.leviathanSeen(), now.gentleResin() + amount));
        player.note("GATHER RESIN GENTLY");
    }

    /** A finished company gate from this system's well to the next system's. */
    private void gate() {
        String from = s.currentSystemId;
        String to = s.wells.rules.wells().stream().map(WellRules.Well::system).filter(id -> !id.equals(from)).findFirst().orElseThrow();
        PlayerStructure near = new PlayerStructure("PSTRUCT_ARC1", from, StructureType.JUMP_GATE, new Vector3f());
        near.gateTo = to;
        near.proto = false;
        PlayerStructure far = new PlayerStructure("PSTRUCT_ARC2", to, StructureType.JUMP_GATE, new Vector3f());
        far.gateTo = from;
        far.proto = false;
        s.playerStructures.add(near);
        s.playerStructures.add(far);
        player.note("BUILD A GATE " + from + " TO " + to);
    }

    private void salvaging() {
        Drone d = new Drone(s.nextDroneId++, DroneType.fromItemId("DRONE_MINING"), s.currentSystemId, s.ship.position);
        d.salvaging = true;
        s.deployedDrones.add(d);
        player.note("SALVAGE WITH A DRONE");
    }
}
