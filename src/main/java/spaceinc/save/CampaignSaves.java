package spaceinc.save;

import spaceinc.company.Campaigns;
import spaceinc.proto.CampaignState;
import spaceinc.proto.CompanyState;
import spaceinc.proto.SaveGame;

import java.util.List;

/** Turns the company's campaigns to and from a save; a save made before campaigns has none. */
public final class CampaignSaves {
    private CampaignSaves() {}

    /** The company as saved, with its campaigns added. */
    public static CompanyState addTo(CompanyState company, Campaigns.Saved campaigns) {
        CampaignState proto = CampaignState.newBuilder()
            .setActive(campaigns.active()).setStage(campaigns.stage()).setProgress(campaigns.progress())
            .setEnding(campaigns.ending()).addAllWon(campaigns.won()).addAllOffered(campaigns.offered())
            .setNextRaidAt(campaigns.nextRaidAt()).build();
        return company.toBuilder().setCampaign(proto).build();
    }

    public static Campaigns.Saved fromProto(SaveGame save) {
        if (!save.getCompany().hasCampaign()) return Campaigns.Saved.NONE;
        CampaignState c = save.getCompany().getCampaign();
        return new Campaigns.Saved(c.getActive(), c.getStage(), c.getProgress(), c.getEnding(), List.copyOf(c.getWonList()),
            List.copyOf(c.getOfferedList()), c.getNextRaidAt());
    }
}
