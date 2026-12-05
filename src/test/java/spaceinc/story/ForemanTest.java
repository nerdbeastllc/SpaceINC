package spaceinc.story;

import spaceinc.audio.SoundCue;
import spaceinc.company.Company;
import spaceinc.config.CombatRules;
import spaceinc.game.GameState;
import spaceinc.render.fx.CombatFx;
import spaceinc.testsupport.TestGames;
import spaceinc.world.GalaxyMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FOREMAN: silent until rank 4, then asking for registration deep in the Void's space, with a data burst. */
class ForemanTest {
    private final GameState s = TestGames.sol();

    @BeforeEach
    void begin() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        settle();
        s.story.comms.restore(Set.of());
        s.story.log.restore(List.of());
        s.combat.fx.takeCues();
    }

    private void rank(int rank) {
        s.company.restore(new Company.Saved(rank, "", Company.NO_LIVERY, false, 0, 1, List.of()));
    }

    /** Lets the comms card show everything waiting. */
    private void settle() {
        for (int i = 0; i < 6; i++) StoryEvents.update(s, 20f, false);
    }

    private List<String> said() {
        settle();
        return s.story.log.newestFirst().stream().map(CommsMessage::resource).toList();
    }

    private static boolean says(List<String> files, String line) {
        return files.stream().anyMatch(f -> f.contains(line));
    }

    private GalaxyMap.SystemNode system(boolean deep) {
        return s.galaxyMap.systems.stream()
            .filter(n -> (CombatRules.get().tierOf(n) >= Foreman.LISTENING_TIER) == deep)
            .findFirst().orElseThrow();
    }

    @Test
    void belowRankFourFOREMANIsSilent() {
        rank(3);

        Foreman.arrive(s, system(true));
        Foreman.escaped(s);

        assertFalse(says(said(), "vo_foreman_"));
    }

    @Test
    void fromRankFourItAsksForRegistrationInDeepSystemsOnly() {
        rank(4);

        Foreman.arrive(s, system(false));
        assertFalse(says(said(), "vo_foreman_registration_"));

        Foreman.arrive(s, system(true));
        assertTrue(says(said(), "vo_foreman_registration_"));
    }

    @Test
    void onceTheCodesAreReadItOffersCommandInstead() {
        rank(4);
        s.story.missions.restore(new Missions.Saved(
            java.util.Map.of("THE_CODES", new Mission.Saved(Mission.Status.DONE, 0, 0, 0.0)), java.util.Map.of()));

        Foreman.arrive(s, system(true));
        List<String> said = said();

        assertTrue(says(said, "vo_foreman_offer_01"));
        assertFalse(says(said, "vo_foreman_registration_"));
    }

    @Test
    void itsLinesStartWithADataBurst() {
        rank(4);

        Foreman.escaped(s);
        settle();

        assertTrue(s.combat.fx.takeCues().stream().map(CombatFx.Cue::sound).anyMatch(c -> c == SoundCue.DATA_BURST));
    }

    @Test
    void otherSpeakersHaveNoBurst() {
        StoryEvents.raise(s, StoryEvent.FIRST_CONTACT, null);
        settle();

        assertFalse(s.combat.fx.takeCues().stream().map(CombatFx.Cue::sound).anyMatch(c -> c == SoundCue.DATA_BURST));
    }
}
