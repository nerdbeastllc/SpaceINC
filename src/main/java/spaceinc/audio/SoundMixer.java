package spaceinc.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * Plays the combat sounds: every sound playing is mixed into one stream on a background
 * thread, each at its own volume, under the player's effects volume. Without a usable
 * audio device the game carries on silently.
 */
public final class SoundMixer implements AutoCloseable {
    /** The most sounds heard at once; a new one past it is dropped. */
    static final int MAX_VOICES = 24;
    /** Samples mixed at a time. */
    private static final int BLOCK = 512;
    /** Audio queued ahead of the speakers: short, so sounds follow what is on screen. */
    private static final int BUFFER_FRAMES = BLOCK * 4;

    /** A sound playing, from where it has got to. */
    static final class Voice {
        final short[] samples;
        final float gain;
        int at;

        Voice(short[] samples, float gain) {
            this.samples = samples;
            this.gain = gain;
        }
    }

    private final SoundBank bank;
    private final IntSupplier volumePercent;
    private final List<Voice> voices = new ArrayList<>();
    private final Thread thread = new Thread(this::mixLoop, "sound effects");
    private volatile boolean running = true;

    public SoundMixer(SoundBank bank, IntSupplier volumePercent) {
        this.bank = bank;
        this.volumePercent = volumePercent;
        thread.setDaemon(true);
    }

    public void start() {
        thread.start();
    }

    /** Starts a sound at this volume, from 0 to 1. @return false if it has no samples or too many are playing */
    boolean play(SoundCue cue, float gain) {
        short[] samples = bank.get(cue);
        if (samples == null || gain <= 0f) return false;
        synchronized (voices) {
            if (voices.size() >= MAX_VOICES) return false;
            voices.add(new Voice(samples, gain));
        }
        return true;
    }

    int playing() {
        synchronized (voices) {
            return voices.size();
        }
    }

    /** Mixes the next block of every voice into 16-bit little-endian bytes, dropping voices that end. */
    byte[] mix(int frames, float master) {
        int[] sum = new int[frames];
        synchronized (voices) {
            voices.removeIf(voice -> addInto(sum, voice));
        }
        byte[] pcm = new byte[frames * 2];
        for (int i = 0; i < frames; i++) {
            int value = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(sum[i] * master)));
            pcm[i * 2] = (byte) value;
            pcm[i * 2 + 1] = (byte) (value >> 8);
        }
        return pcm;
    }

    /** @return true once the voice has played to its end */
    private static boolean addInto(int[] sum, Voice voice) {
        int count = Math.min(sum.length, voice.samples.length - voice.at);
        for (int i = 0; i < count; i++) sum[i] += Math.round(voice.samples[voice.at + i] * voice.gain);
        voice.at += count;
        return voice.at >= voice.samples.length;
    }

    @Override
    public void close() {
        running = false;
        try {
            thread.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void mixLoop() {
        AudioFormat format = new AudioFormat(SoundBank.RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, BUFFER_FRAMES * 2);
            line.start();
            while (running) {
                byte[] pcm = mix(BLOCK, MusicPlayer.gain(volumePercent.getAsInt()));
                line.write(pcm, 0, pcm.length);
            }
            line.drain();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.err.println("Sound effects disabled, no audio output: " + e.getMessage());
        }
    }
}
