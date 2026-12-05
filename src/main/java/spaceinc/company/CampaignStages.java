package spaceinc.company;

import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;

/** What counts toward a campaign stage, and how a stage reads on the HUD. */
final class CampaignStages {
    private CampaignStages() {}

    /** Something the story heard, and what it was about. */
    record Heard(StoryEvent event, String subject) {}

    /** True if what was heard, in the current system, counts toward this stage. */
    static boolean counts(GameState s, CampaignRules.Stage stage, Heard heard, CampaignHold hold) {
        if (!stage.system().equals(s.currentSystemId)) return false;
        return switch (stage.kind()) {
            case KILL -> heard.event() == StoryEvent.HOSTILE_KILLED && stage.faction().equals(heard.subject());
            case OUTPOST -> heard.event() == StoryEvent.OUTPOST_DESTROYED;
            case SURVEY -> heard.event() == StoryEvent.BODY_SURVEYED || heard.event() == StoryEvent.SITE_FOUND;
            case HOLD -> heard.event() == StoryEvent.ENCOUNTER_ENDED && stage.faction().equals(heard.subject())
                && hold.raidArrived(s, stage);
            case DELIVER -> false;
        };
    }

    /** "BREAK THE ALDEBARAN TOLL · 1 / 4", or "... · RAIDS 1 / 2" for a HOLD stage; empty for no stage. */
    static String objective(CampaignRules.Stage stage, int progress) {
        if (stage == null) return "";
        if (stage.kind() == CampaignRules.Kind.OUTPOST) return stage.text();
        String unit = stage.kind() == CampaignRules.Kind.HOLD ? "RAIDS " : "";
        return stage.text() + " · " + unit + progress + " / " + stage.count();
    }
}
