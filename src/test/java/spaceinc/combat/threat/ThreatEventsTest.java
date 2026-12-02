package spaceinc.combat.threat;

import spaceinc.combat.hostiles.Hostile;
import spaceinc.combat.hostiles.HostileSpawner;
import spaceinc.config.ThreatRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatEventsTest {
    @Test
    void eventsArePickedByTheirWeights() {
        Map<ThreatEvent, Double> weights = new EnumMap<>(ThreatEvent.class);
        weights.put(ThreatEvent.SIGHTING, 25.0);
        weights.put(ThreatEvent.RAID, 75.0);
        Random random = new Random(7);
        Map<ThreatEvent, Integer> picked = new EnumMap<>(ThreatEvent.class);

        for (int i = 0; i < 2000; i++) picked.merge(ThreatEvents.pick(weights, random), 1, Integer::sum);

        assertEquals(0, picked.getOrDefault(ThreatEvent.HARASSMENT, 0));
        int raids = picked.get(ThreatEvent.RAID);
        assertTrue(raids > 1400 && raids < 1600, "raids " + raids);
    }

    @Test
    void anEventWithTheOnlyWeightIsAlwaysPicked() {
        assertEquals(ThreatEvent.RAID, ThreatEvents.pick(Map.of(ThreatEvent.RAID, 100.0), new Random(1)));
    }

    @Test
    void harassmentComesWithNoWarning() {
        GameState s = TestGames.in("VEGA");

        ThreatEvents.harass(s);

        assertTrue(!s.combat.hostiles.isEmpty());
        assertTrue(s.combat.threat.pending.isEmpty());
    }

    @Test
    void aRaidIsAnnouncedWithItsBearing() {
        GameState s = TestGames.in("VEGA");

        ThreatEvents.announceRaid(s);

        PendingRaid raid = s.combat.threat.pending.get("VEGA");
        assertEquals(ThreatRules.get().pacing().raidWarningSeconds(), raid.secondsLeft);
        assertTrue(s.combat.hostiles.isEmpty());
        assertTrue(s.statusMsg.startsWith("RAID INBOUND 01:30 FROM BEARING"), s.statusMsg);
    }

    @Test
    void aRaidArrivesFromItsBearing() {
        GameState s = TestGames.in("VEGA");

        ThreatEvents.launch(s, new PendingRaid(0.0, 45.0, 0.0));

        Hostile first = s.combat.hostiles.all().get(0);
        assertTrue(first.position.x - s.ship.position.x > HostileSpawner.ARRIVAL_DISTANCE * 0.8f, "at " + first.position);
    }

    @Test
    void theBearingIsReadLikeACompass() {
        assertEquals("RAID INBOUND 01:05 FROM BEARING 090", new PendingRaid(64.2, 10.0, Math.PI / 2.0).countdown());
        assertEquals(270, new PendingRaid(1.0, 10.0, -Math.PI / 2.0).bearing());
    }
}
