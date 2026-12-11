package spaceinc.config;

import spaceinc.story.StoryEvent;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoryConfigLoaderTest {
    private static final String STORY = """
        comms:
          cardSeconds: 7
          logSize: 50
          waiting: 3
          bigSaleCredits: 1000
          rumourMinutes: [10, 20]
          speakers:
            LEDGER: { name: "LEDGER", title: "AI", color: [1, 1, 1] }
          events:
            DRONE_DESTROYED:
              - speaker: LEDGER
                cooldownMinutes: 2
                lines:
                  - { file: vo_ledger_drone_destroyed_01, text: "Drone lost." }
        reputation:
          bands: { UNFRIENDLY: -60, NEUTRAL: -20, FRIENDLY: 20, ALLIED: 60 }
          driftPerHour: 6
          factions:
            FEDERATION: { name: "FED", met: true, about: "Forms." }
          changes:
            - { event: DISTRESS_HELD, standing: { FEDERATION: 4 } }
          effects:
            corePriceShare: 0.05
            patrolFaster: { FRIENDLY: 0.8 }
            tributeShare: { ALLIED: 0.5 }
            leavesAlone: {}
        """;

    private static StoryRules read(String text) {
        return StoryConfigLoader.read(EconomyYaml.section(text));
    }

    private static String problem(String from, String to) {
        return assertThrows(IllegalStateException.class, () -> read(EconomyYaml.change(STORY, from, to))).getMessage();
    }

    @Test
    void aSmallStoryIsRead() {
        StoryRules rules = read(STORY);

        CommsRules.Pool pool = rules.comms().pools(StoryEvent.DRONE_DESTROYED).get(0);
        assertEquals(120.0, pool.cooldown());
        assertEquals("/audio/voice/ledger/vo_ledger_drone_destroyed_01.mp3", pool.lines().get(0).resource());
        assertEquals(4.0, rules.reputation().changes().get(0).standing().get("FEDERATION"));
    }

    @Test
    void mistakesAreNamed() {
        assertTrue(problem("speaker: LEDGER", "speaker: NOBODY").contains("not a speaker"));
        assertTrue(problem("vo_ledger_drone_destroyed_01", "vo_ledger_missing").contains("which is not at"));
        assertTrue(problem("DRONE_DESTROYED:", "DRONE_LOST:").contains("not one of"));
        assertTrue(problem("NEUTRAL: -20", "NEUTRAL: -70").contains("rising floors"));
        assertTrue(problem("standing: { FEDERATION: 4 }", "standing: { NOBODY: 4 }").contains("not a faction"));
        assertTrue(problem("rumourMinutes: [10, 20]", "rumourMinutes: [20, 10]").contains("rumourMinutes"));
    }

    @Test
    void theGamesStoryToursAndTipsUseEveryRecordedLineOnce() throws IOException, URISyntaxException {
        CommsRules comms = StoryRules.get().comms();
        List<String> used = new java.util.ArrayList<>();
        comms.events().values().forEach(pools -> pools.forEach(p -> p.lines().forEach(l -> used.add(l.file()))));
        comms.speakers().values().stream().filter(sp -> sp.intro() != null).forEach(sp -> used.add(sp.intro().file()));
        InductionRules.tours().forEach(t -> t.allLines().forEach(l -> used.add(l.file())));
        TipRules.get().tips().forEach(tip -> used.add(tip.line().file()));
        // Missions that are each other's alternative (THE TOLL RETURNS) share their steps, so each line once.
        Set<CommsRules.Line> missionLines = new java.util.LinkedHashSet<>();
        MissionRules.get().missions().forEach(m -> missionLines.addAll(m.allLines()));
        missionLines.forEach(l -> used.add(l.file()));
        DirectiveRules.get().epilogues().values().forEach(cards -> cards.forEach(c -> used.add(c.said().file())));
        if (DirectiveRules.get().finale() != null) used.add(DirectiveRules.get().finale().card().said().file());
        StoryRules.get().prologue().forEach(c -> used.add(c.said().file()));

        Set<String> recorded = new HashSet<>();
        Path voices = Path.of(StoryConfigLoaderTest.class.getResource(CommsRules.VOICE_FOLDER).toURI());
        try (Stream<Path> files = Files.walk(voices)) {
            files.filter(f -> f.toString().endsWith(".mp3"))
                .map(f -> f.getFileName().toString().replace(".mp3", ""))
                .forEach(recorded::add);
        }

        assertEquals(used.size(), new HashSet<>(used).size(), "a line is used twice");
        assertEquals(recorded, new HashSet<>(used));
    }

    @Test
    void everySpeakersFactionIsAFaction() {
        StoryRules rules = StoryRules.get();
        for (CommsRules.Speaker speaker : rules.comms().speakers().values()) {
            assertTrue(speaker.faction() == null || rules.reputation().factions().containsKey(speaker.faction()), speaker.key());
        }
    }
}
