package spaceinc.save;

import spaceinc.company.Campaigns;
import spaceinc.proto.CompanyState;
import spaceinc.proto.SaveGame;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The company's campaigns through a save and back. */
class CampaignSavesTest {
    @Test
    void aCampaignComesBackAsItWas() {
        Campaigns.Saved saved = new Campaigns.Saved("LANTERN", 4, 0, "WAR", List.of("RIGEL_LINE"),
            List.of("LANTERN", "RIGEL_LINE"), 1234.5);

        CompanyState company = CampaignSaves.addTo(CompanyState.getDefaultInstance(), saved);

        assertEquals(saved, CampaignSaves.fromProto(SaveGame.newBuilder().setCompany(company).build()));
    }

    @Test
    void anOlderSaveHasNoCampaign() {
        SaveGame old = SaveGame.newBuilder().setCompany(CompanyState.getDefaultInstance()).build();

        assertEquals(Campaigns.Saved.NONE, CampaignSaves.fromProto(old));
    }
}
