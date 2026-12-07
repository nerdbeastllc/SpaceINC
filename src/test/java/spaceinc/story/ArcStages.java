package spaceinc.story;

import spaceinc.company.ContractStations;
import spaceinc.config.CampaignRules;
import spaceinc.config.StationRules;
import spaceinc.game.GameState;
import spaceinc.testsupport.TestGames;

/** Does a campaign stage, for a mission or a campaign, as a player would: there, and done by the event it counts. */
final class ArcStages {
    private final ArcPlayer player;
    private final ArcSandbox sandbox;
    private final GameState s;

    ArcStages(ArcPlayer player, ArcSandbox sandbox) {
        this.player = player;
        this.sandbox = sandbox;
        this.s = player.s;
    }

    /** One go at the stage; called again each frame until it is done. */
    void drive(CampaignRules.Stage stage, boolean forMission) {
        if (stage.kind() == CampaignRules.Kind.DELIVER) {
            deliver(stage, forMission);
            return;
        }
        player.goals().travel(stage.system());
        switch (stage.kind()) {
            case KILL -> repeat(stage, StoryEvent.HOSTILE_KILLED, stage.faction());
            case SURVEY -> repeat(stage, StoryEvent.BODY_SURVEYED, null);
            case OUTPOST -> repeat(stage, StoryEvent.OUTPOST_DESTROYED, stage.faction());
            case HOLD -> holdOff(stage);
            default -> player.note("CANNOT DO STAGE " + stage.kind());
        }
    }

    private void repeat(CampaignRules.Stage stage, StoryEvent event, String subject) {
        for (int i = 0; i < Math.max(1, stage.count()); i++) StoryEvents.raise(s, event, subject);
        player.note(stage.kind() + " " + stage.system() + " x" + stage.count());
    }

    /** One raid called by the stage, arrived and driven off; then the gap before the next passes. */
    private void holdOff(CampaignRules.Stage stage) {
        player.tick();
        s.combat.threat.pending.remove(s.currentSystemId);
        player.tick();
        StoryEvents.raise(s, StoryEvent.ENCOUNTER_ENDED, stage.faction());
        player.tick();
        sandbox.minutes(60);
        player.note("HOLD " + stage.system() + " AGAINST A RAID");
    }

    /** A station's system: from the station rules, or for a core market, its id (PROCYON_MARKET is at PROCYON). */
    private static String systemOf(String stationId) {
        StationRules.Station station = StationRules.get().stations().get(stationId);
        if (station != null && station.systemId() != null) return station.systemId();
        return stationId.substring(0, stationId.lastIndexOf('_'));
    }

    /** The goods bought and carried to the stage's station, and handed in. */
    private void deliver(CampaignRules.Stage stage, boolean forMission) {
        player.goals().travel(systemOf(stage.station()));
        TestGames.give(s.ship.inventory, stage.item(), stage.count());
        s.ship.position.set(ContractStations.here(s, stage.station()).position);
        String said = forMission ? s.story.missions.deliver(s) : s.company.campaigns.deliver(s);
        player.note("DELIVER " + stage.item() + " AT " + stage.station() + ": " + said);
    }
}
