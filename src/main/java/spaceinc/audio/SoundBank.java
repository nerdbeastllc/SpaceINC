package spaceinc.audio;

import spaceinc.config.SoundRules;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumMap;
import java.util.Map;

/**
 * The combat sounds, read once from their .wav files and turned into mono 16-bit samples at
 * the mixer's rate, whatever rate and channels the files have. A file that cannot be read is
 * left out, and that sound is silent.
 */
public final class SoundBank {
    /** The rate every sound is mixed at. */
    static final float RATE = 22050f;

    private final Map<SoundCue, short[]> samples;

    SoundBank(Map<SoundCue, short[]> samples) {
        this.samples = samples;
    }

    /** The samples of a sound, or null if it has none. */
    short[] get(SoundCue cue) {
        return samples.get(cue);
    }

    public static SoundBank load(SoundRules rules) {
        Map<SoundCue, short[]> samples = new EnumMap<>(SoundCue.class);
        rules.cues().forEach((cue, sound) -> {
            try (InputStream in = SoundBank.class.getResourceAsStream(SoundRules.FOLDER + sound.file())) {
                if (in == null) throw new IOException("not found");
                samples.put(cue, read(new BufferedInputStream(in)));
            } catch (IOException | UnsupportedAudioFileException | RuntimeException e) {
                System.err.println("Sound " + cue + " is silent, could not read " + sound.file() + ": " + e.getMessage());
            }
        });
        return new SoundBank(samples);
    }

    /** Mono 16-bit samples at {@link #RATE} from a .wav stream. */
    static short[] read(InputStream in) throws IOException, UnsupportedAudioFileException {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(in)) {
            AudioFormat from = source.getFormat();
            AudioFormat pcm = new AudioFormat(from.getSampleRate(), 16, from.getChannels(), true, false);
            try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, source)) {
                short[] interleaved = shorts(decoded.readAllBytes());
                return resample(mono(interleaved, from.getChannels()), from.getSampleRate());
            }
        }
    }

    private static short[] shorts(byte[] bytes) {
        short[] out = new short[bytes.length / 2];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(out);
        return out;
    }

    /** The channels averaged into one. */
    static short[] mono(short[] interleaved, int channels) {
        if (channels <= 1) return interleaved;
        short[] out = new short[interleaved.length / channels];
        for (int i = 0; i < out.length; i++) {
            int sum = 0;
            for (int c = 0; c < channels; c++) sum += interleaved[i * channels + c];
            out[i] = (short) (sum / channels);
        }
        return out;
    }

    /** The samples at {@link #RATE}, by straight-line steps between those there are. */
    static short[] resample(short[] samples, float rate) {
        if (Math.abs(rate - RATE) < 1f || samples.length == 0) return samples;
        int length = (int) Math.max(1, (long) samples.length * RATE / rate);
        short[] out = new short[length];
        double step = rate / RATE;
        for (int i = 0; i < length; i++) {
            double at = i * step;
            int low = Math.min(samples.length - 1, (int) at);
            int high = Math.min(samples.length - 1, low + 1);
            double frac = at - low;
            out[i] = (short) Math.round(samples[low] * (1.0 - frac) + samples[high] * frac);
        }
        return out;
    }
}
