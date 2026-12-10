package spaceinc.ui.story;

import spaceinc.directive.Directive;
import spaceinc.directive.RewriteConditions;
import spaceinc.game.GameState;
import spaceinc.ui.WindowRect;
import spaceinc.ui.hud.HudOverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * Between THE CODES and the ending, where the objective panel sits while no tour or mission has it:
 * where the choice is made, and what Rewrite still needs, condition by condition.
 */
final class DirectivePanel {
    static final String TITLE = "THE DIRECTIVE";
    static final String WHERE = "HAIL THE RELAY AT THE CRAB PULSAR TO CHOOSE AN ENDING";
    static final String CODES = "THE_CODES";
    private static final float PAD = 12f;
    private static final float HEADER = 24f;
    private static final float LINE = 16f;
    private static final float TEXT = 1.35f;
    private static final String SPEAKER = "LEDGER";

    private DirectivePanel() {}

    /** True from THE CODES done until an ending is chosen, in a STORY game. */
    static boolean shown(GameState s) {
        Directive d = s.directive;
        return s.mode.hasStory() && !d.isSettled() && s.story.missions.isDone(CODES);
    }

    static void draw(HudOverlay hud, GameState s) {
        List<String> lines = lines(s);
        WindowRect panel = panel(lines.size());
        hud.drawRect(panel.x(), panel.y(), panel.width(), panel.height(), new HudOverlay.Rgba(0.03f, 0.05f, 0.09f, 0.88f));
        hud.drawRect(panel.x(), panel.y(), 4f, panel.height(), SpeakerStyle.color(SPEAKER, 1f));
        hud.drawText(ObjectivePanel.X + PAD + 4f, ObjectivePanel.TOP + PAD, 1.5f, TITLE, SpeakerStyle.color(SPEAKER, 1f));
        float at = ObjectivePanel.TOP + PAD + HEADER;
        for (String line : lines) {
            hud.drawText(ObjectivePanel.X + PAD + 4f, at, TEXT, line, HudOverlay.WHITE);
            at += LINE;
        }
    }

    /** Where the space under the panel starts. */
    static float bottom(GameState s) {
        return ObjectivePanel.TOP + panel(lines(s).size()).height() + 8f;
    }

    /** What the panel says: where to choose, then each of Rewrite's conditions, met or not. */
    static List<String> lines(GameState s) {
        List<String> lines = new ArrayList<>(TextWrap.lines(WHERE, ObjectivePanel.lineChars()));
        lines.add("REWRITE NEEDS:");
        for (RewriteConditions.Condition c : RewriteConditions.of(s, s.directive.rules.rewrite())) {
            lines.addAll(TextWrap.lines((c.met() ? "MET: " : "NOT YET: ") + c.label(), ObjectivePanel.lineChars()));
        }
        return lines;
    }

    private static WindowRect panel(int rows) {
        return new WindowRect(ObjectivePanel.X, ObjectivePanel.TOP, ObjectivePanel.WIDTH, PAD * 2f + HEADER + rows * LINE);
    }
}
