package spaceinc.company;

import spaceinc.config.CombatRules;
import spaceinc.config.FrontierRules;
import spaceinc.config.HostileRules;
import spaceinc.game.GameState;
import spaceinc.wells.PlayerGates;
import spaceinc.world.GalaxyMap;
import spaceinc.world.StarSystem;

import java.util.ArrayList;
import java.util.List;

/** Where a board is, as contracts care about it: its system, who raids there and where deliveries may go. */
final class ContractPlaces {
    private ContractPlaces() {}

    /** The place of a Trade Exchange, from its id. */
    static ContractMaker.Place of(GameState s, String stationId) {
        String systemId = stationId.replaceFirst("_MARKET$", "");
        GalaxyMap.SystemNode node = s.galaxyMap.findById(systemId);
        int tier = CombatRules.get().tierOf(node);
        List<String> destinations = new ArrayList<>();
        destinations.add(systemId);
        List<String> links = PlayerGates.links(s, systemId);
        for (String link : links) {
            GalaxyMap.SystemNode linked = s.galaxyMap.findById(link);
            if (linked != null && linked.isCoreFederation == node.isCoreFederation) destinations.add(link);
        }
        boolean outpost = tier >= FrontierRules.get().outpost().fromTier();
        List<String> nearby = new ArrayList<>(List.of(systemId));
        nearby.addAll(links);
        return new ContractMaker.Place(stationId, systemId, node.isCoreFederation, List.copyOf(destinations),
            HostileRules.get().factionsIn(tier), outpost, s.discoveries.toSurvey(nearby),
            s.discoveries.sites.holdsDataCore(), convoyTo(s, stationId, node));
    }

    /** Where a convoy from this station may go: the other stations here (if the ship is here), and its gates. */
    static List<String> convoyTo(GameState s, String stationId, GalaxyMap.SystemNode node) {
        List<String> to = new ArrayList<>();
        if (node.id.equals(s.currentSystemId)) {
            for (StarSystem.MarketStation st : s.starSystem.marketStations) {
                if (!st.id.equals(stationId)) to.add(st.id);
            }
        }
        for (String link : PlayerGates.links(s, node.id)) to.add(Contract.GATE + link);
        return List.copyOf(to);
    }
}
