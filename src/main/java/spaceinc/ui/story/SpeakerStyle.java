package spaceinc.ui.story;

import spaceinc.config.CommsRules;
import spaceinc.ui.hud.HudOverlay;

/** How a speaker is shown: their name, title and colour, from config/story.yaml. */
final class SpeakerStyle {
    private SpeakerStyle() {}

    static CommsRules.Speaker of(String key) {
        CommsRules.Speaker speaker = CommsRules.get().speakers().get(key);
        return speaker != null ? speaker : new CommsRules.Speaker(key, key, "", null, new float[] {1f, 1f, 1f}, null);
    }

    static HudOverlay.Rgba color(String key, float alpha) {
        float[] c = of(key).color();
        return new HudOverlay.Rgba(c[0], c[1], c[2], alpha);
    }
}
