package spaceinc.audio;

import spaceinc.config.SoundRules;
import spaceinc.game.GameState;
import spaceinc.render.fx.CombatFx;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the sounds a frame of fighting asked for into sounds played: each at its configured
 * volume, quieter the further it is from the player's ship, and no more than a few of one
 * kind a frame, so that a big fight is not a wall of noise.
 */
public final class CombatSounds {
    /** The most sounds of one kind started in one frame. */
    static final int MOST_OF_A_KIND = 3;
    /** Sounds quieter than this are not played. */
    static final float INAUDIBLE = 0.01f;

    private CombatSounds() {}

    /** A sound to play at this volume. */
    record Heard(SoundCue sound, float gain) {}

    /** Plays this frame's sounds. */
    public static void play(GameState s, SoundMixer mixer) {
        for (Heard heard : heard(s.combat.fx.takeCues(), s.ship.position, SoundRules.get())) {
            mixer.play(heard.sound(), heard.gain());
        }
    }

    /** Which of these sounds are heard from the ship, and how loud. */
    static List<Heard> heard(List<CombatFx.Cue> cues, org.joml.Vector3f listener, SoundRules rules) {
        Map<SoundCue, Integer> started = new EnumMap<>(SoundCue.class);
        List<Heard> heard = new java.util.ArrayList<>();
        for (CombatFx.Cue cue : cues) {
            SoundRules.Sound sound = rules.cues().get(cue.sound());
            if (sound == null || started.getOrDefault(cue.sound(), 0) >= MOST_OF_A_KIND) continue;
            float gain = (float) (sound.volume() * rules.attenuation(cue.at().distance(listener)));
            if (gain < INAUDIBLE) continue;
            started.merge(cue.sound(), 1, Integer::sum);
            heard.add(new Heard(cue.sound(), gain));
        }
        return heard;
    }

    /** An alarm at the ship: a raid announced, a distress call, a demand. */
    public static void alarm(GameState s) {
        s.combat.fx.cue(SoundCue.ALARM, s.ship.position);
    }
}
