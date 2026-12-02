package spaceinc.config;

import spaceinc.audio.SoundCue;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reads the "sounds" block of config/items.yaml and rejects mistakes at startup, including a
 * sound file that is not there.
 */
public final class SoundConfigLoader {
    private SoundConfigLoader() {}

    public static SoundRules read(YamlSection def) {
        double near = def.positiveNumber("nearKm");
        double far = def.positiveNumber("farKm");
        if (far <= near) throw def.error("farKm", "must be beyond nearKm");
        Map<SoundCue, SoundRules.Sound> cues = new EnumMap<>(SoundCue.class);
        def.namedBlocks("cues").forEach((name, cue) -> cues.put(cue(def, name), readSound(cue)));
        return new SoundRules(near, far, Map.copyOf(cues));
    }

    private static SoundCue cue(YamlSection def, String name) {
        try {
            return SoundCue.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw def.error("cues." + name, "is not one of " + java.util.Arrays.toString(SoundCue.values()));
        }
    }

    private static SoundRules.Sound readSound(YamlSection def) {
        String file = def.text("file");
        if (!file.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")) throw def.error("file", "must be a .wav file");
        if (SoundConfigLoader.class.getResource(SoundRules.FOLDER + file) == null) {
            throw def.error("file", "is " + file + ", which is not in " + SoundRules.FOLDER);
        }
        double volume = def.optionalNumber("volume", 1.0);
        if (volume < 0.0 || volume > 1.0) throw def.error("volume", "must be from 0 to 1");
        return new SoundRules.Sound(file, volume);
    }
}
