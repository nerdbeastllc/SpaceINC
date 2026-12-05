package spaceinc.ui.company;

import spaceinc.company.Campaigns;
import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.StoryWindowState;
import spaceinc.ui.story.TextWrap;

import java.util.List;
import java.util.Locale;

/**
 * The contracts window's campaign section: the campaigns on offer, or the one held with its stages,
 * its ABANDON button, a DELIVER button for a delivery stage, and its endings when one must be chosen.
 */
final class CampaignSection {
    /** {@link StoryWindowState#abandonArmed} while the campaign's ABANDON button waits for a second click. */
    static final int ARMED = -1;
    private static final float TEXT = 1.25f;

    private CampaignSection() {}

    static void add(Page page, GameState s) {
        Campaigns campaigns = s.company.campaigns;
        if (campaigns.active() != null) {
            held(page, s, campaigns);
            return;
        }
        List<CampaignRules.Campaign> offers = campaigns.offers(s);
        if (offers.isEmpty()) return;
        page.text("CAMPAIGNS · ONE AT A TIME, NO DEADLINE", 1.35f, HudOverlay.CYAN);
        for (CampaignRules.Campaign c : offers) offer(page, c);
        page.gap(Page.GAP);
    }

    private static void offer(Page page, CampaignRules.Campaign c) {
        page.button(0, "ACCEPT", HudOverlay.GREEN, s -> s.setStatus(s.company.campaigns.accept(s, c.id())));
        page.text(c.name() + " · AGAINST THE " + c.against(), TEXT, HudOverlay.GOLD);
        page.text(String.format(Locale.ROOT, "%d STAGES · PAY %,d CR AT THE END, MORE PER STAGE", c.stages().size(), c.pay()),
            TEXT, HudOverlay.WHITE);
        wrap(page, "\"" + c.brief() + "\"");
        page.gap(4f);
    }

    private static void held(Page page, GameState s, Campaigns campaigns) {
        CampaignRules.Campaign c = campaigns.active();
        boolean armed = s.storyWindows.abandonArmed == ARMED;
        page.button(0, armed ? "SURE? CLICK AGAIN" : "ABANDON", armed ? HudOverlay.GOLD : HudOverlay.MUTED, CampaignSection::abandon);
        CampaignRules.Stage now = campaigns.current();
        if (now != null && now.kind() == CampaignRules.Kind.DELIVER) {
            page.button(1, "DELIVER", HudOverlay.GREEN, w -> w.setStatus(w.company.campaigns.deliver(w)));
        }
        page.text("CAMPAIGN · " + c.name(), 1.35f, HudOverlay.CYAN);
        List<CampaignRules.Stage> stages = campaigns.stages();
        for (int i = 0; i < stages.size(); i++) page.text(stageLine(campaigns, stages.get(i), i), TEXT, stageColour(campaigns, i));
        if (campaigns.atChoice()) endings(page, c);
        page.gap(Page.GAP);
    }

    static String stageLine(Campaigns campaigns, CampaignRules.Stage stage, int index) {
        if (index < campaigns.stageNumber()) return "DONE · " + stage.text();
        if (index == campaigns.stageNumber()) return "NOW · " + campaigns.objective() + " · " + stage.system();
        return "LATER · " + stage.text();
    }

    private static HudOverlay.Rgba stageColour(Campaigns campaigns, int index) {
        if (index < campaigns.stageNumber()) return HudOverlay.MUTED;
        return index == campaigns.stageNumber() ? HudOverlay.WHITE : HudOverlay.MUTED;
    }

    private static void endings(Page page, CampaignRules.Campaign c) {
        page.gap(4f).text("HOW DOES IT END?", TEXT, HudOverlay.GOLD);
        for (CampaignRules.Ending e : c.endings()) {
            page.button(0, e.label(), HudOverlay.GOLD, s -> s.setStatus(s.company.campaigns.choose(s, e.id())));
            wrap(page, e.label() + ": " + e.text());
        }
    }

    private static void wrap(Page page, String text) {
        for (String line : TextWrap.lines(text, page.chars(1.15f, true))) page.text(line, 1.15f, HudOverlay.MUTED);
    }

    private static void abandon(GameState s) {
        StoryWindowState w = s.storyWindows;
        if (w.abandonArmed != ARMED) {
            w.abandonArmed = ARMED;
            return;
        }
        w.abandonArmed = 0;
        s.company.campaigns.abandon(s);
    }
}
