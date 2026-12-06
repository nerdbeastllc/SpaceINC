package spaceinc.config;

import spaceinc.world.GalaxyMap;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/discoveries.yaml and config/archive.yaml, as the game reads them. */
class DiscoveryConfigLoaderTest {
    private final DiscoveryRules rules = DiscoveryRules.get();

    @Test
    void everySystemHasASiteInARealSystem() {
        GalaxyMap map = new GalaxyMap();
        Set<String> systems = new HashSet<>();
        for (DiscoveryRules.Site site : rules.sites()) {
            assertNotNull(map.findById(site.systemId()), site.id());
            systems.add(site.systemId());
        }
        assertEquals(16, systems.size());
    }

    /** THE QUIET YEARS entries whose missions (SALVAGE RIGHTS, THE FIRST INVOICE, SITE PREPARATION) come in story pass 2b. */
    private static final Set<String> PENDING_2B = Set.of("quiet_roll_call", "quiet_articles", "quiet_work_order");

    @Test
    void everyArchiveEntryIsUnlockedBySomeSiteOrMission() {
        Set<String> unlocked = new HashSet<>();
        for (DiscoveryRules.Site site : rules.sites()) {
            if (site.entry() != null) unlocked.add(site.entry());
        }
        int bySites = unlocked.size();
        for (MissionRules.Mission mission : MissionRules.get().missions()) {
            if (mission.reward().archive() != null) unlocked.add(mission.reward().archive());
        }
        DirectiveRules.Eldest eldest = DirectiveRules.get().eldest();
        unlocked.add(eldest.stirEntry());
        unlocked.add(eldest.closedEntry());
        int byStory = unlocked.size();
        unlocked.addAll(PENDING_2B);
        for (DiscoveryRules.Chain chain : rules.archive().chains()) {
            chain.entries().forEach(e -> assertTrue(unlocked.contains(e.id()), e.id()));
        }
        assertEquals(8, rules.archive().chains().size());
        assertEquals(15, bySites);
        assertEquals(32, byStory);
    }

    @Test
    void onlyWrecksAndDeadStationsHoldSalvageForDrones() {
        for (DiscoveryRules.Site site : rules.sites()) {
            if (site.strip() > 0) assertTrue(site.kind().strippable(), site.id());
        }
    }

    @Test
    void salvageTakesLongerForBiggerSites() {
        DiscoveryRules.Salvage salvage = rules.salvage();

        assertTrue(salvage.secondsFor(DiscoveryRules.Kind.DATA_CACHE) < salvage.secondsFor(DiscoveryRules.Kind.WRECK));
        assertTrue(salvage.secondsFor(DiscoveryRules.Kind.WRECK) < salvage.secondsFor(DiscoveryRules.Kind.DEAD_STATION));
        assertTrue(rules.scan().range() > rules.signal().offset());
    }
}
