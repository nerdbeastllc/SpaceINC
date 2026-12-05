package spaceinc.config;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** config/campaigns.yaml, as the game reads it. */
class CampaignConfigLoaderTest {
    private final CampaignRules rules = CampaignRules.get();

    @Test
    void threeCampaignsOpenFromRankFour() {
        assertEquals(4, rules.rank());
        assertEquals(3, rules.campaigns().size());
        assertNull(rules.campaign("NO_SUCH"));
    }

    @Test
    void lanternEndsInWarOrADeal() {
        CampaignRules.Campaign lantern = rules.campaign("LANTERN");

        assertEquals("HOLDOUTS", lantern.poster());
        assertEquals("SYNDICATE", lantern.against());
        assertEquals(4, lantern.stages().size());
        assertEquals(CampaignRules.Kind.HOLD, lantern.stages().get(1).kind());
        assertEquals(1, lantern.stages().get(2).count(), "an outpost stage is one outpost");
        CampaignRules.Ending war = lantern.ending("WAR");
        CampaignRules.Ending deal = lantern.ending("DEAL");
        assertEquals(1, war.stages().size());
        assertEquals(0, war.cost());
        assertTrue(deal.stages().isEmpty());
        assertTrue(deal.cost() > 0);
        assertTrue(deal.outcome().withdraw().get("SYNDICATE").contains("EPSILON"));
    }

    @Test
    void aDeliveryStageIsInItsStationsSystem() {
        CampaignRules.Stage deliver = rules.campaign("RIGEL_LINE").stages().stream()
            .filter(st -> st.kind() == CampaignRules.Kind.DELIVER).findFirst().orElseThrow();

        assertEquals("CENTAURI_MARKET", deliver.station());
        assertEquals("CENTAURI", deliver.system());
        assertEquals("VOID_CORE", deliver.item());
    }

    @Test
    void theVoidDropsItsCores() {
        assertEquals("VOID_CORE", rules.drops().get("VOID").item());
    }

    @Test
    void anUnknownStageKindIsRejected() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
            () -> CampaignConfigLoader.load("/config/campaigns-bad-kind.yaml"));
        assertTrue(e.getMessage().contains("ESCORT"), e.getMessage());
    }

    @Test
    void theFoundryWaitsForTheRigelLine() {
        CampaignRules.Campaign foundry = rules.campaign("FOUNDRY");

        assertEquals(List.of("RIGEL_LINE"), foundry.requires());
        assertEquals("VOID", foundry.against());
        assertEquals(5, foundry.stages().size());
        assertTrue(rules.campaign("LANTERN").requires().isEmpty());
    }

    @Test
    void anUnknownRequiredCampaignIsRejected() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
            () -> CampaignConfigLoader.load("/config/campaigns-bad-requires.yaml"));
        assertTrue(e.getMessage().contains("NO_SUCH"), e.getMessage());
    }
}
