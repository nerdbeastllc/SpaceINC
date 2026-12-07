package spaceinc.story;

import spaceinc.config.InductionRules;
import spaceinc.config.MissionRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.game.GameLoader;
import spaceinc.game.GameMode;
import spaceinc.game.GameState;
import spaceinc.game.Peril;
import spaceinc.game.Simulation;
import spaceinc.ship.DisabledShip;
import spaceinc.ship.ShipTanks;
import spaceinc.testsupport.TestGames;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Plays a STORY game from a new game the way a player would: it takes every offer, does what each step
 * asks, and when nothing is on offer it does what the next mission is waiting for. Offers, steps, ranks
 * and campaigns all run on the game's own logic, one real frame at a time. Travel, fights and finds are
 * done by hand (a jump, an event, a site marked found), as the player would do them; every such shortcut
 * goes in the log.
 */
final class ArcPlayer {
    /** More frames than the whole arc should need. */
    private static final int ROUNDS = 6000;
    private static final float FRAME = 0.1f;

    final GameState s;
    final Ending ending;
    final List<String> log = new ArrayList<>();
    private final Map<String, String> picks;
    private final ArcGoals goals;
    private final ArcSandbox sandbox;

    /** A new STORY game, aiming for this ending, choosing these options (MISSION.step = OPTION), else the first. */
    ArcPlayer(Ending ending, Map<String, String> picks) {
        this.s = TestGames.sol();
        GameLoader.newGame(s, GameMode.STORY, false);
        this.ending = ending;
        this.picks = picks;
        this.sandbox = new ArcSandbox(this);
        this.goals = new ArcGoals(this, sandbox);
    }

    ArcGoals goals() {
        return goals;
    }

    /** One frame of the real game; a ship shot out of action accepts the tow, as the player must to go on. */
    void tick() {
        Simulation.frame(s, key -> false, FRAME);
        keepTanksFilled();
        if (s.peril == Peril.DISABLED) {
            DisabledShip.tow(s);
            note("DISABLED BY RAIDERS: TOWED");
        } else if (s.peril != Peril.NONE) {
            note("PERIL " + s.peril);
        }
    }

    void note(String what) {
        if (log.isEmpty() || !log.get(log.size() - 1).equals(what)) log.add(what);
    }

    /** Air and fuel bought at every stop, as a player does: the arc is about the story, not running dry. */
    private void keepTanksFilled() {
        s.ship.tanks.setLevel(ShipTanks.Tank.OXYGEN, 1.0);
        s.ship.tanks.setLevel(ShipTanks.Tank.HYDROGEN, 1.0);
    }

    /** Plays until every one of the missions is done; fails, saying where the arc stopped, if they never are. */
    void playUntilDone(List<String> missions) {
        for (int round = 0; round < ROUNDS; round++) {
            if (missions.stream().allMatch(s.story.missions::isDone)) return;
            tick();
            if (skipTour()) continue;
            Mission shown = s.story.missions.shown();
            if (shown == null) sandbox.towardNextOffer();
            else if (shown.status() == Mission.Status.OFFERED) take(shown);
            else run(shown);
        }
        throw new AssertionError("The arc stopped. " + where());
    }

    /** A tour on screen is skipped, as a player who knows the game would. */
    private boolean skipTour() {
        Induction tour = s.story.tours.shown();
        if (tour == null || !tour.isActive()) return false;
        tour.skip(s);
        note("SKIP TOUR " + tour.id());
        return true;
    }

    private void take(Mission m) {
        s.story.missions.take(s, m.id());
        note("TAKE " + m.id());
    }

    private void run(Mission m) {
        MissionRules.Step step = m.current();
        switch (step.kind()) {
            case GOAL -> goals.meet(step.goal());
            case STAGE -> sandbox.stages.drive(step.stage(), true);
            case CHOICE -> choose(m, step);
        }
    }

    private void choose(Mission m, MissionRules.Step step) {
        String option = picks.getOrDefault(m.id() + "." + step.id(), step.choice().options().get(0).id());
        s.story.missions.press(s, option);
        s.story.missions.press(s, option);
        note("CHOOSE " + m.id() + "." + step.id() + " = " + option);
    }

    /** Every mission's status, and the step any running one is on, for a failure message. */
    String where() {
        Mission shown = s.story.missions.shown();
        String on = shown == null ? "nothing on the panel" : shown.id() + " " + shown.status()
            + (shown.current() == null ? "" : " at step " + shown.current().id() + " (" + describe(shown.current()) + ")");
        String rank = "rank " + s.company.rank() + " (next ready " + s.company.ranking.ready(s, s.company.rank() + 1)
            + ", settlements " + spaceinc.structures.Settlements.all(s).size() + ", play time " + (int) s.playClock.seconds()
            + "s), campaigns won " + s.company.campaigns.won();
        String done = MissionRules.get().missions().stream()
            .map(r -> r.id() + "=" + s.story.missions.get(r.id()).status()).collect(Collectors.joining(", "));
        return on + "; " + rank + "; ending " + s.directive.ending() + "; missions: " + done
            + "; last moves: " + log.subList(Math.max(0, log.size() - 12), log.size());
    }

    private static String describe(MissionRules.Step step) {
        InductionRules.Goal g = step.goal();
        if (g != null) return g.kind() + " " + g.target() + " " + g.amount();
        return step.stage() != null ? step.stage().kind() + " " + step.stage().system() : "a choice";
    }
}
