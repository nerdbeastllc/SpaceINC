package spaceinc.story;

import spaceinc.choir.Choir;
import spaceinc.company.Company;
import spaceinc.config.CampaignRules;
import spaceinc.config.CompanyRules;
import spaceinc.config.InductionRules;
import spaceinc.config.MissionRules;
import spaceinc.config.SettlementRules;
import spaceinc.config.DirectiveRules.Ending;
import spaceinc.directive.Relay;
import spaceinc.game.GameState;
import spaceinc.structures.PlayerStructure;
import spaceinc.structures.Settlement;
import spaceinc.structures.Settlements;
import spaceinc.structures.StructureType;

import org.joml.Vector3f;

import java.util.List;

/**
 * What the player does between missions: the sandbox work a rank asks for, the campaigns, the
 * Directive, the eldest, and waiting. It also finds the mission the story will offer next.
 */
final class ArcSandbox {
    /** Frames a campaign gets to be won, or the eldest to be listened to. */
    private static final int PATIENCE = 400;

    final ArcStages stages;
    private final ArcPlayer player;
    private final GameState s;

    ArcSandbox(ArcPlayer player) {
        this.player = player;
        this.s = player.s;
        this.stages = new ArcStages(player, this);
    }

    /** Nothing is on the panel: meets the offer goals of the first mission the story could offer next, or waits. */
    void towardNextOffer() {
        for (MissionRules.Mission m : MissionRules.get().missions()) {
            List<InductionRules.Goal> goals = ArcOffers.reachable(s, player.ending, m);
            if (goals == null) continue;
            goals.forEach(player.goals()::meet);
            return;
        }
        minutes(30);
        player.note("WAIT");
    }

    /** Goals that are about the company, the campaigns or the endings. */
    void meet(InductionRules.Goal g) {
        switch (g.kind()) {
            case CONTRACTS_DONE -> contracts(s.company.contracts.completed() + (int) g.amount());
            case STRUCTURES -> structures((int) g.amount());
            case RANK -> rankUpTo((int) g.amount());
            case RANK_READY -> readyFor((int) g.amount());
            case CAMPAIGN_WON -> win(g.target());
            case ENDING -> {
                chooseEnding();
                minutes(g.amount());
            }
            case ELDEST_DECIDED -> listen();
            case CREDITS -> s.credits = Math.max(s.credits, (int) g.amount());
            case SETTLEMENTS -> {
                if (Settlements.all(s).size() < g.amount()) settle();
            }
            case MISSION_DONE, CHOSEN -> player.note("WAIT FOR " + g.target());
            default -> player.note("CANNOT DO " + g.kind());
        }
    }

    void minutes(double minutes) {
        s.playClock.restore(s.playClock.seconds() + minutes * 60.0 + 1.0);
        player.tick();
    }

    /** The tour is started if it never was, then skipped. */
    void tourOver(String id) {
        Induction tour = s.story.tours.get(id);
        if (tour.isOver()) return;
        s.story.tours.start(s, id);
        tour.skip(s);
        player.note("SKIP TOUR " + id);
    }

    void firstContact() {
        s.combat.threat.firstContactDone = true;
        s.combat.hostiles.clear();
        player.note("FIRST CONTACT");
    }

    /** Ranks earned one at a time, each by meeting its numbers; one that waits for a mission stops here. */
    private void rankUpTo(int rank) {
        for (int next = s.company.rank() + 1; next <= rank; next++) {
            readyFor(next);
            minutes(1);
            if (s.company.rank() < next) return;
        }
    }

    /** The numbers a rank asks for, met by the sandbox work they stand for. */
    private void readyFor(int rank) {
        List<CompanyRules.Rank> ranks = CompanyRules.get().ranks();
        if (rank > ranks.size()) return;
        CompanyRules.Need need = ranks.get(rank - 1).needs().get(0);
        if (s.company.contracts.completed() < need.contracts()) contracts(need.contracts());
        structures(need.structures());
        s.credits = Math.max(s.credits, (int) need.netWorth() + 1);
        if (Settlements.all(s).size() < need.settlements()) settle();
        while (s.company.campaigns.won().size() < need.campaigns()) {
            if (!win(null)) return;
        }
    }

    private void contracts(int completed) {
        Company.Saved now = s.company.saved();
        s.company.restore(new Company.Saved(now.rank(), now.name(), now.livery(), true, completed, now.nextId(), now.contracts()));
        player.note("COMPLETE CONTRACTS TO " + completed);
    }

    private void structures(int built) {
        long have = s.playerStructures.stream().filter(ps -> !ps.proto).count();
        for (long i = have; i < built; i++) {
            PlayerStructure depot = new PlayerStructure("PSTRUCT_ARC_D" + i, s.currentSystemId, StructureType.STORAGE_DEPOT, new Vector3f());
            depot.proto = false;
            s.playerStructures.add(depot);
            player.note("BUILD A STRUCTURE");
        }
    }

    private void settle() {
        PlayerStructure home = new PlayerStructure("PSTRUCT_ARC_S", "TAU_CETI", StructureType.SETTLEMENT, new Vector3f());
        home.proto = false;
        Settlement people = new Settlement("ARC LANDING", true);
        people.mood = SettlementRules.get().mood().start();
        people.timeNeeds(s.playClock.seconds());
        people.nextHourAt = s.playClock.seconds() + 3600.0;
        home.settlement = people;
        home.yields.putAll(people.rules().goods());
        s.playerStructures.add(home);
        player.note("FOUND A SETTLEMENT");
    }

    /**
     * Takes campaigns from the board until this one is won (or, for null, one more is won).
     *
     * @return false if the board had nothing to take
     */
    boolean win(String target) {
        int before = s.company.campaigns.won().size();
        for (int i = 0; i < PATIENCE; i++) {
            if (target == null ? s.company.campaigns.won().size() > before : s.company.campaigns.hasWon(target)) return true;
            if (!campaignStep(target)) return false;
            player.tick();
        }
        player.note("CAMPAIGN NOT WON: " + target);
        return false;
    }

    private boolean campaignStep(String target) {
        CampaignRules.Campaign active = s.company.campaigns.active();
        if (active == null) return accept(target);
        if (s.company.campaigns.atChoice()) {
            String ending = active.endings().get(0).id();
            s.company.campaigns.choose(s, ending);
            player.note("CAMPAIGN " + active.id() + " ENDING " + ending);
        } else {
            stages.drive(s.company.campaigns.current(), false);
        }
        return true;
    }

    private boolean accept(String target) {
        List<CampaignRules.Campaign> offers = s.company.campaigns.offers(s);
        if (offers.isEmpty()) {
            player.note("NO CAMPAIGN ON THE BOARD");
            return false;
        }
        String id = offers.stream().map(CampaignRules.Campaign::id).filter(c -> c.equals(target)).findFirst().orElse(offers.get(0).id());
        s.company.campaigns.accept(s, id);
        player.note("CAMPAIGN " + id);
        return true;
    }

    /** At the relay, the ending this play aims for, chosen in the DIRECTIVE window. */
    private void chooseEnding() {
        if (s.directive.isSettled()) return;
        player.goals().travel("CRAB");
        s.ship.position.set(Relay.position());
        s.directive.hail(s);
        player.tick();
        if (player.ending == Ending.REWRITE) meetTheChoir();
        player.note(s.directive.press(s, player.ending));
        player.note(s.directive.press(s, player.ending));
    }

    /** What REWRITE asks: the Holdouts friendly, a leviathan seen, resin gathered gently. */
    private void meetTheChoir() {
        player.goals().meet(new InductionRules.Goal(GoalKind.STANDING, "HOLDOUTS:FRIENDLY", 0));
        Choir.Saved now = s.choir.saved();
        s.choir.restore(new Choir.Saved(now.fledUntil(), now.divedUntil(), true, Math.max(2, now.gentleResin())));
    }

    /** Beside the eldest at WR-104, until it has decided. */
    private void listen() {
        player.goals().travel("WR104");
        for (int i = 0; i < PATIENCE && !s.directive.eldest.hasDecided(); i++) {
            s.ship.position.set(s.directive.eldest.position()).add(40f, 0f, 0f);
            s.directive.update(s, 5.0);
        }
        player.note("LISTEN TO THE ELDEST");
    }
}
