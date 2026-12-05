package spaceinc.company;

import spaceinc.config.CampaignRules;
import spaceinc.game.GameState;
import spaceinc.story.StoryEvent;
import spaceinc.story.StoryEvents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The company's campaigns: those on offer from its rank, the one it holds and how far it has got,
 * and those it has won. A campaign's stages have no deadline; the last may wait on a choice of ending.
 */
public final class Campaigns {
    private final CampaignRules rules;
    private CampaignRules.Campaign active;
    private int stage;
    private int progress;
    /** The ending chosen, or null before the choice. */
    private String ending;
    /** Campaigns won, as their id, with ":" and the ending's id if they had a choice. */
    private final List<String> won = new ArrayList<>();
    /** Campaigns whose offer has been made on comms. */
    private final Set<String> offered = new LinkedHashSet<>();
    final CampaignHold hold = new CampaignHold();

    /** What a save keeps. */
    public record Saved(String active, int stage, int progress, String ending, List<String> won, List<String> offered,
                        double nextRaidAt) {
        public static final Saved NONE = new Saved("", 0, 0, "", List.of(), List.of(), -1.0);
    }

    public Campaigns(CampaignRules rules) {
        this.rules = rules;
    }

    public Saved saved() {
        return new Saved(active == null ? "" : active.id(), stage, progress, ending == null ? "" : ending,
            List.copyOf(won), List.copyOf(offered), hold.saved().nextRaidAt());
    }

    public void restore(Saved saved) {
        active = rules.campaign(saved.active());
        stage = active == null ? 0 : saved.stage();
        progress = active == null ? 0 : saved.progress();
        ending = active == null || saved.ending().isEmpty() ? null : saved.ending();
        won.clear();
        won.addAll(saved.won());
        offered.clear();
        offered.addAll(saved.offered());
        hold.restore(active == null ? CampaignHold.Saved.NONE : new CampaignHold.Saved(saved.nextRaidAt()));
    }

    /** The campaign held, or null. */
    public CampaignRules.Campaign active() {
        return active;
    }

    public int progress() {
        return progress;
    }

    public int stageNumber() {
        return stage;
    }

    public List<String> won() {
        return Collections.unmodifiableList(won);
    }

    /** True if this campaign has been won, by any ending. */
    public boolean hasWon(String id) {
        return won.stream().anyMatch(w -> w.equals(id) || w.startsWith(id + ":"));
    }

    /** Every stage of the campaign held: its own, then its chosen ending's. */
    public List<CampaignRules.Stage> stages() {
        if (active == null) return List.of();
        List<CampaignRules.Stage> all = new ArrayList<>(active.stages());
        CampaignRules.Ending chosen = ending == null ? null : active.ending(ending);
        if (chosen != null) all.addAll(chosen.stages());
        return all;
    }

    /** The stage under way, or null when none is (no campaign held, or one waiting on its choice). */
    public CampaignRules.Stage current() {
        List<CampaignRules.Stage> all = stages();
        return stage < all.size() ? all.get(stage) : null;
    }

    /** The stage under way for the HUD, as "BREAK THE ALDEBARAN TOLL · 1 / 4"; empty when none is. */
    public String objective() {
        return CampaignStages.objective(current(), progress);
    }

    /** True while the campaign held waits for the player to choose how it ends. */
    public boolean atChoice() {
        return active != null && current() == null && ending == null && !active.endings().isEmpty();
    }

    /** The campaigns the company can take on now. */
    public List<CampaignRules.Campaign> offers(GameState s) {
        if (active != null || s.company.rank() < rules.rank()) return List.of();
        return rules.campaigns().stream().filter(c -> !hasWon(c.id()) && c.requires().stream().allMatch(this::hasWon)).toList();
    }

    /** Takes on a campaign. @return what the status line says */
    public String accept(GameState s, String id) {
        CampaignRules.Campaign campaign = rules.campaign(id);
        if (campaign == null || !offers(s).contains(campaign)) {
            return active != null ? "THE COMPANY IS ALREADY ON A CAMPAIGN" : "THAT CAMPAIGN IS NOT ON OFFER";
        }
        active = campaign;
        stage = 0;
        progress = 0;
        ending = null;
        hold.reset();
        StoryEvents.raise(s, StoryEvent.CAMPAIGN_ACCEPTED, id);
        StoryEvents.raise(s, StoryEvent.CAMPAIGN_STAGE_STARTED, id + "_1");
        return "CAMPAIGN ACCEPTED: " + campaign.name() + " · " + CampaignStages.objective(current(), 0);
    }

    /** Gives up the campaign held, at a cost in standing with whoever asked for it. */
    public void abandon(GameState s) {
        if (active == null) return;
        String id = active.id();
        StoryEvents.standing(s, active.poster(), -rules.abandonStanding());
        s.setStatus("CAMPAIGN ABANDONED: " + active.name());
        active = null;
        hold.reset();
        StoryEvents.raise(s, StoryEvent.CAMPAIGN_ABANDONED, id);
    }

    /** Chooses how the campaign held ends, paying what that ending costs. @return what the status line says */
    public String choose(GameState s, String endingId) {
        CampaignRules.Ending chosen = atChoice() ? active.ending(endingId) : null;
        if (chosen == null) return "THERE IS NOTHING TO CHOOSE";
        if (s.credits < chosen.cost()) return String.format("%s NEEDS %,d CR", chosen.label(), chosen.cost());
        s.credits -= chosen.cost();
        ending = endingId;
        if (current() == null) return finish(s);
        startStage(s);
        return active.name() + ": " + chosen.label() + " · " + CampaignStages.objective(current(), 0);
    }

    /** Once a second or so: offers are made on comms, and a HOLD stage calls its raids. */
    public void update(GameState s) {
        offer(s);
        CampaignRules.Stage now = current();
        if (now != null && now.kind() == CampaignRules.Kind.HOLD) hold.update(s, now);
    }

    private void offer(GameState s) {
        for (CampaignRules.Campaign c : offers(s)) {
            if (!offered.add(c.id())) continue;
            s.setStatus("CAMPAIGN OFFERED: " + c.name() + " - SEE CONTRACTS (H)");
            StoryEvents.raise(s, StoryEvent.CAMPAIGN_OFFERED, c.id());
            return;
        }
    }

    /** A kill, an outpost destroyed, a survey or a raid driven off counts toward the stage it meets. */
    public void heard(GameState s, StoryEvent event, String subject) {
        CampaignRules.Stage now = current();
        if (now == null || !CampaignStages.counts(s, now, new CampaignStages.Heard(event, subject), hold)) return;
        if (now.kind() == CampaignRules.Kind.OUTPOST) s.combat.outposts.neverRebuild(now.system());
        if (now.kind() == CampaignRules.Kind.HOLD) hold.drivenOff(s);
        advance(s, 1);
    }

    /** Hands in what the hold has toward a DELIVER stage, at its station. @return what the status line says */
    public String deliver(GameState s) {
        CampaignRules.Stage now = current();
        if (now == null || now.kind() != CampaignRules.Kind.DELIVER) return "NOTHING TO DELIVER";
        if (!ContractStations.inRange(s, now.station())) return ContractStations.tooFar(now.station());
        int moved = spaceinc.structures.Goods.take(s.ship.inventory, now.item(), now.count() - progress);
        if (moved == 0) return "NO " + Contract.itemName(now.item()) + " IN THE HOLD";
        advance(s, moved);
        return s.statusMsg;
    }

    private void advance(GameState s, int by) {
        CampaignRules.Stage now = current();
        progress += by;
        if (progress < now.count()) {
            s.setStatus("CAMPAIGN: " + CampaignStages.objective(now, progress));
            return;
        }
        s.credits += now.pay();
        stage++;
        progress = 0;
        hold.reset();
        StoryEvents.raise(s, StoryEvent.CAMPAIGN_STAGE, active.id());
        if (current() != null) {
            startStage(s);
        } else if (atChoice()) {
            s.setStatus(active.name() + ": CHOOSE HOW IT ENDS IN THE CONTRACTS WINDOW (H)");
            StoryEvents.raise(s, StoryEvent.CAMPAIGN_CHOICE, active.id());
        } else {
            s.setStatus(finish(s));
        }
    }

    private void startStage(GameState s) {
        CampaignRules.Stage next = current();
        String said = next.message().isEmpty() ? "" : " · " + next.message();
        s.setStatus("CAMPAIGN STAGE " + (stage + 1) + ": " + next.text() + said);
        StoryEvents.raise(s, StoryEvent.CAMPAIGN_STAGE_STARTED, active.id() + "_" + (stage + 1));
    }

    private String finish(GameState s) {
        CampaignRules.Campaign done = active;
        CampaignRules.Ending chosen = ending == null ? null : done.ending(ending);
        String said = CampaignEnd.apply(s, done, chosen);
        won.add(chosen == null ? done.id() : done.id() + ":" + chosen.id());
        active = null;
        ending = null;
        hold.reset();
        StoryEvents.raise(s, StoryEvent.CAMPAIGN_WON, chosen == null ? done.id() : done.id() + "_" + chosen.id());
        return said;
    }
}
