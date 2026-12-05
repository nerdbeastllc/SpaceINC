package spaceinc.save;

import spaceinc.discovery.Archive;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.Site;
import spaceinc.proto.DiscoveryState;
import spaceinc.proto.SaveGame;
import spaceinc.proto.SiteState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns the sites found and the Archive to and from a save. */
public final class DiscoverySaves {
    private DiscoverySaves() {}

    public static DiscoveryState toProto(Discoveries.Saved saved) {
        DiscoveryState.Builder proto = DiscoveryState.newBuilder()
            .addAllUnlocked(saved.archive().unlocked()).addAllRewarded(saved.archive().rewarded())
            .addAllOwed(saved.archive().owed()).setScannerNoted(saved.scannerNoted())
            .addAllSurveyed(saved.surveyed());
        saved.sites().forEach((id, site) -> proto.addSites(SiteState.newBuilder()
            .setId(id).setState(site.state().name()).setStripLeft(site.stripLeft())));
        return proto.build();
    }

    /** The saved discoveries; an older save has none. Sites in a state this game does not know are left out. */
    public static Discoveries.Saved fromProto(SaveGame save) {
        if (!save.hasDiscoveries()) return Discoveries.Saved.NONE;
        DiscoveryState proto = save.getDiscoveries();
        Map<String, Site.Saved> sites = new LinkedHashMap<>();
        for (SiteState site : proto.getSitesList()) {
            Site.State state = state(site.getState());
            if (state != null) sites.put(site.getId(), new Site.Saved(state, site.getStripLeft()));
        }
        Archive.Saved archive = new Archive.Saved(List.copyOf(proto.getUnlockedList()),
            List.copyOf(proto.getRewardedList()), List.copyOf(proto.getOwedList()));
        return new Discoveries.Saved(java.util.Collections.unmodifiableMap(sites), archive, proto.getScannerNoted(),
            List.copyOf(proto.getSurveyedList()));
    }

    static Site.State state(String name) {
        try {
            return Site.State.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
