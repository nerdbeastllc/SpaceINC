package spaceinc.directive;

import spaceinc.config.DirectiveRules;
import spaceinc.game.GameState;
import spaceinc.story.StandingBand;

import java.util.List;
import java.util.Locale;

/**
 * What Rewrite the directive needs: the Holdouts' trust, little harm done to the Choir, and the Choir
 * met gently, a leviathan seen and resin gathered by staying near. The window shows each, met or not.
 */
public final class RewriteConditions {
    /** One condition, as the window shows it. */
    public record Condition(String label, boolean met) {}

    private RewriteConditions() {}

    public static List<Condition> of(GameState s, DirectiveRules.Rewrite needs) {
        StandingBand holdouts = s.story.reputation.band("HOLDOUTS");
        int harm = s.wells.choirHarm();
        int resin = s.choir.gentleResin();
        return List.of(
            new Condition("HOLDOUTS " + needs.holdouts() + " OR BETTER (NOW " + holdouts + ")", holdouts.atLeast(needs.holdouts())),
            new Condition(String.format(Locale.ROOT, "CHOIR HARM AT MOST %d (NOW %d)", needs.harmAtMost(), harm), harm <= needs.harmAtMost()),
            new Condition("A LEVIATHAN SEEN", s.choir.leviathanSeen()),
            new Condition(String.format(Locale.ROOT, "RESIN GATHERED GENTLY: %d OF %d", Math.min(resin, needs.gentleResin()),
                needs.gentleResin()), resin >= needs.gentleResin()));
    }

    public static boolean allMet(GameState s, DirectiveRules.Rewrite needs) {
        return of(s, needs).stream().allMatch(Condition::met);
    }
}
