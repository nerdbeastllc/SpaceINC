package spaceinc.config;

import spaceinc.world.StarSystem;
import spaceinc.world.StarSystemConfig;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/choir.yaml: what it sets out, and that its leviathans live in gas giants that exist. */
class ChoirConfigLoaderTest {
    private final ChoirRules rules = ChoirRules.get();

    @Test
    void resinIsAGoodSiriusWants() {
        assertEquals("CHOIR_RESIN", rules.resin());
        assertTrue(StationRules.get().wants("SIRIUS_MARKET", ItemCatalog.get().items.get(rules.resin())));
    }

    @Test
    void herdsGrazeMostlyInTheOuterTiers() {
        ChoirRules.Herding herding = rules.drifters().herding();
        assertEquals(0.0, herding.chance(1));
        assertTrue(herding.chance(3) > herding.chance(2));
        assertTrue(herding.fewest() >= 3 && herding.most() <= 6);
    }

    @Test
    void everyLeviathanLivesInAGasGiant() {
        assertEquals(List.of("BETELGEUSE", "RIGEL", "WR104"), rules.leviathans().homes().stream().map(ChoirRules.Home::system).toList());
        for (ChoirRules.Home home : rules.leviathans().homes()) {
            StarSystem.Planet world = StarSystemConfig.loadSystemPlanets(home.system()).stream()
                .filter(p -> p.name.equals(home.planet())).findFirst().orElseThrow();
            assertEquals("GAS GIANT", world.getCategory(), home.planet());
        }
    }

    @Test
    void hurtingALeviathanCostsMoreThanKillingADrifter() {
        ChoirRules.Hurt hurt = rules.leviathans().hurt();
        double sheds = (1.0 - hurt.diveBelow()) * rules.leviathans().body().hull() / hurt.damage();
        double leviathan = hurt.cost().standing().get("HOLDOUTS") * Math.floor(sheds);
        assertTrue(leviathan < rules.drifters().kill().standing().get("HOLDOUTS"));
    }
}
