package spaceinc.story;

import spaceinc.discovery.SurveyScan;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.StructureType;
import spaceinc.world.Bodies;

import org.joml.Vector3f;

/** SECOND LANDING's world for the arc: TAU CETI F, surveyed, then mined by an outpost. */
final class ArcLanding {
    static final String SYSTEM = "TAU_CETI";
    static final String WORLD = "TAU CETI F";

    private final ArcPlayer player;
    private final ArcGoals goals;
    private final GameState s;

    ArcLanding(ArcPlayer player, ArcGoals goals) {
        this.player = player;
        this.goals = goals;
        this.s = player.s;
    }

    /** Flies beside the world with it targeted, and holds the survey key until the scan is done. */
    void survey() {
        goals.travel(SYSTEM);
        Bodies.Body body = Bodies.find(s.starSystem, WORLD);
        s.selectedTarget = s.starSystem.describe(body.planet());
        s.ship.position.set(body.position()).add(body.radius() + 5f, 0f, 0f);
        double seconds = SurveyScan.surveySeconds(s, s.discoveries) + 0.3;
        for (double t = 0.0; t < seconds; t += 0.1) s.discoveries.update(s, true, 0.1);
        player.note("SURVEY " + WORLD);
        player.tick();
    }

    /** A finished surface mine on the world. */
    void outpost() {
        goals.travel(SYSTEM);
        PlayerStructure mine = new PlayerStructure("PSTRUCT_ARC_M", SYSTEM, StructureType.SURFACE_MINE, new Vector3f());
        mine.body = WORLD;
        mine.proto = false;
        s.playerStructures.add(mine);
        player.note("BUILD A MINE ON " + WORLD);
        player.tick();
    }
}
