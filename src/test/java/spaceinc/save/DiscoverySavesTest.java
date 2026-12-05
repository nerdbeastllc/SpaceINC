package spaceinc.save;

import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.proto.DiscoveryState;
import spaceinc.proto.SaveGame;
import spaceinc.proto.SiteState;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sites and the Archive in a save. */
class DiscoverySavesTest {
    @Test
    void sitesTheArchiveAndSurveysRoundTrip() {
        Discoveries.Saved saved = new Discoveries.Saved(
            Map.of("vega_listening_post", new Site.Saved(Site.State.SALVAGED, 300)),
            new Archive.Saved(List.of("gate_first"), List.of("gate_century"), List.of("BP_RAILGUN_MK2")), true,
            List.of("SOL/MARS"));

        Discoveries.Saved loaded = DiscoverySaves.fromProto(SaveGame.newBuilder().setDiscoveries(DiscoverySaves.toProto(saved)).build());

        assertEquals(saved.sites(), loaded.sites());
        assertEquals(saved.archive(), loaded.archive());
        assertTrue(loaded.scannerNoted());
        assertEquals(List.of("SOL/MARS"), loaded.surveyed());
    }

    @Test
    void anOldSaveHasNoDiscoveries() {
        assertEquals(Discoveries.Saved.NONE, DiscoverySaves.fromProto(SaveGame.getDefaultInstance()));
    }

    @Test
    void aStateThisGameDoesNotKnowIsLeftOut() {
        DiscoveryState proto = DiscoveryState.newBuilder()
            .addSites(SiteState.newBuilder().setId("vega_listening_post").setState("HAUNTED")).build();

        assertTrue(DiscoverySaves.fromProto(SaveGame.newBuilder().setDiscoveries(proto).build()).sites().isEmpty());
        assertNull(DiscoverySaves.state("HAUNTED"));
    }
}
