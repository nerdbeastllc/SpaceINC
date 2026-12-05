package spaceinc.company;

import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.structures.Goods;

/**
 * One campaign stage run on its own, for a story mission: kills, an outpost, a survey, a delivery
 * or raids held off count toward it exactly as they do in a campaign.
 */
public final class StageRun {
    private final CampaignRules.Stage stage;
    private int progress;
    private final CampaignHold hold = new CampaignHold();

    /** A stage begun, or picked up from a save with what it had done and when its next raid may come. */
    public StageRun(CampaignRules.Stage stage, int progress, double nextRaidAt) {
        this.stage = stage;
        this.progress = Math.max(0, progress);
        hold.restore(new CampaignHold.Saved(nextRaidAt));
    }

    public int progress() {
        return progress;
    }

    public double nextRaidAt() {
        return hold.saved().nextRaidAt();
    }

    public boolean isDone() {
        return progress >= stage.count();
    }

    public boolean isDelivery() {
        return stage.kind() == CampaignRules.Kind.DELIVER;
    }

    /** "SURVEY THE FOUNDRY'S RUINS · 1 / 2", as a campaign stage reads. */
    public String objective() {
        return CampaignStages.objective(stage, progress);
    }

    /** Something the story heard. @return true if it counted toward the stage */
    public boolean heard(GameState s, StoryEvent event, String subject) {
        if (isDone() || !CampaignStages.counts(s, stage, new CampaignStages.Heard(event, subject), hold)) return false;
        if (stage.kind() == CampaignRules.Kind.OUTPOST) s.combat.outposts.neverRebuild(stage.system());
        if (stage.kind() == CampaignRules.Kind.HOLD) hold.drivenOff(s);
        progress++;
        return true;
    }

    /**
     * Once a second or so: a HOLD stage calls its raids. A SURVEY stage in a system with nothing left
     * to survey or identify, or an OUTPOST stage in a system whose outpost is already gone, counts as
     * done once the ship is there, so a story never waits on what the player already did.
     */
    public void update(GameState s) {
        if (isDone()) return;
        if (stage.kind() == CampaignRules.Kind.HOLD) hold.update(s, stage);
        if (alreadyDone(s)) progress = stage.count();
    }

    private boolean alreadyDone(GameState s) {
        return switch (stage.kind()) {
            case SURVEY -> nothingLeftToSurvey(s);
            case OUTPOST -> stage.system().equals(s.currentSystemId) && s.combat.outposts.heldBy(s) == null;
            default -> false;
        };
    }

    private boolean nothingLeftToSurvey(GameState s) {
        String system = stage.system();
        return system.equals(s.currentSystemId) && s.discoveries.toSurvey(java.util.List.of(system)).isEmpty();
    }

    /** True if the ship can hand in toward a DELIVER stage: it is one, and the ship is at its station. */
    public boolean canDeliver(GameState s) {
        return isDelivery() && !isDone() && ContractStations.inRange(s, stage.station());
    }

    /** Hands in what the hold has toward a DELIVER stage, at its station. @return what the status line says */
    public String deliver(GameState s) {
        if (!isDelivery()) return "NOTHING TO DELIVER";
        if (!ContractStations.inRange(s, stage.station())) return ContractStations.tooFar(stage.station());
        int moved = Goods.take(s.ship.inventory, stage.item(), stage.count() - progress);
        if (moved == 0) return "NO " + Contract.itemName(stage.item()) + " IN THE HOLD";
        progress += moved;
        return "DELIVERED: " + objective();
    }

    /** Credits the stage pays when it is done. */
    public int pay() {
        return stage.pay();
    }
}
