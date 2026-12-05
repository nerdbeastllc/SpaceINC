package spaceinc.ui.discovery;

import spaceinc.config.BodyRules;
import spaceinc.discovery.Discoveries;
import spaceinc.discovery.SurveyScan;
import spaceinc.game.GameState;
import spaceinc.game.TargetInfo;
import spaceinc.ui.hud.HudOverlay;
import spaceinc.ui.story.TextWrap;
import spaceinc.world.Bodies;

import java.util.List;
import java.util.Locale;

/** The foot of a planet's or moon's target card: what a survey found, or how to survey it. */
public final class BodyCard {
    /** The space the section takes below the ores. */
    public static final float HEIGHT = 72f;
    static final float CARD_X_MARGIN = 18f;
    static final float CARD_WIDTH = 590f;
    static final float LINE = 20f;
    static final float TEXT = 1.3f;
    static final int WRAP = 70;

    private BodyCard() {}

    /** The three lines the section shows. */
    static List<String> lines(GameState s, Bodies.Body body) {
        Discoveries d = s.discoveries;
        if (d.surveys.isSurveyed(s.currentSystemId, body.name())) {
            BodyRules.Profile p = d.surveys.profile(s.currentSystemId, body);
            List<String> about = TextWrap.lines(p.description().toUpperCase(Locale.ROOT), WRAP);
            return List.of("SURVEYED · " + p.habitability(), about.get(0), about.size() > 1 ? about.get(1) : "");
        }
        BodyRules.Survey survey = d.surveys.rules.survey();
        return List.of(String.format("UNSURVEYED · HOLD V WITHIN %.0f KM TO SURVEY", body.radius() + SurveyScan.range(s, d.rules)),
            String.format("THE BUREAU PAYS %,d CR FOR THE DATA, %,d CR FOR A HABITABLE WORLD", survey.pay(), survey.habitablePay()), "");
    }

    /** @param top where the section starts, below the ores and any ASSIGN DRONES row */
    public static void draw(HudOverlay hud, GameState s, TargetInfo sel, float top) {
        Bodies.Body body = Bodies.find(s.starSystem, sel.name);
        if (body == null) return;
        float x = s.winWidth - CARD_WIDTH - CARD_X_MARGIN + 14f;
        List<String> lines = lines(s, body);
        boolean surveyed = s.discoveries.surveys.isSurveyed(s.currentSystemId, body.name());
        hud.drawText(x, top, TEXT, lines.get(0), surveyed ? HudOverlay.GREEN : HudOverlay.GOLD);
        hud.drawText(x, top + LINE, TEXT, lines.get(1), HudOverlay.MUTED);
        hud.drawText(x, top + 2 * LINE, TEXT, lines.get(2), HudOverlay.MUTED);
    }
}
