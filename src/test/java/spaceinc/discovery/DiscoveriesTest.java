package spaceinc.discovery;

import spaceinc.config.DiscoveryRules;
import spaceinc.config.ItemCatalog;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.items.ModSlotType;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;
import spaceinc.testsupport.TestGames;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Finding sites by survey scan, salvaging them, and drones stripping them. */
class DiscoveriesTest {
    private static final String VEGA_POST = "vega_listening_post";
    private final GameState s = TestGames.in("VEGA");
    private final Discoveries d = s.discoveries;
    private final DiscoveryRules rules = d.rules;

    private Site site(String id) {
        return d.sites.site(id);
    }

    private void moveTo(Site site, float away) {
        s.ship.position.set(site.position(s.starSystem)).add(away, 0f, 0f);
    }

    private void run(boolean scanKey, double seconds) {
        for (double t = 0.0; t < seconds; t += 0.1) d.update(s, scanKey, 0.1);
    }

    private Site foundPost() {
        Site post = site(VEGA_POST);
        moveTo(post, 5f);
        run(true, rules.scan().seconds() + 0.2);
        return post;
    }

    @Test
    void aVisibleSiteIsKnownFromTheStartAndAHiddenOneWaitsForItsSystem() {
        assertEquals(Site.State.FOUND, site("sol_memorial").state());
        assertEquals(Site.State.HIDDEN, site("rigel_site_prep").state());
    }

    @Test
    void enteringASystemTurnsItsHiddenSitesIntoSignals() {
        Site post = site(VEGA_POST);

        assertTrue(post.isSignal());
        assertTrue(post.displayName().startsWith(Site.SIGNAL_NAME));
        assertEquals(1, d.sites.shownIn("VEGA").size());
    }

    @Test
    void holdingVNearASignalIdentifiesIt() {
        Site post = foundPost();

        assertEquals(Site.State.FOUND, post.state());
        assertEquals("VEGA LISTENING POST", post.displayName());
        assertTrue(s.statusMsg.startsWith("SIGNAL IDENTIFIED"), s.statusMsg);
    }

    @Test
    void aSignalOutOfRangeCannotBeScanned() {
        Site post = site(VEGA_POST);
        moveTo(post, (float) rules.scan().range() + 10f);

        run(true, rules.scan().seconds() + 1.0);

        assertTrue(post.isSignal());
        assertTrue(s.statusMsg.startsWith("NO SIGNAL WITHIN"), s.statusMsg);
    }

    @Test
    void lettingGoOfVStartsTheScanAgain() {
        Site post = site(VEGA_POST);
        moveTo(post, 5f);

        run(true, rules.scan().seconds() * 0.6);
        run(false, 0.2);
        run(true, rules.scan().seconds() * 0.6);

        assertTrue(post.isSignal());
        assertTrue(d.scan.share() > 0.0);
    }

    @Test
    void aSurveyScannerDoublesTheRangeAndHalvesTheTime() {
        s.ship.fitting.fit(ModSlotType.UTILITY, 0, ItemCatalog.get().mods.get("MOD_SURVEY_SCANNER"));

        assertEquals(rules.scan().range() * 2.0, SurveyScan.range(s, rules), 1e-9);
        assertEquals(rules.scan().seconds() / 2.0, SurveyScan.seconds(s, rules), 1e-9);
    }

    @Test
    void salvagingTakesTimeThenGivesTheLootAndTheArchiveEntry() {
        Site post = foundPost();
        long credits = (long) s.credits;
        double seconds = rules.salvage().secondsFor(DiscoveryRules.Kind.DEAD_STATION);

        assertTrue(d.salvage.start(s, post, rules).startsWith("SALVAGING"));
        run(false, seconds - 1.0);
        assertEquals(Site.State.FOUND, post.state());
        run(false, 1.5);

        assertEquals(Site.State.SALVAGED, post.state());
        assertEquals(credits + 15_000, (long) s.credits);
        assertEquals(2, TestGames.count(s.ship.inventory, "DATA_CORE"));
        assertTrue(d.archive.isUnlocked("severance_listening_post"));
        assertFalse(post.canSalvage());
    }

    @Test
    void salvagingStopsIfTheShipLeaves() {
        Site post = foundPost();
        d.salvage.start(s, post, rules);
        run(false, 2.0);

        moveTo(post, (float) rules.salvage().range() + 5f);
        run(false, 0.2);

        assertNull(d.salvage.site());
        assertEquals(Site.State.FOUND, post.state());
        assertTrue(s.statusMsg.startsWith("SALVAGE INTERRUPTED"), s.statusMsg);
    }

    @Test
    void aSignalCannotBeSalvagedAndNeitherCanADistantSite() {
        Site post = site(VEGA_POST);
        assertEquals("NOTHING TO SALVAGE THERE", d.salvage.start(s, post, rules));

        foundPost();
        moveTo(post, (float) rules.salvage().range() + 5f);
        assertTrue(d.salvage.start(s, post, rules).startsWith("APPROACH"));
    }

    @Test
    void anAnomalyIsReadAsSoonAsItIsScanned() {
        GameState far = TestGames.in("BETELGEUSE");
        Site song = far.discoveries.sites.site("betelgeuse_song");
        far.ship.position.set(song.position(far.starSystem));
        long credits = (long) far.credits;

        for (int i = 0; i < 60; i++) far.discoveries.update(far, true, 0.1);

        assertEquals(Site.State.SALVAGED, song.state());
        assertEquals(credits + 20_000, (long) far.credits);
    }

    @Test
    void dronesStripAFoundWreckOfItsHalcyonSalvage() {
        Site post = foundPost();
        TargetInfo target = post.toTarget(s.starSystem, rules);

        assertEquals("HALCYON_SALVAGE", target.deposits.get(0).ore.key);
        assertFalse(target.isWreck());
        assertTrue(target.takeUnit.getAsBoolean());
        assertEquals(post.def.strip() - 1, post.stripLeft());

        while (post.takeUnit()) {
            // Strip it bare.
        }
        assertTrue(post.toTarget(s.starSystem, rules).deposits.isEmpty());
    }

    @Test
    void aSignalShowsAsATargetWithNoOresAtItsSphere() {
        TargetInfo signal = site(VEGA_POST).toTarget(s.starSystem, rules);

        assertTrue(signal.deposits.isEmpty());
        assertEquals("UNIDENTIFIED SIGNAL", signal.category);
        assertTrue(signal.getPosition().distance(site(VEGA_POST).position(s.starSystem)) <= rules.signal().offset() + 1e-3);
    }

    @Test
    void aFinishedChainPaysOnce() {
        StoryEvents.begin(s, StoryEvent.LOAD_GAME);
        DiscoveryRules.Chain chain = d.archive.rules().chain("gate_century");
        long credits = (long) s.credits;
        double standing = s.story.reputation.of("FEDERATION");

        for (DiscoveryRules.Entry e : chain.entries()) d.archive.unlock(s, e.id());
        d.archive.unlock(s, chain.entries().get(0).id());

        assertTrue(d.archive.isComplete(chain));
        assertEquals(credits + chain.reward().credits(), (long) s.credits);
        assertEquals(standing + chain.reward().standing(), s.story.reputation.of("FEDERATION"), 1e-9);
    }

    @Test
    void aChainsBlueprintGoesIntoTheHold() {
        DiscoveryRules.Chain chain = d.archive.rules().chain("severance_inquiry");

        for (DiscoveryRules.Entry e : chain.entries()) d.archive.unlock(s, e.id());

        assertEquals(1, TestGames.count(s.ship.inventory, chain.reward().blueprint()));
        assertTrue(d.archive.owed().isEmpty());
    }

    @Test
    void aSaveKeepsWhatWasFound() {
        Site post = foundPost();
        post.takeUnit();
        d.archive.unlock(s, "gate_first");
        Discoveries loaded = new Discoveries();

        loaded.restore(s, d.saved());

        assertEquals(Site.State.FOUND, loaded.sites.site(VEGA_POST).state());
        assertEquals(post.stripLeft(), loaded.sites.site(VEGA_POST).stripLeft());
        assertTrue(loaded.archive.isUnlocked("gate_first"));
    }

    @Test
    void anOldSaveHasFoundNothing() {
        foundPost();

        d.restore(s, Discoveries.Saved.NONE);

        assertEquals(Site.State.HIDDEN, site(VEGA_POST).state());
        assertEquals(Site.State.FOUND, site("sol_memorial").state());
        assertEquals(0, d.archive.unlockedCount());
    }

    @Test
    void boardsHearOfUnidentifiedSitesAndDataCores() {
        assertEquals(1, d.sites.unidentified(java.util.List.of("VEGA", "SOL")).get("VEGA"));
        // Sol's one is the Halcyon tug of HALCYON GEAR; its surface site waits for a survey.
        assertEquals(1, d.sites.unidentified(java.util.List.of("SOL")).get("SOL"));
        assertTrue(d.sites.holdsDataCore());
    }
}
