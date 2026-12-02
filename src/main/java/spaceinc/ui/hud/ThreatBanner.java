package spaceinc.ui.hud;

import spaceinc.combat.hostiles.Tackle;
import spaceinc.combat.threat.DistressCall;
import spaceinc.combat.threat.PendingRaid;
import spaceinc.combat.threat.TributeDemand;
import spaceinc.game.GameState;

/**
 * The banner under the attack warning: that a tackler has the drives scrambled, a tribute
 * demand's countdown, a raid's countdown with the bearing it comes from, or when the
 * Federation patrol will arrive.
 */
public final class ThreatBanner {
    static final float TOP = AttackAlertBanner.TOP + AttackAlertBanner.HEIGHT + 6f;
    static final float HEIGHT = 30f;
    private static final HudOverlay.Rgba RAID_LIT = new HudOverlay.Rgba(0.55f, 0.20f, 0.04f, 0.92f);
    private static final HudOverlay.Rgba RAID_DIM = new HudOverlay.Rgba(0.28f, 0.10f, 0.03f, 0.88f);
    private static final HudOverlay.Rgba PATROL = new HudOverlay.Rgba(0.05f, 0.16f, 0.30f, 0.90f);

    private ThreatBanner() {}

    /** The banner's text, or null when there is nothing to show. */
    public static String text(GameState s) {
        String scrambled = Tackle.refusal(s);
        if (scrambled != null) return scrambled;
        TributeDemand demand = s.combat.threat.demands.get(s.currentSystemId);
        if (demand != null) return demand.text();
        PendingRaid raid = s.combat.threat.pending.get(s.currentSystemId);
        if (raid != null && s.combat.hostiles.isEmpty()) return raid.countdown();
        DistressCall distress = s.combat.threat.distress;
        if (distress != null) return distress.text(s);
        double eta = s.combat.patrol.arrivesIn();
        if (eta >= 0.0) return String.format("FEDERATION PATROL ETA %.0f S", Math.ceil(eta));
        return null;
    }

    static void draw(HudOverlay hud, GameState s) {
        String text = text(s);
        if (text == null) return;
        boolean raid = !text.startsWith("FEDERATION");
        boolean lit = ((int) (s.currentElapsed * 2f)) % 2 == 0;
        HudOverlay.Rgba back = raid ? (lit ? RAID_LIT : RAID_DIM) : PATROL;
        hud.drawRect(AttackAlertBanner.LEFT, TOP, AttackAlertBanner.WIDTH, HEIGHT, back);
        hud.drawText(AttackAlertBanner.LEFT + 16, TOP + 9, 1.55f, text, raid ? HudOverlay.GOLD : HudOverlay.CYAN);
    }
}
