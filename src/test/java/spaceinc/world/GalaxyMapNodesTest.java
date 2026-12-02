package spaceinc.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The systems of the galaxy and the gates between them. */
class GalaxyMapNodesTest {
    private final GalaxyMap map = new GalaxyMap();

    @Test
    void sixteenSystemsHaveDistinctIdsNamesAndPlaces() {
        assertEquals(16, map.systems.size());
        assertEquals(16, map.systems.stream().map(n -> n.id).distinct().count());
        assertEquals(16, map.systems.stream().map(n -> n.name).distinct().count());
        assertEquals(16, map.systems.stream().map(n -> n.mapX + "," + n.mapY).distinct().count());
    }

    @Test
    void everyStarTypeAppearsOnTheMap() {
        assertEquals(Arrays.stream(StarSystem.StarType.values()).collect(Collectors.toSet()),
            map.systems.stream().map(n -> n.starType).collect(Collectors.toSet()));
    }

    @Test
    void theCoreIsTheFourFederationSystems() {
        List<String> core = map.systems.stream().filter(n -> n.isCoreFederation).map(n -> n.id).toList();

        assertEquals(List.of("SOL", "CENTAURI", "SIRIUS", "PROCYON"), core);
    }

    @Test
    void gatesLinkOnlyCoreSystemsAndEveryGateHasAWayBack() {
        for (GalaxyMap.SystemNode node : map.systems) {
            assertTrue(node.isCoreFederation || node.gateLinks.isEmpty(), node.id);
            for (String link : node.gateLinks) {
                GalaxyMap.SystemNode other = map.findById(link);
                assertEquals(link, other.id);
                assertTrue(other.gateLinks.contains(node.id), other.id + " has no gate back to " + node.id);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"SOL", "VEGA", "EPSILON"})
    void systemsAreFoundById(String id) {
        assertEquals(id, map.findById(id).id);
    }
}
